package com.club.archery.classschedule.api;

import com.club.archery.classschedule.api.dto.AdminClassDeletionResponse;
import com.club.archery.classschedule.api.dto.AdminClassSessionSummaryResponse;
import com.club.archery.classschedule.application.ClassScheduleService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/classes")
public class AdminClassScheduleController {

    private final ClassScheduleService classScheduleService;

    public AdminClassScheduleController(ClassScheduleService classScheduleService) {
        this.classScheduleService = classScheduleService;
    }

    @GetMapping
    public List<AdminClassSessionSummaryResponse> listMonitorSessionsByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return classScheduleService.listAdminMonitorSessionsByDate(date, authoritiesOf(principal));
    }

    @DeleteMapping("/{id}")
    public AdminClassDeletionResponse hardDeleteSession(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return classScheduleService.hardDeleteSessionAsAdmin(id, authoritiesOf(principal));
    }

    private List<String> authoritiesOf(AuthenticatedMemberPrincipal principal) {
        return principal.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .toList();
    }
}
