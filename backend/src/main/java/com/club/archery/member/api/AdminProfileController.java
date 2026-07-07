package com.club.archery.member.api;

import com.club.archery.member.api.dto.AdminContactChangeConfirmRequest;
import com.club.archery.member.api.dto.AdminContactChangeConfirmResponse;
import com.club.archery.member.api.dto.AdminContactChangeRequest;
import com.club.archery.member.api.dto.AdminContactChangeRequestResponse;
import com.club.archery.member.application.AdminContactChangeService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/profile/contact-change")
public class AdminProfileController {

    private final AdminContactChangeService adminContactChangeService;

    public AdminProfileController(AdminContactChangeService adminContactChangeService) {
        this.adminContactChangeService = adminContactChangeService;
    }

    @PostMapping("/request")
    public AdminContactChangeRequestResponse requestContactChange(
            @AuthenticationPrincipal AuthenticatedMemberPrincipal authenticatedMember,
            @Valid @RequestBody AdminContactChangeRequest request
    ) {
        return adminContactChangeService.requestContactChange(authenticatedMember.memberId(), request);
    }

    @PostMapping("/confirm")
    public AdminContactChangeConfirmResponse confirmContactChange(
            @AuthenticationPrincipal AuthenticatedMemberPrincipal authenticatedMember,
            @Valid @RequestBody AdminContactChangeConfirmRequest request
    ) {
        return adminContactChangeService.confirmContactChange(authenticatedMember.memberId(), request);
    }
}
