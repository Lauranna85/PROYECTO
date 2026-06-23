package com.club.archery.classschedule.infrastructure;

import com.club.archery.classschedule.domain.ClassSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassSessionRepository extends JpaRepository<ClassSession, Long> {
}
