package com.club.archery.championship.application;

import com.club.archery.championship.api.dto.ChampionshipSummaryResponse;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BootstrapChampionshipService implements ChampionshipService {

    @Override
    public List<ChampionshipSummaryResponse> listChampionships() {
        return List.of();
    }
}
