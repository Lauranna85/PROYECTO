package com.club.archery.classschedule.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.club.archery.classschedule.api.dto.CancelClassSessionRequest;
import com.club.archery.classschedule.api.dto.CreateClassSessionRequest;
import com.club.archery.classschedule.notification.ClassCancellationEmailCommand;
import com.club.archery.classschedule.notification.ClassCancellationEmailSender;
import com.club.archery.classschedule.domain.ClassEnrollmentStatus;
import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.classschedule.infrastructure.ClassEnrollmentRepository;
import com.club.archery.classschedule.infrastructure.ClassSessionRepository;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.domain.Role;
import com.club.archery.member.domain.RoleCode;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.member.infrastructure.RoleRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("integration")
@Import(ClassScheduleServiceImpl.class)
class ClassSchedulePersistenceIntegrationTest {

    @Autowired
    private ClassScheduleService classScheduleService;

    @Autowired
    private ClassSessionRepository classSessionRepository;

    @Autowired
    private ClassEnrollmentRepository classEnrollmentRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private RoleRepository roleRepository;

    @MockBean
    private ClassCancellationEmailSender classCancellationEmailSender;

    @BeforeEach
    void setUp() {
        classEnrollmentRepository.deleteAllInBatch();
        classSessionRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
    }

    @Test
    void hardDeleteSessionAsAdminShouldCascadeEnrollmentsAndRemoveMonitorCreatedClass() {
        Member monitor = saveMember("monitor-delete@example.com", "8701", MemberType.MONITOR);
        Member admin = saveAdminMember("admin-delete@example.com", "8702");
        Member student = saveMember("student-delete@example.com", "8703", MemberType.STUDENT);
        Long classId = classScheduleService.createSession(monitor.getId(), List.of("ROLE_MONITOR"), request(LocalDate.of(2026, 7, 8), TimeSlot.MORNING)).id();
        classScheduleService.enroll(classId, student.getId(), List.of("ROLE_STUDENT"));

        var response = classScheduleService.hardDeleteSessionAsAdmin(classId, List.of("ROLE_ADMIN"));

        assertThat(response.classSessionId()).isEqualTo(classId);
        assertThat(response.deletedEnrollments()).isEqualTo(1);
        assertThat(classSessionRepository.findById(classId)).isEmpty();
        assertThat(classEnrollmentRepository.findAllByClassSessionId(classId)).isEmpty();
        assertThat(classScheduleService.listAdminMonitorSessionsByDate(LocalDate.of(2026, 7, 8), List.of("ROLE_ADMIN"))).isEmpty();
    }

    @Test
    void createSessionShouldRejectSameMonitorSameDateAndSlot() {
        Member firstMonitor = saveMember("monitor-a@example.com", "8101", MemberType.MONITOR);
        CreateClassSessionRequest request = request(LocalDate.of(2026, 7, 1), TimeSlot.MORNING);

        classScheduleService.createSession(firstMonitor.getId(), List.of("ROLE_MONITOR"), request);

        assertThatThrownBy(() -> classScheduleService.createSession(firstMonitor.getId(), List.of("ROLE_MONITOR"), request))
                .isInstanceOf(ClassScheduleConflictException.class)
                .hasMessageContaining("turno mañana");
    }

    @Test
    void createSessionShouldAllowDifferentMonitorsInSameDateAndSlot() {
        Member firstMonitor = saveMember("monitor-a@example.com", "8101", MemberType.MONITOR);
        Member secondMonitor = saveMember("monitor-b@example.com", "8102", MemberType.MONITOR);
        CreateClassSessionRequest request = request(LocalDate.of(2026, 7, 1), TimeSlot.MORNING);

        classScheduleService.createSession(firstMonitor.getId(), List.of("ROLE_MONITOR"), request);

        classScheduleService.createSession(secondMonitor.getId(), List.of("ROLE_MONITOR"), request);

        assertThat(classSessionRepository.findAll()).hasSize(2);
    }

    @Test
    void enrollShouldRejectDuplicateEnrollmentForSameStudentAndClass() {
        Member monitor = saveMember("monitor@example.com", "8201", MemberType.MONITOR);
        Member student = saveMember("student@example.com", "8202", MemberType.STUDENT);
        Long classId = classScheduleService.createSession(monitor.getId(), List.of("ROLE_MONITOR"), request(LocalDate.of(2026, 7, 2), TimeSlot.AFTERNOON)).id();

        classScheduleService.enroll(classId, student.getId(), List.of("ROLE_STUDENT"));

        assertThatThrownBy(() -> classScheduleService.enroll(classId, student.getId(), List.of("ROLE_STUDENT")))
                .isInstanceOf(ClassScheduleConflictException.class);
    }

    @Test
    void pendingReviewFlowShouldAllowConfirmAndRejectTransitions() {
        Member monitor = saveMember("monitor-flow@example.com", "8301", MemberType.MONITOR);
        Member studentOne = saveMember("student-one@example.com", "8302", MemberType.STUDENT);
        Member studentTwo = saveMember("student-two@example.com", "8303", MemberType.STUDENT);
        Long classId = classScheduleService.createSession(monitor.getId(), List.of("ROLE_MONITOR"), request(LocalDate.of(2026, 7, 3), TimeSlot.MORNING)).id();

        Long firstEnrollmentId = classScheduleService.enroll(classId, studentOne.getId(), List.of("ROLE_STUDENT")).enrollmentId();
        Long secondEnrollmentId = classScheduleService.enroll(classId, studentTwo.getId(), List.of("ROLE_STUDENT")).enrollmentId();

        assertThat(classScheduleService.listPendingEnrollments(monitor.getId(), List.of("ROLE_MONITOR"))).hasSize(2);

        var confirmed = classScheduleService.confirmEnrollment(classId, firstEnrollmentId, monitor.getId(), List.of("ROLE_MONITOR"));
        var rejected = classScheduleService.rejectEnrollment(classId, secondEnrollmentId, monitor.getId(), List.of("ROLE_MONITOR"));

        assertThat(confirmed.status()).isEqualTo(ClassEnrollmentStatus.CONFIRMED.name());
        assertThat(rejected.status()).isEqualTo(ClassEnrollmentStatus.REJECTED.name());
        assertThat(classScheduleService.listPendingEnrollments(monitor.getId(), List.of("ROLE_MONITOR"))).isEmpty();
    }

    @Test
    void pendingReviewShouldBeScopedToOwningMonitorWhileAdminSeesEverything() {
        Member firstMonitor = saveMember("monitor-scope-a@example.com", "8304", MemberType.MONITOR);
        Member secondMonitor = saveMember("monitor-scope-b@example.com", "8305", MemberType.MONITOR);
        Member student = saveMember("student-scope@example.com", "8306", MemberType.STUDENT);
        Member admin = saveMember("admin-scope@example.com", "8307", MemberType.MONITOR);

        Long firstClassId = classScheduleService.createSession(
                firstMonitor.getId(),
                List.of("ROLE_MONITOR"),
                request(LocalDate.of(2026, 7, 3), TimeSlot.AFTERNOON)
        ).id();
        Long secondClassId = classScheduleService.createSession(
                secondMonitor.getId(),
                List.of("ROLE_MONITOR"),
                request(LocalDate.of(2026, 7, 4), TimeSlot.MORNING)
        ).id();

        classScheduleService.enroll(firstClassId, student.getId(), List.of("ROLE_STUDENT"));
        classScheduleService.enroll(secondClassId, student.getId(), List.of("ROLE_STUDENT"));

        assertThat(classScheduleService.listPendingEnrollments(firstMonitor.getId(), List.of("ROLE_MONITOR")))
                .extracting(review -> review.classSessionId())
                .containsExactly(firstClassId);
        assertThat(classScheduleService.listPendingEnrollments(secondMonitor.getId(), List.of("ROLE_MONITOR")))
                .extracting(review -> review.classSessionId())
                .containsExactly(secondClassId);
        assertThat(classScheduleService.listPendingEnrollments(admin.getId(), List.of("ROLE_ADMIN")))
                .extracting(review -> review.classSessionId())
                .containsExactly(firstClassId, secondClassId);
    }

    @Test
    void cancelSessionShouldNotifyConfirmedStudentsAndHidePendingOnStudentListing() {
        Member monitor = saveMember("monitor-cancel@example.com", "8401", MemberType.MONITOR);
        Member confirmedStudent = saveMember("confirmed@example.com", "8402", MemberType.STUDENT);
        Member pendingStudent = saveMember("pending@example.com", "8403", MemberType.STUDENT);
        Long classId = classScheduleService.createSession(monitor.getId(), List.of("ROLE_MONITOR"), request(LocalDate.of(2026, 7, 4), TimeSlot.MORNING)).id();

        Long confirmedEnrollmentId = classScheduleService.enroll(classId, confirmedStudent.getId(), List.of("ROLE_STUDENT")).enrollmentId();
        classScheduleService.confirmEnrollment(classId, confirmedEnrollmentId, monitor.getId(), List.of("ROLE_MONITOR"));
        classScheduleService.enroll(classId, pendingStudent.getId(), List.of("ROLE_STUDENT"));

        var cancelledSession = classScheduleService.cancelSession(
                classId,
                monitor.getId(),
                List.of("ROLE_MONITOR"),
                new CancelClassSessionRequest("Lluvia intensa")
        );

        assertThat(cancelledSession.status()).isEqualTo("CANCELLED");
        assertThat(cancelledSession.cancellationReason()).isEqualTo("Lluvia intensa");

        var confirmedStudentSessions = classScheduleService.listSessions(confirmedStudent.getId(), List.of("ROLE_STUDENT"));
        assertThat(confirmedStudentSessions).hasSize(1);
        assertThat(confirmedStudentSessions.getFirst().status()).isEqualTo("CANCELLED");
        assertThat(confirmedStudentSessions.getFirst().currentUserEnrollmentStatus()).isEqualTo(ClassEnrollmentStatus.CONFIRMED.name());
        assertThat(confirmedStudentSessions.getFirst().cancellationReason()).isEqualTo("Lluvia intensa");

        assertThat(classScheduleService.listSessions(pendingStudent.getId(), List.of("ROLE_STUDENT"))).isEmpty();
        assertThat(classScheduleService.listPendingEnrollments(monitor.getId(), List.of("ROLE_MONITOR"))).isEmpty();

        verify(classCancellationEmailSender).sendCancellationNotice(any(ClassCancellationEmailCommand.class));
    }

    @Test
    void cancelSessionShouldRejectOtherMonitorAndNotSendEmail() {
        Member ownerMonitor = saveMember("monitor-owner@example.com", "8501", MemberType.MONITOR);
        Member otherMonitor = saveMember("monitor-other@example.com", "8502", MemberType.MONITOR);
        Long classId = classScheduleService.createSession(ownerMonitor.getId(), List.of("ROLE_MONITOR"), request(LocalDate.of(2026, 7, 5), TimeSlot.AFTERNOON)).id();

        assertThatThrownBy(() -> classScheduleService.cancelSession(
                classId,
                otherMonitor.getId(),
                List.of("ROLE_MONITOR"),
                new CancelClassSessionRequest("No puedo asistir")
        )).isInstanceOf(ClassScheduleAccessDeniedException.class);

        verifyNoInteractions(classCancellationEmailSender);
    }

    @Test
    void enrollmentDecisionsShouldRejectOtherMonitorClasses() {
        Member ownerMonitor = saveMember("monitor-review-owner@example.com", "8503", MemberType.MONITOR);
        Member otherMonitor = saveMember("monitor-review-other@example.com", "8504", MemberType.MONITOR);
        Member student = saveMember("student-review-owner@example.com", "8505", MemberType.STUDENT);
        Long classId = classScheduleService.createSession(ownerMonitor.getId(), List.of("ROLE_MONITOR"), request(LocalDate.of(2026, 7, 5), TimeSlot.MORNING)).id();
        Long enrollmentId = classScheduleService.enroll(classId, student.getId(), List.of("ROLE_STUDENT")).enrollmentId();

        assertThatThrownBy(() -> classScheduleService.confirmEnrollment(
                classId,
                enrollmentId,
                otherMonitor.getId(),
                List.of("ROLE_MONITOR")
        )).isInstanceOf(ClassScheduleAccessDeniedException.class);
    }

    @Test
    void listSessionsShouldExposeStudentNamesOnlyToPrivilegedRoles() {
        Member monitor = saveMember("monitor-roster@example.com", "8601", MemberType.MONITOR);
        Member confirmedStudent = saveMember("confirmed-roster@example.com", "8602", MemberType.STUDENT);
        confirmedStudent.setFirstName("Carla");
        confirmedStudent.setLastName("Confirmada");
        confirmedStudent = memberRepository.saveAndFlush(confirmedStudent);
        Member pendingStudent = saveMember("pending-roster@example.com", "8603", MemberType.STUDENT);
        pendingStudent.setFirstName("Pablo");
        pendingStudent.setLastName("Pendiente");
        pendingStudent = memberRepository.saveAndFlush(pendingStudent);

        Long classId = classScheduleService.createSession(monitor.getId(), List.of("ROLE_MONITOR"), request(LocalDate.of(2026, 7, 6), TimeSlot.MORNING)).id();
        Long confirmedEnrollmentId = classScheduleService.enroll(classId, confirmedStudent.getId(), List.of("ROLE_STUDENT")).enrollmentId();
        classScheduleService.confirmEnrollment(classId, confirmedEnrollmentId, monitor.getId(), List.of("ROLE_MONITOR"));
        classScheduleService.enroll(classId, pendingStudent.getId(), List.of("ROLE_STUDENT"));

        var monitorSessions = classScheduleService.listSessions(monitor.getId(), List.of("ROLE_MONITOR"));

        assertThat(monitorSessions).hasSize(1);
        assertThat(monitorSessions.getFirst().studentEnrollments())
                .extracting(enrollment -> enrollment.studentName() + ":" + enrollment.status())
                .containsExactly("Carla Confirmada:CONFIRMED", "Pablo Pendiente:REQUESTED");

        var studentSessions = classScheduleService.listSessions(confirmedStudent.getId(), List.of("ROLE_STUDENT"));

        assertThat(studentSessions).hasSize(1);
        assertThat(studentSessions.getFirst().studentEnrollments()).isEmpty();
    }

    @Test
    void listSessionsShouldBeScopedToOwningMonitorWhileAdminSeesAllClasses() {
        Member firstMonitor = saveMember("monitor-list-a@example.com", "8604", MemberType.MONITOR);
        Member secondMonitor = saveMember("monitor-list-b@example.com", "8605", MemberType.MONITOR);
        Member student = saveMember("student-list@example.com", "8606", MemberType.STUDENT);
        Member admin = saveMember("admin-list@example.com", "8607", MemberType.MONITOR);

        Long firstClassId = classScheduleService.createSession(
                firstMonitor.getId(),
                List.of("ROLE_MONITOR"),
                request(LocalDate.of(2026, 7, 7), TimeSlot.MORNING)
        ).id();
        Long secondClassId = classScheduleService.createSession(
                secondMonitor.getId(),
                List.of("ROLE_MONITOR"),
                request(LocalDate.of(2026, 7, 7), TimeSlot.AFTERNOON)
        ).id();

        classScheduleService.enroll(firstClassId, student.getId(), List.of("ROLE_STUDENT"));
        classScheduleService.enroll(secondClassId, student.getId(), List.of("ROLE_STUDENT"));

        assertThat(classScheduleService.listSessions(firstMonitor.getId(), List.of("ROLE_MONITOR")))
                .extracting(session -> session.id())
                .containsExactly(firstClassId);
        assertThat(classScheduleService.listSessions(secondMonitor.getId(), List.of("ROLE_MONITOR")))
                .extracting(session -> session.id())
                .containsExactly(secondClassId);
        assertThat(classScheduleService.listSessions(admin.getId(), List.of("ROLE_ADMIN")))
                .extracting(session -> session.id())
                .containsExactly(firstClassId, secondClassId);
    }

    private CreateClassSessionRequest request(LocalDate date, TimeSlot timeSlot) {
        return new CreateClassSessionRequest(date, timeSlot, BowType.RECURVE, BowCategory.OLYMPIC, "Integration class");
    }

    private Member saveMember(String email, String dni, MemberType memberType) {
        Member member = new Member();
        member.setFirstName("Test");
        member.setLastName(memberType.name());
        member.setEmail(email);
        member.setPasswordHash("pw-hash");
        member.setPhone("123456789");
        member.setDni(dni);
        member.setBirthDate(LocalDate.of(1990, 1, 1));
        member.setMemberType(memberType);
        member.setAccountStatus(AccountStatus.ACTIVE);
        member.setLicenseNumber("LIC-" + dni);
        member.setLicenseExpiryDate(LocalDate.of(2030, 1, 1));
        member.addRole(roleFor(memberType));
        return memberRepository.saveAndFlush(member);
    }

    private Member saveAdminMember(String email, String dni) {
        Member member = saveMember(email, dni, MemberType.MONITOR);
        member.addRole(roleForCode(RoleCode.ROLE_ADMIN));
        return memberRepository.saveAndFlush(member);
    }

    private Role roleFor(MemberType memberType) {
        return switch (memberType) {
            case MONITOR -> roleForCode(RoleCode.ROLE_MONITOR);
            case STUDENT -> roleForCode(RoleCode.ROLE_STUDENT);
            default -> roleForCode(RoleCode.ROLE_STUDENT);
        };
    }

    private Role roleForCode(RoleCode code) {
        return roleRepository.findByCode(code)
                .orElseThrow(() -> new IllegalStateException("Missing seeded role " + code));
    }
}
