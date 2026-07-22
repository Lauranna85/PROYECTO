package com.club.archery.fata.application;

import com.club.archery.fata.api.dto.AdminFataSourceResponse;
import com.club.archery.fata.api.dto.FataAthleteSearchResponse;
import com.club.archery.fata.api.dto.FataLatestRankingResponse;
import com.club.archery.fata.api.dto.FataRankingEntryResponse;
import com.club.archery.fata.api.dto.FataRankingGroupResponse;
import com.club.archery.fata.api.dto.FataSourceSummaryResponse;
import com.club.archery.fata.api.dto.FataSyncRunSummaryResponse;
import com.club.archery.fata.domain.FataRankingEntry;
import com.club.archery.fata.domain.FataRankingSnapshot;
import com.club.archery.fata.domain.FataSource;
import com.club.archery.fata.domain.FataSyncRun;
import com.club.archery.fata.infrastructure.FataRankingEntryRepository;
import com.club.archery.fata.infrastructure.FataRankingSnapshotRepository;
import com.club.archery.fata.infrastructure.FataSourceRepository;
import com.club.archery.fata.infrastructure.FataSyncRunRepository;
import com.club.archery.fata.parser.FataParser;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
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
        return fataSourceRepository.findAllByActiveTrueOrderByCompetitionTypeAscSeasonLabelDescNameAsc().stream()
                .map(this::toSourceSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminFataSourceResponse> listAdminSources() {
        return fataSourceRepository.findAllByOrderByActiveDescCompetitionTypeAscSeasonLabelDescNameAsc().stream()
                .map(this::toAdminSourceSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminFataSourceResponse getAdminSource(String sourceCode) {
        FataSource source = fataSourceRepository.findByCode(sourceCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La fuente FATA indicada no existe."));
        return toAdminSourceSummary(source);
    }

    @Transactional(readOnly = true)
    public FataLatestRankingResponse getLatestRanking(String sourceCode) {
        FataSource source = getActiveSource(sourceCode);
        FataRankingSnapshot snapshot = getLatestSnapshot(source);
        List<FataRankingEntry> entries = fataRankingEntryRepository.findAllBySnapshot_IdOrderByRankingPositionAscIdAsc(snapshot.getId());

        return new FataLatestRankingResponse(
                source.getCode(),
                source.getSourceUrl(),
                snapshot.getRankingDate(),
                snapshot.getFetchedAt(),
                entries.size(),
                groupEntries(entries)
        );
    }

    @Transactional(readOnly = true)
    public FataAthleteSearchResponse searchLatestRankingByAthlete(String sourceCode, String athleteQuery) {
        FataSource source = getActiveSource(sourceCode);
        FataRankingSnapshot snapshot = getLatestSnapshot(source);
        String normalizedQuery = normalizeAthleteQuery(athleteQuery);

        if (normalizedQuery.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La búsqueda de deportista no puede estar vacía.");
        }

        List<FataRankingEntry> matchingEntries = fataRankingEntryRepository.searchBySnapshotAndAthleteName(snapshot.getId(), normalizedQuery);
        long totalPublishedEntries = fataRankingEntryRepository.countBySnapshot_Id(snapshot.getId());

        return new FataAthleteSearchResponse(
                source.getCode(),
                source.getSourceUrl(),
                snapshot.getRankingDate(),
                snapshot.getFetchedAt(),
                Math.toIntExact(totalPublishedEntries),
                matchingEntries.size(),
                groupEntries(matchingEntries)
        );
    }

    private FataSource getActiveSource(String sourceCode) {
        FataSource source = fataSourceRepository.findByCodeAndActiveTrue(sourceCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La fuente de palmarés solicitada no existe."));

        return source;
    }

    private FataRankingSnapshot getLatestSnapshot(FataSource source) {
        FataRankingSnapshot snapshot = fataRankingSnapshotRepository.findTopBySource_IdOrderByFetchedAtDescIdDesc(source.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Todavía no hay un palmarés sincronizado para esta fuente."
                ));

        return snapshot;
    }

    private List<FataRankingGroupResponse> groupEntries(List<FataRankingEntry> entries) {
        Map<String, List<FataRankingEntryResponse>> groupedEntries = new LinkedHashMap<>();
        Map<String, FataRankingEntry> firstEntryByKey = new LinkedHashMap<>();

        for (FataRankingEntry entry : entries) {
            String key = (entry.getCategory() == null ? "" : entry.getCategory())
                    + "|" + (entry.getBowType() == null ? "" : entry.getBowType())
                    + "|" + (entry.getCompetitionCategory() == null ? "" : entry.getCompetitionCategory());
            groupedEntries.computeIfAbsent(key, ignored -> new ArrayList<>())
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

        return groups;
    }

    private String normalizeAthleteQuery(String athleteQuery) {
        if (athleteQuery == null) {
            return "";
        }

        return athleteQuery.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private FataSourceSummaryResponse toSourceSummary(FataSource source) {
        SourceStatusSnapshot sourceStatus = loadSourceStatus(source);

        return new FataSourceSummaryResponse(
                source.getCode(),
                source.getName(),
                source.getSeasonLabel(),
                source.getCompetitionType().name(),
                source.getSourceUrl(),
                source.isActive(),
                isSupported(source),
                sourceStatus.latestSyncRunId(),
                sourceStatus.latestSyncStatus(),
                sourceStatus.latestSyncStartedAt(),
                sourceStatus.latestSyncFinishedAt(),
                sourceStatus.latestSuccessfulSyncFinishedAt(),
                sourceStatus.latestSnapshotFetchedAt(),
                sourceStatus.latestEntryCount(),
                sourceStatus.latestSyncErrorMessage()
        );
    }

    private AdminFataSourceResponse toAdminSourceSummary(FataSource source) {
        SourceStatusSnapshot sourceStatus = loadSourceStatus(source);

        List<FataSyncRunSummaryResponse> recentRuns = fataSyncRunRepository.findAllBySource_IdOrderByStartedAtDescIdDesc(source.getId()).stream()
                .limit(5)
                .map(this::toSyncRunSummary)
                .toList();

        return new AdminFataSourceResponse(
                source.getCode(),
                source.getName(),
                source.getSeasonLabel(),
                source.getCompetitionType().name(),
                source.getSourceUrl(),
                source.isActive(),
                isSupported(source),
                sourceStatus.latestSyncRunId(),
                sourceStatus.latestSyncStatus(),
                sourceStatus.latestSyncStartedAt(),
                sourceStatus.latestSyncFinishedAt(),
                sourceStatus.latestSuccessfulSyncFinishedAt(),
                sourceStatus.latestSnapshotFetchedAt(),
                sourceStatus.latestEntryCount(),
                sourceStatus.latestSyncErrorMessage(),
                recentRuns
        );
    }

    private SourceStatusSnapshot loadSourceStatus(FataSource source) {
        FataSyncRun latestRun = fataSyncRunRepository.findTopBySource_IdOrderByStartedAtDescIdDesc(source.getId()).orElse(null);
        FataRankingSnapshot latestSnapshot = fataRankingSnapshotRepository.findTopBySource_IdOrderByFetchedAtDescIdDesc(source.getId()).orElse(null);
        Long latestEntryCount = latestSnapshot == null ? null : fataRankingEntryRepository.countBySnapshot_Id(latestSnapshot.getId());
        LocalDateTime latestSuccessfulSyncFinishedAt = latestSnapshot != null && latestSnapshot.getSyncRun() != null
                ? latestSnapshot.getSyncRun().getFinishedAt()
                : null;

        return new SourceStatusSnapshot(
                latestRun != null ? latestRun.getId() : null,
                latestRun != null ? latestRun.getStatus().name() : null,
                latestRun != null ? latestRun.getStartedAt() : null,
                latestRun != null ? latestRun.getFinishedAt() : null,
                latestSuccessfulSyncFinishedAt,
                latestSnapshot != null ? latestSnapshot.getFetchedAt() : null,
                latestEntryCount,
                latestRun != null ? latestRun.getErrorMessage() : null
        );
    }

    private FataSyncRunSummaryResponse toSyncRunSummary(FataSyncRun syncRun) {
        FataRankingSnapshot snapshot = fataRankingSnapshotRepository.findBySyncRun_Id(syncRun.getId()).orElse(null);
        Long entriesImported = snapshot == null ? null : fataRankingEntryRepository.countBySnapshot_Id(snapshot.getId());

        return new FataSyncRunSummaryResponse(
                syncRun.getId(),
                syncRun.getStatus().name(),
                syncRun.getStartedAt(),
                syncRun.getFinishedAt(),
                entriesImported,
                syncRun.getErrorMessage()
        );
    }

    private boolean isSupported(FataSource source) {
        return fataParsers.stream().anyMatch(parser -> parser.supports(source.getSourceUrl()));
    }

    private record SourceStatusSnapshot(
            Long latestSyncRunId,
            String latestSyncStatus,
            LocalDateTime latestSyncStartedAt,
            LocalDateTime latestSyncFinishedAt,
            LocalDateTime latestSuccessfulSyncFinishedAt,
            LocalDateTime latestSnapshotFetchedAt,
            Long latestEntryCount,
            String latestSyncErrorMessage
    ) {
    }
}
