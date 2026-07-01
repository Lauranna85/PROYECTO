package com.club.archery.member.api;

import com.club.archery.member.api.dto.AdminMemberActionResponse;
import com.club.archery.member.api.dto.AdminMemberDirectorySummaryResponse;
import com.club.archery.member.api.dto.AdminUpdateMemberRequest;
import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.application.MemberService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/members")
public class AdminMemberController {

    private final MemberService memberService;

    public AdminMemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/summary")
    public AdminMemberDirectorySummaryResponse getDirectorySummary() {
        return memberService.getAdminMemberDirectorySummary();
    }

    @PutMapping("/{memberId}")
    public MemberProfileResponse updateMember(
            @PathVariable Long memberId,
            @Valid @RequestBody AdminUpdateMemberRequest request
    ) {
        return memberService.updateMemberAsAdmin(memberId, request);
    }

    @DeleteMapping("/{memberId}")
    public AdminMemberActionResponse deleteMember(
            @PathVariable Long memberId,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal authenticatedMember
    ) {
        return memberService.disableMemberAsAdmin(memberId, authenticatedMember.memberId());
    }
}
