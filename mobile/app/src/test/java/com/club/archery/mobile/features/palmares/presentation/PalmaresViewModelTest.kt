package com.club.archery.mobile.features.palmares.presentation

import com.club.archery.mobile.features.palmares.data.FataAthleteSearchResult
import com.club.archery.mobile.features.palmares.data.FataLatestRanking
import com.club.archery.mobile.features.palmares.data.FataRankingEntry
import com.club.archery.mobile.features.palmares.data.FataRankingGroup
import com.club.archery.mobile.features.palmares.data.FataSourceSummary
import com.club.archery.mobile.features.palmares.data.PalmaresRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

class PalmaresViewModelTest {

    @Test
    fun `searchRanking keeps source first when no source is selected`() {
        val harness = PalmaresViewModelHarness()

        harness.viewModel.onRankingSearchQueryChanged("Lucia Perez")
        harness.viewModel.searchRanking()

        assertTrue(harness.searchRequests.isEmpty())
        assertEquals(0, harness.pendingTasksCount)
        assertEquals("Lucia Perez", harness.uiState.rankingSearchQuery)
        assertFalse(harness.uiState.hasLoadedRanking)
        assertTrue(harness.uiState.displayedRankingGroups.isEmpty())
        assertNull(harness.uiState.emptyRankingMessage)
    }

    @Test
    fun `searchRanking does not broaden to full load for blank queries`() {
        val harness = PalmaresViewModelHarness()

        harness.viewModel.selectSource("fata-2026")
        assertEquals(1, harness.pendingTasksCount)
        harness.runNextTask()

        harness.viewModel.onRankingSearchQueryChanged("   ")
        harness.viewModel.searchRanking()

        assertTrue(harness.searchRequests.isEmpty())
        assertEquals(0, harness.pendingTasksCount)
        assertEquals("", harness.uiState.rankingSearchQuery)
        assertTrue(harness.uiState.hasLoadedRanking)
        assertEquals(3, harness.uiState.displayedRankingGroups.single().entries.size)
        assertNull(harness.uiState.emptyRankingMessage)
    }

    @Test
    fun `selectSource loads the default podium automatically`() {
        val harness = PalmaresViewModelHarness()

        harness.viewModel.selectSource("fata-2026")
        assertEquals(1, harness.pendingTasksCount)

        harness.runNextTask()

        assertEquals(listOf("fata-2026"), harness.latestRankingRequests)
        assertEquals(harness.expectedLatestRanking, harness.uiState.selectedRanking)
        assertEquals(3, harness.uiState.displayedRankingGroups.single().entries.size)
        assertEquals(listOf("Lucia Perez", "Carla Gomez", "Marta Diaz"), harness.visibleAthletes())
        assertFalse(harness.uiState.isRankingLoading)
        assertTrue(harness.uiState.hasLoadedRanking)
        assertNull(harness.uiState.rankingErrorMessage)
        assertNull(harness.uiState.emptyRankingMessage)
    }

    @Test
    fun `searchRanking filters the loaded ranking locally after source selection`() {
        val harness = PalmaresViewModelHarness()

        harness.viewModel.selectSource("fata-2026")
        harness.runNextTask()

        harness.viewModel.onRankingSearchQueryChanged("  Lucia Perez  ")
        harness.viewModel.searchRanking()

        assertEquals(0, harness.pendingTasksCount)
        assertEquals("Lucia Perez", harness.uiState.rankingSearchQuery)
        assertEquals("Lucia Perez", harness.uiState.lastSearchQuery)
        assertEquals(listOf("Lucia Perez"), harness.visibleAthletes())
        assertEquals(harness.expectedLatestRanking, harness.uiState.selectedRanking)
        assertEquals(listOf("fata-2026"), harness.latestRankingRequests)
        assertTrue(harness.searchRequests.isEmpty())
        assertNull(harness.uiState.rankingErrorMessage)
        assertNull(harness.uiState.emptyRankingMessage)
    }

    private class PalmaresViewModelHarness {
        val expectedLatestRanking = FataLatestRanking(
            sourceCode = "fata-2026",
            sourceUrl = "https://fata.example/rankings/fata-2026",
            rankingDate = "2026-07-22",
            fetchedAt = "2026-07-22T19:00:00Z",
            totalEntries = 4,
            groups = listOf(
                FataRankingGroup(
                    category = "Senior",
                    bowType = "Recurvo",
                    competitionCategory = "Aire libre",
                    entries = listOf(
                        FataRankingEntry(
                            rankingPosition = 1,
                            athleteName = "Lucia Perez",
                            clubName = "Club Escuela",
                            points = BigDecimal("645.50")
                        ),
                        FataRankingEntry(
                            rankingPosition = 2,
                            athleteName = "Carla Gomez",
                            clubName = "Club Escuela",
                            points = BigDecimal("640.00")
                        ),
                        FataRankingEntry(
                            rankingPosition = 3,
                            athleteName = "Marta Diaz",
                            clubName = "Club Escuela",
                            points = BigDecimal("635.25")
                        ),
                        FataRankingEntry(
                            rankingPosition = 4,
                            athleteName = "Elena Ruiz",
                            clubName = "Club Escuela",
                            points = BigDecimal("630.10")
                        )
                    )
                )
            )
        )

        val latestRankingRequests = mutableListOf<String>()
        val searchRequests = mutableListOf<Pair<String, String>>()
        private val pendingTasks = mutableListOf<suspend () -> Unit>()

        val viewModel = PalmaresViewModel(
            palmaresRepository = object : PalmaresRepository {
                override suspend fun listSources(): List<FataSourceSummary> = emptyList()

                override suspend fun getLatestRanking(sourceCode: String): FataLatestRanking {
                    latestRankingRequests += sourceCode
                    return expectedLatestRanking
                }

                override suspend fun searchLatestRankingByAthlete(
                    sourceCode: String,
                    athleteQuery: String
                ): FataAthleteSearchResult {
                    searchRequests += sourceCode to athleteQuery
                    return FataAthleteSearchResult(
                        sourceCode = sourceCode,
                        sourceUrl = expectedLatestRanking.sourceUrl,
                        rankingDate = expectedLatestRanking.rankingDate,
                        fetchedAt = expectedLatestRanking.fetchedAt,
                        totalPublishedEntries = expectedLatestRanking.totalEntries,
                        totalMatchingEntries = 0,
                        groups = emptyList()
                    )
                }
            },
            taskLauncher = { task -> pendingTasks += task },
            autoRefresh = false
        )

        val uiState: PalmaresUiState
            get() = requireNotNull(viewModel.uiState.value)

        val pendingTasksCount: Int
            get() = pendingTasks.size

        fun runNextTask() {
            val task = pendingTasks.removeAt(0)
            task.startCoroutine(object : Continuation<Unit> {
                override val context = EmptyCoroutineContext

                override fun resumeWith(result: Result<Unit>) {
                    result.getOrThrow()
                }
            })
        }

        fun visibleAthletes(): List<String> = uiState.displayedRankingGroups.flatMap { group ->
            group.entries.map { entry -> entry.athleteName }
        }
    }

}
