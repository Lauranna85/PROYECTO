package com.club.archery.mobile.features.palmares.data

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface FataApiService {

    @GET("fata/sources")
    suspend fun listSources(): List<FataSourceSummary>

    @GET("fata/rankings/{sourceCode}/latest")
    suspend fun getLatestRanking(
        @Path("sourceCode") sourceCode: String
    ): FataLatestRanking

    @GET("fata/rankings/search")
    suspend fun searchLatestRankingByAthlete(
        @Query("sourceCode") sourceCode: String,
        @Query("q") athleteQuery: String
    ): FataAthleteSearchResult
}
