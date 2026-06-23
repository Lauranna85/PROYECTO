package com.club.archery.classschedule.infrastructure;

import com.club.archery.classschedule.domain.ClassEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassEnrollmentRepository extends JpaRepository<ClassEnrollment, Long> {
}
