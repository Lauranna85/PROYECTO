package com.club.archery.member.api;

import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.api.dto.MemberDirectoryPageResponse;
import com.club.archery.member.api.dto.UpdateCurrentMemberProfileRequest;
import com.club.archery.member.application.MemberService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

@RestController
@Validated
@RequestMapping("/api/v1/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/me")
    public MemberProfileResponse getCurrentMember(@AuthenticationPrincipal AuthenticatedMemberPrincipal authenticatedMember) {
        return memberService.getCurrentMember(authenticatedMember.memberId());
    }

    @GetMapping
    public MemberDirectoryPageResponse listMembers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") @jakarta.validation.constraints.Min(0) int page
    ) {
        return memberService.listMembers(q, page);
    }

    @PutMapping("/me")
    public MemberProfileResponse updateCurrentMember(
            @AuthenticationPrincipal AuthenticatedMemberPrincipal authenticatedMember,
            @Valid @RequestBody UpdateCurrentMemberProfileRequest request
    ) {
        return memberService.updateCurrentMember(authenticatedMember.memberId(), request);
    }

    @GetMapping("/{id}")
    public MemberProfileResponse getMemberById(@PathVariable Long id) {
        return memberService.getMemberById(id);
    }
}
