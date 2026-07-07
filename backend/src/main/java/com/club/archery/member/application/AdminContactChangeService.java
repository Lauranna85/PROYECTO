package com.club.archery.member.application;

import com.club.archery.member.api.dto.AdminContactChangeConfirmRequest;
import com.club.archery.member.api.dto.AdminContactChangeConfirmResponse;
import com.club.archery.member.api.dto.AdminContactChangeRequest;
import com.club.archery.member.api.dto.AdminContactChangeRequestResponse;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.RoleCode;
import com.club.archery.member.infrastructure.AdminContactChangeVerificationRepository;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.member.mapper.MemberMapper;
import com.club.archery.member.notification.AdminContactChangeEmailCommand;
import com.club.archery.member.notification.AdminContactChangeEmailDeliveryMode;
import com.club.archery.member.notification.AdminContactChangeEmailSender;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminContactChangeService {

    private static final int VERIFICATION_CODE_TTL_MINUTES = 10;

    private final MemberRepository memberRepository;
    private final AdminContactChangeVerificationRepository verificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminContactChangeEmailSender emailSender;
    private final MemberMapper memberMapper;
    private final Clock clock;
    private final SecureRandom secureRandom;

    @Autowired
    public AdminContactChangeService(
            MemberRepository memberRepository,
            AdminContactChangeVerificationRepository verificationRepository,
            PasswordEncoder passwordEncoder,
            AdminContactChangeEmailSender emailSender,
            MemberMapper memberMapper
    ) {
        this(
                memberRepository,
                verificationRepository,
                passwordEncoder,
                emailSender,
                memberMapper,
                Clock.systemUTC(),
                new SecureRandom()
        );
    }

    AdminContactChangeService(
            MemberRepository memberRepository,
            AdminContactChangeVerificationRepository verificationRepository,
            PasswordEncoder passwordEncoder,
            AdminContactChangeEmailSender emailSender,
            MemberMapper memberMapper,
            Clock clock,
            SecureRandom secureRandom
    ) {
        this.memberRepository = memberRepository;
        this.verificationRepository = verificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
        this.memberMapper = memberMapper;
        this.clock = clock;
        this.secureRandom = secureRandom;
    }

    @Transactional
    public AdminContactChangeRequestResponse requestContactChange(Long adminMemberId, AdminContactChangeRequest request) {
        Member admin = findAdminMember(adminMemberId);
        String normalizedEmail = normalizeEmail(request.email());
        String normalizedPhone = normalizePhone(request.phone());

        if (normalizedEmail.equals(admin.getEmail()) && normalizedPhone.equals(admin.getPhone())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No hay cambios de contacto para verificar."
            );
        }

        ensureEmailAvailable(normalizedEmail, admin.getId());

        LocalDateTime now = LocalDateTime.now(clock);
        verificationRepository.findAllByMember_IdAndConsumedAtIsNull(admin.getId())
                .forEach(verification -> verification.setConsumedAt(now));

        String verificationCode = generateVerificationCode();
        LocalDateTime expiresAt = now.plusMinutes(VERIFICATION_CODE_TTL_MINUTES);

        var verification = new com.club.archery.member.domain.AdminContactChangeVerification();
        verification.setMember(admin);
        verification.setPendingEmail(normalizedEmail);
        verification.setPendingPhone(normalizedPhone);
        verification.setVerificationCodeHash(passwordEncoder.encode(verificationCode));
        verification.setExpiresAt(expiresAt);
        verificationRepository.save(verification);

        emailSender.sendVerificationCode(new AdminContactChangeEmailCommand(
                admin.getEmail(),
                admin.getFirstName() + " " + admin.getLastName(),
                verificationCode,
                normalizedEmail,
                normalizedPhone,
                expiresAt
        ));

        return new AdminContactChangeRequestResponse(
                emailSender.deliveryMode().name(),
                maskEmail(admin.getEmail()),
                expiresAt,
                buildRequestMessage(emailSender.deliveryMode())
        );
    }

    @Transactional
    public AdminContactChangeConfirmResponse confirmContactChange(Long adminMemberId, AdminContactChangeConfirmRequest request) {
        Member admin = findAdminMember(adminMemberId);
        var verification = verificationRepository.findFirstByMember_IdAndConsumedAtIsNullOrderByCreatedAtDesc(admin.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No hay un cambio de contacto pendiente por verificar."
                ));

        LocalDateTime now = LocalDateTime.now(clock);
        if (verification.getExpiresAt().isBefore(now)) {
            verification.setConsumedAt(now);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El codigo de verificacion vencio. Solicita uno nuevo para continuar."
            );
        }

        if (!passwordEncoder.matches(request.code().trim(), verification.getVerificationCodeHash())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El codigo de verificacion no es valido."
            );
        }

        ensureEmailAvailable(verification.getPendingEmail(), admin.getId());
        admin.setEmail(verification.getPendingEmail());
        admin.setPhone(verification.getPendingPhone());
        verification.setConsumedAt(now);

        Member savedAdmin = memberRepository.saveAndFlush(admin);

        return new AdminContactChangeConfirmResponse(
                memberMapper.toCurrentProfileResponse(savedAdmin),
                "El cambio de contacto del administrador se aplico correctamente."
        );
    }

    private Member findAdminMember(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));

        boolean admin = member.getRoles().stream()
                .anyMatch(role -> role.getCode() == RoleCode.ROLE_ADMIN);

        if (!admin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este flujo solo esta disponible para administradores.");
        }

        return member;
    }

    private void ensureEmailAvailable(String email, Long currentMemberId) {
        memberRepository.findByEmailIgnoreCase(email)
                .filter(existingMember -> !existingMember.getId().equals(currentMemberId))
                .ifPresent(existingMember -> {
                    throw new DuplicateMemberEmailException(email);
                });
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        return phone.trim();
    }

    private String generateVerificationCode() {
        return String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
    }

    private String buildRequestMessage(AdminContactChangeEmailDeliveryMode deliveryMode) {
        if (deliveryMode == AdminContactChangeEmailDeliveryMode.EMAIL) {
            return "Se envio un codigo de verificacion al correo actual del administrador para confirmar el cambio de contacto.";
        }

        return "Se genero un codigo de verificacion para confirmar el cambio de contacto. En este entorno el correo real todavia no esta integrado, por lo que el codigo quedo registrado solo en los logs del servidor.";
    }

    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return email;
        }

        return email.charAt(0) + "***" + email.substring(atIndex - 1);
    }
}
