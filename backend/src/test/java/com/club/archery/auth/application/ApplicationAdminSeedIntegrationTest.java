package com.club.archery.auth.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.infrastructure.MemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("integration")
class ApplicationAdminSeedIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@clubarchery.es";

    @Autowired
    private MemberRepository memberRepository;

    @Test
    void shouldSeedActiveApplicationAdminWithAdminAndMonitorRoles() {
        Member admin = memberRepository.findByEmailIgnoreCase(ADMIN_EMAIL)
                .orElseThrow(() -> new AssertionError("Expected seeded admin member."));

        assertThat(admin.getMemberType()).isEqualTo(MemberType.MONITOR);
        assertThat(admin.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(admin.getApprovedAt()).isNotNull();
        assertThat(admin.getRoles().stream().map(role -> role.getCode().name()))
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_MONITOR");
        assertThat(admin.getPasswordHash()).startsWith("$2a$10$");
        assertThat(new BCryptPasswordEncoder().upgradeEncoding(admin.getPasswordHash())).isFalse();
    }

    @Test
    void shouldSeedExactlyOneApplicationAdminMember() {
        assertThat(memberRepository.findAll().stream()
                .filter(member -> ADMIN_EMAIL.equalsIgnoreCase(member.getEmail())))
                .hasSize(1);
    }
}
