package com.club.archery.championship.infrastructure;

import com.club.archery.championship.domain.Championship;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChampionshipRepository extends JpaRepository<Championship, Long> {

    List<Championship> findAllByOrderByStartDateDescNameAsc();

    List<Championship> findAllByActiveOrderByStartDateDescNameAsc(boolean active);
}
