package com.club.archery.classschedule.application;

import com.club.archery.classschedule.api.dto.AdminClassDeletionResponse;
import com.club.archery.classschedule.api.dto.AdminClassSessionSummaryResponse;
import com.club.archery.classschedule.api.dto.ClassEnrollmentResponse;
import com.club.archery.classschedule.api.dto.ClassEnrollmentReviewResponse;
import com.club.archery.classschedule.api.dto.CancelClassSessionRequest;
import com.club.archery.classschedule.api.dto.ClassSessionSummaryResponse;
import com.club.archery.classschedule.api.dto.ClassSessionStudentEnrollmentResponse;
import com.club.archery.classschedule.api.dto.CreateClassSessionRequest;
import com.club.archery.classschedule.domain.ClassEnrollment;
import com.club.archery.classschedule.domain.ClassEnrollmentStatus;
import com.club.archery.classschedule.domain.ClassSession;
import com.club.archery.classschedule.domain.ClassSessionStatus;
import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.classschedule.infrastructure.ClassEnrollmentRepository;
import com.club.archery.classschedule.infrastructure.ClassSessionRepository;
import com.club.archery.classschedule.notification.ClassCancellationEmailCommand;
import com.club.archery.classschedule.notification.ClassCancellationEmailSender;
import com.club.archery.common.application.UserVisibleEnumFormatter;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.RoleCode;
import com.club.archery.member.infrastructure.MemberRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClassScheduleServiceImpl implements ClassScheduleService {

    private static final Set<String> PRIVILEGED_AUTHORITIES = Set.of("ROLE_ADMIN", "ROLE_MONITOR");
    private static final Logger LOGGER = LoggerFactory.getLogger(ClassScheduleServiceImpl.class);

    private final ClassSessionRepository classSessionRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final MemberRepository memberRepository;
    private final ClassCancellationEmailSender classCancellationEmailSender;

    public ClassScheduleServiceImpl(
            ClassSessionRepository classSessionRepository,
            ClassEnrollmentRepository classEnrollmentRepository,
            MemberRepository memberRepository,
            ClassCancellationEmailSender classCancellationEmailSender
    ) {
        this.classSessionRepository = classSessionRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.memberRepository = memberRepository;
        this.classCancellationEmailSender = classCancellationEmailSender;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassSessionSummaryResponse> listSessions(Long memberId, List<String> authorities) {
        List<ClassSession> sessions = findVisibleSessions(memberId, authorities).stream()
                .sorted((left, right) -> compareSessions(left, right))
                .toList();

        if (sessions.isEmpty()) {
            return List.of();
        }

        Map<Long, List<ClassEnrollment>> enrollmentsBySessionId = classEnrollmentRepository
                .findAllByClassSessionIdIn(sessions.stream().map(ClassSession::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(ClassEnrollment::getClassSessionId));

        Map<Long, Member> creatorMembersById = loadMembersById(sessions.stream()
                .map(ClassSession::getCreatedByMonitorId)
                .collect(Collectors.toSet()));

        boolean privileged = hasAnyAuthority(authorities, PRIVILEGED_AUTHORITIES);
        Map<Long, Member> membersById;
        if (privileged) {
            Set<Long> relatedMemberIds = enrollmentsBySessionId.values().stream()
                    .flatMap(List::stream)
                    .map(ClassEnrollment::getStudentMemberId)
                    .collect(Collectors.toSet());
            relatedMemberIds.addAll(creatorMembersById.keySet());
            membersById = loadMembersById(relatedMemberIds);
        } else {
            membersById = creatorMembersById;
        }

        return sessions.stream()
                .map(session -> toSessionSummary(
                        session,
                        enrollmentsBySessionId.getOrDefault(session.getId(), List.of()),
                        membersById.get(session.getCreatedByMonitorId()),
                        privileged ? null : memberId,
                        privileged,
                        membersById
                ))
                .filter(summary -> privileged || isVisibleToStudent(summary))
                .toList();
    }

    @Override
    @Transactional
    public ClassSessionSummaryResponse createSession(Long actorMemberId, List<String> authorities, CreateClassSessionRequest request) {
        ensurePrivileged(authorities);

        ClassSession session = new ClassSession();
        session.setClassDate(request.classDate());
        session.setTimeSlot(request.timeSlot());
        session.setBowType(request.bowType());
        session.setBowCategory(request.bowCategory());
        session.setCreatedByMonitorId(actorMemberId);
        session.setNotes(normalizeNotes(request.notes()));
        session.setStatus(ClassSessionStatus.PUBLISHED);

        ClassSession saved = saveSessionHandlingConflict(session);
        Member creator = memberRepository.findById(actorMemberId).orElse(null);
        return toSessionSummary(saved, List.of(), creator, null, true, creator != null ? Map.of(creator.getId(), creator) : Map.of());
    }

    @Override
    @Transactional
    public ClassEnrollmentResponse enroll(Long classSessionId, Long studentMemberId, List<String> authorities) {
        ensureStudent(authorities);
        ClassSession session = findSession(classSessionId);
        ensureSessionPublished(session);

        ClassEnrollment enrollment = new ClassEnrollment();
        enrollment.setClassSessionId(session.getId());
        enrollment.setStudentMemberId(studentMemberId);
        enrollment.setStatus(ClassEnrollmentStatus.REQUESTED);

        ClassEnrollment saved = saveEnrollmentHandlingConflict(enrollment, session.getId(), studentMemberId);
        Member student = memberRepository.findById(studentMemberId).orElse(null);
        return toEnrollmentResponse(saved, student);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassEnrollmentReviewResponse> listPendingEnrollments(Long actorMemberId, List<String> authorities) {
        ensurePrivileged(authorities);
        List<ClassEnrollment> enrollments = isAdmin(authorities)
                ? classEnrollmentRepository.findAllByStatusOrderByCreatedAtAsc(ClassEnrollmentStatus.REQUESTED)
                : classEnrollmentRepository.findAllByStatusAndMonitorScopeOrderByCreatedAtAsc(
                        ClassEnrollmentStatus.REQUESTED,
                        actorMemberId
                );
        if (enrollments.isEmpty()) {
            return List.of();
        }

        Map<Long, ClassSession> sessionsById = classSessionRepository.findAllById(
                enrollments.stream().map(ClassEnrollment::getClassSessionId).collect(Collectors.toSet())
        ).stream().collect(Collectors.toMap(ClassSession::getId, Function.identity()));
        Map<Long, Member> membersById = loadMembersById(enrollments.stream()
                .map(ClassEnrollment::getStudentMemberId)
                .collect(Collectors.toSet()));

        return enrollments.stream()
                .map(enrollment -> toReviewResponse(
                        enrollment,
                        sessionsById.get(enrollment.getClassSessionId()),
                        membersById.get(enrollment.getStudentMemberId())
                ))
                .filter(response -> response != null)
                .sorted((left, right) -> compareReviewRows(left, right))
                .toList();
    }

    @Override
    @Transactional
    public ClassEnrollmentResponse confirmEnrollment(Long classSessionId, Long enrollmentId, Long actorMemberId, List<String> authorities) {
        ensurePrivileged(authorities);
        ClassSession session = findSession(classSessionId);
        ensureCanManageSession(session, actorMemberId, authorities);
        ensureSessionPublished(session);
        ClassEnrollment enrollment = findEnrollment(classSessionId, enrollmentId);
        if (enrollment.getStatus() != ClassEnrollmentStatus.REQUESTED) {
            throw new ClassEnrollmentStateException("Solo se pueden confirmar las inscripciones solicitadas.");
        }

        enrollment.setStatus(ClassEnrollmentStatus.CONFIRMED);
        enrollment.setConfirmedByMonitorId(actorMemberId);
        enrollment.setConfirmedAt(LocalDateTime.now());

        Member student = memberRepository.findById(enrollment.getStudentMemberId()).orElse(null);
        return toEnrollmentResponse(classEnrollmentRepository.save(enrollment), student);
    }

    @Override
    @Transactional
    public ClassEnrollmentResponse rejectEnrollment(Long classSessionId, Long enrollmentId, Long actorMemberId, List<String> authorities) {
        ensurePrivileged(authorities);
        ClassSession session = findSession(classSessionId);
        ensureCanManageSession(session, actorMemberId, authorities);
        ensureSessionPublished(session);
        ClassEnrollment enrollment = findEnrollment(classSessionId, enrollmentId);
        if (enrollment.getStatus() != ClassEnrollmentStatus.REQUESTED) {
            throw new ClassEnrollmentStateException("Solo se pueden rechazar las inscripciones solicitadas.");
        }

        enrollment.setStatus(ClassEnrollmentStatus.REJECTED);
        enrollment.setConfirmedByMonitorId(actorMemberId);
        enrollment.setConfirmedAt(LocalDateTime.now());

        Member student = memberRepository.findById(enrollment.getStudentMemberId()).orElse(null);
        return toEnrollmentResponse(classEnrollmentRepository.save(enrollment), student);
    }

    @Override
    @Transactional
    public ClassSessionSummaryResponse cancelSession(
            Long classSessionId,
            Long actorMemberId,
            List<String> authorities,
            CancelClassSessionRequest request
    ) {
        ensurePrivileged(authorities);
        ClassSession session = findSession(classSessionId);
        ensureCanCancelSession(session, actorMemberId, authorities);
        ensureSessionCancelable(session);

        String cancellationReason = normalizeRequiredReason(request.reason());
        session.setStatus(ClassSessionStatus.CANCELLED);
        session.setCancellationReason(cancellationReason);
        session.setCancelledAt(LocalDateTime.now());
        session.setCancelledByMemberId(actorMemberId);

        ClassSession savedSession = classSessionRepository.save(session);
        List<ClassEnrollment> enrollments = classEnrollmentRepository.findAllByClassSessionId(classSessionId);

        Set<Long> relatedMemberIds = enrollments.stream()
                .filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.CONFIRMED)
                .map(ClassEnrollment::getStudentMemberId)
                .collect(Collectors.toSet());
        relatedMemberIds.add(savedSession.getCreatedByMonitorId());
        relatedMemberIds.add(actorMemberId);

        Map<Long, Member> membersById = loadMembersById(relatedMemberIds);
        Member creator = membersById.get(savedSession.getCreatedByMonitorId());
        Member cancellingMember = membersById.get(actorMemberId);

        dispatchCancellationEmails(savedSession, enrollments, membersById, cancellingMember != null ? cancellingMember : creator);

        return toSessionSummary(savedSession, enrollments, creator, null, true, membersById);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminClassSessionSummaryResponse> listAdminMonitorSessionsByDate(LocalDate classDate, List<String> authorities) {
        ensureAdmin(authorities);

        List<ClassSession> sessions = classSessionRepository.findAllByClassDateOrderByCreatedAtAscIdAsc(classDate).stream()
                .sorted(this::compareSessions)
                .toList();

        if (sessions.isEmpty()) {
            return List.of();
        }

        Map<Long, List<ClassEnrollment>> enrollmentsBySessionId = classEnrollmentRepository
                .findAllByClassSessionIdIn(sessions.stream().map(ClassSession::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(ClassEnrollment::getClassSessionId));
        Map<Long, Member> creatorMembersById = loadMembersById(sessions.stream()
                .map(ClassSession::getCreatedByMonitorId)
                .collect(Collectors.toSet()));

        return sessions.stream()
                .filter(session -> isMonitorCreatedSession(session, creatorMembersById))
                .map(session -> toAdminSessionSummary(
                        session,
                        enrollmentsBySessionId.getOrDefault(session.getId(), List.of()),
                        creatorMembersById.get(session.getCreatedByMonitorId())
                ))
                .toList();
    }

    @Override
    @Transactional
    public AdminClassDeletionResponse hardDeleteSessionAsAdmin(Long classSessionId, List<String> authorities) {
        ensureAdmin(authorities);

        ClassSession session = findSession(classSessionId);
        Member creator = memberRepository.findById(session.getCreatedByMonitorId())
                .orElseThrow(() -> new ClassScheduleAccessDeniedException("La clase no tiene un monitor valido asociado."));

        if (!isMonitorMember(creator)) {
            throw new ClassScheduleAccessDeniedException("Solo se pueden eliminar clases creadas por monitores desde este panel.");
        }

        long deletedEnrollments = classEnrollmentRepository.deleteByClassSessionId(classSessionId);
        classSessionRepository.delete(session);
        classSessionRepository.flush();

        return new AdminClassDeletionResponse(
                classSessionId,
                deletedEnrollments,
                deletedEnrollments == 1
                        ? "La clase y su inscripcion asociada se eliminaron definitivamente."
                        : "La clase y sus inscripciones asociadas se eliminaron definitivamente."
        );
    }

    private int compareSessions(ClassSession left, ClassSession right) {
        int dateComparison = left.getClassDate().compareTo(right.getClassDate());
        if (dateComparison != 0) {
            return dateComparison;
        }

        int slotComparison = Integer.compare(slotOrder(left.getTimeSlot()), slotOrder(right.getTimeSlot()));
        if (slotComparison != 0) {
            return slotComparison;
        }

        int creatorComparison = left.getCreatedByMonitorId().compareTo(right.getCreatedByMonitorId());
        if (creatorComparison != 0) {
            return creatorComparison;
        }
        return left.getId().compareTo(right.getId());
    }

    private int compareReviewRows(ClassEnrollmentReviewResponse left, ClassEnrollmentReviewResponse right) {
        int dateComparison = left.classDate().compareTo(right.classDate());
        if (dateComparison != 0) {
            return dateComparison;
        }
        int slotComparison = Integer.compare(slotOrder(TimeSlot.valueOf(left.timeSlot())), slotOrder(TimeSlot.valueOf(right.timeSlot())));
        if (slotComparison != 0) {
            return slotComparison;
        }
        return left.requestedAt().compareTo(right.requestedAt());
    }

    private int slotOrder(TimeSlot timeSlot) {
        return timeSlot == TimeSlot.MORNING ? 0 : 1;
    }

    private ClassSessionSummaryResponse toSessionSummary(
            ClassSession session,
            List<ClassEnrollment> enrollments,
            Member creator,
            Long currentStudentId,
            boolean privileged,
            Map<Long, Member> membersById
    ) {
        long requested = enrollments.stream().filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.REQUESTED).count();
        long confirmed = enrollments.stream().filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.CONFIRMED).count();
        long rejected = enrollments.stream().filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.REJECTED).count();

        ClassEnrollment currentEnrollment = currentStudentId == null
                ? null
                : enrollments.stream()
                        .filter(enrollment -> enrollment.getStudentMemberId().equals(currentStudentId))
                        .findFirst()
                        .orElse(null);

        List<ClassSessionStudentEnrollmentResponse> studentEnrollments = privileged
                ? toStudentEnrollments(enrollments, membersById)
                : List.of();

        return new ClassSessionSummaryResponse(
                session.getId(),
                session.getClassDate(),
                session.getTimeSlot().name(),
                session.getBowType().name(),
                session.getBowCategory().name(),
                session.getStatus().name(),
                session.getCreatedByMonitorId(),
                fullNameOf(creator),
                session.getNotes(),
                session.getCancellationReason(),
                session.getCancelledAt(),
                requested,
                confirmed,
                rejected,
                currentEnrollment != null ? currentEnrollment.getId() : null,
                currentEnrollment != null ? currentEnrollment.getStatus().name() : null,
                studentEnrollments
        );
    }

    private List<ClassSessionStudentEnrollmentResponse> toStudentEnrollments(
            List<ClassEnrollment> enrollments,
            Map<Long, Member> membersById
    ) {
        return enrollments.stream()
                .filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.CONFIRMED
                        || enrollment.getStatus() == ClassEnrollmentStatus.REQUESTED)
                .sorted(Comparator
                        .comparingInt((ClassEnrollment enrollment) -> enrollmentStatusOrder(enrollment.getStatus()))
                        .thenComparing(enrollment -> fullNameOf(membersById.get(enrollment.getStudentMemberId())), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(ClassEnrollment::getCreatedAt))
                .map(enrollment -> new ClassSessionStudentEnrollmentResponse(
                        enrollment.getId(),
                        enrollment.getStudentMemberId(),
                        fullNameOf(membersById.get(enrollment.getStudentMemberId())),
                        enrollment.getStatus().name()
                ))
                .toList();
    }

    private int enrollmentStatusOrder(ClassEnrollmentStatus status) {
        if (status == ClassEnrollmentStatus.CONFIRMED) {
            return 0;
        }
        if (status == ClassEnrollmentStatus.REQUESTED) {
            return 1;
        }
        return 2;
    }

    private ClassEnrollmentReviewResponse toReviewResponse(ClassEnrollment enrollment, ClassSession session, Member student) {
        if (session == null || session.getStatus() != ClassSessionStatus.PUBLISHED) {
            return null;
        }

        return new ClassEnrollmentReviewResponse(
                enrollment.getId(),
                session.getId(),
                session.getClassDate(),
                session.getTimeSlot().name(),
                session.getBowType().name(),
                session.getBowCategory().name(),
                enrollment.getStudentMemberId(),
                fullNameOf(student),
                enrollment.getStatus().name(),
                enrollment.getCreatedAt(),
                session.getNotes()
        );
    }

    private ClassEnrollmentResponse toEnrollmentResponse(ClassEnrollment enrollment, Member student) {
        return new ClassEnrollmentResponse(
                enrollment.getId(),
                enrollment.getClassSessionId(),
                enrollment.getStudentMemberId(),
                fullNameOf(student),
                enrollment.getStatus().name(),
                enrollment.getConfirmedByMonitorId(),
                enrollment.getConfirmedAt(),
                enrollment.getCreatedAt(),
                enrollment.getUpdatedAt()
        );
    }

    private AdminClassSessionSummaryResponse toAdminSessionSummary(
            ClassSession session,
            List<ClassEnrollment> enrollments,
            Member creator
    ) {
        long requested = enrollments.stream().filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.REQUESTED).count();
        long confirmed = enrollments.stream().filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.CONFIRMED).count();
        long rejected = enrollments.stream().filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.REJECTED).count();

        return new AdminClassSessionSummaryResponse(
                session.getId(),
                session.getClassDate(),
                session.getTimeSlot().name(),
                session.getBowType().name(),
                session.getBowCategory().name(),
                session.getStatus().name(),
                session.getCreatedByMonitorId(),
                fullNameOf(creator),
                session.getNotes(),
                session.getCancellationReason(),
                session.getCancelledAt(),
                requested,
                confirmed,
                rejected,
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }

    private String fullNameOf(Member member) {
        if (member == null) {
            return "Miembro desconocido";
        }
        return member.getFirstName() + " " + member.getLastName();
    }

    private String normalizeNotes(String notes) {
        if (notes == null) {
            return null;
        }
        String trimmed = notes.trim();
        return trimmed.isBlank() ? null : trimmed;
    }

    private void ensurePrivileged(List<String> authorities) {
        if (!hasAnyAuthority(authorities, PRIVILEGED_AUTHORITIES)) {
            throw new ClassScheduleAccessDeniedException();
        }
    }

    private void ensureStudent(List<String> authorities) {
        if (!authorities.contains("ROLE_STUDENT")) {
            throw new ClassScheduleAccessDeniedException();
        }
    }

    private void ensureAdmin(List<String> authorities) {
        if (!isAdmin(authorities)) {
            throw new ClassScheduleAccessDeniedException();
        }
    }

    private boolean hasAnyAuthority(Collection<String> authorities, Set<String> expectedAuthorities) {
        return authorities.stream().anyMatch(expectedAuthorities::contains);
    }

    private void ensureSessionPublished(ClassSession session) {
        if (session.getStatus() != ClassSessionStatus.PUBLISHED) {
            throw new ClassSessionStateException("Solo las clases publicadas aceptan decisiones de inscripcion.");
        }
    }

    private void ensureSessionCancelable(ClassSession session) {
        if (session.getStatus() != ClassSessionStatus.PUBLISHED) {
            throw new ClassSessionStateException("Solo se pueden cancelar las clases publicadas.");
        }
    }

    private void ensureCanCancelSession(ClassSession session, Long actorMemberId, List<String> authorities) {
        ensureCanManageSession(session, actorMemberId, authorities);
    }

    private void ensureCanManageSession(ClassSession session, Long actorMemberId, List<String> authorities) {
        if (isAdmin(authorities)) {
            return;
        }
        if (!session.getCreatedByMonitorId().equals(actorMemberId)) {
            throw new ClassScheduleAccessDeniedException();
        }
    }

    private List<ClassSession> findVisibleSessions(Long memberId, List<String> authorities) {
        if (isAdmin(authorities)) {
            return classSessionRepository.findAllByOrderByClassDateAscCreatedAtAscIdAsc();
        }
        if (authorities.contains("ROLE_MONITOR")) {
            return classSessionRepository.findAllByCreatedByMonitorIdOrderByClassDateAscCreatedAtAscIdAsc(memberId);
        }
        return classSessionRepository.findAllByOrderByClassDateAscCreatedAtAscIdAsc();
    }

    private boolean isAdmin(List<String> authorities) {
        return authorities.contains("ROLE_ADMIN");
    }

    private boolean isMonitorCreatedSession(ClassSession session, Map<Long, Member> membersById) {
        Member creator = membersById.get(session.getCreatedByMonitorId());
        return creator != null && isMonitorMember(creator);
    }

    private boolean isMonitorMember(Member member) {
        return member.getRoles().stream().anyMatch(role -> role.getCode() == RoleCode.ROLE_MONITOR);
    }

    private ClassSession findSession(Long classSessionId) {
        return classSessionRepository.findById(classSessionId)
                .orElseThrow(() -> new ClassSessionNotFoundException(classSessionId));
    }

    private ClassEnrollment findEnrollment(Long classSessionId, Long enrollmentId) {
        return classEnrollmentRepository.findByIdAndClassSessionId(enrollmentId, classSessionId)
                .orElseThrow(() -> new ClassEnrollmentNotFoundException(enrollmentId, classSessionId));
    }

    private ClassSession saveSessionHandlingConflict(ClassSession session) {
        try {
            return classSessionRepository.saveAndFlush(session);
        } catch (DataIntegrityViolationException exception) {
            throw new ClassScheduleConflictException(
                    "Ya existe una clase para este monitor el " + session.getClassDate() + " durante el turno "
                            + UserVisibleEnumFormatter.formatTimeSlot(session.getTimeSlot()) + "."
            );
        }
    }

    private ClassEnrollment saveEnrollmentHandlingConflict(ClassEnrollment enrollment, Long classSessionId, Long studentMemberId) {
        try {
            return classEnrollmentRepository.saveAndFlush(enrollment);
        } catch (DataIntegrityViolationException exception) {
            throw new ClassScheduleConflictException(
                    "El alumno " + studentMemberId + " ya esta inscrito en la clase " + classSessionId + "."
            );
        }
    }

    private Map<Long, Member> loadMembersById(Set<Long> memberIds) {
        if (memberIds.isEmpty()) {
            return Map.of();
        }
        return memberRepository.findAllById(memberIds).stream()
                .collect(Collectors.toMap(Member::getId, Function.identity()));
    }

    private boolean isVisibleToStudent(ClassSessionSummaryResponse summary) {
        if (summary.status().equals(ClassSessionStatus.PUBLISHED.name())) {
            return true;
        }
        return summary.status().equals(ClassSessionStatus.CANCELLED.name())
                && ClassEnrollmentStatus.CONFIRMED.name().equals(summary.currentUserEnrollmentStatus())
                && summary.cancellationReason() != null;
    }

    private String normalizeRequiredReason(String reason) {
        String normalized = normalizeNotes(reason);
        if (normalized == null) {
            throw new ClassSessionStateException("El motivo de cancelacion es obligatorio.");
        }
        return normalized;
    }

    private void dispatchCancellationEmails(
            ClassSession session,
            List<ClassEnrollment> enrollments,
            Map<Long, Member> membersById,
            Member cancellingMember
    ) {
        String cancelledByName = fullNameOf(cancellingMember);
        enrollments.stream()
                .filter(enrollment -> enrollment.getStatus() == ClassEnrollmentStatus.CONFIRMED)
                .forEach(enrollment -> {
                    Member student = membersById.get(enrollment.getStudentMemberId());
                    if (student == null) {
                        return;
                    }

                    try {
                        classCancellationEmailSender.sendCancellationNotice(new ClassCancellationEmailCommand(
                                student.getEmail(),
                                fullNameOf(student),
                                cancelledByName,
                                session.getClassDate(),
                                session.getTimeSlot(),
                                session.getBowType().name(),
                                session.getBowCategory().name(),
                                session.getCancellationReason(),
                                session.getNotes()
                        ));
                    } catch (RuntimeException exception) {
                        LOGGER.warn(
                                "Failed to process class cancellation notification for classSessionId={} studentMemberId={}",
                                session.getId(),
                                enrollment.getStudentMemberId(),
                                exception
                        );
                    }
                });
    }
}
