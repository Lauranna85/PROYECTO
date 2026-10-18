package com.club.archery.mobile.features.palmares.data

import java.math.BigDecimal

data class FataSourceSummary(
    val sourceCode: String,
    val sourceName: String,
    val seasonLabel: String,
    val competitionType: String,
    val sourceUrl: String,
    val active: Boolean,
    val syncSupported: Boolean,
    val latestSyncRunId: Long?,
    val latestSyncStatus: String?,
    val latestSyncStartedAt: String?,
    val latestSyncFinishedAt: String?,
    val latestSuccessfulSyncFinishedAt: String?,
    val latestSnapshotFetchedAt: String?,
    val latestEntryCount: Long?,
    val latestSyncErrorMessage: String?
)

data class FataRankingEntry(
    val rankingPosition: Int?,
    val athleteName: String,
    val clubName: String?,
    val points: BigDecimal?
)

data class FataRankingGroup(
    val category: String?,
    val bowType: String?,
    val competitionCategory: String?,
    val entries: List<FataRankingEntry>
)

data class FataLatestRanking(
    val sourceCode: String,
    val sourceUrl: String,
    val rankingDate: String?,
    val fetchedAt: String?,
    val totalEntries: Int,
    val groups: List<FataRankingGroup>
)

data class FataAthleteSearchResult(
    val sourceCode: String,
    val sourceUrl: String,
    val rankingDate: String?,
    val fetchedAt: String?,
    val totalPublishedEntries: Int,
    val totalMatchingEntries: Int,
    val groups: List<FataRankingGroup>
)
