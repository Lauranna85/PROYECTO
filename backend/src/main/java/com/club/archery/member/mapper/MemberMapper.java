package com.club.archery.member.mapper;

import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.api.dto.MemberRequestDecisionResponse;
import com.club.archery.member.api.dto.PendingMemberRequestResponse;
import com.club.archery.member.api.dto.AdminUpdateMemberRequest;
import com.club.archery.member.api.dto.UpdateCurrentMemberProfileRequest;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class MemberMapper {

    public MemberProfileResponse toCurrentProfileResponse(Member member) {
        if (isAdmin(member)) {
            return new MemberProfileResponse(
                    member.getId(),
                    member.getFirstName(),
                    member.getLastName(),
                    member.getEmail(),
                    member.getPhone(),
                    null,
                    null,
                    null,
                    null,
                    member.getAccountStatus().name(),
                    member.getMemberType().name(),
                    null,
                    null,
                    null,
                    toRoleNames(member)
            );
        }

        return toProfileResponse(member);
    }

    public MemberProfileResponse toProfileResponse(Member member) {
        return new MemberProfileResponse(
                member.getId(),
                member.getFirstName(),
                member.getLastName(),
                member.getEmail(),
                member.getPhone(),
                member.getBirthDate(),
                member.getDni(),
                member.getLicenseNumber(),
                member.getLicenseExpiryDate(),
                member.getAccountStatus().name(),
                member.getMemberType().name(),
                enumName(member.getBowType()),
                enumName(member.getBowCategory()),
                enumName(member.getCompetitionCategory()),
                toRoleNames(member)
        );
    }

    public void applyCurrentMemberProfileUpdate(Member member, UpdateCurrentMemberProfileRequest request) {
        member.setFirstName(request.firstName().trim());
        member.setLastName(request.lastName().trim());
        member.setPhone(request.phone().trim());
        member.setBowType(request.bowType());
        member.setBowCategory(request.bowCategory());
        member.setCompetitionCategory(request.competitionCategory());
    }

    public void applyAdminProfileUpdate(Member member, AdminUpdateMemberRequest request) {
        member.setFirstName(request.firstName().trim());
        member.setLastName(request.lastName().trim());
        member.setEmail(request.email().trim().toLowerCase(java.util.Locale.ROOT));
        member.setPhone(request.phone().trim());
        member.setDni(request.dni().trim().toUpperCase(java.util.Locale.ROOT));
        member.setBirthDate(request.birthDate());
        member.setLicenseNumber(request.licenseNumber().trim());
        member.setLicenseExpiryDate(request.licenseExpiryDate());
        member.setMemberType(request.memberType());
        member.setAccountStatus(request.accountStatus().toAccountStatus());
        member.setBowType(request.bowType());
        member.setBowCategory(request.bowCategory());
        member.setCompetitionCategory(request.competitionCategory());
    }

    public PendingMemberRequestResponse toPendingRequestResponse(Member member) {
        return new PendingMemberRequestResponse(
                member.getId(),
                member.getFirstName(),
                member.getLastName(),
                member.getEmail(),
                member.getPhone(),
                member.getDni(),
                member.getBirthDate(),
                member.getLicenseNumber(),
                member.getLicenseExpiryDate(),
                member.getMemberType().name(),
                member.getAccountStatus().name(),
                toRoleNames(member),
                member.getCreatedAt()
        );
    }

    public MemberRequestDecisionResponse toDecisionResponse(Member member) {
        String action = member.getAccountStatus() == AccountStatus.ACTIVE ? "aprobada" : "rechazada";
        return new MemberRequestDecisionResponse(
                member.getId(),
                member.getFirstName(),
                member.getLastName(),
                member.getAccountStatus().name(),
                member.getMemberType().name(),
                toRoleNames(member),
                member.getApprovedAt(),
                "Solicitud de registro " + action + " correctamente."
        );
    }

    private Set<String> toRoleNames(Member member) {
        return member.getRoles().stream()
                .map(role -> role.getCode().name())
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    private boolean isAdmin(Member member) {
        return member.getRoles().stream().anyMatch(role -> role.getCode() == com.club.archery.member.domain.RoleCode.ROLE_ADMIN);
    }

    private String enumName(Enum<?> value) {
        return value != null ? value.name() : null;
    }
}
