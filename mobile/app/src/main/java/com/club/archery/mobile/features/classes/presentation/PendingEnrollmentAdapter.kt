package com.club.archery.mobile.features.classes.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.ItemPendingEnrollmentBinding
import com.club.archery.mobile.features.classes.data.PendingClassEnrollment
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class PendingEnrollmentAdapter(
    private val onConfirmClick: (PendingClassEnrollment) -> Unit,
    private val onRejectClick: (PendingClassEnrollment) -> Unit
) : RecyclerView.Adapter<PendingEnrollmentAdapter.PendingEnrollmentViewHolder>() {

    private var items: List<PendingClassEnrollment> = emptyList()
    private var busyActionKey: String? = null

    fun submit(nextItems: List<PendingClassEnrollment>, busyActionKey: String?) {
        items = nextItems
        this.busyActionKey = busyActionKey
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PendingEnrollmentViewHolder {
        val binding = ItemPendingEnrollmentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PendingEnrollmentViewHolder(binding, onConfirmClick, onRejectClick)
    }

    override fun onBindViewHolder(holder: PendingEnrollmentViewHolder, position: Int) {
        holder.bind(items[position], busyActionKey)
    }

    override fun getItemCount(): Int = items.size

    class PendingEnrollmentViewHolder(
        private val binding: ItemPendingEnrollmentBinding,
        private val onConfirmClick: (PendingClassEnrollment) -> Unit,
        private val onRejectClick: (PendingClassEnrollment) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PendingClassEnrollment, busyActionKey: String?) {
            val context = binding.root.context
            binding.pendingTitle.text = context.getString(
                R.string.classes_pending_item_title,
                item.studentName,
                item.classSessionId
            )
            binding.pendingDate.text = context.getString(
                R.string.classes_pending_item_date_value,
                formatDate(item.classDate)
            )
            binding.pendingSlot.text = context.getString(
                R.string.classes_pending_item_slot_value,
                formatEnum(item.timeSlot)
            )
            binding.pendingBowSetup.text = context.getString(
                R.string.classes_pending_item_bow_setup_value,
                formatEnum(item.bowType),
                formatEnum(item.bowCategory)
            )
            binding.pendingRequestedAt.text = context.getString(
                R.string.classes_pending_item_requested_at_value,
                formatDateTime(item.requestedAt)
            )
            binding.pendingNotes.text = context.getString(
                R.string.classes_pending_item_notes_value,
                item.notes?.trim()?.takeIf { it.isNotBlank() } ?: context.getString(R.string.classes_no_notes)
            )

            val isConfirmBusy = busyActionKey == "confirm-${item.enrollmentId}"
            val isRejectBusy = busyActionKey == "reject-${item.enrollmentId}"
            val isBusy = isConfirmBusy || isRejectBusy

            binding.confirmEnrollmentButton.isEnabled = !isBusy
            binding.rejectEnrollmentButton.isEnabled = !isBusy
            binding.confirmEnrollmentButton.text = context.getString(
                if (isConfirmBusy) R.string.classes_confirm_loading_cta else R.string.classes_confirm_cta
            )
            binding.rejectEnrollmentButton.text = context.getString(
                if (isRejectBusy) R.string.classes_reject_loading_cta else R.string.classes_reject_cta
            )
            binding.confirmEnrollmentButton.setOnClickListener { onConfirmClick(item) }
            binding.rejectEnrollmentButton.setOnClickListener { onRejectClick(item) }
        }

        private fun formatDate(value: String): String = runCatching {
            LocalDate.parse(value).format(
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale("es", "ES"))
            )
        }.getOrElse { value }

        private fun formatDateTime(value: String): String = runCatching {
            OffsetDateTime.parse(value).format(
                DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                    .withLocale(Locale("es", "ES"))
            )
        }.getOrElse { value }

        private fun formatEnum(value: String): String = when (value) {
            "MORNING" -> binding.root.context.getString(R.string.classes_time_slot_morning)
            "AFTERNOON" -> binding.root.context.getString(R.string.classes_time_slot_afternoon)
            "RECURVE" -> binding.root.context.getString(R.string.profile_bow_type_recurve)
            "TRADITIONAL" -> binding.root.context.getString(R.string.profile_bow_type_traditional)
            "COMPOUND" -> binding.root.context.getString(R.string.profile_bow_type_compound)
            "OLYMPIC" -> binding.root.context.getString(R.string.profile_bow_category_olympic)
            "BAREBOW" -> binding.root.context.getString(R.string.profile_bow_category_barebow)
            else -> value.lowercase(Locale.getDefault())
                .split('_')
                .joinToString(" ") { token ->
                    token.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                    }
                }
        }
    }
}
