package com.club.archery.reservation.infrastructure;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.reservation.domain.TargetReservation;
import com.club.archery.reservation.domain.TargetReservationStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TargetReservationRepository extends JpaRepository<TargetReservation, Long> {

    boolean existsByTargetIdAndReservationDateAndTimeSlotAndStatusIn(
            Long targetId,
            LocalDate reservationDate,
            TimeSlot timeSlot,
            Collection<TargetReservationStatus> statuses
    );

    List<TargetReservation> findAllByReservationDateAndTimeSlotOrderByTargetIdAsc(LocalDate reservationDate, TimeSlot timeSlot);

    List<TargetReservation> findAllByStatusOrderByCreatedAtAsc(TargetReservationStatus status);

    List<TargetReservation> findAllByOrderByReservationDateDescCreatedAtDescIdDesc();

    long countByMemberIdAndReservationDateBetweenAndStatusIn(
            Long memberId,
            LocalDate weekStart,
            LocalDate weekEnd,
            Collection<TargetReservationStatus> statuses
    );
}
