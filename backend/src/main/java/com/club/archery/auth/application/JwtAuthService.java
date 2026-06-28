package com.club.archery.auth.application;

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
import com.club.archery.security.AuthenticatedMemberPrincipal;
import com.club.archery.security.JwtTokenService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class JwtAuthService implements AuthService {

    private static final String TOKEN_TYPE = "Bearer";
    private static final String LOGIN_SUCCESS_MESSAGE = "Autenticacion exitosa.";
    private static final String REFRESH_SUCCESS_MESSAGE = "Token de acceso actualizado correctamente.";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Correo electronico o contrasena invalidos.";
    private static final String INVALID_REFRESH_TOKEN_MESSAGE = "El token de actualizacion es invalido o ha expirado.";

    private final MemberRepository memberRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final Clock clock;

    public JwtAuthService(
            MemberRepository memberRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            Clock clock
    ) {
        this.memberRepository = memberRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public RegistrationResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        String normalizedDni = normalizeDni(request.dni());

        if (memberRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateMemberEmailException(normalizedEmail);
        }

        if (memberRepository.existsByDniIgnoreCase(normalizedDni)) {
            throw new DuplicateMemberDniException(normalizedDni);
        }

        Member member = new Member();
        member.setFirstName(request.firstName().trim());
        member.setLastName(request.lastName().trim());
        member.setEmail(normalizedEmail);
        member.setPasswordHash(passwordEncoder.encode(request.password()));
        member.setPhone(request.phone().trim());
        member.setBirthDate(request.birthDate());
        member.setDni(normalizedDni);
        member.setLicenseNumber(request.licenseNumber().trim());
        member.setLicenseExpiryDate(request.licenseExpiryDate());
        member.setMemberType(request.memberType());
        member.setAccountStatus(AccountStatus.PENDING_APPROVAL);
        member.setBowType(request.bowType());
        member.setBowCategory(request.bowCategory());
        member.setCompetitionCategory(request.competitionCategory());
        member.addRole(resolveFunctionalRole(request.memberType()));

        Member savedMember;
        try {
            savedMember = memberRepository.saveAndFlush(member);
        } catch (DataIntegrityViolationException exception) {
            throw translateDuplicateRegistrationConflict(normalizedEmail, normalizedDni, exception);
        }

        return new RegistrationResponse(
                savedMember.getId(),
                savedMember.getEmail(),
                savedMember.getAccountStatus().name(),
                savedMember.getMemberType().name(),
                savedMember.getRoles().stream().map(role -> role.getCode().name()).collect(Collectors.toCollection(java.util.LinkedHashSet::new)),
                "La solicitud de registro se envio correctamente. El inicio de sesion seguira sin estar disponible hasta que un administrador apruebe la cuenta."
        );
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        Member member = memberRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> invalidCredentials());

        if (!passwordEncoder.matches(request.password(), member.getPasswordHash())) {
            throw invalidCredentials();
        }

        ensureActive(member);

        AuthenticatedMemberPrincipal principal = AuthenticatedMemberPrincipal.from(member);
        RefreshToken refreshToken = issueRefreshToken(member);

        return new AuthResponse(
                jwtTokenService.generateAccessToken(principal),
                refreshToken.getToken(),
                TOKEN_TYPE,
                jwtTokenService.getAccessTokenExpiresInSeconds(),
                member.getAccountStatus().name(),
                LOGIN_SUCCESS_MESSAGE
        );
    }

    @Override
    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String refreshTokenValue = request.refreshToken().trim();
        RefreshToken refreshToken = refreshTokenRepository.findByTokenAndRevokedAtIsNull(refreshTokenValue)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH_TOKEN_MESSAGE));
        LocalDateTime revokedAt = nowUtc();

        if (refreshToken.getExpiresAt().isBefore(LocalDateTime.ofInstant(Instant.now(clock), ZoneOffset.UTC))) {
            refreshTokenRepository.revokeIfActive(refreshTokenValue, revokedAt);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH_TOKEN_MESSAGE);
        }

        Member member = memberRepository.findById(refreshToken.getMember().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH_TOKEN_MESSAGE));

        ensureActive(member);

        if (refreshTokenRepository.revokeIfActive(refreshTokenValue, revokedAt) == 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH_TOKEN_MESSAGE);
        }

        RefreshToken rotatedRefreshToken = issueRefreshToken(member);

        return new AuthResponse(
                jwtTokenService.generateAccessToken(AuthenticatedMemberPrincipal.from(member)),
                rotatedRefreshToken.getToken(),
                TOKEN_TYPE,
                jwtTokenService.getAccessTokenExpiresInSeconds(),
                member.getAccountStatus().name(),
                REFRESH_SUCCESS_MESSAGE
        );
    }

    @Override
    @Transactional
    public void logout(LogoutRequest request) {
        refreshTokenRepository.findByTokenAndRevokedAtIsNull(request.refreshToken().trim())
                .ifPresent(refreshToken -> refreshToken.setRevokedAt(nowUtc()));
    }

    private RefreshToken issueRefreshToken(Member member) {
        revokeActiveRefreshTokens(member.getId());

        String refreshTokenValue = jwtTokenService.generateRefreshTokenValue();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setMember(member);
        refreshToken.setToken(refreshTokenValue);
        refreshToken.setExpiresAt(refreshExpiryAt());
        return refreshTokenRepository.save(refreshToken);
    }

    private void revokeActiveRefreshTokens(Long memberId) {
        LocalDateTime revokedAt = nowUtc();
        refreshTokenRepository.findAllByMember_IdAndRevokedAtIsNull(memberId)
                .forEach(refreshToken -> refreshToken.setRevokedAt(revokedAt));
    }

    private Role resolveFunctionalRole(MemberType memberType) {
        RoleCode roleCode = switch (memberType) {
            case STUDENT -> RoleCode.ROLE_STUDENT;
            case MONITOR -> RoleCode.ROLE_MONITOR;
        };

        return roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Required role seed is missing: " + roleCode.name()));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeDni(String dni) {
        return dni.trim().toUpperCase(Locale.ROOT);
    }

    private LocalDateTime refreshExpiryAt() {
        return LocalDateTime.ofInstant(
                Instant.now(clock).plus(jwtTokenService.getRefreshTokenLifetime()),
                ZoneOffset.UTC
        );
    }

    private LocalDateTime nowUtc() {
        return LocalDateTime.ofInstant(Instant.now(clock), ZoneOffset.UTC);
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS_MESSAGE);
    }

    private void ensureActive(Member member) {
        if (member.getAccountStatus() == AccountStatus.ACTIVE) {
            return;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                switch (member.getAccountStatus()) {
                    case PENDING_APPROVAL -> "La cuenta esta pendiente de aprobacion y todavia no puede autenticarse.";
                    case REJECTED -> "Las cuentas rechazadas no pueden autenticarse.";
                    case DISABLED -> "Las cuentas deshabilitadas no pueden autenticarse.";
                    case ACTIVE -> throw new IllegalStateException("Active accounts must pass authentication guard.");
                }
        );
    }

    private RuntimeException translateDuplicateRegistrationConflict(
            String normalizedEmail,
            String normalizedDni,
            DataIntegrityViolationException exception
    ) {
        if (memberRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return new DuplicateMemberEmailException(normalizedEmail);
        }

        if (memberRepository.existsByDniIgnoreCase(normalizedDni)) {
            return new DuplicateMemberDniException(normalizedDni);
        }

        return new DuplicateMemberRegistrationException();
    }
}
