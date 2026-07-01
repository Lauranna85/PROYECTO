package com.club.archery.fata.infrastructure;

import com.club.archery.fata.domain.FataSyncRun;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FataSyncRunRepository extends JpaRepository<FataSyncRun, Long> {

    List<FataSyncRun> findAllBySource_IdOrderByStartedAtDescIdDesc(Long sourceId);

    Optional<FataSyncRun> findTopBySource_IdOrderByStartedAtDescIdDesc(Long sourceId);
}
