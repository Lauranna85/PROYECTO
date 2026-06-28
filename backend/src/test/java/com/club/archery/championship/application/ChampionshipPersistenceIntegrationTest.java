package com.club.archery.championship.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeRequest;
import com.club.archery.championship.api.dto.UpsertChampionshipResultRequest;
import com.club.archery.championship.domain.Championship;
import com.club.archery.championship.domain.ChampionshipEnvironmentType;
import com.club.archery.championship.domain.ChampionshipModality;
import com.club.archery.championship.domain.ChampionshipResult;
import com.club.archery.championship.domain.ChampionshipSourceType;
import com.club.archery.member.application.MemberNotFoundException;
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
@Import(ChampionshipServiceImpl.class)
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

    @Test
    void upsertResultShouldCreateResultWhenNoneExists() {
        Championship championship = saveChampionship("Creation Open", true, "Granada", ChampionshipModality.TARGET);
        Member member = saveMember("create-result@example.com", "7003", MemberType.STUDENT);

        var response = championshipService.upsertResult(
                championship.getId(),
                member.getId(),
                new UpsertChampionshipResultRequest(2, 615, false, "  Debut podium  ")
        );

        assertThat(championshipResultRepository.findAll()).hasSize(1);
        ChampionshipResult persisted = championshipResultRepository.findAll().getFirst();
        assertThat(response.resultId()).isEqualTo(persisted.getId());
        assertThat(response.championshipId()).isEqualTo(championship.getId());
        assertThat(response.memberId()).isEqualTo(member.getId());
        assertThat(response.rankingPosition()).isEqualTo(2);
        assertThat(response.score()).isEqualTo(615);
        assertThat(response.wonChampionship()).isFalse();
        assertThat(response.notes()).isEqualTo("Debut podium");
        assertThat(persisted.getChampionshipId()).isEqualTo(championship.getId());
        assertThat(persisted.getMemberId()).isEqualTo(member.getId());
        assertThat(persisted.getRankingPosition()).isEqualTo(2);
        assertThat(persisted.getScore()).isEqualTo(615);
        assertThat(persisted.isWonChampionship()).isFalse();
        assertThat(persisted.getNotes()).isEqualTo("Debut podium");
    }

    @Test
    void upsertResultShouldUpdateExistingResult() {
        Championship championship = saveChampionship("Update Open", true, "Cordoba", ChampionshipModality.THREE_D);
        Member member = saveMember("update-result@example.com", "7004", MemberType.STUDENT);

        ChampionshipResult existing = new ChampionshipResult();
        existing.setChampionshipId(championship.getId());
        existing.setMemberId(member.getId());
        existing.setRankingPosition(5);
        existing.setScore(580);
        existing.setWonChampionship(false);
        existing.setNotes("Initial score");
        ChampionshipResult savedExisting = championshipResultRepository.saveAndFlush(existing);

        var response = championshipService.upsertResult(
                championship.getId(),
                member.getId(),
                new UpsertChampionshipResultRequest(1, 648, true, " Champion ")
        );

        assertThat(championshipResultRepository.findAll()).hasSize(1);
        ChampionshipResult persisted = championshipResultRepository.findAll().getFirst();
        assertThat(response.resultId()).isEqualTo(savedExisting.getId());
        assertThat(persisted.getId()).isEqualTo(savedExisting.getId());
        assertThat(persisted.getRankingPosition()).isEqualTo(1);
        assertThat(persisted.getScore()).isEqualTo(648);
        assertThat(persisted.isWonChampionship()).isTrue();
        assertThat(persisted.getNotes()).isEqualTo("Champion");
    }

    @Test
    void upsertResultShouldFailWhenChampionshipDoesNotExist() {
        Member member = saveMember("missing-championship@example.com", "7005", MemberType.STUDENT);

        assertThatThrownBy(() -> championshipService.upsertResult(
                9999L,
                member.getId(),
                new UpsertChampionshipResultRequest(3, 590, false, "Missing championship")
        )).isInstanceOf(ChampionshipNotFoundException.class)
                .hasMessage("No se encontro el campeonato 9999.");

        assertThat(championshipResultRepository.findAll()).isEmpty();
    }

    @Test
    void upsertResultShouldFailWhenMemberDoesNotExist() {
        Championship championship = saveChampionship("Member Lookup Open", true, "Malaga", ChampionshipModality.TARGET);

        assertThatThrownBy(() -> championshipService.upsertResult(
                championship.getId(),
                9998L,
                new UpsertChampionshipResultRequest(4, 560, false, "Missing member")
        )).isInstanceOf(MemberNotFoundException.class)
                .hasMessage("No se encontro el miembro con id '9998'.");

        assertThat(championshipResultRepository.findAll()).isEmpty();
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
