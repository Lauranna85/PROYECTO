package com.club.archery.palmares.api;

import com.club.archery.palmares.api.dto.AdminPalmaresResponse;
import com.club.archery.palmares.api.dto.CreatePalmaresRequest;
import com.club.archery.palmares.api.dto.UpsertPalmaresResultRequest;
import com.club.archery.palmares.api.dto.PalmaresResultResponse;
import com.club.archery.palmares.application.PalmaresService;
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
@RequestMapping("/api/v1/admin/palmares")
public class AdminPalmaresController {

    private final PalmaresService championshipService;

    public AdminPalmaresController(PalmaresService championshipService) {
        this.championshipService = championshipService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminPalmaresResponse createChampionship(@Valid @RequestBody CreatePalmaresRequest request) {
        return championshipService.createChampionship(request);
    }

    @PutMapping("/{championshipId}/results/{memberId}")
    public PalmaresResultResponse upsertResult(
            @PathVariable Long championshipId,
            @PathVariable Long memberId,
            @Valid @RequestBody UpsertPalmaresResultRequest request
    ) {
        return championshipService.upsertResult(championshipId, memberId, request);
    }
}
