package com.club.archery.classschedule.domain;

import com.club.archery.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "class_enrollments")
public class ClassEnrollment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "class_session_id", nullable = false)
    private Long classSessionId;

    @Column(name = "student_member_id", nullable = false)
    private Long studentMemberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ClassEnrollmentStatus status;

    @Column(name = "confirmed_by_monitor_id")
    private Long confirmedByMonitorId;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;
}
