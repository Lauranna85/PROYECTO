package com.club.archery.palmares.api;

import com.club.archery.palmares.api.dto.PalmaresDetailResponse;
import com.club.archery.palmares.api.dto.PalmaresParticipationNoticeRequest;
import com.club.archery.palmares.api.dto.PalmaresParticipationNoticeResponse;
import com.club.archery.palmares.api.dto.PalmaresResultResponse;
import com.club.archery.palmares.api.dto.PalmaresSummaryResponse;
import com.club.archery.palmares.application.PalmaresService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/palmares")
public class PalmaresController {

    private final PalmaresService championshipService;

    public PalmaresController(PalmaresService championshipService) {
        this.championshipService = championshipService;
    }

    @GetMapping
    public List<PalmaresSummaryResponse> listChampionships(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean active
    ) {
        return championshipService.listChampionships(q, active);
    }

    @GetMapping("/{id}")
    public PalmaresDetailResponse getChampionship(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return championshipService.getChampionship(id, principal.memberId());
    }

    @PostMapping("/{id}/participation-notices")
    public PalmaresParticipationNoticeResponse createParticipationNotice(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal,
            @Valid @RequestBody PalmaresParticipationNoticeRequest request
    ) {
        return championshipService.createParticipationNotice(id, principal.memberId(), request);
    }

    @GetMapping("/results")
    public List<PalmaresResultResponse> listResults(
            @RequestParam(required = false) Long championshipId,
            @RequestParam(required = false) Long memberId
    ) {
        return championshipService.listResults(championshipId, memberId);
    }
}
