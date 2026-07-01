package com.club.archery.fata.infrastructure;

import com.club.archery.fata.domain.FataSource;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FataSourceRepository extends JpaRepository<FataSource, Long> {

    Optional<FataSource> findByCode(String code);

    List<FataSource> findAllByActiveTrueOrderByCodeAsc();
}
