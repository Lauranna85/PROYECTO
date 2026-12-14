package com.club.archery.reservation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.reservation.api.dto.CreateReservationRequest;
import com.club.archery.reservation.api.dto.PendingReservationResponse;
import com.club.archery.reservation.api.dto.ReservationAvailabilityResponse;
import com.club.archery.reservation.api.dto.ReservationResponse;
import com.club.archery.reservation.domain.ReservationRequestType;
import com.club.archery.reservation.domain.Target;
import com.club.archery.reservation.domain.TargetReservation;
import com.club.archery.reservation.domain.TargetReservationStatus;
import com.club.archery.reservation.infrastructure.TargetRepository;
import com.club.archery.reservation.infrastructure.TargetReservationRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private TargetReservationRepository targetReservationRepository;

    @Mock
    private TargetRepository targetRepository;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    private Target target1;
    private Target target2;

    @BeforeEach
    void setUp() {
        target1 = target(1L, "TARGET-1");
        target2 = target(2L, "TARGET-2");
    }

    @Test
    void studentReservationShouldCreatePendingReservationAndEnforceWeeklyLimit() {
        CreateReservationRequest request = new CreateReservationRequest(
                LocalDate.of(2026, 6, 24),
                TimeSlot.MORNING,
                "Need lane practice"
        );
        when(targetRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(target1, target2));
        when(targetReservationRepository.countByMemberIdAndReservationDateBetweenAndStatusIn(any(), any(), any(), any()))
                .thenReturn(0L);
        when(targetReservationRepository.findAllByReservationDateAndTimeSlotOrderByTargetIdAsc(any(), any()))
                .thenReturn(List.of());
        when(targetReservationRepository.saveAndFlush(any(TargetReservation.class))).thenAnswer(invocation -> {
            TargetReservation saved = invocation.getArgument(0);
            saved.setId(44L);
            return saved;
        });

        ReservationResponse response = reservationService.createReservation(
                7L,
                List.of("ROLE_STUDENT"),
                request
        );

        ArgumentCaptor<TargetReservation> captor = ArgumentCaptor.forClass(TargetReservation.class);
        verify(targetReservationRepository).saveAndFlush(captor.capture());
        TargetReservation saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(TargetReservationStatus.PENDING);
        assertThat(saved.getRequestType()).isEqualTo(ReservationRequestType.STUDENT_REQUEST);
        assertThat(saved.getApprovedAt()).isNull();
        assertThat(response.status()).isEqualTo("PENDING");
    }

    @Test
    void studentReservationShouldRejectSecondActiveReservationInSameIsoWeek() {
        CreateReservationRequest request = new CreateReservationRequest(
                LocalDate.of(2026, 6, 24),
                TimeSlot.MORNING,
                null
        );
        when(targetReservationRepository.countByMemberIdAndReservationDateBetweenAndStatusIn(any(), any(), any(), any()))
                .thenReturn(1L);

        assertThatThrownBy(() -> reservationService.createReservation(7L, List.of("ROLE_STUDENT"), request))
                .isInstanceOf(WeeklyReservationLimitExceededException.class)
                .hasMessageContaining("semana ISO");

        verify(targetReservationRepository, never()).save(any());
    }

    @Test
    void monitorReservationShouldBeApprovedDirectly() {
        CreateReservationRequest request = new CreateReservationRequest(
                LocalDate.of(2026, 6, 24),
                TimeSlot.AFTERNOON,
                null
        );
        when(targetRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(target1, target2));
        when(targetReservationRepository.findAllByReservationDateAndTimeSlotOrderByTargetIdAsc(any(), any()))
                .thenReturn(List.of());
        when(targetReservationRepository.saveAndFlush(any(TargetReservation.class))).thenAnswer(invocation -> {
            TargetReservation saved = invocation.getArgument(0);
            saved.setId(45L);
            return saved;
        });

        ReservationResponse response = reservationService.createReservation(
                8L,
                List.of("ROLE_MONITOR"),
                request
        );

        assertThat(response.status()).isEqualTo("APPROVED");
        assertThat(response.requestType()).isEqualTo("MONITOR_DIRECT");
        assertThat(response.approvedByMonitorId()).isEqualTo(8L);
    }

    @Test
    void createReservationShouldRejectWhenSlotCapacityIsExhausted() {
        CreateReservationRequest request = new CreateReservationRequest(
                LocalDate.of(2026, 6, 24),
                TimeSlot.MORNING,
                null
        );
        TargetReservation occupied1 = reservation(70L, 9L, 1L, TargetReservationStatus.APPROVED, ReservationRequestType.MONITOR_DIRECT);
        TargetReservation occupied2 = reservation(71L, 10L, 2L, TargetReservationStatus.PENDING, ReservationRequestType.STUDENT_REQUEST);
        when(targetRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(target1, target2));
        when(targetReservationRepository.countByMemberIdAndReservationDateBetweenAndStatusIn(any(), any(), any(), any()))
                .thenReturn(0L);
        when(targetReservationRepository.findAllByReservationDateAndTimeSlotOrderByTargetIdAsc(any(), any()))
                .thenReturn(List.of(occupied1, occupied2));

        assertThatThrownBy(() -> reservationService.createReservation(7L, List.of("ROLE_STUDENT"), request))
                .isInstanceOf(TargetReservationConflictException.class)
                .hasMessageContaining("No hay plazas disponibles")
                .hasMessageContaining("turno mañana");
    }

    @Test
    void createReservationShouldRetryWithNextAvailableTargetAfterIntegrityConflict() {
        CreateReservationRequest request = new CreateReservationRequest(
                LocalDate.of(2026, 6, 24),
                TimeSlot.MORNING,
                null
        );
        TargetReservation target1NowOccupied = reservation(72L, 10L, 1L, TargetReservationStatus.APPROVED, ReservationRequestType.MONITOR_DIRECT);
        when(targetRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(target1, target2));
        when(targetReservationRepository.countByMemberIdAndReservationDateBetweenAndStatusIn(any(), any(), any(), any()))
                .thenReturn(0L);
        when(targetReservationRepository.findAllByReservationDateAndTimeSlotOrderByTargetIdAsc(any(), any()))
                .thenReturn(List.of(), List.of(target1NowOccupied));
        when(targetReservationRepository.existsByTargetIdAndReservationDateAndTimeSlotAndStatusIn(any(), any(), any(), any()))
                .thenReturn(true);
        when(targetReservationRepository.saveAndFlush(any(TargetReservation.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate active slot"))
                .thenAnswer(invocation -> {
                    TargetReservation saved = invocation.getArgument(0);
                    saved.setId(46L);
                    return saved;
                });

        ReservationResponse response = reservationService.createReservation(
                7L,
                List.of("ROLE_STUDENT"),
                request
        );

        ArgumentCaptor<TargetReservation> captor = ArgumentCaptor.forClass(TargetReservation.class);
        verify(targetReservationRepository, times(2)).saveAndFlush(captor.capture());
        assertThat(captor.getAllValues()).extracting(TargetReservation::getTargetId).containsExactly(1L, 2L);
        assertThat(response.targetId()).isEqualTo(2L);
        assertThat(response.targetCode()).isEqualTo("TARGET-2");
    }

    @Test
    void approveReservationShouldUpdatePendingReservation() {
        TargetReservation reservation = reservation(50L, 7L, 1L, TargetReservationStatus.PENDING, ReservationRequestType.STUDENT_REQUEST);
        when(targetReservationRepository.findById(50L)).thenReturn(Optional.of(reservation));
        when(targetReservationRepository.saveAndFlush(reservation)).thenReturn(reservation);
        when(targetRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(target1));

        ReservationResponse response = reservationService.approveReservation(50L, 8L, List.of("ROLE_MONITOR"));

        assertThat(reservation.getStatus()).isEqualTo(TargetReservationStatus.APPROVED);
        assertThat(reservation.getApprovedByMonitorId()).isEqualTo(8L);
        assertThat(response.status()).isEqualTo("APPROVED");
    }

    @Test
    void cancelReservationShouldRejectNonOwnerStudent() {
        TargetReservation reservation = reservation(50L, 9L, 1L, TargetReservationStatus.APPROVED, ReservationRequestType.MONITOR_DIRECT);
        when(targetReservationRepository.findById(50L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancelReservation(50L, 7L, List.of("ROLE_STUDENT")))
                .isInstanceOf(ReservationAccessDeniedException.class);
    }

    @Test
    void availabilityShouldReportReservedAndAvailableTargets() {
        TargetReservation occupied = reservation(70L, 7L, 1L, TargetReservationStatus.APPROVED, ReservationRequestType.MONITOR_DIRECT);
        occupied.setReservationDate(LocalDate.of(2026, 6, 24));
        occupied.setTimeSlot(TimeSlot.MORNING);
        when(targetRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(target1, target2));
        when(targetReservationRepository.findAllByReservationDateAndTimeSlotOrderByTargetIdAsc(
                LocalDate.of(2026, 6, 24),
                TimeSlot.MORNING
        )).thenReturn(List.of(occupied));

        List<ReservationAvailabilityResponse> availability = reservationService.getAvailability(
                LocalDate.of(2026, 6, 24),
                TimeSlot.MORNING
        );

        assertThat(availability).hasSize(1);
        assertThat(availability.get(0).reservedCount()).isEqualTo(1);
        assertThat(availability.get(0).availableCount()).isEqualTo(1);
        assertThat(availability.get(0).hasCapacity()).isTrue();
    }

    @Test
    void pendingReservationsShouldUseSpanishFallbackWhenTargetIsMissing() {
        TargetReservation pendingReservation = reservation(80L, 7L, 99L, TargetReservationStatus.PENDING, ReservationRequestType.STUDENT_REQUEST);
        when(targetRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(target1));
        when(targetReservationRepository.findAllByStatusOrderByCreatedAtAsc(TargetReservationStatus.PENDING))
                .thenReturn(List.of(pendingReservation));

        List<PendingReservationResponse> responses = reservationService.getPendingReservations();

        assertThat(responses).singleElement().extracting(PendingReservationResponse::targetCode).isEqualTo("DESCONOCIDO");
    }

    private Target target(Long id, String code) {
        Target target = new Target();
        target.setId(id);
        target.setCode(code);
        target.setName(code.replace('-', ' '));
        target.setActive(true);
        return target;
    }

    private TargetReservation reservation(
            Long reservationId,
            Long memberId,
            Long targetId,
            TargetReservationStatus status,
            ReservationRequestType requestType
    ) {
        TargetReservation reservation = new TargetReservation();
        reservation.setId(reservationId);
        reservation.setMemberId(memberId);
        reservation.setTargetId(targetId);
        reservation.setReservationDate(LocalDate.of(2026, 6, 24));
        reservation.setTimeSlot(TimeSlot.MORNING);
        reservation.setStatus(status);
        reservation.setRequestType(requestType);
        return reservation;
    }
}
