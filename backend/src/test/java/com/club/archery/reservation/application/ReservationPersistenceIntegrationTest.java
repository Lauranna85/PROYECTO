package com.club.archery.reservation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.member.domain.AccountStatus;
import com.club.archery.member.domain.Member;
import com.club.archery.member.domain.MemberType;
import com.club.archery.member.infrastructure.MemberRepository;
import com.club.archery.reservation.api.dto.CreateReservationRequest;
import com.club.archery.reservation.api.dto.ReservationResponse;
import com.club.archery.reservation.domain.Target;
import com.club.archery.reservation.domain.TargetReservationStatus;
import com.club.archery.reservation.infrastructure.TargetRepository;
import com.club.archery.reservation.infrastructure.TargetReservationRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.annotation.Import;

@DataJpaTest
@ActiveProfiles("integration")
@Import(ReservationServiceImpl.class)
class ReservationPersistenceIntegrationTest {

    private static final Set<TargetReservationStatus> ACTIVE_STATUSES = Set.of(
            TargetReservationStatus.PENDING,
            TargetReservationStatus.APPROVED
    );

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private TargetRepository targetRepository;

    @Autowired
    private TargetReservationRepository targetReservationRepository;

    @Autowired
    private MemberRepository memberRepository;

    @BeforeEach
    void setUp() {
        targetReservationRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
    }

    @Test
    void activeReservationShouldBlockSecondReservationForSameTargetDateAndSlot() {
        Member firstMonitor = saveMember("monitor-a@example.com", "1001", MemberType.MONITOR);
        Member secondMonitor = saveMember("monitor-b@example.com", "1002", MemberType.MONITOR);
        Long targetId = activeTarget("TARGET-1").getId();
        CreateReservationRequest request = new CreateReservationRequest(
                targetId,
                LocalDate.of(2026, 6, 24),
                TimeSlot.MORNING,
                "Direct monitor reservation"
        );

        ReservationResponse created = reservationService.createReservation(
                firstMonitor.getId(),
                List.of("ROLE_MONITOR"),
                request
        );

        assertThat(created.status()).isEqualTo("APPROVED");

        assertThatThrownBy(() -> reservationService.createReservation(
                secondMonitor.getId(),
                List.of("ROLE_MONITOR"),
                request
        )).isInstanceOf(TargetReservationConflictException.class)
                .hasMessageContaining("turno mañana");

        assertThat(targetReservationRepository.findAll()).hasSize(1);
    }

    @Test
    void rejectedReservationShouldReleaseSameSlotForRecreation() {
        Member student = saveMember("student-reject@example.com", "2001", MemberType.STUDENT);
        Member monitor = saveMember("reviewer-reject@example.com", "2002", MemberType.MONITOR);
        Long targetId = activeTarget("TARGET-1").getId();
        CreateReservationRequest request = new CreateReservationRequest(
                targetId,
                LocalDate.of(2026, 6, 24),
                TimeSlot.MORNING,
                "Student attempt"
        );

        ReservationResponse firstReservation = reservationService.createReservation(
                student.getId(),
                List.of("ROLE_STUDENT"),
                request
        );

        reservationService.rejectReservation(firstReservation.reservationId(), monitor.getId(), List.of("ROLE_MONITOR"));

        ReservationResponse recreated = reservationService.createReservation(
                student.getId(),
                List.of("ROLE_STUDENT"),
                request
        );

        assertThat(recreated.reservationId()).isNotEqualTo(firstReservation.reservationId());
        assertThat(recreated.status()).isEqualTo("PENDING");
        assertThat(activeWeeklyReservations(student.getId(), LocalDate.of(2026, 6, 24))).isEqualTo(1L);
    }

    @Test
    void cancelledReservationShouldReleaseSameSlotForRecreation() {
        Member student = saveMember("student-cancel@example.com", "3001", MemberType.STUDENT);
        Long targetId = activeTarget("TARGET-1").getId();
        CreateReservationRequest request = new CreateReservationRequest(
                targetId,
                LocalDate.of(2026, 6, 24),
                TimeSlot.AFTERNOON,
                "Student attempt"
        );

        ReservationResponse firstReservation = reservationService.createReservation(
                student.getId(),
                List.of("ROLE_STUDENT"),
                request
        );

        reservationService.cancelReservation(firstReservation.reservationId(), student.getId(), List.of("ROLE_STUDENT"));

        ReservationResponse recreated = reservationService.createReservation(
                student.getId(),
                List.of("ROLE_STUDENT"),
                request
        );

        assertThat(recreated.reservationId()).isNotEqualTo(firstReservation.reservationId());
        assertThat(recreated.status()).isEqualTo("PENDING");
        assertThat(activeWeeklyReservations(student.getId(), LocalDate.of(2026, 6, 24))).isEqualTo(1L);
    }

    @Test
    void weeklyQuotaShouldCountOnlyActiveReservations() {
        Member student = saveMember("student-weekly@example.com", "4001", MemberType.STUDENT);
        Member monitor = saveMember("reviewer-weekly@example.com", "4002", MemberType.MONITOR);
        Target target1 = activeTarget("TARGET-1");
        Target target2 = activeTarget("TARGET-2");
        LocalDate monday = LocalDate.of(2026, 6, 22);

        ReservationResponse rejectedReservation = reservationService.createReservation(
                student.getId(),
                List.of("ROLE_STUDENT"),
                new CreateReservationRequest(target1.getId(), monday, TimeSlot.MORNING, "First weekly attempt")
        );
        assertThat(activeWeeklyReservations(student.getId(), monday)).isEqualTo(1L);

        reservationService.rejectReservation(rejectedReservation.reservationId(), monitor.getId(), List.of("ROLE_MONITOR"));
        assertThat(activeWeeklyReservations(student.getId(), monday)).isZero();

        ReservationResponse cancelledReservation = reservationService.createReservation(
                student.getId(),
                List.of("ROLE_STUDENT"),
                new CreateReservationRequest(target2.getId(), monday.plusDays(1), TimeSlot.MORNING, "Second weekly attempt")
        );
        assertThat(activeWeeklyReservations(student.getId(), monday)).isEqualTo(1L);

        reservationService.cancelReservation(cancelledReservation.reservationId(), student.getId(), List.of("ROLE_STUDENT"));
        assertThat(activeWeeklyReservations(student.getId(), monday)).isZero();

        reservationService.createReservation(
                student.getId(),
                List.of("ROLE_STUDENT"),
                new CreateReservationRequest(target1.getId(), monday.plusDays(2), TimeSlot.AFTERNOON, "Third weekly attempt")
        );
        assertThat(activeWeeklyReservations(student.getId(), monday)).isEqualTo(1L);

        assertThatThrownBy(() -> reservationService.createReservation(
                student.getId(),
                List.of("ROLE_STUDENT"),
                new CreateReservationRequest(target2.getId(), monday.plusDays(4), TimeSlot.AFTERNOON, "Should exceed quota")
        )).isInstanceOf(WeeklyReservationLimitExceededException.class);
    }

    private long activeWeeklyReservations(Long memberId, LocalDate anyDateInWeek) {
        LocalDate weekStart = anyDateInWeek.minusDays(anyDateInWeek.getDayOfWeek().getValue() - 1L);
        LocalDate weekEnd = weekStart.plusDays(6);
        return targetReservationRepository.countByMemberIdAndReservationDateBetweenAndStatusIn(
                memberId,
                weekStart,
                weekEnd,
                ACTIVE_STATUSES
        );
    }

    private Target activeTarget(String code) {
        return targetRepository.findByCode(code)
                .filter(Target::isActive)
                .orElseThrow(() -> new IllegalStateException("Expected active target " + code));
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
