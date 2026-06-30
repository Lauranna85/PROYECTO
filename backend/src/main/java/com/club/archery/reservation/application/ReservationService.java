package com.club.archery.reservation.application;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.reservation.api.dto.AdminReservationSummaryResponse;
import com.club.archery.reservation.api.dto.CreateReservationRequest;
import com.club.archery.reservation.api.dto.PendingReservationResponse;
import com.club.archery.reservation.api.dto.ReservationAvailabilityResponse;
import com.club.archery.reservation.api.dto.ReservationResponse;
import java.util.List;

public interface ReservationService {

    List<ReservationAvailabilityResponse> getAvailability(java.time.LocalDate reservationDate, TimeSlot timeSlot);

    List<AdminReservationSummaryResponse> getAdminReservationOverview();

    List<PendingReservationResponse> getPendingReservations();

    ReservationResponse createReservation(Long memberId, List<String> authorities, CreateReservationRequest request);

    ReservationResponse approveReservation(Long reservationId, Long approverMemberId, List<String> authorities);

    ReservationResponse rejectReservation(Long reservationId, Long reviewerMemberId, List<String> authorities);

    ReservationResponse cancelReservation(Long reservationId, Long actorMemberId, List<String> authorities);
}
