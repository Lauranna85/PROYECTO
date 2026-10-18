package com.club.archery.fata.infrastructure;

import com.club.archery.fata.domain.FataRankingEntry;
import java.util.List;

public interface FataRankingEntrySearchRepository {

    List<FataRankingEntry> searchBySnapshotAndAthleteName(Long snapshotId, String query);
}
