package com.club.archery.classschedule.infrastructure;

import com.club.archery.classschedule.domain.ClassSession;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassSessionRepository extends JpaRepository<ClassSession, Long> {

    List<ClassSession> findAllByOrderByClassDateAscCreatedAtAscIdAsc();

    List<ClassSession> findAllByCreatedByMonitorIdOrderByClassDateAscCreatedAtAscIdAsc(Long createdByMonitorId);

    List<ClassSession> findAllByClassDateOrderByCreatedAtAscIdAsc(LocalDate classDate);
}
