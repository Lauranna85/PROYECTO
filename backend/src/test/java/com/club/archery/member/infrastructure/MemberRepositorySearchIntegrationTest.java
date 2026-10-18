package com.club.archery.member.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("integration")
class MemberRepositorySearchIntegrationTest {

    @Autowired
    private MemberRepository memberRepository;

    @BeforeEach
    void setUp() {
        memberRepository.deleteAll();
        memberRepository.save(member("Alice", "Archer", "LIC-204"));
        memberRepository.save(member("Bruno", "Lopez", "FED-771"));
    }

    @Test
    void searchDirectoryByQueryShouldMatchFirstNameLastNameCombinedNameLicenseAndEmailIdentifiers() {
        assertThat(memberRepository.searchDirectory("alice", 0, 20).members())
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectory("lopez", 0, 20).members())
                .extracting(Member::getLicenseNumber)
                .containsExactly("FED-771");

        assertThat(memberRepository.searchDirectory("alice archer", 0, 20).members())
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectory("Archer   Alice", 0, 20).members())
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectory("lic-204", 0, 20).members())
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectory("alice@example", 0, 20).members())
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectory("bruno@example.com", 0, 20).members())
                .extracting(Member::getLicenseNumber)
                .containsExactly("FED-771");
    }

    @Test
    void searchDirectoryShouldOnlyIncludeApprovedActiveMembers() {
        Member pendingMember = member("Paula", "Pending", "PEN-404");
        pendingMember.setAccountStatus(AccountStatus.PENDING_APPROVAL);
        Member rejectedMember = member("Rafael", "Rejected", "REJ-404");
        rejectedMember.setAccountStatus(AccountStatus.REJECTED);
        Member disabledMember = member("Diana", "Dormant", "DIS-404");
        disabledMember.setAccountStatus(AccountStatus.DISABLED);
        memberRepository.save(pendingMember);
        memberRepository.save(rejectedMember);
        memberRepository.save(disabledMember);

        assertThat(memberRepository.searchDirectory("", 0, 20).members())
                .extracting(Member::getLicenseNumber)
                .containsExactlyInAnyOrder("LIC-204", "FED-771")
                .doesNotContain("PEN-404", "REJ-404", "DIS-404");
    }

    @Test
    void searchDirectoryShouldPageActiveMembersWithStableSurnameFirstNameAndIdOrdering() {
        memberRepository.deleteAll();
        List<Member> activeMembers = new ArrayList<>();
        activeMembers.add(memberRepository.save(member("Alex", "Archer", "ACT-001")));

        Member sameNameMember = member("Alex", "Archer", "ACT-002");
        sameNameMember.setEmail("alex-second@example.com");
        activeMembers.add(memberRepository.save(sameNameMember));

        for (int index = 3; index <= 21; index++) {
            activeMembers.add(memberRepository.save(member("Member%02d".formatted(index), "Archer", "ACT-%03d".formatted(index))));
        }

        Member pendingMember = member("Pending", "Archer", "PEN-405");
        pendingMember.setAccountStatus(AccountStatus.PENDING_APPROVAL);
        Member rejectedMember = member("Rejected", "Archer", "REJ-405");
        rejectedMember.setAccountStatus(AccountStatus.REJECTED);
        Member disabledMember = member("Disabled", "Archer", "DIS-405");
        disabledMember.setAccountStatus(AccountStatus.DISABLED);
        memberRepository.save(pendingMember);
        memberRepository.save(rejectedMember);
        memberRepository.save(disabledMember);

        MemberDirectoryPage firstPage = memberRepository.searchDirectory("", 0, 20);
        MemberDirectoryPage secondPage = memberRepository.searchDirectory("", 1, 20);
        List<Member> visibleMembers = new ArrayList<>(firstPage.members());
        visibleMembers.addAll(secondPage.members());
        List<Long> expectedIds = activeMembers.stream()
                .sorted(Comparator.comparing(Member::getLastName)
                        .thenComparing(Member::getFirstName)
                        .thenComparing(Member::getId))
                .map(Member::getId)
                .toList();

        assertThat(firstPage.members()).hasSize(20);
        assertThat(firstPage.hasMore()).isTrue();
        assertThat(secondPage.members()).hasSize(1);
        assertThat(secondPage.hasMore()).isFalse();
        assertThat(visibleMembers).extracting(Member::getId).containsExactlyElementsOf(expectedIds);
        assertThat(visibleMembers.stream()
                .filter(member -> member.getFirstName().equals("Alex") && member.getLastName().equals("Archer"))
                .map(Member::getId)
                .toList())
                .containsExactly(activeMembers.get(0).getId(), activeMembers.get(1).getId());
        assertThat(visibleMembers).extracting(Member::getLicenseNumber)
                .doesNotContain("PEN-405", "REJ-405", "DIS-405");
    }

    private Member member(String firstName, String lastName, String licenseNumber) {
        Member member = new Member();
        member.setFirstName(firstName);
        member.setLastName(lastName);
        member.setEmail(firstName.toLowerCase() + "@example.com");
        member.setPasswordHash("hashed-password");
        member.setPhone("600123123");
        member.setBirthDate(LocalDate.of(1998, 1, 1));
        member.setDni("DNI-" + licenseNumber);
        member.setLicenseNumber(licenseNumber);
        member.setLicenseExpiryDate(LocalDate.of(2030, 6, 1));
        member.setMemberType(MemberType.STUDENT);
        member.setAccountStatus(AccountStatus.ACTIVE);
        return member;
    }
}
