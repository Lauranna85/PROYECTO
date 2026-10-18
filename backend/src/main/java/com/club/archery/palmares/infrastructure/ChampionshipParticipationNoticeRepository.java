package com.club.archery.palmares.infrastructure;

import com.club.archery.palmares.domain.ChampionshipParticipationNotice;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChampionshipParticipationNoticeRepository extends JpaRepository<ChampionshipParticipationNotice, Long> {

    boolean existsByMemberIdAndChampionshipId(Long memberId, Long championshipId);

    Optional<ChampionshipParticipationNotice> findByMemberIdAndChampionshipId(Long memberId, Long championshipId);

    long countByChampionshipId(Long championshipId);

    List<ChampionshipParticipationNotice> findAllByChampionshipIdIn(Collection<Long> championshipIds);
}
