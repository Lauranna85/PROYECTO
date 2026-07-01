package com.club.archery.fata.infrastructure;

import com.club.archery.fata.domain.FataRankingEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FataRankingEntryRepository extends JpaRepository<FataRankingEntry, Long> {

    List<FataRankingEntry> findAllBySnapshot_IdOrderByRankingPositionAscIdAsc(Long snapshotId);
}
