package com.club.archery.classschedule.application;

import com.club.archery.classschedule.api.dto.ClassSessionSummaryResponse;
import com.club.archery.classschedule.api.dto.AdminClassDeletionResponse;
import com.club.archery.classschedule.api.dto.AdminClassSessionSummaryResponse;
import com.club.archery.classschedule.api.dto.ClassEnrollmentReviewResponse;
import com.club.archery.classschedule.api.dto.ClassEnrollmentResponse;
import com.club.archery.classschedule.api.dto.CancelClassSessionRequest;
import com.club.archery.classschedule.api.dto.CreateClassSessionRequest;
import java.time.LocalDate;
import java.util.List;

public interface ClassScheduleService {

    List<ClassSessionSummaryResponse> listSessions(Long memberId, List<String> authorities);

    ClassSessionSummaryResponse createSession(Long actorMemberId, List<String> authorities, CreateClassSessionRequest request);

    ClassEnrollmentResponse enroll(Long classSessionId, Long studentMemberId, List<String> authorities);

    List<ClassEnrollmentReviewResponse> listPendingEnrollments(Long actorMemberId, List<String> authorities);

    ClassEnrollmentResponse confirmEnrollment(Long classSessionId, Long enrollmentId, Long actorMemberId, List<String> authorities);

    ClassEnrollmentResponse rejectEnrollment(Long classSessionId, Long enrollmentId, Long actorMemberId, List<String> authorities);

    ClassSessionSummaryResponse cancelSession(Long classSessionId, Long actorMemberId, List<String> authorities, CancelClassSessionRequest request);

    List<AdminClassSessionSummaryResponse> listAdminMonitorSessionsByDate(LocalDate classDate, List<String> authorities);

    AdminClassDeletionResponse hardDeleteSessionAsAdmin(Long classSessionId, List<String> authorities);
}
