package com.club.archery.championship.application;

import com.club.archery.championship.api.dto.ChampionshipSummaryResponse;
import java.util.List;

public interface ChampionshipService {

    List<ChampionshipSummaryResponse> listChampionships();
}
