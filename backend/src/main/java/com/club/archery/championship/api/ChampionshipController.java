package com.club.archery.championship.api;

import com.club.archery.championship.api.dto.ChampionshipDetailResponse;
import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeRequest;
import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeResponse;
import com.club.archery.championship.api.dto.ChampionshipResultResponse;
import com.club.archery.championship.api.dto.ChampionshipSummaryResponse;
import com.club.archery.championship.application.ChampionshipService;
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
@RequestMapping("/api/v1/championships")
public class ChampionshipController {

    private final ChampionshipService championshipService;

    public ChampionshipController(ChampionshipService championshipService) {
        this.championshipService = championshipService;
    }

    @GetMapping
    public List<ChampionshipSummaryResponse> listChampionships(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean active
    ) {
        return championshipService.listChampionships(q, active);
    }

    @GetMapping("/{id}")
    public ChampionshipDetailResponse getChampionship(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return championshipService.getChampionship(id, principal.memberId());
    }

    @PostMapping("/{id}/participation-notices")
    public ChampionshipParticipationNoticeResponse createParticipationNotice(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal,
            @Valid @RequestBody ChampionshipParticipationNoticeRequest request
    ) {
        return championshipService.createParticipationNotice(id, principal.memberId(), request);
    }

    @GetMapping("/results")
    public List<ChampionshipResultResponse> listResults(
            @RequestParam(required = false) Long championshipId,
            @RequestParam(required = false) Long memberId
    ) {
        return championshipService.listResults(championshipId, memberId);
    }
}
