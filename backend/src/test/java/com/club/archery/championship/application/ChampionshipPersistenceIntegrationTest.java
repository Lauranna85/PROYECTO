package com.club.archery.championship.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeRequest;
import com.club.archery.championship.domain.Championship;
import com.club.archery.championship.domain.ChampionshipEnvironmentType;
import com.club.archery.championship.domain.ChampionshipModality;
import com.club.archery.championship.domain.ChampionshipResult;
import com.club.archery.championship.domain.ChampionshipSourceType;
import com.club.archery.championship.infrastructure.ChampionshipParticipationNoticeRepository;
import com.club.archery.championship.infrastructure.ChampionshipRepository;
import com.club.archery.championship.infrastructure.ChampionshipResultRepository;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.infrastructure.MemberRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("integration")
@Import(BootstrapChampionshipService.class)
class ChampionshipPersistenceIntegrationTest {

    @Autowired
    private ChampionshipService championshipService;

    @Autowired
    private ChampionshipRepository championshipRepository;

    @Autowired
    private ChampionshipResultRepository championshipResultRepository;

    @Autowired
    private ChampionshipParticipationNoticeRepository championshipParticipationNoticeRepository;

    @Autowired
    private MemberRepository memberRepository;

    @BeforeEach
    void setUp() {
        championshipParticipationNoticeRepository.deleteAllInBatch();
        championshipResultRepository.deleteAllInBatch();
        championshipRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
    }

    @Test
    void listChampionshipsShouldFilterBySearchAndActiveFlag() {
        saveChampionship("Summer Target Open", true, "Madrid", ChampionshipModality.TARGET);
        saveChampionship("Winter 3D Cup", false, "Toledo", ChampionshipModality.THREE_D);

        var filtered = championshipService.listChampionships("target", true);

        assertThat(filtered).hasSize(1);
        assertThat(filtered.getFirst().name()).isEqualTo("Summer Target Open");
        assertThat(filtered.getFirst().active()).isTrue();
    }

    @Test
    void createParticipationNoticeShouldRejectDuplicatesForSameMemberAndChampionship() {
        Championship championship = saveChampionship("Club Open", true, "Seville", ChampionshipModality.TARGET);
        Member member = saveMember("notice@example.com", "7001", MemberType.STUDENT);

        championshipService.createParticipationNotice(
                championship.getId(),
                member.getId(),
                new ChampionshipParticipationNoticeRequest("Ready to attend")
        );

        assertThatThrownBy(() -> championshipService.createParticipationNotice(
                championship.getId(),
                member.getId(),
                new ChampionshipParticipationNoticeRequest("Second attempt")
        )).isInstanceOf(ChampionshipConflictException.class);
    }

    @Test
    void listResultsShouldReturnJoinedChampionshipAndMemberData() {
        Championship championship = saveChampionship("National Final", true, "Valencia", ChampionshipModality.TARGET);
        Member member = saveMember("result@example.com", "7002", MemberType.STUDENT);

        ChampionshipResult result = new ChampionshipResult();
        result.setChampionshipId(championship.getId());
        result.setMemberId(member.getId());
        result.setRankingPosition(1);
        result.setScore(640);
        result.setWonChampionship(true);
        result.setNotes("Gold medal");
        championshipResultRepository.saveAndFlush(result);

        var responses = championshipService.listResults(championship.getId(), null);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().championshipName()).isEqualTo("National Final");
        assertThat(responses.getFirst().memberFullName()).isEqualTo("Test Member");
        assertThat(responses.getFirst().wonChampionship()).isTrue();
    }

    private Championship saveChampionship(String name, boolean active, String location, ChampionshipModality modality) {
        Championship championship = new Championship();
        championship.setName(name);
        championship.setModality(modality);
        championship.setEnvironmentType(ChampionshipEnvironmentType.OUTDOOR);
        championship.setLocation(location);
        championship.setStartDate(LocalDate.of(2026, 7, 10));
        championship.setEndDate(LocalDate.of(2026, 7, 12));
        championship.setSourceType(ChampionshipSourceType.MANUAL);
        championship.setActive(active);
        championship.setExternalUrl("https://example.com/championships/" + name.replace(" ", "-").toLowerCase());
        return championshipRepository.saveAndFlush(championship);
    }

    private Member saveMember(String email, String dni, MemberType memberType) {
        Member member = new Member();
        member.setFirstName("Test");
        member.setLastName("Member");
        member.setEmail(email);
        member.setPasswordHash("pw-hash");
        member.setPhone("123456789");
        member.setDni(dni);
        member.setBirthDate(LocalDate.of(1990, 1, 1));
        member.setMemberType(memberType);
        member.setAccountStatus(AccountStatus.ACTIVE);
        member.setLicenseNumber("LIC-" + dni);
        member.setLicenseExpiryDate(LocalDate.of(2030, 1, 1));
        return memberRepository.saveAndFlush(member);
    }
}
