package com.club.archery.member.application;

import com.club.archery.member.api.dto.MemberRequestDecisionResponse;
import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.api.dto.UpdateCurrentMemberProfileRequest;
import com.club.archery.member.api.dto.PendingMemberRequestResponse;
import java.util.List;

public interface MemberService {

    MemberProfileResponse getCurrentMember(Long memberId);

    List<MemberProfileResponse> listMembers(String query);

    MemberProfileResponse updateCurrentMember(Long memberId, UpdateCurrentMemberProfileRequest request);

    MemberProfileResponse getMemberById(Long memberId);

    List<PendingMemberRequestResponse> getPendingMemberRequests();

    MemberRequestDecisionResponse approveMemberRequest(Long memberId);

    MemberRequestDecisionResponse rejectMemberRequest(Long memberId);
}
