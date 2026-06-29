package com.club.archery.classschedule.api;

import com.club.archery.classschedule.api.dto.ClassEnrollmentResponse;
import com.club.archery.classschedule.api.dto.ClassEnrollmentReviewResponse;
import com.club.archery.classschedule.api.dto.CancelClassSessionRequest;
import com.club.archery.classschedule.api.dto.ClassSessionSummaryResponse;
import com.club.archery.classschedule.api.dto.CreateClassSessionRequest;
import com.club.archery.classschedule.application.ClassScheduleService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/v1/classes")
public class ClassScheduleController {

    private final ClassScheduleService classScheduleService;

    public ClassScheduleController(ClassScheduleService classScheduleService) {
        this.classScheduleService = classScheduleService;
    }

    @GetMapping
    public List<ClassSessionSummaryResponse> listSessions(@AuthenticationPrincipal AuthenticatedMemberPrincipal principal) {
        return classScheduleService.listSessions(principal.memberId(), authoritiesOf(principal));
    }

    @PostMapping
    public ClassSessionSummaryResponse createSession(
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal,
            @Valid @RequestBody CreateClassSessionRequest request
    ) {
        return classScheduleService.createSession(principal.memberId(), authoritiesOf(principal), request);
    }

    @GetMapping("/pending-enrollments")
    public List<ClassEnrollmentReviewResponse> listPendingEnrollments(
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return classScheduleService.listPendingEnrollments(principal.memberId(), authoritiesOf(principal));
    }

    @PostMapping("/{id}/enrollments")
    public ClassEnrollmentResponse enroll(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return classScheduleService.enroll(id, principal.memberId(), authoritiesOf(principal));
    }

    @PostMapping("/{id}/enrollments/{enrollmentId}/confirm")
    public ClassEnrollmentResponse confirmEnrollment(
            @PathVariable Long id,
            @PathVariable Long enrollmentId,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return classScheduleService.confirmEnrollment(id, enrollmentId, principal.memberId(), authoritiesOf(principal));
    }

    @PostMapping("/{id}/enrollments/{enrollmentId}/reject")
    public ClassEnrollmentResponse rejectEnrollment(
            @PathVariable Long id,
            @PathVariable Long enrollmentId,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return classScheduleService.rejectEnrollment(id, enrollmentId, principal.memberId(), authoritiesOf(principal));
    }

    @PostMapping("/{id}/cancel")
    public ClassSessionSummaryResponse cancelSession(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal,
            @Valid @RequestBody CancelClassSessionRequest request
    ) {
        return classScheduleService.cancelSession(id, principal.memberId(), authoritiesOf(principal), request);
    }

    private List<String> authoritiesOf(AuthenticatedMemberPrincipal principal) {
        return principal.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .toList();
    }
}
