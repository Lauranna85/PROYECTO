package com.club.archery.palmares.infrastructure;

import com.club.archery.palmares.domain.ChampionshipResult;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChampionshipResultRepository extends JpaRepository<ChampionshipResult, Long> {

    List<ChampionshipResult> findAllByOrderByCreatedAtDescIdDesc();

    List<ChampionshipResult> findAllByChampionshipIdOrderByRankingPositionAscIdAsc(Long championshipId);

    List<ChampionshipResult> findAllByMemberIdOrderByCreatedAtDescIdDesc(Long memberId);

    List<ChampionshipResult> findAllByChampionshipIdAndMemberIdOrderByIdAsc(Long championshipId, Long memberId);

    Optional<ChampionshipResult> findByChampionshipIdAndMemberId(Long championshipId, Long memberId);
}
