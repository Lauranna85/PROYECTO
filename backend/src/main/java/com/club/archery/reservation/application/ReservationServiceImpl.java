package com.club.archery.reservation.application;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.common.application.UserVisibleEnumFormatter;
import com.club.archery.member.domain.Member;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.reservation.api.dto.AdminReservationSummaryResponse;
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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationServiceImpl implements ReservationService {

    private static final Set<TargetReservationStatus> ACTIVE_RESERVATION_STATUSES = Set.of(
            TargetReservationStatus.PENDING,
            TargetReservationStatus.APPROVED
    );

    private final TargetReservationRepository targetReservationRepository;
    private final TargetRepository targetRepository;
    private final MemberRepository memberRepository;

    public ReservationServiceImpl(
            TargetReservationRepository targetReservationRepository,
            TargetRepository targetRepository,
            MemberRepository memberRepository
    ) {
        this.targetReservationRepository = targetReservationRepository;
        this.targetRepository = targetRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationAvailabilityResponse> getAvailability(LocalDate reservationDate, TimeSlot timeSlot) {
        List<Target> activeTargets = targetRepository.findAllByActiveTrueOrderByIdAsc();
        List<TimeSlot> slots = timeSlot == null ? List.of(TimeSlot.MORNING, TimeSlot.AFTERNOON) : List.of(timeSlot);

        return slots.stream()
                .map(slot -> buildAvailability(activeTargets, reservationDate, slot))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminReservationSummaryResponse> getAdminReservationOverview() {
        List<TargetReservation> reservations = targetReservationRepository.findAllByOrderByReservationDateDescCreatedAtDescIdDesc();
        Map<Long, Target> targetsById = targetRepository.findAll().stream()
                .collect(Collectors.toMap(Target::getId, Function.identity()));
        Map<Long, Member> membersById = memberRepository.findAllById(
                        reservations.stream().map(TargetReservation::getMemberId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Member::getId, Function.identity()));

        return reservations.stream()
                .map(reservation -> new AdminReservationSummaryResponse(
                        reservation.getId(),
                        reservation.getMemberId(),
                        memberFullNameOf(membersById.get(reservation.getMemberId())),
                        reservation.getTargetId(),
                        targetCodeOf(targetsById, reservation.getTargetId()),
                        reservation.getReservationDate(),
                        reservation.getTimeSlot().name(),
                        reservation.getStatus().name(),
                        reservation.getRequestType().name(),
                        reservation.getApprovedByMonitorId(),
                        reservation.getApprovedAt(),
                        reservation.getNotes(),
                        reservation.getCreatedAt(),
                        reservation.getUpdatedAt()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PendingReservationResponse> getPendingReservations() {
        Map<Long, Target> targetsById = targetRepository.findAllByActiveTrueOrderByIdAsc().stream()
                .collect(Collectors.toMap(Target::getId, Function.identity()));

        return targetReservationRepository.findAllByStatusOrderByCreatedAtAsc(TargetReservationStatus.PENDING).stream()
                .map(reservation -> new PendingReservationResponse(
                        reservation.getId(),
                        reservation.getMemberId(),
                        reservation.getTargetId(),
                        targetCodeOf(targetsById, reservation.getTargetId()),
                        reservation.getReservationDate(),
                        reservation.getTimeSlot().name(),
                        reservation.getRequestType().name(),
                        reservation.getNotes(),
                        reservation.getCreatedAt()
                ))
                .toList();
    }

    @Override
    @Transactional
    public ReservationResponse createReservation(Long memberId, List<String> authorities, CreateReservationRequest request) {
        ReservationMode reservationMode = resolveReservationMode(authorities);
        if (reservationMode == ReservationMode.STUDENT_REQUEST) {
            ensureStudentWeeklyLimit(memberId, request.reservationDate());
        }

        List<Target> activeTargets = targetRepository.findAllByActiveTrueOrderByIdAsc();
        for (int attempt = 0; attempt < activeTargets.size(); attempt++) {
            Target target = findAvailableTarget(activeTargets, request.reservationDate(), request.timeSlot())
                    .orElseThrow(() -> new TargetReservationConflictException(
                            request.reservationDate(),
                            UserVisibleEnumFormatter.formatTimeSlot(request.timeSlot())
                    ));

            TargetReservation reservation = new TargetReservation();
            reservation.setTargetId(target.getId());
            reservation.setMemberId(memberId);
            reservation.setReservationDate(request.reservationDate());
            reservation.setTimeSlot(request.timeSlot());
            reservation.setNotes(request.notes());

            if (reservationMode == ReservationMode.STUDENT_REQUEST) {
                reservation.setStatus(TargetReservationStatus.PENDING);
                reservation.setRequestType(ReservationRequestType.STUDENT_REQUEST);
            } else {
                reservation.setStatus(TargetReservationStatus.APPROVED);
                reservation.setRequestType(reservationMode == ReservationMode.ADMIN_DIRECT
                        ? ReservationRequestType.ADMIN_DIRECT
                        : ReservationRequestType.MONITOR_DIRECT);
                reservation.setApprovedByMonitorId(memberId);
                reservation.setApprovedAt(LocalDateTime.now());
            }

            try {
                return toResponse(targetReservationRepository.saveAndFlush(reservation), target);
            } catch (DataIntegrityViolationException exception) {
                if (!existsActiveReservation(target.getId(), request.reservationDate(), request.timeSlot())) {
                    throw exception;
                }
            }
        }

        throw new TargetReservationConflictException(
                request.reservationDate(),
                UserVisibleEnumFormatter.formatTimeSlot(request.timeSlot())
        );
    }

    @Override
    @Transactional
    public ReservationResponse approveReservation(Long reservationId, Long approverMemberId, List<String> authorities) {
        ensurePrivileged(authorities);
        TargetReservation reservation = findReservation(reservationId);
        if (reservation.getStatus() != TargetReservationStatus.PENDING) {
            throw new ReservationStateException("Solo se pueden aprobar las reservas pendientes.");
        }

        reservation.setStatus(TargetReservationStatus.APPROVED);
        reservation.setApprovedByMonitorId(approverMemberId);
        reservation.setApprovedAt(LocalDateTime.now());

        return toResponse(saveReservationHandlingActiveSlotConflict(reservation), findTarget(reservation.getTargetId()));
    }

    @Override
    @Transactional
    public ReservationResponse rejectReservation(Long reservationId, Long reviewerMemberId, List<String> authorities) {
        ensurePrivileged(authorities);
        TargetReservation reservation = findReservation(reservationId);
        if (reservation.getStatus() != TargetReservationStatus.PENDING) {
            throw new ReservationStateException("Solo se pueden rechazar las reservas pendientes.");
        }

        reservation.setStatus(TargetReservationStatus.REJECTED);
        reservation.setApprovedByMonitorId(null);
        reservation.setApprovedAt(null);

        return toResponse(targetReservationRepository.save(reservation), findTarget(reservation.getTargetId()));
    }

    @Override
    @Transactional
    public ReservationResponse cancelReservation(Long reservationId, Long actorMemberId, List<String> authorities) {
        TargetReservation reservation = findReservation(reservationId);
        boolean privileged = hasAnyAuthority(authorities, Set.of("ROLE_ADMIN", "ROLE_MONITOR"));
        boolean owner = reservation.getMemberId().equals(actorMemberId);
        if (!privileged && !owner) {
            throw new ReservationAccessDeniedException();
        }
        if (reservation.getStatus() != TargetReservationStatus.PENDING
                && reservation.getStatus() != TargetReservationStatus.APPROVED) {
            throw new ReservationStateException("Solo se pueden cancelar las reservas pendientes o aprobadas.");
        }

        reservation.setStatus(TargetReservationStatus.CANCELLED);
        return toResponse(targetReservationRepository.save(reservation), findTarget(reservation.getTargetId()));
    }

    private ReservationAvailabilityResponse buildAvailability(List<Target> activeTargets, LocalDate reservationDate, TimeSlot timeSlot) {
        Map<Long, TargetReservation> reservationsByTargetId = targetReservationRepository
                .findAllByReservationDateAndTimeSlotOrderByTargetIdAsc(reservationDate, timeSlot)
                .stream()
                .filter(reservation -> ACTIVE_RESERVATION_STATUSES.contains(reservation.getStatus()))
                .collect(Collectors.toMap(TargetReservation::getTargetId, Function.identity()));

        int reservedCount = reservationsByTargetId.size();
        return new ReservationAvailabilityResponse(
                reservationDate,
                timeSlot.name(),
                activeTargets.size(),
                reservedCount,
                activeTargets.size() - reservedCount,
                reservedCount < activeTargets.size()
        );
    }

    private java.util.Optional<Target> findAvailableTarget(List<Target> activeTargets, LocalDate reservationDate, TimeSlot timeSlot) {
        Set<Long> reservedTargetIds = targetReservationRepository
                .findAllByReservationDateAndTimeSlotOrderByTargetIdAsc(reservationDate, timeSlot)
                .stream()
                .filter(reservation -> ACTIVE_RESERVATION_STATUSES.contains(reservation.getStatus()))
                .map(TargetReservation::getTargetId)
                .collect(Collectors.toSet());

        return activeTargets.stream()
                .filter(target -> !reservedTargetIds.contains(target.getId()))
                .findFirst();
    }

    private void ensureStudentWeeklyLimit(Long memberId, LocalDate reservationDate) {
        LocalDate weekStart = reservationDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = reservationDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        long activeWeeklyReservations = targetReservationRepository.countByMemberIdAndReservationDateBetweenAndStatusIn(
                memberId,
                weekStart,
                weekEnd,
                ACTIVE_RESERVATION_STATUSES
        );
        if (activeWeeklyReservations >= 1) {
            throw new WeeklyReservationLimitExceededException(reservationDate);
        }
    }

    private void ensureTargetAvailable(Long targetId, LocalDate reservationDate, TimeSlot timeSlot) {
        boolean alreadyReserved = existsActiveReservation(targetId, reservationDate, timeSlot);
        if (alreadyReserved) {
            throw new TargetReservationConflictException(targetId, reservationDate, UserVisibleEnumFormatter.formatTimeSlot(timeSlot));
        }
    }

    private boolean existsActiveReservation(Long targetId, LocalDate reservationDate, TimeSlot timeSlot) {
        return targetReservationRepository.existsByTargetIdAndReservationDateAndTimeSlotAndStatusIn(
                targetId,
                reservationDate,
                timeSlot,
                ACTIVE_RESERVATION_STATUSES
        );
    }

    private void ensurePrivileged(List<String> authorities) {
        if (!hasAnyAuthority(authorities, Set.of("ROLE_ADMIN", "ROLE_MONITOR"))) {
            throw new ReservationAccessDeniedException();
        }
    }

    private TargetReservation saveReservationHandlingActiveSlotConflict(TargetReservation reservation) {
        try {
            return targetReservationRepository.saveAndFlush(reservation);
        } catch (DataIntegrityViolationException exception) {
            if (targetReservationRepository.existsByTargetIdAndReservationDateAndTimeSlotAndStatusIn(
                    reservation.getTargetId(),
                    reservation.getReservationDate(),
                    reservation.getTimeSlot(),
                    ACTIVE_RESERVATION_STATUSES
            )) {
                throw new TargetReservationConflictException(
                        reservation.getTargetId(),
                        reservation.getReservationDate(),
                        UserVisibleEnumFormatter.formatTimeSlot(reservation.getTimeSlot())
                );
            }
            throw exception;
        }
    }

    private boolean hasAnyAuthority(Collection<String> authorities, Set<String> expectedAuthorities) {
        return authorities.stream().anyMatch(expectedAuthorities::contains);
    }

    private ReservationMode resolveReservationMode(List<String> authorities) {
        if (authorities.contains("ROLE_ADMIN")) {
            return ReservationMode.ADMIN_DIRECT;
        }
        if (authorities.contains("ROLE_MONITOR")) {
            return ReservationMode.MONITOR_DIRECT;
        }
        if (authorities.contains("ROLE_STUDENT")) {
            return ReservationMode.STUDENT_REQUEST;
        }
        throw new ReservationAccessDeniedException();
    }

    private TargetReservation findReservation(Long reservationId) {
        return targetReservationRepository.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }

    private Target findTarget(Long targetId) {
        return targetRepository.findByIdAndActiveTrue(targetId)
                .orElseThrow(() -> new TargetNotFoundException(targetId));
    }

    private String targetCodeOf(Map<Long, Target> targetsById, Long targetId) {
        Target target = targetsById.get(targetId);
        return target != null ? target.getCode() : "DESCONOCIDO";
    }

    private String memberFullNameOf(Member member) {
        if (member == null) {
            return "Miembro desconocido";
        }

        return (member.getFirstName() + " " + member.getLastName()).trim();
    }

    private ReservationResponse toResponse(TargetReservation reservation, Target target) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getMemberId(),
                reservation.getTargetId(),
                target.getCode(),
                reservation.getReservationDate(),
                reservation.getTimeSlot().name(),
                reservation.getStatus().name(),
                reservation.getRequestType().name(),
                reservation.getApprovedByMonitorId(),
                reservation.getApprovedAt(),
                reservation.getNotes(),
                reservation.getCreatedAt(),
                reservation.getUpdatedAt()
        );
    }

    private enum ReservationMode {
        STUDENT_REQUEST,
        MONITOR_DIRECT,
        ADMIN_DIRECT
    }
}
