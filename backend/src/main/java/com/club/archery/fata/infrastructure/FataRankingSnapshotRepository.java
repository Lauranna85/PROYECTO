package com.club.archery.fata.infrastructure;

import com.club.archery.fata.domain.FataRankingSnapshot;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FataRankingSnapshotRepository extends JpaRepository<FataRankingSnapshot, Long> {

    Optional<FataRankingSnapshot> findBySyncRun_Id(Long syncRunId);

    List<FataRankingSnapshot> findAllBySource_IdOrderByFetchedAtDescIdDesc(Long sourceId);
}
