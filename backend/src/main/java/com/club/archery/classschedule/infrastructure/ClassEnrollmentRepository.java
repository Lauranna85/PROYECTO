package com.club.archery.classschedule.infrastructure;

import com.club.archery.classschedule.domain.ClassEnrollment;
import com.club.archery.classschedule.domain.ClassEnrollmentStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClassEnrollmentRepository extends JpaRepository<ClassEnrollment, Long> {

    List<ClassEnrollment> findAllByClassSessionIdIn(Collection<Long> classSessionIds);

    List<ClassEnrollment> findAllByClassSessionId(Long classSessionId);

    long deleteByClassSessionId(Long classSessionId);

    List<ClassEnrollment> findAllByStatusOrderByCreatedAtAsc(ClassEnrollmentStatus status);

    @Query("""
            select enrollment from ClassEnrollment enrollment
            where enrollment.status = :status
              and enrollment.classSessionId in (
                  select session.id from ClassSession session
                  where session.createdByMonitorId = :monitorMemberId
              )
            order by enrollment.createdAt asc
            """)
    List<ClassEnrollment> findAllByStatusAndMonitorScopeOrderByCreatedAtAsc(
            @Param("status") ClassEnrollmentStatus status,
            @Param("monitorMemberId") Long monitorMemberId
    );

    Optional<ClassEnrollment> findByIdAndClassSessionId(Long id, Long classSessionId);
}
