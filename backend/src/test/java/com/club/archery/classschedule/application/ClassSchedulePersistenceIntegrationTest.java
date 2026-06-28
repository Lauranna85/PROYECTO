package com.club.archery.classschedule.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.club.archery.classschedule.api.dto.CreateClassSessionRequest;
import com.club.archery.classschedule.domain.ClassEnrollmentStatus;
import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.classschedule.infrastructure.ClassEnrollmentRepository;
import com.club.archery.classschedule.infrastructure.ClassSessionRepository;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.infrastructure.MemberRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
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

    @BeforeEach
    void setUp() {
        classEnrollmentRepository.deleteAllInBatch();
        classSessionRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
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
        return memberRepository.saveAndFlush(member);
    }
}
