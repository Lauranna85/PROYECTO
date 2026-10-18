package com.club.archery.mobile.features.palmares.presentation

import android.os.Bundle
import android.text.method.LinkMovementMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.club.archery.mobile.ArcheryClubApplication
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.FragmentPalmaresBinding
import com.club.archery.mobile.features.palmares.data.FataSourceSummary
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class PalmaresFragment : Fragment() {

    private var _binding: FragmentPalmaresBinding? = null
    private val binding: FragmentPalmaresBinding
        get() = checkNotNull(_binding)

    private val rankingAdapter = FataRankingAdapter()

    private val viewModel: PalmaresViewModel by viewModels {
        val appContainer = (requireActivity().application as ArcheryClubApplication).appContainer
        PalmaresViewModelFactory(
            fataRepository = appContainer.fataRepository
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPalmaresBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerViews()
        setupInteractions()
        observeViewModel()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupRecyclerViews() {
        binding.resultsRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.resultsRecyclerView.adapter = rankingAdapter
        binding.resultsRecyclerView.isNestedScrollingEnabled = false
        binding.rankingSourceUrlValue.movementMethod = LinkMovementMethod.getInstance()
    }

    private fun setupInteractions() {
        binding.refreshButton.setOnClickListener {
            viewModel.refresh()
        }

        binding.palmaresSelectorInput.setOnItemClickListener { _, _, position, _ ->
            val state = viewModel.uiState.value ?: return@setOnItemClickListener
            val selectedSource = state.fataSources.getOrNull(position) ?: return@setOnItemClickListener
            viewModel.selectSource(selectedSource.sourceCode)
        }

        binding.resultsFilterInput.doAfterTextChanged { editable ->
            viewModel.onRankingSearchQueryChanged(editable?.toString().orEmpty())
        }

        binding.searchResultsButton.setOnClickListener {
            viewModel.searchRanking()
        }

        binding.clearResultsButton.setOnClickListener {
            viewModel.clearRankingView()
        }
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            bindMessage(binding.listErrorMessage, state.listErrorMessage)
            bindMessage(binding.resultsErrorMessage, state.rankingErrorMessage)

            bindSourceSelector(state.fataSources, state.selectedSourceCode)
            bindSelectedSourceSummary(state)
            binding.refreshButton.text = getString(
                if (state.isSourcesLoading) R.string.palmares_refresh_loading_cta else R.string.palmares_refresh_cta
            )
            binding.refreshButton.isEnabled = !state.isSourcesLoading
            binding.listLoading.visibility = if (state.isSourcesLoading) View.VISIBLE else View.GONE
            binding.listEmptyState.visibility = if (!state.isSourcesLoading && state.fataSources.isEmpty()) View.VISIBLE else View.GONE
            binding.palmaresSelectorLayout.visibility = if (state.fataSources.isEmpty()) View.GONE else View.VISIBLE

            bindResultsFilter(state)
            bindRankingSummary(state)
            binding.resultsLoading.visibility = if (state.isRankingLoading) View.VISIBLE else View.GONE
            binding.resultsEmptyState.text = resolveResultsEmptyStateMessage(state)
            binding.resultsEmptyState.visibility = if (
                !state.isRankingLoading && shouldShowResultsEmptyState(state)
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }
            rankingAdapter.submit(state.displayedRankingGroups)
            binding.resultsRecyclerView.visibility = if (state.displayedRankingGroups.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun bindSourceSelector(sources: List<FataSourceSummary>, selectedSourceCode: String?) {
        val labels = sources.map(::buildSourceOptionLabel)
        binding.palmaresSelectorInput.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels)
        )

        val selectedLabel = sources.firstOrNull { it.sourceCode == selectedSourceCode }?.let(::buildSourceOptionLabel).orEmpty()
        if (binding.palmaresSelectorInput.text?.toString() != selectedLabel) {
            binding.palmaresSelectorInput.setText(selectedLabel, false)
        }
    }

    private fun bindSelectedSourceSummary(state: PalmaresUiState) {
        val selectedSource = state.fataSources.firstOrNull { it.sourceCode == state.selectedSourceCode }
        if (selectedSource == null) {
            binding.selectedPalmaresSummary.visibility = View.GONE
            return
        }

        binding.selectedPalmaresSummary.visibility = View.VISIBLE
        binding.selectedPalmaresSummary.text = getString(
            R.string.palmares_selected_summary,
            buildSourceOptionLabel(selectedSource),
            if (selectedSource.active) {
                getString(R.string.palmares_source_status_active)
            } else {
                getString(R.string.palmares_source_status_inactive)
            }
        )
    }

    private fun bindResultsFilter(state: PalmaresUiState) {
        val hasSelection = state.selectedSourceCode != null
        binding.resultsFilterCard.visibility = if (hasSelection) View.VISIBLE else View.GONE
        binding.resultsCard.visibility = if (hasSelection) View.VISIBLE else View.GONE

        if (binding.resultsFilterInput.text?.toString() != state.rankingSearchQuery) {
            binding.resultsFilterInput.setText(state.rankingSearchQuery)
            binding.resultsFilterInput.setSelection(binding.resultsFilterInput.text?.length ?: 0)
        }

        binding.resultsFilterInput.isEnabled = hasSelection && !state.isRankingLoading
        binding.searchResultsButton.isEnabled =
            hasSelection && !state.isRankingLoading && state.rankingSearchQuery.isNotBlank()
        binding.clearResultsButton.isEnabled =
            hasSelection && !state.isRankingLoading && (state.hasLoadedRanking || state.rankingSearchQuery.isNotBlank())
    }

    private fun bindRankingSummary(state: PalmaresUiState) {
        val ranking = state.selectedRanking
        if (ranking == null) {
            binding.resultsSummary.text = getString(R.string.palmares_results_summary)
            binding.rankingSummaryContainer.visibility = View.GONE
            binding.rankingSourceUrlValue.visibility = View.GONE
            return
        }

        binding.rankingSummaryContainer.visibility = View.VISIBLE
        binding.resultsSummary.text = when {
            state.lastSearchQuery.isNotBlank() -> getString(
                R.string.palmares_results_summary_filtered,
                state.lastSearchQuery,
                selectedSourceLabel(ranking.sourceCode),
                formatDate(ranking.rankingDate)
            )
            else -> getString(
                R.string.palmares_results_summary_default,
                selectedSourceLabel(ranking.sourceCode),
                formatDate(ranking.rankingDate)
            )
        }
        val displayedEntriesCount = state.displayedRankingGroups.sumOf { it.entries.size }
        binding.rankingMetaValue.text = if (state.lastSearchQuery.isNotBlank()) {
            getString(
                R.string.palmares_results_meta_filtered,
                displayedEntriesCount,
                ranking.totalEntries,
                state.displayedRankingGroups.size,
                ranking.fetchedAt?.let(::formatDateTime) ?: getString(R.string.palmares_ranking_value_unavailable)
            )
        } else {
            getString(
                R.string.palmares_results_meta_default,
                displayedEntriesCount,
                ranking.totalEntries,
                state.displayedRankingGroups.size,
                ranking.fetchedAt?.let(::formatDateTime) ?: getString(R.string.palmares_ranking_value_unavailable)
            )
        }
        binding.rankingSourceUrlValue.visibility = if (ranking.sourceUrl.isBlank()) View.GONE else View.VISIBLE
        binding.rankingSourceUrlValue.text = ranking.sourceUrl
    }

    private fun bindMessage(view: android.widget.TextView, message: String?) {
        view.text = message
        view.visibility = if (message.isNullOrBlank()) View.GONE else View.VISIBLE
    }

    private fun shouldShowResultsEmptyState(state: PalmaresUiState): Boolean {
        if (state.selectedSourceCode == null) {
            return false
        }

        if (!state.rankingErrorMessage.isNullOrBlank()) {
            return false
        }

        if (!state.emptyRankingMessage.isNullOrBlank()) {
            return true
        }

        if (!state.hasLoadedRanking) {
            return true
        }

        return state.displayedRankingGroups.isEmpty()
    }

    private fun resolveResultsEmptyStateMessage(state: PalmaresUiState): String = when {
        state.selectedSourceCode == null -> getString(R.string.palmares_results_select_source_hint)
        !state.emptyRankingMessage.isNullOrBlank() -> state.emptyRankingMessage
        !state.hasLoadedRanking -> getString(R.string.palmares_results_initial_hint)
        state.lastSearchQuery.isNotBlank() && state.displayedRankingGroups.isEmpty() -> getString(
            R.string.palmares_results_filtered_empty,
            state.lastSearchQuery.trim()
        )
        state.displayedRankingGroups.isEmpty() -> getString(R.string.palmares_results_empty)
        else -> ""
    }

    private fun buildSourceOptionLabel(item: FataSourceSummary): String = getString(
        R.string.palmares_selector_option,
        item.sourceName.takeIf { it.isNotBlank() } ?: item.sourceCode.removePrefix("FATA_").replace('_', ' '),
        item.seasonLabel
    )

    private fun fataSourceLabel(item: FataSourceSummary): String {
        val label = listOf(item.sourceName.trim(), item.seasonLabel.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return if (label.isNotBlank()) label else item.sourceCode.removePrefix("FATA_").replace('_', ' ')
    }

    private fun selectedSourceLabel(sourceCode: String): String {
        val source = viewModel.uiState.value?.fataSources?.firstOrNull { it.sourceCode == sourceCode }
        return source?.let(::fataSourceLabel) ?: sourceCode
    }

    private fun formatDate(value: String?): String = runCatching {
        require(!value.isNullOrBlank())
        LocalDate.parse(value).format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale("es", "ES"))
        )
    }.getOrElse { value ?: getString(R.string.palmares_ranking_value_unavailable) }

    private fun formatDateTime(value: String): String = runCatching {
        OffsetDateTime.parse(value).format(
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(Locale("es", "ES"))
        )
    }.getOrElse { value }

    companion object {
        fun newInstance() = PalmaresFragment()
    }
}
