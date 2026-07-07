package com.club.archery.fata.application;

import com.club.archery.fata.api.dto.FataLatestRankingResponse;
import com.club.archery.fata.api.dto.FataRankingEntryResponse;
import com.club.archery.fata.api.dto.FataRankingGroupResponse;
import com.club.archery.fata.api.dto.FataSourceSummaryResponse;
import com.club.archery.fata.domain.FataRankingEntry;
import com.club.archery.fata.domain.FataRankingSnapshot;
import com.club.archery.fata.domain.FataSource;
import com.club.archery.fata.domain.FataSyncRun;
import com.club.archery.fata.infrastructure.FataRankingEntryRepository;
import com.club.archery.fata.infrastructure.FataRankingSnapshotRepository;
import com.club.archery.fata.infrastructure.FataSourceRepository;
import com.club.archery.fata.infrastructure.FataSyncRunRepository;
import com.club.archery.fata.parser.FataParser;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FataQueryService {

    private final FataSourceRepository fataSourceRepository;
    private final FataSyncRunRepository fataSyncRunRepository;
    private final FataRankingSnapshotRepository fataRankingSnapshotRepository;
    private final FataRankingEntryRepository fataRankingEntryRepository;
    private final List<FataParser> fataParsers;

    public FataQueryService(
            FataSourceRepository fataSourceRepository,
            FataSyncRunRepository fataSyncRunRepository,
            FataRankingSnapshotRepository fataRankingSnapshotRepository,
            FataRankingEntryRepository fataRankingEntryRepository,
            List<FataParser> fataParsers
    ) {
        this.fataSourceRepository = fataSourceRepository;
        this.fataSyncRunRepository = fataSyncRunRepository;
        this.fataRankingSnapshotRepository = fataRankingSnapshotRepository;
        this.fataRankingEntryRepository = fataRankingEntryRepository;
        this.fataParsers = fataParsers;
    }

    @Transactional(readOnly = true)
    public List<FataSourceSummaryResponse> listSources() {
        return fataSourceRepository.findAllByActiveTrueOrderByCodeAsc().stream()
                .map(this::toSourceSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public FataLatestRankingResponse getLatestRanking(String sourceCode) {
        FataSource source = fataSourceRepository.findByCode(sourceCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La fuente de palmarés solicitada no existe."));

        FataRankingSnapshot snapshot = fataRankingSnapshotRepository.findTopBySource_IdOrderByFetchedAtDescIdDesc(source.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Todavía no hay un palmarés sincronizado para esta fuente."
                ));

        List<FataRankingEntry> entries = fataRankingEntryRepository.findAllBySnapshot_IdOrderByRankingPositionAscIdAsc(snapshot.getId());
        Map<String, List<FataRankingEntryResponse>> groupedEntries = new LinkedHashMap<>();
        Map<String, FataRankingEntry> firstEntryByKey = new LinkedHashMap<>();

        for (FataRankingEntry entry : entries) {
            String key = (entry.getCategory() == null ? "" : entry.getCategory())
                    + "|" + (entry.getBowType() == null ? "" : entry.getBowType())
                    + "|" + (entry.getCompetitionCategory() == null ? "" : entry.getCompetitionCategory());
            groupedEntries.computeIfAbsent(key, ignored -> new java.util.ArrayList<>())
                    .add(new FataRankingEntryResponse(
                            entry.getRankingPosition(),
                            entry.getAthleteName(),
                            entry.getClubName(),
                            entry.getPoints()
                    ));
            firstEntryByKey.putIfAbsent(key, entry);
        }

        List<FataRankingGroupResponse> groups = groupedEntries.entrySet().stream()
                .map(group -> {
                    FataRankingEntry firstEntry = firstEntryByKey.get(group.getKey());
                    return new FataRankingGroupResponse(
                            firstEntry.getCategory(),
                            firstEntry.getBowType(),
                            firstEntry.getCompetitionCategory(),
                            group.getValue()
                    );
                })
                .toList();

        return new FataLatestRankingResponse(
                source.getCode(),
                source.getSourceUrl(),
                snapshot.getRankingDate(),
                snapshot.getFetchedAt(),
                entries.size(),
                groups
        );
    }

    private FataSourceSummaryResponse toSourceSummary(FataSource source) {
        FataSyncRun latestRun = fataSyncRunRepository.findTopBySource_IdOrderByStartedAtDescIdDesc(source.getId()).orElse(null);
        FataRankingSnapshot latestSnapshot = fataRankingSnapshotRepository.findTopBySource_IdOrderByFetchedAtDescIdDesc(source.getId()).orElse(null);
        Long latestEntryCount = latestSnapshot == null ? null : fataRankingEntryRepository.countBySnapshot_Id(latestSnapshot.getId());

        return new FataSourceSummaryResponse(
                source.getCode(),
                source.getSourceUrl(),
                source.isActive(),
                isSupported(source),
                latestRun != null ? latestRun.getStatus().name() : null,
                latestRun != null ? latestRun.getStartedAt() : null,
                latestRun != null ? latestRun.getFinishedAt() : null,
                latestEntryCount
        );
    }

    private boolean isSupported(FataSource source) {
        return fataParsers.stream().anyMatch(parser -> parser.supports(source.getSourceUrl()));
    }
}
