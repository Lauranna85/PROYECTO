package com.club.archery.mobile.features.palmares.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.club.archery.mobile.features.auth.data.AppException
import com.club.archery.mobile.features.palmares.data.FataLatestRanking
import com.club.archery.mobile.features.palmares.data.FataRankingGroup
import com.club.archery.mobile.features.palmares.data.FataSourceSummary
import com.club.archery.mobile.features.palmares.data.PalmaresRepository
import java.text.Normalizer
import kotlinx.coroutines.launch
import retrofit2.HttpException

class PalmaresViewModel(
    private val palmaresRepository: PalmaresRepository,
    private val taskLauncher: ((suspend () -> Unit) -> Unit)? = null,
    autoRefresh: Boolean = true
) : ViewModel() {

    private val defaultPodiumSize = 3

    private val _uiState = MutableLiveData(PalmaresUiState(isSourcesLoading = true))
    val uiState: LiveData<PalmaresUiState> = _uiState

    init {
        if (autoRefresh) {
            refresh()
        }
    }

    fun refresh() {
        _uiState.value = PalmaresUiState(isSourcesLoading = true)
        launchTask {
            loadFataSources()
        }
    }

    fun selectSource(sourceCode: String) {
        val currentState = _uiState.value ?: return
        if (currentState.selectedSourceCode == sourceCode) {
            return
        }

        _uiState.value = currentState.copy(
            selectedSourceCode = sourceCode,
            selectedRanking = null,
            displayedRankingGroups = emptyList(),
            rankingSearchQuery = "",
            lastSearchQuery = "",
            hasLoadedRanking = false,
            isRankingLoading = true,
            rankingErrorMessage = null,
            emptyRankingMessage = null
        )

        launchTask {
            loadLatestRanking(sourceCode)
        }
    }

    fun onRankingSearchQueryChanged(query: String) {
        val currentState = _uiState.value ?: return
        if (currentState.rankingSearchQuery == query) {
            return
        }

        val shouldRestoreDefaultRanking = query.trim().isBlank()
            && currentState.lastSearchQuery.isNotBlank()
            && currentState.selectedRanking != null

        _uiState.value = currentState.copy(
            rankingSearchQuery = query,
            displayedRankingGroups = if (shouldRestoreDefaultRanking) {
                buildDefaultRankingGroups(requireNotNull(currentState.selectedRanking))
            } else {
                currentState.displayedRankingGroups
            },
            lastSearchQuery = if (shouldRestoreDefaultRanking) "" else currentState.lastSearchQuery,
            rankingErrorMessage = null,
            emptyRankingMessage = null
        )
    }

    fun searchRanking() {
        val currentState = _uiState.value ?: return
        val searchRequest = PalmaresSearchPolicy.buildSearchRequest(
            selectedSourceCode = currentState.selectedSourceCode,
            rankingSearchQuery = currentState.rankingSearchQuery
        )

        if (currentState.selectedSourceCode == null) {
            return
        }

        if (searchRequest == null) {
            val ranking = currentState.selectedRanking ?: return
            _uiState.value = currentState.copy(
                rankingSearchQuery = "",
                displayedRankingGroups = buildDefaultRankingGroups(ranking),
                lastSearchQuery = "",
                rankingErrorMessage = null,
                emptyRankingMessage = null,
                hasLoadedRanking = true
            )
            return
        }

        val ranking = currentState.selectedRanking ?: return
        val displayedGroups = buildFilteredRankingGroups(ranking, searchRequest.athleteQuery)

        _uiState.value = currentState.copy(
            rankingSearchQuery = searchRequest.athleteQuery,
            displayedRankingGroups = displayedGroups,
            lastSearchQuery = searchRequest.athleteQuery,
            hasLoadedRanking = true,
            rankingErrorMessage = null,
            emptyRankingMessage = if (displayedGroups.isEmpty()) {
                "No hay deportistas que coincidan con “${searchRequest.athleteQuery}” en la clasificación seleccionada."
            } else {
                null
            }
        )
    }

    fun clearRankingView() {
        val currentState = _uiState.value ?: return
        val ranking = currentState.selectedRanking
        _uiState.value = currentState.copy(
            displayedRankingGroups = ranking?.let(::buildDefaultRankingGroups) ?: emptyList(),
            rankingSearchQuery = "",
            lastSearchQuery = "",
            hasLoadedRanking = ranking != null,
            rankingErrorMessage = null,
            emptyRankingMessage = null
        )
    }

    private suspend fun loadFataSources() {
        try {
            val sources = palmaresRepository.listSources()
            _uiState.value = (_uiState.value ?: PalmaresUiState()).copy(
                fataSources = sources,
                selectedSourceCode = null,
                selectedRanking = null,
                displayedRankingGroups = emptyList(),
                rankingSearchQuery = "",
                lastSearchQuery = "",
                hasLoadedRanking = false,
                isSourcesLoading = false,
                isRankingLoading = false,
                listErrorMessage = null,
                rankingErrorMessage = null,
                emptyRankingMessage = null
            )
        } catch (throwable: Throwable) {
            _uiState.value = (_uiState.value ?: PalmaresUiState()).copy(
                fataSources = emptyList(),
                selectedSourceCode = null,
                selectedRanking = null,
                displayedRankingGroups = emptyList(),
                rankingSearchQuery = "",
                lastSearchQuery = "",
                hasLoadedRanking = false,
                isSourcesLoading = false,
                isRankingLoading = false,
                listErrorMessage = (throwable as? AppException)?.message
                    ?: "No se pueden cargar las fuentes FATA en este momento."
            )
        }
    }

    private suspend fun loadLatestRanking(sourceCode: String) {
        val pendingState = _uiState.value ?: return
        _uiState.value = pendingState.copy(
            isRankingLoading = true,
            rankingErrorMessage = null,
            emptyRankingMessage = null
        )

        runCatching {
            palmaresRepository.getLatestRanking(sourceCode)
        }.onSuccess { ranking ->
            val currentState = _uiState.value ?: return@onSuccess
            if (currentState.selectedSourceCode != sourceCode) {
                return@onSuccess
            }

            _uiState.value = currentState.copy(
                selectedRanking = ranking,
                displayedRankingGroups = buildDefaultRankingGroups(ranking),
                lastSearchQuery = "",
                hasLoadedRanking = true,
                isRankingLoading = false,
                rankingErrorMessage = null,
                emptyRankingMessage = null
            )
        }.onFailure { throwable ->
            val currentState = _uiState.value ?: return@onFailure
            if (currentState.selectedSourceCode != sourceCode) {
                return@onFailure
            }

            _uiState.value = currentState.copy(
                selectedRanking = null,
                displayedRankingGroups = emptyList(),
                lastSearchQuery = "",
                hasLoadedRanking = false,
                isRankingLoading = false,
                rankingErrorMessage = if (throwable.isNotFoundError()) null else (throwable as? AppException)?.message
                    ?: "No se puede cargar la clasificación seleccionada en este momento.",
                emptyRankingMessage = if (throwable.isNotFoundError()) {
                    "Todavía no hay una clasificación disponible para la fuente seleccionada."
                } else {
                    null
                }
            )
        }
    }

    private fun buildDefaultRankingGroups(ranking: FataLatestRanking): List<FataRankingGroup> = ranking.groups
        .map { group ->
            group.copy(entries = group.entries.take(defaultPodiumSize))
        }
        .filter { group -> group.entries.isNotEmpty() }

    private fun buildFilteredRankingGroups(ranking: FataLatestRanking, athleteQuery: String): List<FataRankingGroup> {
        val normalizedQuery = normalizeSearchValue(athleteQuery)
        return ranking.groups
            .map { group ->
                group.copy(
                    entries = group.entries.filter { entry ->
                        normalizeSearchValue(entry.athleteName).contains(normalizedQuery)
                    }
                )
            }
            .filter { group -> group.entries.isNotEmpty() }
    }

    private fun normalizeSearchValue(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace("\\p{M}+".toRegex(), "")
        .lowercase()
        .trim()

    private fun Throwable.isNotFoundError(): Boolean = when (this) {
        is HttpException -> code() == 404
        is AppException -> cause is HttpException && (cause as HttpException).code() == 404
        else -> false
    }

    private fun launchTask(task: suspend () -> Unit) {
        taskLauncher?.invoke(task) ?: viewModelScope.launch {
            task()
        }
    }
}

data class PalmaresUiState(
    val fataSources: List<FataSourceSummary> = emptyList(),
    val selectedSourceCode: String? = null,
    val selectedRanking: FataLatestRanking? = null,
    val displayedRankingGroups: List<FataRankingGroup> = emptyList(),
    val rankingSearchQuery: String = "",
    val lastSearchQuery: String = "",
    val hasLoadedRanking: Boolean = false,
    val isSourcesLoading: Boolean = false,
    val isRankingLoading: Boolean = false,
    val listErrorMessage: String? = null,
    val rankingErrorMessage: String? = null,
    val emptyRankingMessage: String? = null
)
