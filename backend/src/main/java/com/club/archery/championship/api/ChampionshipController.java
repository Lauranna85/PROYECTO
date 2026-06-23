package com.club.archery.championship.api;

import com.club.archery.championship.api.dto.ChampionshipSummaryResponse;
import com.club.archery.championship.application.ChampionshipService;
import com.club.archery.common.api.ApiMessageResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/championships")
public class ChampionshipController {

    private final ChampionshipService championshipService;

    public ChampionshipController(ChampionshipService championshipService) {
        this.championshipService = championshipService;
    }

    @GetMapping
    public List<ChampionshipSummaryResponse> listChampionships() {
        return championshipService.listChampionships();
    }

    @GetMapping("/{id}")
    public ApiMessageResponse getChampionship(@PathVariable Long id) {
        return new ApiMessageResponse("Bootstrap championship detail endpoint is ready for implementation for championship " + id + ".");
    }

    @PostMapping("/{id}/participation-notices")
    public ApiMessageResponse createParticipationNotice(@PathVariable Long id) {
        return new ApiMessageResponse("Bootstrap participation notice endpoint is ready for implementation for championship " + id + ".");
    }

    @GetMapping("/results")
    public ApiMessageResponse listResults() {
        return new ApiMessageResponse("Bootstrap championship results endpoint is ready for implementation.");
    }
}
