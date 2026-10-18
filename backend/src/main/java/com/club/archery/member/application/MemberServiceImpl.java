package com.club.archery.member.application;

import com.club.archery.auth.infrastructure.RefreshTokenRepository;
import com.club.archery.member.api.dto.AdminMemberActionResponse;
import com.club.archery.member.api.dto.AdminMemberDirectorySummaryResponse;
import com.club.archery.member.api.dto.AdminUpdateMemberRequest;
import com.club.archery.member.api.dto.MemberRequestDecisionResponse;
import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.api.dto.MemberDirectoryPageResponse;
import com.club.archery.member.api.dto.PendingMemberRequestResponse;
import com.club.archery.member.api.dto.UpdateCurrentMemberProfileRequest;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.domain.Role;
import com.club.archery.member.domain.RoleCode;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.member.infrastructure.RoleRepository;
import com.club.archery.member.mapper.MemberMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberServiceImpl implements MemberService {

    private static final int MEMBER_DIRECTORY_PAGE_SIZE = 20;

    private final MemberRepository memberRepository;
    private final MemberMapper memberMapper;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    public MemberServiceImpl(
            MemberRepository memberRepository,
            MemberMapper memberMapper,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.memberRepository = memberRepository;
        this.memberMapper = memberMapper;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.clock = Clock.systemUTC();
    }

    @Override
    @Transactional(readOnly = true)
    public MemberProfileResponse getCurrentMember(Long memberId) {
        return memberMapper.toCurrentProfileResponse(findMember(memberId));
    }

    @Override
    @Transactional(readOnly = true)
    public MemberDirectoryPageResponse listMembers(String query, int page) {
        String normalizedQuery = normalizeQuery(query);
        var result = memberRepository.searchDirectory(normalizedQuery, page, MEMBER_DIRECTORY_PAGE_SIZE);

        return new MemberDirectoryPageResponse(
                result.members().stream().map(memberMapper::toProfileResponse).toList(),
                result.hasMore()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public AdminMemberDirectorySummaryResponse getAdminMemberDirectorySummary() {
        return new AdminMemberDirectorySummaryResponse(
                memberRepository.count(),
                memberRepository.countByAccountStatus(AccountStatus.ACTIVE),
                memberRepository.countByAccountStatus(AccountStatus.DISABLED)
        );
    }

    @Override
    @Transactional
    public MemberProfileResponse updateCurrentMember(Long memberId, UpdateCurrentMemberProfileRequest request) {
        Member member = findMember(memberId);
        if (isAdmin(member)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Los administradores deben confirmar los cambios de contacto desde el flujo de verificacion por correo."
            );
        }
        memberMapper.applyCurrentMemberProfileUpdate(member, request);

        try {
            return memberMapper.toCurrentProfileResponse(memberRepository.saveAndFlush(member));
        } catch (DataIntegrityViolationException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La actualizacion del perfil entro en conflicto con los datos almacenados."
            );
        }
    }

    @Override
    @Transactional
    public MemberProfileResponse updateMemberAsAdmin(Long memberId, AdminUpdateMemberRequest request) {
        Member member = findMember(memberId);

        ensureAdminContactChangeUsesVerificationFlow(member, request);

        ensureEmailAvailable(request.email(), member.getId());
        ensureDniAvailable(request.dni(), member.getId());

        memberMapper.applyAdminProfileUpdate(member, request);
        member.replaceFunctionalRole(resolveFunctionalRole(request.memberType()));

        try {
            return memberMapper.toProfileResponse(memberRepository.saveAndFlush(member));
        } catch (DataIntegrityViolationException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La actualizacion del miembro entro en conflicto con los datos almacenados."
            );
        }
    }

    @Override
    @Transactional
    public AdminMemberActionResponse disableMemberAsAdmin(Long memberId, Long actingAdminId) {
        if (memberId.equals(actingAdminId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar la cuenta del administrador autenticado desde esta pantalla."
            );
        }

        Member member = findMember(memberId);
        member.disable();
        revokeActiveRefreshTokens(memberId);
        memberRepository.save(member);

        return new AdminMemberActionResponse(
                member.getId(),
                member.getAccountStatus().name(),
                "Miembro deshabilitado y retirado del directorio activo correctamente."
        );
    }

    @Override
    @Transactional(readOnly = true)
    public MemberProfileResponse getMemberById(Long memberId) {
        return memberMapper.toProfileResponse(findMember(memberId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PendingMemberRequestResponse> getPendingMemberRequests() {
        return memberRepository.findAllByAccountStatusOrderByCreatedAtAsc(AccountStatus.PENDING_APPROVAL)
                .stream()
                .map(memberMapper::toPendingRequestResponse)
                .toList();
    }

    @Override
    @Transactional
    public MemberRequestDecisionResponse approveMemberRequest(Long memberId) {
        Member member = findPendingMember(memberId);
        member.approve();
        return memberMapper.toDecisionResponse(memberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberRequestDecisionResponse rejectMemberRequest(Long memberId) {
        Member member = findPendingMember(memberId);
        member.reject();
        return memberMapper.toDecisionResponse(memberRepository.save(member));
    }

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException(memberId));
    }

    private Member findPendingMember(Long memberId) {
        Member member = findMember(memberId);
        if (member.getAccountStatus() != AccountStatus.PENDING_APPROVAL) {
            throw new MemberApprovalStateException(memberId, member.getAccountStatus());
        }
        return member;
    }

    private String normalizeQuery(String query) {
        if (query == null) {
            return "";
        }

        return query.trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
    }

    private void ensureEmailAvailable(String email, Long currentMemberId) {
        String normalizedEmail = email.trim().toLowerCase(java.util.Locale.ROOT);
        memberRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existingMember -> !existingMember.getId().equals(currentMemberId))
                .ifPresent(existingMember -> {
                    throw new DuplicateMemberEmailException(normalizedEmail);
                });
    }

    private void ensureDniAvailable(String dni, Long currentMemberId) {
        String normalizedDni = dni.trim().toUpperCase(java.util.Locale.ROOT);
        memberRepository.findByDniIgnoreCase(normalizedDni)
                .filter(existingMember -> !existingMember.getId().equals(currentMemberId))
                .ifPresent(existingMember -> {
                    throw new DuplicateMemberDniException(normalizedDni);
                });
    }

    private void ensureAdminContactChangeUsesVerificationFlow(Member member, AdminUpdateMemberRequest request) {
        if (!isAdmin(member)) {
            return;
        }

        boolean emailChanged = !member.getEmail().equalsIgnoreCase(request.email().trim());
        boolean phoneChanged = !member.getPhone().equals(request.phone().trim());

        if (emailChanged || phoneChanged) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Los cambios de correo o telefono de administradores deben confirmarse desde el flujo de verificacion dedicado."
            );
        }
    }

    private Role resolveFunctionalRole(MemberType memberType) {
        RoleCode roleCode = switch (memberType) {
            case STUDENT -> RoleCode.ROLE_STUDENT;
            case MONITOR -> RoleCode.ROLE_MONITOR;
        };

        return roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Required role seed is missing: " + roleCode.name()));
    }

    private void revokeActiveRefreshTokens(Long memberId) {
        LocalDateTime revokedAt = LocalDateTime.now(clock);
        refreshTokenRepository.findAllByMember_IdAndRevokedAtIsNull(memberId)
                .forEach(refreshToken -> refreshToken.setRevokedAt(revokedAt));
    }

    private boolean isAdmin(Member member) {
        return member.getRoles().stream().anyMatch(role -> role.getCode() == RoleCode.ROLE_ADMIN);
    }
}
