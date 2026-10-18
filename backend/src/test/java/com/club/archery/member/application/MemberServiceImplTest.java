package com.club.archery.member.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.club.archery.auth.infrastructure.RefreshTokenRepository;
import com.club.archery.member.api.dto.AdminMemberActionResponse;
import com.club.archery.member.api.dto.AdminEditableAccountStatus;
import com.club.archery.member.api.dto.AdminUpdateMemberRequest;
import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.api.dto.AdminMemberDirectorySummaryResponse;
import com.club.archery.member.api.dto.UpdateCurrentMemberProfileRequest;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import com.club.archery.member.domain.CompetitionCategory;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.domain.Role;
import com.club.archery.member.domain.RoleCode;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.member.infrastructure.MemberDirectoryPage;
import com.club.archery.member.infrastructure.RoleRepository;
import com.club.archery.member.mapper.MemberMapper;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemberServiceImplTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private MemberServiceImpl memberService;

    @BeforeEach
    void setUp() {
        memberService = new MemberServiceImpl(memberRepository, new MemberMapper(), roleRepository, refreshTokenRepository);
    }

    @Test
    void getCurrentMemberShouldLoadProfileByExplicitMemberIdentity() {
        Member member = sampleMember();
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));

        MemberProfileResponse response = memberService.getCurrentMember(7L);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.roles()).containsExactly("ROLE_STUDENT");
    }

    @Test
    void getCurrentMemberShouldMinimizeBroadProfileFieldsForAdmins() {
        Member admin = sampleAdmin();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(admin));

        MemberProfileResponse response = memberService.getCurrentMember(1L);

        assertThat(response.email()).isEqualTo("admin@example.com");
        assertThat(response.phone()).isEqualTo("600123123");
        assertThat(response.dni()).isNull();
        assertThat(response.licenseNumber()).isNull();
        assertThat(response.bowType()).isNull();
        assertThat(response.roles()).containsExactly("ROLE_ADMIN");
    }

    @Test
    void listMembersShouldReturnTheRequestedDirectoryPageWhenQueryProvided() {
        Member member = sampleMember();
        when(memberRepository.searchDirectory("alice archer", 0, 20))
                .thenReturn(new MemberDirectoryPage(java.util.List.of(member), true));

        var page = memberService.listMembers("  Alice   Archer ", 0);
        MemberProfileResponse response = page.items().getFirst();

        assertThat(response.lastName()).isEqualTo("Archer");
        assertThat(page.hasMore()).isTrue();
        verify(memberRepository).searchDirectory("alice archer", 0, 20);
        verify(memberRepository, never()).findAllByOrderByLastNameAscFirstNameAscIdAsc();
    }

    @Test
    void listMembersShouldLoadTheFirstPageForBlankQueries() {
        Member member = sampleMember();
        when(memberRepository.searchDirectory("", 0, 20))
                .thenReturn(new MemberDirectoryPage(java.util.List.of(member), false));

        var response = memberService.listMembers("   ", 0);

        assertThat(response.items()).extracting(MemberProfileResponse::id).containsExactly(7L);
        assertThat(response.hasMore()).isFalse();
        verify(memberRepository, never()).findAllByOrderByLastNameAscFirstNameAscIdAsc();
        verify(memberRepository).searchDirectory("", 0, 20);
    }

    @Test
    void updateCurrentMemberShouldOnlyChangeEditableFields() {
        Member member = sampleMember();
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(memberRepository.saveAndFlush(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MemberProfileResponse response = memberService.updateCurrentMember(7L, new UpdateCurrentMemberProfileRequest(
                "Alice",
                "Updated",
                "699888777",
                BowType.COMPOUND,
                BowCategory.COMPOUND,
                CompetitionCategory.U21
        ));

        assertThat(response.lastName()).isEqualTo("Updated");
        assertThat(response.phone()).isEqualTo("699888777");
        assertThat(response.bowType()).isEqualTo("COMPOUND");
        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.dni()).isEqualTo("12345678A");
        assertThat(response.accountStatus()).isEqualTo("ACTIVE");
        assertThat(response.roles()).containsExactly("ROLE_STUDENT");

        assertThat(member.getEmail()).isEqualTo("alice@example.com");
        assertThat(member.getDni()).isEqualTo("12345678A");
        assertThat(member.getLicenseNumber()).isEqualTo("LIC-9");
        assertThat(member.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        verify(memberRepository).saveAndFlush(member);
    }

    @Test
    void getAdminMemberDirectorySummaryShouldReturnAggregatedCounts() {
        when(memberRepository.count()).thenReturn(21L);
        when(memberRepository.countByAccountStatus(AccountStatus.ACTIVE)).thenReturn(12L);
        when(memberRepository.countByAccountStatus(AccountStatus.DISABLED)).thenReturn(3L);

        AdminMemberDirectorySummaryResponse response = memberService.getAdminMemberDirectorySummary();

        assertThat(response.totalMembers()).isEqualTo(21L);
        assertThat(response.activeMembers()).isEqualTo(12L);
        assertThat(response.disabledMembers()).isEqualTo(3L);
    }

    @Test
    void updateMemberAsAdminShouldChangeAdministrativeFieldsAndAllowDisabledStatus() {
        Member member = sampleMember();
        Role monitorRole = new Role();
        monitorRole.setCode(RoleCode.ROLE_MONITOR);
        monitorRole.setDescription("Monitor");

        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(memberRepository.findByEmailIgnoreCase("coach@example.com")).thenReturn(Optional.empty());
        when(memberRepository.findByDniIgnoreCase("87654321Z")).thenReturn(Optional.empty());
        when(roleRepository.findByCode(RoleCode.ROLE_MONITOR)).thenReturn(Optional.of(monitorRole));
        when(memberRepository.saveAndFlush(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MemberProfileResponse response = memberService.updateMemberAsAdmin(7L, new AdminUpdateMemberRequest(
                "Coach",
                "Archer",
                "coach@example.com",
                "699888777",
                "87654321z",
                LocalDate.of(1995, 5, 5),
                "LIC-77",
                LocalDate.of(2031, 7, 1),
                MemberType.MONITOR,
                AdminEditableAccountStatus.DISABLED,
                BowType.COMPOUND,
                BowCategory.COMPOUND,
                CompetitionCategory.U21
        ));

        assertThat(response.email()).isEqualTo("coach@example.com");
        assertThat(response.dni()).isEqualTo("87654321Z");
        assertThat(response.memberType()).isEqualTo("MONITOR");
        assertThat(response.accountStatus()).isEqualTo("DISABLED");
        assertThat(response.roles()).containsExactly("ROLE_MONITOR");
    }

    @Test
    void updateMemberAsAdminShouldOnlyAcceptEditableAccountStatuses() {
        Member member = sampleMember();
        Role monitorRole = new Role();
        monitorRole.setCode(RoleCode.ROLE_MONITOR);
        monitorRole.setDescription("Monitor");

        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(memberRepository.findByEmailIgnoreCase("coach@example.com")).thenReturn(Optional.empty());
        when(memberRepository.findByDniIgnoreCase("87654321Z")).thenReturn(Optional.empty());
        when(roleRepository.findByCode(RoleCode.ROLE_MONITOR)).thenReturn(Optional.of(monitorRole));
        when(memberRepository.saveAndFlush(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MemberProfileResponse response = memberService.updateMemberAsAdmin(7L, new AdminUpdateMemberRequest(
                "Coach",
                "Archer",
                "coach@example.com",
                "699888777",
                "87654321z",
                LocalDate.of(1995, 5, 5),
                "LIC-77",
                LocalDate.of(2031, 7, 1),
                MemberType.MONITOR,
                AdminEditableAccountStatus.ACTIVE,
                BowType.COMPOUND,
                BowCategory.COMPOUND,
                CompetitionCategory.U21
        ));

        assertThat(response.accountStatus()).isEqualTo("ACTIVE");
        verify(memberRepository).findByEmailIgnoreCase("coach@example.com");
        verify(memberRepository).findByDniIgnoreCase("87654321Z");
        verify(memberRepository).saveAndFlush(any(Member.class));
        verify(refreshTokenRepository, never()).findAllByMember_IdAndRevokedAtIsNull(any());
    }

    @Test
    void updateMemberAsAdminShouldRejectDirectAdminContactChanges() {
        Member admin = sampleAdmin();

        when(memberRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> memberService.updateMemberAsAdmin(1L, new AdminUpdateMemberRequest(
                "Admin",
                "Principal",
                "admin.updated@example.com",
                "699888777",
                "12345678A",
                LocalDate.of(2000, 1, 1),
                "LIC-9",
                LocalDate.of(2030, 6, 1),
                MemberType.MONITOR,
                AdminEditableAccountStatus.ACTIVE,
                BowType.RECURVE,
                BowCategory.OLYMPIC,
                CompetitionCategory.NOVICE
        )))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining("flujo de verificacion dedicado");

        verify(memberRepository, never()).findByEmailIgnoreCase(any());
        verify(memberRepository, never()).saveAndFlush(any(Member.class));
    }

    @Test
    void disableMemberAsAdminShouldDisableMemberAndRevokeRefreshTokens() {
        Member member = sampleMember();
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));

        AdminMemberActionResponse response = memberService.disableMemberAsAdmin(7L, 1L);

        assertThat(response.accountStatus()).isEqualTo("DISABLED");
        assertThat(member.getAccountStatus()).isEqualTo(AccountStatus.DISABLED);
        verify(refreshTokenRepository).findAllByMember_IdAndRevokedAtIsNull(7L);
        verify(memberRepository).save(member);
    }

    @Test
    void disableMemberAsAdminShouldRejectSelfDeletion() {
        assertThatThrownBy(() -> memberService.disableMemberAsAdmin(7L, 7L))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining("No se puede eliminar la cuenta del administrador autenticado");
    }

    @Test
    void updateCurrentMemberShouldFailWhenMemberDoesNotExist() {
        when(memberRepository.findById(99L)).thenReturn(Optional.empty());

        org.junit.jupiter.api.Assertions.assertThrows(
                MemberNotFoundException.class,
                () -> memberService.updateCurrentMember(99L, new UpdateCurrentMemberProfileRequest(
                        "Alice",
                        "Updated",
                        "699888777",
                        BowType.COMPOUND,
                        BowCategory.COMPOUND,
                        CompetitionCategory.U21
                ))
        );

        verify(memberRepository, never()).saveAndFlush(any(Member.class));
    }

    @Test
    void updateCurrentMemberShouldRejectAdmins() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(sampleAdmin()));

        assertThatThrownBy(() -> memberService.updateCurrentMember(1L, new UpdateCurrentMemberProfileRequest(
                "Admin",
                "Principal",
                "699888777",
                BowType.COMPOUND,
                BowCategory.COMPOUND,
                CompetitionCategory.U21
        )))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining("flujo de verificacion por correo");
    }

    @Test
    void approveMemberRequestShouldTranslateAccountStatusInStateErrors() {
        Member member = sampleMember();
        member.setAccountStatus(AccountStatus.ACTIVE);
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> memberService.approveMemberRequest(7L))
                .isInstanceOf(MemberApprovalStateException.class)
                .hasMessageContaining("desde 'activo'");
    }

    private Member sampleMember() {
        Member member = new Member();
        member.setId(7L);
        member.setFirstName("Alice");
        member.setLastName("Archer");
        member.setEmail("alice@example.com");
        member.setPasswordHash("hashed");
        member.setPhone("600123123");
        member.setBirthDate(LocalDate.of(2000, 1, 1));
        member.setDni("12345678A");
        member.setLicenseNumber("LIC-9");
        member.setLicenseExpiryDate(LocalDate.of(2030, 6, 1));
        member.setMemberType(MemberType.STUDENT);
        member.setAccountStatus(AccountStatus.ACTIVE);
        member.setBowType(BowType.RECURVE);
        member.setBowCategory(BowCategory.OLYMPIC);
        member.setCompetitionCategory(CompetitionCategory.NOVICE);

        Role role = new Role();
        role.setCode(RoleCode.ROLE_STUDENT);
        role.setDescription("Student");
        member.addRole(role);
        return member;
    }

    private Member sampleAdmin() {
        Member member = sampleMember();
        member.setId(1L);
        member.setFirstName("Admin");
        member.setLastName("Principal");
        member.setEmail("admin@example.com");
        member.getRoles().clear();

        Role role = new Role();
        role.setCode(RoleCode.ROLE_ADMIN);
        role.setDescription("Admin");
        member.addRole(role);
        return member;
    }
}
