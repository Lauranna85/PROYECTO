package com.club.archery.classschedule.infrastructure;

import com.club.archery.classschedule.domain.ClassEnrollment;
import com.club.archery.classschedule.domain.ClassEnrollmentStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassEnrollmentRepository extends JpaRepository<ClassEnrollment, Long> {

    List<ClassEnrollment> findAllByClassSessionIdIn(Collection<Long> classSessionIds);

    List<ClassEnrollment> findAllByClassSessionId(Long classSessionId);

    List<ClassEnrollment> findAllByStatusOrderByCreatedAtAsc(ClassEnrollmentStatus status);

    Optional<ClassEnrollment> findByIdAndClassSessionId(Long id, Long classSessionId);
}
