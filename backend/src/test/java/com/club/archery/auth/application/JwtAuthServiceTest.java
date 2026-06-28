package com.club.archery.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import com.club.archery.auth.api.dto.AuthResponse;
import com.club.archery.auth.api.dto.LoginRequest;
import com.club.archery.auth.api.dto.LogoutRequest;
import com.club.archery.auth.api.dto.RefreshTokenRequest;
import com.club.archery.auth.api.dto.RegisterRequest;
import com.club.archery.auth.api.dto.RegistrationResponse;
import com.club.archery.auth.domain.RefreshToken;
import com.club.archery.auth.infrastructure.RefreshTokenRepository;
import com.club.archery.member.application.DuplicateMemberDniException;
import com.club.archery.member.application.DuplicateMemberEmailException;
import com.club.archery.member.application.DuplicateMemberRegistrationException;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.domain.Role;
import com.club.archery.member.domain.RoleCode;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.member.infrastructure.RoleRepository;
import com.club.archery.security.JwtTokenService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class JwtAuthServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-06-20T21:00:00Z"), ZoneOffset.UTC);

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenService jwtTokenService;

    private JwtAuthService service;

    @BeforeEach
    void setUp() {
        service = new JwtAuthService(memberRepository, roleRepository, refreshTokenRepository, passwordEncoder, jwtTokenService, FIXED_CLOCK);
        lenient().when(refreshTokenRepository.findAllByMember_IdAndRevokedAtIsNull(org.mockito.ArgumentMatchers.anyLong())).thenReturn(List.of());
    }

    @Test
    void registerShouldNormalizeAndPersistPendingMember() {
        RegisterRequest request = buildRequest();
        Role role = role(RoleCode.ROLE_STUDENT);
        Member persistedMember = new Member();
        persistedMember.setId(42L);
        persistedMember.setEmail("alice@example.com");
        persistedMember.setAccountStatus(AccountStatus.PENDING_APPROVAL);
        persistedMember.setMemberType(MemberType.STUDENT);
        persistedMember.addRole(role);

        when(memberRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(memberRepository.existsByDniIgnoreCase("12345678A")).thenReturn(false);
        when(roleRepository.findByCode(RoleCode.ROLE_STUDENT)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("PlainPassword1!")).thenReturn("encoded-password");
        when(memberRepository.saveAndFlush(any(Member.class))).thenReturn(persistedMember);

        RegistrationResponse response = service.register(request);

        ArgumentCaptor<Member> memberCaptor = ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).saveAndFlush(memberCaptor.capture());
        Member savedMember = memberCaptor.getValue();

        assertThat(savedMember.getEmail()).isEqualTo("alice@example.com");
        assertThat(savedMember.getDni()).isEqualTo("12345678A");
        assertThat(savedMember.getFirstName()).isEqualTo("Alice");
        assertThat(savedMember.getLastName()).isEqualTo("Archer");
        assertThat(savedMember.getPhone()).isEqualTo("600123123");
        assertThat(savedMember.getLicenseNumber()).isEqualTo("LIC-9");
        assertThat(savedMember.getPasswordHash()).isEqualTo("encoded-password");
        assertThat(savedMember.getAccountStatus()).isEqualTo(AccountStatus.PENDING_APPROVAL);
        assertThat(savedMember.getRoles()).extracting(roleItem -> roleItem.getCode().name()).containsExactly("ROLE_STUDENT");

        assertThat(response.memberId()).isEqualTo(42L);
        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.accountStatus()).isEqualTo("PENDING_APPROVAL");
        assertThat(response.roles()).containsExactly("ROLE_STUDENT");
    }

    @Test
    void registerShouldTranslateDatabaseRaceToDuplicateEmailConflict() {
        RegisterRequest request = buildRequest();
        Role role = role(RoleCode.ROLE_STUDENT);

        when(memberRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false, true);
        when(memberRepository.existsByDniIgnoreCase("12345678A")).thenReturn(false, false);
        when(roleRepository.findByCode(RoleCode.ROLE_STUDENT)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("PlainPassword1!")).thenReturn("encoded-password");
        when(memberRepository.saveAndFlush(any(Member.class))).thenThrow(new DataIntegrityViolationException("duplicate email"));

        assertThatThrownBy(() -> service.register(request))
                .isInstanceOf(DuplicateMemberEmailException.class)
                .hasMessage("Ya existe un miembro con el correo electronico 'alice@example.com'.");
    }

    @Test
    void registerShouldTranslateDatabaseRaceToDuplicateDniConflict() {
        RegisterRequest request = buildRequest();
        Role role = role(RoleCode.ROLE_STUDENT);

        when(memberRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false, false);
        when(memberRepository.existsByDniIgnoreCase("12345678A")).thenReturn(false, true);
        when(roleRepository.findByCode(RoleCode.ROLE_STUDENT)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("PlainPassword1!")).thenReturn("encoded-password");
        when(memberRepository.saveAndFlush(any(Member.class))).thenThrow(new DataIntegrityViolationException("duplicate dni"));

        assertThatThrownBy(() -> service.register(request))
                .isInstanceOf(DuplicateMemberDniException.class)
                .hasMessage("Ya existe un miembro con el DNI '12345678A'.");
    }

    @Test
    void registerShouldReturnStableGenericConflictWhenDatabaseRaceCannotBeClassified() {
        RegisterRequest request = buildRequest();
        Role role = role(RoleCode.ROLE_STUDENT);

        when(memberRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false, false);
        when(memberRepository.existsByDniIgnoreCase("12345678A")).thenReturn(false, false);
        when(roleRepository.findByCode(RoleCode.ROLE_STUDENT)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("PlainPassword1!")).thenReturn("encoded-password");
        when(memberRepository.saveAndFlush(any(Member.class))).thenThrow(new DataIntegrityViolationException("duplicate registration"));

        assertThatThrownBy(() -> service.register(request))
                .isInstanceOf(DuplicateMemberRegistrationException.class)
                .hasMessage("Ya existe un miembro con los datos de registro proporcionados.");
    }

    @Test
    void loginShouldIssueAccessAndRefreshTokensForActiveMember() {
        Member member = activeMember();

        when(memberRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(member));
        when(passwordEncoder.matches("PlainPassword1!", "encoded-password")).thenReturn(true);
        when(jwtTokenService.generateRefreshTokenValue()).thenReturn("refresh-token");
        when(jwtTokenService.generateAccessToken(any())).thenReturn("access-token");
        when(jwtTokenService.getAccessTokenExpiresInSeconds()).thenReturn(900L);
        when(jwtTokenService.getRefreshTokenLifetime()).thenReturn(java.time.Duration.ofDays(30));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = service.login(new LoginRequest(" Alice@Example.com ", "PlainPassword1!"));

        ArgumentCaptor<RefreshToken> refreshTokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(refreshTokenCaptor.capture());

        assertThat(refreshTokenCaptor.getValue().getToken()).isEqualTo("refresh-token");
        assertThat(refreshTokenCaptor.getValue().getMember()).isEqualTo(member);
        assertThat(refreshTokenCaptor.getValue().getExpiresAt()).isEqualTo(LocalDateTime.of(2026, 7, 20, 21, 0));
        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(900L);
        assertThat(response.accountStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void loginShouldRejectNonActiveMembers() {
        Member member = activeMember();
        member.setAccountStatus(AccountStatus.PENDING_APPROVAL);

        when(memberRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(member));
        when(passwordEncoder.matches("PlainPassword1!", "encoded-password")).thenReturn(true);

        assertThatThrownBy(() -> service.login(new LoginRequest("alice@example.com", "PlainPassword1!")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("403 FORBIDDEN \"La cuenta esta pendiente de aprobacion y todavia no puede autenticarse.\"");
    }

    @Test
    void refreshShouldIssueNewAccessTokenForPersistedRefreshToken() {
        Member member = activeMember();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken("refresh-token");
        refreshToken.setMember(member);
        refreshToken.setExpiresAt(LocalDateTime.of(2026, 7, 1, 21, 0));

        when(refreshTokenRepository.findByTokenAndRevokedAtIsNull("refresh-token")).thenReturn(Optional.of(refreshToken));
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(refreshTokenRepository.revokeIfActive("refresh-token", LocalDateTime.of(2026, 6, 20, 21, 0))).thenReturn(1);
        when(jwtTokenService.generateAccessToken(any())).thenReturn("new-access-token");
        when(jwtTokenService.getAccessTokenExpiresInSeconds()).thenReturn(900L);
        when(jwtTokenService.generateRefreshTokenValue()).thenReturn("rotated-refresh-token");
        when(jwtTokenService.getRefreshTokenLifetime()).thenReturn(java.time.Duration.ofDays(30));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = service.refresh(new RefreshTokenRequest("refresh-token"));

        assertThat(response.accessToken()).isEqualTo("new-access-token");
        assertThat(response.refreshToken()).isEqualTo("rotated-refresh-token");
        assertThat(response.message()).isEqualTo("Token de acceso actualizado correctamente.");
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void refreshShouldRejectOldRefreshTokenAfterSuccessfulRotation() {
        Member member = activeMember();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken("refresh-token");
        refreshToken.setMember(member);
        refreshToken.setExpiresAt(LocalDateTime.of(2026, 7, 1, 21, 0));

        when(refreshTokenRepository.findByTokenAndRevokedAtIsNull("refresh-token"))
                .thenReturn(Optional.of(refreshToken), Optional.empty());
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(refreshTokenRepository.revokeIfActive("refresh-token", LocalDateTime.of(2026, 6, 20, 21, 0))).thenReturn(1);
        when(jwtTokenService.generateAccessToken(any())).thenReturn("new-access-token");
        when(jwtTokenService.getAccessTokenExpiresInSeconds()).thenReturn(900L);
        when(jwtTokenService.generateRefreshTokenValue()).thenReturn("rotated-refresh-token");
        when(jwtTokenService.getRefreshTokenLifetime()).thenReturn(java.time.Duration.ofDays(30));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = service.refresh(new RefreshTokenRequest("refresh-token"));

        assertThat(response.refreshToken()).isEqualTo("rotated-refresh-token");
        assertThatThrownBy(() -> service.refresh(new RefreshTokenRequest("refresh-token")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("401 UNAUTHORIZED \"El token de actualizacion es invalido o ha expirado.\"");
    }

    @Test
    void refreshShouldRejectExpiredRefreshTokens() {
        Member member = activeMember();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken("refresh-token");
        refreshToken.setMember(member);
        refreshToken.setExpiresAt(LocalDateTime.of(2026, 6, 19, 21, 0));

        when(refreshTokenRepository.findByTokenAndRevokedAtIsNull("refresh-token")).thenReturn(Optional.of(refreshToken));
        when(refreshTokenRepository.revokeIfActive("refresh-token", LocalDateTime.of(2026, 6, 20, 21, 0))).thenReturn(1);

        assertThatThrownBy(() -> service.refresh(new RefreshTokenRequest("refresh-token")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("401 UNAUTHORIZED \"El token de actualizacion es invalido o ha expirado.\"");
    }

    @Test
    void refreshShouldRejectReplayWhenAtomicConsumeFails() {
        Member member = activeMember();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken("refresh-token");
        refreshToken.setMember(member);
        refreshToken.setExpiresAt(LocalDateTime.of(2026, 7, 1, 21, 0));

        when(refreshTokenRepository.findByTokenAndRevokedAtIsNull("refresh-token")).thenReturn(Optional.of(refreshToken));
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(refreshTokenRepository.revokeIfActive("refresh-token", LocalDateTime.of(2026, 6, 20, 21, 0))).thenReturn(0);

        assertThatThrownBy(() -> service.refresh(new RefreshTokenRequest("refresh-token")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("401 UNAUTHORIZED \"El token de actualizacion es invalido o ha expirado.\"");

        verify(refreshTokenRepository).revokeIfActive("refresh-token", LocalDateTime.of(2026, 6, 20, 21, 0));
    }

    @Test
    void logoutShouldRevokeActiveRefreshTokenWhenPresent() {
        Member member = activeMember();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken("refresh-token");
        refreshToken.setMember(member);
        refreshToken.setExpiresAt(LocalDateTime.of(2026, 7, 1, 21, 0));

        when(refreshTokenRepository.findByTokenAndRevokedAtIsNull("refresh-token")).thenReturn(Optional.of(refreshToken));

        service.logout(new LogoutRequest("refresh-token"));

        assertThat(refreshToken.getRevokedAt()).isEqualTo(LocalDateTime.of(2026, 6, 20, 21, 0));
    }

    @Test
    void logoutShouldStayIdempotentWhenRefreshTokenIsUnknown() {
        when(refreshTokenRepository.findByTokenAndRevokedAtIsNull("missing-token")).thenReturn(Optional.empty());

        service.logout(new LogoutRequest("missing-token"));

        verify(refreshTokenRepository).findByTokenAndRevokedAtIsNull("missing-token");
        verifyNoMoreInteractions(refreshTokenRepository);
    }

    private RegisterRequest buildRequest() {
        return new RegisterRequest(
                " Alice ",
                " Archer ",
                " Alice@Example.com ",
                "PlainPassword1!",
                " 600123123 ",
                LocalDate.of(2000, 1, 1),
                " 12345678a ",
                " LIC-9 ",
                LocalDate.of(2030, 6, 1),
                MemberType.STUDENT,
                null,
                null,
                null
        );
    }

    private Role role(RoleCode code) {
        Role role = new Role();
        role.setCode(code);
        return role;
    }

    private Member activeMember() {
        Member member = new Member();
        member.setId(7L);
        member.setEmail("alice@example.com");
        member.setPasswordHash("encoded-password");
        member.setAccountStatus(AccountStatus.ACTIVE);
        member.addRole(role(RoleCode.ROLE_STUDENT));
        return member;
    }
}
