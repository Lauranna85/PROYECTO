package com.club.archery.mobile.features.palmares.presentation

internal data class PalmaresSearchRequest(
    val sourceCode: String,
    val athleteQuery: String
)

internal object PalmaresSearchPolicy {

    fun buildSearchRequest(selectedSourceCode: String?, rankingSearchQuery: String): PalmaresSearchRequest? {
        val sourceCode = selectedSourceCode ?: return null
        val trimmedQuery = rankingSearchQuery.trim()

        if (trimmedQuery.isBlank()) {
            return null
        }

        return PalmaresSearchRequest(
            sourceCode = sourceCode,
            athleteQuery = trimmedQuery
        )
    }
}
