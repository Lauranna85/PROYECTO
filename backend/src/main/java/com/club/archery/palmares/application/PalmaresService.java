package com.club.archery.palmares.application;

import com.club.archery.palmares.api.dto.AdminPalmaresResponse;
import com.club.archery.palmares.api.dto.PalmaresDetailResponse;
import com.club.archery.palmares.api.dto.PalmaresParticipationNoticeRequest;
import com.club.archery.palmares.api.dto.PalmaresParticipationNoticeResponse;
import com.club.archery.palmares.api.dto.PalmaresResultResponse;
import com.club.archery.palmares.api.dto.PalmaresSummaryResponse;
import com.club.archery.palmares.api.dto.CreatePalmaresRequest;
import com.club.archery.palmares.api.dto.UpsertPalmaresResultRequest;
import java.util.List;

public interface PalmaresService {

    AdminPalmaresResponse createChampionship(CreatePalmaresRequest request);

    List<PalmaresSummaryResponse> listChampionships(String search, Boolean active);

    PalmaresDetailResponse getChampionship(Long championshipId, Long currentMemberId);

    PalmaresParticipationNoticeResponse createParticipationNotice(
            Long championshipId,
            Long memberId,
            PalmaresParticipationNoticeRequest request
    );

    List<PalmaresResultResponse> listResults(Long championshipId, Long memberId);

    PalmaresResultResponse upsertResult(Long championshipId, Long memberId, UpsertPalmaresResultRequest request);
}
