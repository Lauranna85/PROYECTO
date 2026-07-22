package com.club.archery.fata.api;

import com.club.archery.fata.api.dto.FataAthleteSearchResponse;
import com.club.archery.fata.api.dto.FataLatestRankingResponse;
import com.club.archery.fata.api.dto.FataSourceSummaryResponse;
import com.club.archery.fata.application.FataQueryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/fata")
public class FataController {

    private final FataQueryService fataQueryService;

    public FataController(FataQueryService fataQueryService) {
        this.fataQueryService = fataQueryService;
    }

    @GetMapping("/sources")
    public List<FataSourceSummaryResponse> listSources() {
        return fataQueryService.listSources();
    }

    @GetMapping("/rankings/{sourceCode}/latest")
    public FataLatestRankingResponse getLatestRanking(@PathVariable String sourceCode) {
        return fataQueryService.getLatestRanking(sourceCode);
    }

    @GetMapping("/rankings/search")
    public FataAthleteSearchResponse searchLatestRankingByAthlete(
            @RequestParam String sourceCode,
            @RequestParam("q") String athleteQuery
    ) {
        return fataQueryService.searchLatestRankingByAthlete(sourceCode, athleteQuery);
    }
}
