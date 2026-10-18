package com.club.archery.member.application;

import com.club.archery.member.api.dto.MemberRequestDecisionResponse;
import com.club.archery.member.api.dto.AdminMemberDirectorySummaryResponse;
import com.club.archery.member.api.dto.AdminMemberActionResponse;
import com.club.archery.member.api.dto.AdminUpdateMemberRequest;
import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.api.dto.MemberDirectoryPageResponse;
import com.club.archery.member.api.dto.UpdateCurrentMemberProfileRequest;
import com.club.archery.member.api.dto.PendingMemberRequestResponse;
import java.util.List;

public interface MemberService {

    MemberProfileResponse getCurrentMember(Long memberId);

    MemberDirectoryPageResponse listMembers(String query, int page);

    MemberProfileResponse updateCurrentMember(Long memberId, UpdateCurrentMemberProfileRequest request);

    MemberProfileResponse updateMemberAsAdmin(Long memberId, AdminUpdateMemberRequest request);

    AdminMemberActionResponse disableMemberAsAdmin(Long memberId, Long actingAdminId);

    MemberProfileResponse getMemberById(Long memberId);

    AdminMemberDirectorySummaryResponse getAdminMemberDirectorySummary();

    List<PendingMemberRequestResponse> getPendingMemberRequests();

    MemberRequestDecisionResponse approveMemberRequest(Long memberId);

    MemberRequestDecisionResponse rejectMemberRequest(Long memberId);
}
