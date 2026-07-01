package com.club.archery.member.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import java.time.LocalDate;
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
        assertThat(memberRepository.searchDirectoryByQuery("alice"))
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectoryByQuery("lopez"))
                .extracting(Member::getLicenseNumber)
                .containsExactly("FED-771");

        assertThat(memberRepository.searchDirectoryByQuery("alice archer"))
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectoryByQuery("Archer   Alice"))
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectoryByQuery("lic-204"))
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectoryByQuery("alice@example"))
                .extracting(Member::getLicenseNumber)
                .containsExactly("LIC-204");

        assertThat(memberRepository.searchDirectoryByQuery("bruno@example.com"))
                .extracting(Member::getLicenseNumber)
                .containsExactly("FED-771");
    }

    @Test
    void searchDirectoryByQueryShouldExcludeDisabledMembers() {
        Member disabledMember = member("Diana", "Dormant", "DIS-404");
        disabledMember.setAccountStatus(AccountStatus.DISABLED);
        memberRepository.save(disabledMember);

        assertThat(memberRepository.searchDirectoryByQuery("diana")).isEmpty();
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
