package com.club.archery.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.club.archery.auth.api.dto.AuthResponse;
import com.club.archery.auth.api.dto.RefreshTokenRequest;
import com.club.archery.auth.domain.RefreshToken;
import com.club.archery.auth.infrastructure.RefreshTokenRepository;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.domain.RoleCode;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.member.infrastructure.RoleRepository;
import com.club.archery.security.JwtTokenService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@DataJpaTest
@ActiveProfiles("integration")
@Import({JwtAuthService.class, RefreshTokenRotationConcurrencyIntegrationTest.TestBeans.class})
class RefreshTokenRotationConcurrencyIntegrationTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-06-24T20:00:00Z"), ZoneOffset.UTC);

    @Autowired
    private JwtAuthService authService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private RoleRepository roleRepository;

    @MockBean
    private JwtTokenService jwtTokenService;

    private ExecutorService executorService;

    @BeforeEach
    void setUp() {
        executorService = Executors.newFixedThreadPool(2);

        when(jwtTokenService.generateAccessToken(any())).thenReturn("access-token");
        when(jwtTokenService.getAccessTokenExpiresInSeconds()).thenReturn(900L);
        when(jwtTokenService.getRefreshTokenLifetime()).thenReturn(Duration.ofDays(30));
        when(jwtTokenService.generateRefreshTokenValue()).thenReturn("rotated-refresh-token");
    }

    @AfterEach
    void tearDown() {
        executorService.shutdownNow();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void refreshShouldAllowOnlyOneSuccessfulRotationAcrossConcurrentRequests() throws Exception {
        Member member = saveActiveMember();
        RefreshToken originalToken = new RefreshToken();
        originalToken.setMember(member);
        originalToken.setToken("shared-refresh-token");
        originalToken.setExpiresAt(LocalDateTime.ofInstant(FIXED_CLOCK.instant().plus(Duration.ofDays(7)), ZoneOffset.UTC));
        refreshTokenRepository.saveAndFlush(originalToken);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Object> refreshCall = () -> {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent refresh start was not released.");
            }

            try {
                return authService.refresh(new RefreshTokenRequest("shared-refresh-token"));
            } catch (ResponseStatusException exception) {
                return exception;
            }
        };

        List<Future<Object>> futures = List.of(
                executorService.submit(refreshCall),
                executorService.submit(refreshCall)
        );

        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
        start.countDown();

        List<AuthResponse> successes = new ArrayList<>();
        List<ResponseStatusException> failures = new ArrayList<>();
        for (Future<Object> future : futures) {
            Object result = future.get(10, TimeUnit.SECONDS);
            if (result instanceof AuthResponse authResponse) {
                successes.add(authResponse);
            } else if (result instanceof ResponseStatusException exception) {
                failures.add(exception);
            }
        }

        assertThat(successes).hasSize(1);
        assertThat(successes.getFirst().refreshToken()).isEqualTo("rotated-refresh-token");
        assertThat(failures).hasSize(1);
        assertThat(failures.getFirst().getStatusCode().value()).isEqualTo(401);

        List<RefreshToken> persistedTokens = refreshTokenRepository.findAll();
        assertThat(persistedTokens).hasSize(2);
        assertThat(persistedTokens)
                .filteredOn(token -> "shared-refresh-token".equals(token.getToken()))
                .singleElement()
                .satisfies(token -> assertThat(token.getRevokedAt()).isEqualTo(LocalDateTime.ofInstant(FIXED_CLOCK.instant(), ZoneOffset.UTC)));
        assertThat(persistedTokens)
                .filteredOn(token -> "rotated-refresh-token".equals(token.getToken()))
                .singleElement()
                .satisfies(token -> assertThat(token.getRevokedAt()).isNull());
    }

    private Member saveActiveMember() {
        Member member = new Member();
        member.setFirstName("Alice");
        member.setLastName("Archer");
        member.setEmail("alice.concurrent@example.com");
        member.setPasswordHash("encoded");
        member.setPhone("600123123");
        member.setDni("CONCURRENT-1");
        member.setBirthDate(LocalDate.of(1990, 1, 1));
        member.setMemberType(MemberType.STUDENT);
        member.setAccountStatus(AccountStatus.ACTIVE);
        member.setLicenseNumber("LIC-CONCURRENT-1");
        member.setLicenseExpiryDate(LocalDate.of(2030, 1, 1));
        member.addRole(roleRepository.findByCode(RoleCode.ROLE_STUDENT)
                .orElseThrow(() -> new AssertionError("Expected seeded student role.")));
        return memberRepository.saveAndFlush(member);
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        Clock clock() {
            return FIXED_CLOCK;
        }

        @Bean
        PasswordEncoder passwordEncoder() {
            return NoOpPasswordEncoder.getInstance();
        }
    }
}
