package com.club.archery.championship.application;

import com.club.archery.championship.api.dto.AdminChampionshipResponse;
import com.club.archery.championship.api.dto.ChampionshipDetailResponse;
import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeRequest;
import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeResponse;
import com.club.archery.championship.api.dto.ChampionshipResultResponse;
import com.club.archery.championship.api.dto.ChampionshipSummaryResponse;
import com.club.archery.championship.api.dto.CreateChampionshipRequest;
import com.club.archery.championship.api.dto.UpsertChampionshipResultRequest;
import java.util.List;

public interface ChampionshipService {

    AdminChampionshipResponse createChampionship(CreateChampionshipRequest request);

    List<ChampionshipSummaryResponse> listChampionships(String search, Boolean active);

    ChampionshipDetailResponse getChampionship(Long championshipId, Long currentMemberId);

    ChampionshipParticipationNoticeResponse createParticipationNotice(
            Long championshipId,
            Long memberId,
            ChampionshipParticipationNoticeRequest request
    );

    List<ChampionshipResultResponse> listResults(Long championshipId, Long memberId);

    ChampionshipResultResponse upsertResult(Long championshipId, Long memberId, UpsertChampionshipResultRequest request);
}
