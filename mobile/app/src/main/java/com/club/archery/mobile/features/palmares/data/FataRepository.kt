package com.club.archery.mobile.features.palmares.data

import com.club.archery.mobile.features.auth.data.AuthRepository

class FataRepository(
    private val fataApiService: FataApiService,
    private val authRepository: AuthRepository
) : PalmaresRepository {

    override suspend fun listSources(): List<FataSourceSummary> = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se pueden cargar las fuentes FATA en este momento."
    ) {
        fataApiService.listSources()
    }

    override suspend fun getLatestRanking(sourceCode: String): FataLatestRanking = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se puede cargar la clasificación seleccionada en este momento."
    ) {
        fataApiService.getLatestRanking(sourceCode)
    }

    override suspend fun searchLatestRankingByAthlete(
        sourceCode: String,
        athleteQuery: String
    ): FataAthleteSearchResult = authRepository.executeSessionBoundRequest(
        fallbackMessage = "No se puede buscar el deportista seleccionado en este momento."
    ) {
        fataApiService.searchLatestRankingByAthlete(sourceCode, athleteQuery)
    }
}
