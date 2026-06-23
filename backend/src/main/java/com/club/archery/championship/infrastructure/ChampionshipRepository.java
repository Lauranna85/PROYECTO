package com.club.archery.championship.infrastructure;

import com.club.archery.championship.domain.Championship;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChampionshipRepository extends JpaRepository<Championship, Long> {
}
