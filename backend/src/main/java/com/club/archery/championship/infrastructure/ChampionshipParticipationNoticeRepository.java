package com.club.archery.championship.infrastructure;

import com.club.archery.championship.domain.ChampionshipParticipationNotice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChampionshipParticipationNoticeRepository extends JpaRepository<ChampionshipParticipationNotice, Long> {
}
