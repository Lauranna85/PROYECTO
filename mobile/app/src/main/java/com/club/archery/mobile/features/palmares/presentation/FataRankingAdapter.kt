package com.club.archery.mobile.features.palmares.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.ItemFataRankingEntryBinding
import com.club.archery.mobile.databinding.ItemFataRankingGroupBinding
import com.club.archery.mobile.features.palmares.data.FataRankingEntry
import com.club.archery.mobile.features.palmares.data.FataRankingGroup
import java.math.BigDecimal

class FataRankingAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<FataRankingRow>()

    fun submit(groups: List<FataRankingGroup>) {
        items.clear()
        groups.forEach { group ->
            items += FataRankingRow.GroupHeader(group)
            items += group.entries.map(FataRankingRow::Entry)
        }
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is FataRankingRow.GroupHeader -> VIEW_TYPE_GROUP
        is FataRankingRow.Entry -> VIEW_TYPE_ENTRY
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_GROUP -> GroupViewHolder(ItemFataRankingGroupBinding.inflate(inflater, parent, false))
            else -> EntryViewHolder(ItemFataRankingEntryBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is FataRankingRow.GroupHeader -> (holder as GroupViewHolder).bind(item.group)
            is FataRankingRow.Entry -> (holder as EntryViewHolder).bind(item.entry)
        }
    }

    override fun getItemCount(): Int = items.size

    private class GroupViewHolder(
        private val binding: ItemFataRankingGroupBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(group: FataRankingGroup) {
            val context = binding.root.context
            binding.groupTitle.text = group.category
                ?: group.competitionCategory
                ?: context.getString(R.string.palmares_ranking_group_untitled)
            binding.groupMeta.text = context.getString(
                R.string.palmares_ranking_group_meta,
                group.bowType?.takeIf { it.isNotBlank() } ?: context.getString(R.string.palmares_ranking_unknown_bow_type),
                group.competitionCategory?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.palmares_ranking_unknown_category),
                group.entries.size
            )
        }
    }

    private class EntryViewHolder(
        private val binding: ItemFataRankingEntryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: FataRankingEntry) {
            val context = binding.root.context
            binding.positionValue.text = context.getString(
                R.string.palmares_ranking_position_value,
                entry.rankingPosition?.toString() ?: context.getString(R.string.palmares_ranking_value_unavailable)
            )
            binding.athleteValue.text = context.getString(R.string.palmares_ranking_athlete_value, entry.athleteName)
            binding.clubValue.text = context.getString(
                R.string.palmares_ranking_club_value,
                entry.clubName?.takeIf { it.isNotBlank() } ?: context.getString(R.string.palmares_ranking_value_unavailable)
            )
            binding.pointsValue.text = context.getString(
                R.string.palmares_ranking_points_value,
                formatPoints(entry.points) ?: context.getString(R.string.palmares_ranking_value_unavailable)
            )
        }

        private fun formatPoints(points: BigDecimal?): String? = points
            ?.stripTrailingZeros()
            ?.toPlainString()
    }

    private sealed interface FataRankingRow {
        data class GroupHeader(val group: FataRankingGroup) : FataRankingRow
        data class Entry(val entry: FataRankingEntry) : FataRankingRow
    }

    private companion object {
        const val VIEW_TYPE_GROUP = 1
        const val VIEW_TYPE_ENTRY = 2
    }
}
