package com.club.archery.member.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.club.archery.member.api.dto.AdminContactChangeConfirmRequest;
import com.club.archery.member.api.dto.AdminContactChangeRequest;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.AdminContactChangeVerification;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.domain.Role;
import com.club.archery.member.domain.RoleCode;
import com.club.archery.member.infrastructure.AdminContactChangeVerificationRepository;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.member.mapper.MemberMapper;
import com.club.archery.member.notification.AdminContactChangeEmailDeliveryMode;
import com.club.archery.member.notification.AdminContactChangeEmailSender;
import java.security.SecureRandom;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AdminContactChangeServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private AdminContactChangeVerificationRepository verificationRepository;

    @Mock
    private AdminContactChangeEmailSender emailSender;

    private AdminContactChangeService adminContactChangeService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-07-02T12:00:00Z"), ZoneOffset.UTC);
        adminContactChangeService = new AdminContactChangeService(
                memberRepository,
                verificationRepository,
                new BCryptPasswordEncoder(),
                emailSender,
                new MemberMapper(),
                clock,
                new SecureRandom()
        );
    }

    @Test
    void requestContactChangeShouldCreateVerificationAndUseHonestLogDeliveryMessage() {
        Member admin = sampleAdmin();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(memberRepository.findByEmailIgnoreCase("admin.updated@example.com")).thenReturn(Optional.empty());
        when(verificationRepository.findAllByMember_IdAndConsumedAtIsNull(1L)).thenReturn(List.of());
        when(verificationRepository.save(any(AdminContactChangeVerification.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(emailSender.deliveryMode()).thenReturn(AdminContactChangeEmailDeliveryMode.LOG_ONLY);

        var response = adminContactChangeService.requestContactChange(
                1L,
                new AdminContactChangeRequest("admin.updated@example.com", "699888777")
        );

        assertThat(response.deliveryMode()).isEqualTo("LOG_ONLY");
        assertThat(response.destinationEmail()).contains("***");
        assertThat(response.expiresAt()).isEqualTo(LocalDateTime.of(2026, 7, 2, 12, 10));
        assertThat(response.message()).contains("registros del servidor");
        verify(verificationRepository).save(any(AdminContactChangeVerification.class));
        verify(emailSender).sendVerificationCode(any());
    }

    @Test
    void confirmContactChangeShouldApplyPendingFieldsAndReturnMinimizedAdminProfile() {
        Member admin = sampleAdmin();
        AdminContactChangeVerification verification = new AdminContactChangeVerification();
        verification.setMember(admin);
        verification.setPendingEmail("admin.updated@example.com");
        verification.setPendingPhone("699888777");
        verification.setVerificationCodeHash(new BCryptPasswordEncoder().encode("123456"));
        verification.setExpiresAt(LocalDateTime.of(2026, 7, 2, 12, 10));

        when(memberRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(verificationRepository.findFirstByMember_IdAndConsumedAtIsNullOrderByCreatedAtDesc(1L)).thenReturn(Optional.of(verification));
        when(memberRepository.findByEmailIgnoreCase("admin.updated@example.com")).thenReturn(Optional.empty());
        when(memberRepository.saveAndFlush(admin)).thenReturn(admin);

        var response = adminContactChangeService.confirmContactChange(1L, new AdminContactChangeConfirmRequest("123456"));

        assertThat(response.member().email()).isEqualTo("admin.updated@example.com");
        assertThat(response.member().phone()).isEqualTo("699888777");
        assertThat(response.member().dni()).isNull();
        assertThat(response.member().licenseNumber()).isNull();
        assertThat(response.message()).contains("aplicó correctamente");
        assertThat(verification.getConsumedAt()).isEqualTo(LocalDateTime.of(2026, 7, 2, 12, 0));
    }

    @Test
    void confirmContactChangeShouldRejectExpiredCodes() {
        Member admin = sampleAdmin();
        AdminContactChangeVerification verification = new AdminContactChangeVerification();
        verification.setMember(admin);
        verification.setPendingEmail("admin.updated@example.com");
        verification.setPendingPhone("699888777");
        verification.setVerificationCodeHash(new BCryptPasswordEncoder().encode("123456"));
        verification.setExpiresAt(LocalDateTime.of(2026, 7, 2, 11, 59));

        when(memberRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(verificationRepository.findFirstByMember_IdAndConsumedAtIsNullOrderByCreatedAtDesc(1L)).thenReturn(Optional.of(verification));

        assertThatThrownBy(() -> adminContactChangeService.confirmContactChange(1L, new AdminContactChangeConfirmRequest("123456")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("ha caducado");
    }

    private Member sampleAdmin() {
        Member member = new Member();
        member.setId(1L);
        member.setFirstName("Admin");
        member.setLastName("Principal");
        member.setEmail("admin@example.com");
        member.setPasswordHash("hashed");
        member.setPhone("600123123");
        member.setBirthDate(LocalDate.of(1990, 1, 1));
        member.setDni("12345678A");
        member.setLicenseNumber("LIC-9");
        member.setLicenseExpiryDate(LocalDate.of(2030, 6, 1));
        member.setMemberType(MemberType.STUDENT);
        member.setAccountStatus(AccountStatus.ACTIVE);

        Role role = new Role();
        role.setCode(RoleCode.ROLE_ADMIN);
        role.setDescription("Admin");
        member.addRole(role);
        return member;
    }
}
