package com.club.archery.member.api;

import com.club.archery.member.api.dto.MemberRequestDecisionResponse;
import com.club.archery.member.api.dto.PendingMemberRequestResponse;
import com.club.archery.member.application.MemberService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/member-requests")
public class AdminMemberRequestController {

    private final MemberService memberService;

    public AdminMemberRequestController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/pending")
    public List<PendingMemberRequestResponse> listPendingMemberRequests() {
        return memberService.getPendingMemberRequests();
    }

    @PostMapping("/{memberId}/approve")
    public MemberRequestDecisionResponse approveMemberRequest(@PathVariable Long memberId) {
        return memberService.approveMemberRequest(memberId);
    }

    @PostMapping("/{memberId}/reject")
    public MemberRequestDecisionResponse rejectMemberRequest(@PathVariable Long memberId) {
        return memberService.rejectMemberRequest(memberId);
    }
}
