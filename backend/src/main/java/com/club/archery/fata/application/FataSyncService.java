package com.club.archery.fata.application;

import com.club.archery.fata.api.dto.FataSyncResponse;
import com.club.archery.fata.client.FataHttpClient;
import com.club.archery.fata.domain.FataRankingEntry;
import com.club.archery.fata.domain.FataRankingSnapshot;
import com.club.archery.fata.domain.FataSource;
import com.club.archery.fata.domain.FataSyncRun;
import com.club.archery.fata.domain.FataSyncStatus;
import com.club.archery.fata.infrastructure.FataRankingEntryRepository;
import com.club.archery.fata.infrastructure.FataRankingSnapshotRepository;
import com.club.archery.fata.infrastructure.FataSourceRepository;
import com.club.archery.fata.infrastructure.FataSyncRunRepository;
import com.club.archery.fata.parser.FataParsedEntry;
import com.club.archery.fata.parser.FataParsedGroup;
import com.club.archery.fata.parser.FataParser;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FataSyncService {

    private static final Logger LOGGER = LoggerFactory.getLogger(FataSyncService.class);

    private final FataSourceRepository fataSourceRepository;
    private final FataSyncRunRepository fataSyncRunRepository;
    private final FataRankingSnapshotRepository fataRankingSnapshotRepository;
    private final FataRankingEntryRepository fataRankingEntryRepository;
    private final FataHttpClient fataHttpClient;
    private final List<FataParser> fataParsers;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public FataSyncService(
            FataSourceRepository fataSourceRepository,
            FataSyncRunRepository fataSyncRunRepository,
            FataRankingSnapshotRepository fataRankingSnapshotRepository,
            FataRankingEntryRepository fataRankingEntryRepository,
            FataHttpClient fataHttpClient,
            List<FataParser> fataParsers,
            Clock clock,
            PlatformTransactionManager transactionManager
    ) {
        this.fataSourceRepository = fataSourceRepository;
        this.fataSyncRunRepository = fataSyncRunRepository;
        this.fataRankingSnapshotRepository = fataRankingSnapshotRepository;
        this.fataRankingEntryRepository = fataRankingEntryRepository;
        this.fataHttpClient = fataHttpClient;
        this.fataParsers = fataParsers;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public FataSyncResponse syncSource(String sourceCode) {
        FataSource source = fataSourceRepository.findByCode(sourceCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la fuente de la FATA."));
        return syncSource(source);
    }

    public List<FataSyncResponse> syncActiveSources() {
        List<FataSyncResponse> responses = new ArrayList<>();

        for (FataSource source : fataSourceRepository.findAllByActiveTrueOrderByCompetitionTypeAscSeasonLabelDescNameAsc()) {
            if (!isSupported(source)) {
                LOGGER.warn("Skipping unsupported active FATA source {} during automatic sync.", source.getCode());
                continue;
            }

            try {
                responses.add(syncSource(source));
            } catch (RuntimeException exception) {
                LOGGER.warn("Automatic FATA sync failed for source {}: {}", source.getCode(), resolveErrorMessage(exception));
            }
        }

        return List.copyOf(responses);
    }

    private FataSyncResponse syncSource(FataSource source) {
        FataParser parser = fataParsers.stream()
                .filter(candidate -> candidate.supports(source.getSourceUrl()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Esta fuente de la FATA aún no es compatible."
                ));

        FataSyncRun syncRun = new FataSyncRun();
        syncRun.setSource(source);
        syncRun.setStatus(FataSyncStatus.RUNNING);
        syncRun.setStartedAt(LocalDateTime.now(clock));
        syncRun = fataSyncRunRepository.saveAndFlush(syncRun);

        try {
            URI sourceUri = URI.create(source.getSourceUrl());
            String overviewHtml = fataHttpClient.fetch(source.getSourceUrl());
            List<FataParsedGroup> groups = parser.parseOverview(overviewHtml, sourceUri).groups();
            List<FataEntryDraft> drafts = loadDrafts(parser, groups);

            FataSyncRun finalSyncRun = syncRun;
            SnapshotResult snapshotResult = transactionTemplate.execute(status -> persistSuccess(source, finalSyncRun, overviewHtml, drafts));
            return new FataSyncResponse(
                    finalSyncRun.getId(),
                    snapshotResult.snapshotId(),
                    source.getCode(),
                    finalSyncRun.getStatus().name(),
                    finalSyncRun.getStartedAt(),
                    finalSyncRun.getFinishedAt(),
                    snapshotResult.entryCount()
            );
        } catch (RuntimeException exception) {
            markFailed(syncRun, exception);
            throw exception;
        }
    }

    private List<FataEntryDraft> loadDrafts(FataParser parser, List<FataParsedGroup> groups) {
        List<FataEntryDraft> drafts = new ArrayList<>();
        for (FataParsedGroup group : groups) {
            if (group.rankingUrl() == null || group.rankingUrl().isBlank()) {
                continue;
            }

            URI rankingUri = URI.create(group.rankingUrl());
            FataParsedGroup parsedGroup = parser.parseRankingGroup(fataHttpClient.fetch(group.rankingUrl()), rankingUri);
            for (FataParsedEntry parsedEntry : parsedGroup.entries()) {
                String clubName = parsedEntry.clubName();
                if (parsedEntry.detailUrl() != null && !parsedEntry.detailUrl().isBlank()) {
                    FataParsedEntry detailEntry = parser.parseAthleteDetail(
                            fataHttpClient.fetch(parsedEntry.detailUrl()),
                            URI.create(parsedEntry.detailUrl())
                    );
                    clubName = detailEntry.clubName();
                }

                drafts.add(new FataEntryDraft(
                        parsedGroup.category(),
                        parsedGroup.bowType(),
                        parsedGroup.competitionCategory(),
                        parsedEntry.rankingPosition(),
                        parsedEntry.athleteName(),
                        clubName,
                        parsedEntry.points()
                ));
            }
        }
        return drafts;
    }

    private SnapshotResult persistSuccess(FataSource source, FataSyncRun syncRun, String overviewHtml, List<FataEntryDraft> drafts) {
        FataRankingSnapshot snapshot = new FataRankingSnapshot();
        snapshot.setSource(source);
        snapshot.setSyncRun(syncRun);
        snapshot.setRankingDate(null);
        snapshot.setFetchedAt(LocalDateTime.now(clock));
        snapshot.setRawPayload(overviewHtml);
        snapshot = fataRankingSnapshotRepository.save(snapshot);
        FataRankingSnapshot savedSnapshot = snapshot;

        List<FataRankingEntry> entries = drafts.stream()
                .map(draft -> toEntity(savedSnapshot, draft))
                .toList();
        fataRankingEntryRepository.saveAll(entries);

        syncRun.setStatus(FataSyncStatus.SUCCEEDED);
        syncRun.setFinishedAt(LocalDateTime.now(clock));
        syncRun.setErrorMessage(null);
        fataSyncRunRepository.save(syncRun);

        return new SnapshotResult(snapshot.getId(), entries.size());
    }

    private void markFailed(FataSyncRun syncRun, RuntimeException exception) {
        transactionTemplate.executeWithoutResult(status -> {
            FataSyncRun managedRun = fataSyncRunRepository.findById(syncRun.getId()).orElse(syncRun);
            managedRun.setStatus(FataSyncStatus.FAILED);
            managedRun.setFinishedAt(LocalDateTime.now(clock));
            managedRun.setErrorMessage(trimErrorMessage(resolveErrorMessage(exception)));
            fataSyncRunRepository.save(managedRun);
        });
    }

    private FataRankingEntry toEntity(FataRankingSnapshot snapshot, FataEntryDraft draft) {
        FataRankingEntry entry = new FataRankingEntry();
        entry.setSnapshot(snapshot);
        entry.setCategory(draft.category());
        entry.setBowType(draft.bowType());
        entry.setCompetitionCategory(draft.competitionCategory());
        entry.setRankingPosition(draft.rankingPosition());
        entry.setAthleteName(draft.athleteName());
        entry.setClubName(draft.clubName());
        entry.setPoints(draft.points());
        return entry;
    }

    private String trimErrorMessage(String message) {
        if (message == null || message.isBlank()) {
            return "Se produjo un error inesperado al sincronizar los datos de la FATA.";
        }
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }

    private String resolveErrorMessage(RuntimeException exception) {
        if (exception instanceof ResponseStatusException responseStatusException && responseStatusException.getReason() != null) {
            return responseStatusException.getReason();
        }
        return exception.getMessage();
    }

    private boolean isSupported(FataSource source) {
        return fataParsers.stream().anyMatch(parser -> parser.supports(source.getSourceUrl()));
    }

    private record FataEntryDraft(
            String category,
            String bowType,
            String competitionCategory,
            Integer rankingPosition,
            String athleteName,
            String clubName,
            java.math.BigDecimal points
    ) {
    }

    private record SnapshotResult(Long snapshotId, int entryCount) {
    }
}
