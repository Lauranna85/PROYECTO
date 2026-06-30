package com.club.archery.member.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.club.archery.member.api.dto.MemberProfileResponse;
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

    private MemberServiceImpl memberService;

    @BeforeEach
    void setUp() {
        memberService = new MemberServiceImpl(memberRepository, new MemberMapper());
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
    void listMembersShouldUseDirectorySearchWhenQueryProvided() {
        Member member = sampleMember();
        when(memberRepository.searchDirectoryByQuery("archer")).thenReturn(java.util.List.of(member));

        MemberProfileResponse response = memberService.listMembers("  Archer ").getFirst();

        assertThat(response.lastName()).isEqualTo("Archer");
        verify(memberRepository).searchDirectoryByQuery("archer");
        verify(memberRepository, never()).findAllByOrderByLastNameAscFirstNameAscIdAsc();
    }

    @Test
    void listMembersShouldFallbackToFullDirectoryWhenQueryIsBlank() {
        Member member = sampleMember();
        when(memberRepository.findAllByOrderByLastNameAscFirstNameAscIdAsc()).thenReturn(java.util.List.of(member));

        MemberProfileResponse response = memberService.listMembers("   ").getFirst();

        assertThat(response.firstName()).isEqualTo("Alice");
        verify(memberRepository).findAllByOrderByLastNameAscFirstNameAscIdAsc();
        verify(memberRepository, never()).searchDirectoryByQuery(any());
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
}
