package com.club.archery.mobile.features.palmares.data

interface PalmaresRepository {
    suspend fun listSources(): List<FataSourceSummary>

    suspend fun getLatestRanking(sourceCode: String): FataLatestRanking

    suspend fun searchLatestRankingByAthlete(
        sourceCode: String,
        athleteQuery: String
    ): FataAthleteSearchResult
}
