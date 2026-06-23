package com.club.archery.championship.api;

import com.club.archery.championship.api.dto.AdminChampionshipResponse;
import com.club.archery.championship.api.dto.CreateChampionshipRequest;
import com.club.archery.championship.api.dto.UpsertChampionshipResultRequest;
import com.club.archery.championship.api.dto.ChampionshipResultResponse;
import com.club.archery.championship.application.ChampionshipService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/championships")
public class AdminChampionshipController {

    private final ChampionshipService championshipService;

    public AdminChampionshipController(ChampionshipService championshipService) {
        this.championshipService = championshipService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminChampionshipResponse createChampionship(@Valid @RequestBody CreateChampionshipRequest request) {
        return championshipService.createChampionship(request);
    }

    @PutMapping("/{championshipId}/results/{memberId}")
    public ChampionshipResultResponse upsertResult(
            @PathVariable Long championshipId,
            @PathVariable Long memberId,
            @Valid @RequestBody UpsertChampionshipResultRequest request
    ) {
        return championshipService.upsertResult(championshipId, memberId, request);
    }
}
