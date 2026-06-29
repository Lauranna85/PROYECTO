package com.club.archery.classschedule.domain;

import com.club.archery.common.domain.BaseEntity;
import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "class_sessions")
public class ClassSession extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "class_date", nullable = false)
    private LocalDate classDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "time_slot", nullable = false, length = 32)
    private TimeSlot timeSlot;

    @Enumerated(EnumType.STRING)
    @Column(name = "bow_type", nullable = false, length = 32)
    private BowType bowType;

    @Enumerated(EnumType.STRING)
    @Column(name = "bow_category", nullable = false, length = 32)
    private BowCategory bowCategory;

    @Column(name = "created_by_monitor_id", nullable = false)
    private Long createdByMonitorId;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "cancellation_reason", columnDefinition = "TEXT")
    private String cancellationReason;

    @Column(name = "cancelled_at")
    private java.time.LocalDateTime cancelledAt;

    @Column(name = "cancelled_by_member_id")
    private Long cancelledByMemberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ClassSessionStatus status;
}
