package com.club.archery.reservation.infrastructure;

import com.club.archery.reservation.domain.Target;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TargetRepository extends JpaRepository<Target, Long> {

    Optional<Target> findByCode(String code);

    List<Target> findAllByActiveTrueOrderByIdAsc();

    Optional<Target> findByIdAndActiveTrue(Long id);
}
