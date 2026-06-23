package com.club.archery.classschedule.api;

import com.club.archery.classschedule.api.dto.ClassSessionSummaryResponse;
import com.club.archery.classschedule.application.ClassScheduleService;
import com.club.archery.common.api.ApiMessageResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/classes")
public class ClassScheduleController {

    private final ClassScheduleService classScheduleService;

    public ClassScheduleController(ClassScheduleService classScheduleService) {
        this.classScheduleService = classScheduleService;
    }

    @GetMapping
    public List<ClassSessionSummaryResponse> listSessions() {
        return classScheduleService.listSessions();
    }

    @PostMapping
    public ApiMessageResponse createSession() {
        return new ApiMessageResponse("Bootstrap class creation endpoint is ready for implementation.");
    }

    @PostMapping("/{id}/enrollments")
    public ApiMessageResponse enroll(@PathVariable Long id) {
        return new ApiMessageResponse("Bootstrap enrollment endpoint is ready for implementation for class " + id + ".");
    }

    @PostMapping("/{id}/enrollments/{enrollmentId}/confirm")
    public ApiMessageResponse confirmEnrollment(@PathVariable Long id, @PathVariable Long enrollmentId) {
        return new ApiMessageResponse("Bootstrap confirm enrollment endpoint is ready for implementation for class " + id + ", enrollment " + enrollmentId + ".");
    }

    @PostMapping("/{id}/enrollments/{enrollmentId}/reject")
    public ApiMessageResponse rejectEnrollment(@PathVariable Long id, @PathVariable Long enrollmentId) {
        return new ApiMessageResponse("Bootstrap reject enrollment endpoint is ready for implementation for class " + id + ", enrollment " + enrollmentId + ".");
    }
}
