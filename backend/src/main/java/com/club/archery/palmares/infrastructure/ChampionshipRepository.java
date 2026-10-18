package com.club.archery.palmares.infrastructure;

import com.club.archery.palmares.domain.Championship;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChampionshipRepository extends JpaRepository<Championship, Long> {

    List<Championship> findAllByOrderByStartDateDescNameAsc();

    List<Championship> findAllByActiveOrderByStartDateDescNameAsc(boolean active);
}
