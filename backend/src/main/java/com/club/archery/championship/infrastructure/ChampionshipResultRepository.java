package com.club.archery.championship.infrastructure;

import com.club.archery.championship.domain.ChampionshipResult;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChampionshipResultRepository extends JpaRepository<ChampionshipResult, Long> {
}
