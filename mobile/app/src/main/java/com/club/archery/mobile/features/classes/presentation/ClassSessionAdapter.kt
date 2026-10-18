package com.club.archery.mobile.features.classes.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.ItemClassSessionBinding
import com.club.archery.mobile.features.classes.data.ClassSessionSummary
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class ClassSessionAdapter(
    private val onEnrollClick: (ClassSessionSummary) -> Unit
) : RecyclerView.Adapter<ClassSessionAdapter.ClassSessionViewHolder>() {

    private var items: List<ClassSessionSummary> = emptyList()
    private var isStudent: Boolean = false
    private var busyActionKey: String? = null

    fun submit(
        nextItems: List<ClassSessionSummary>,
        isStudent: Boolean,
        busyActionKey: String?
    ) {
        items = nextItems
        this.isStudent = isStudent
        this.busyActionKey = busyActionKey
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClassSessionViewHolder {
        val binding = ItemClassSessionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ClassSessionViewHolder(binding, onEnrollClick)
    }

    override fun onBindViewHolder(holder: ClassSessionViewHolder, position: Int) {
        holder.bind(
            item = items[position],
            isStudent = isStudent,
            busyActionKey = busyActionKey
        )
    }

    override fun getItemCount(): Int = items.size

    class ClassSessionViewHolder(
        private val binding: ItemClassSessionBinding,
        private val onEnrollClick: (ClassSessionSummary) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(
            item: ClassSessionSummary,
            isStudent: Boolean,
            busyActionKey: String?
        ) {
            val context = binding.root.context
            binding.classTitle.text = context.getString(
                R.string.classes_item_title,
                formatDate(item.classDate),
                formatEnum(item.timeSlot)
            )
            binding.classStatus.text = formatEnum(item.status)
            binding.classBowSetup.text = context.getString(
                R.string.classes_item_bow_setup_value,
                formatEnum(item.bowType),
                formatEnum(item.bowCategory)
            )
            binding.classCreator.text = context.getString(
                R.string.classes_item_creator_value,
                item.createdByMonitorName
            )
            binding.classCounts.text = context.getString(
                R.string.classes_item_counts_value,
                item.requestedEnrollments,
                item.confirmedEnrollments,
                item.rejectedEnrollments
            )
            binding.classNotes.text = context.getString(
                R.string.classes_item_notes_value,
                item.notes?.trim()?.takeIf { it.isNotBlank() } ?: context.getString(R.string.classes_no_notes)
            )

            val cancellationVisible = item.status == "CANCELLED" && !item.cancellationReason.isNullOrBlank()
            binding.classCancellationBox.root.visibility = if (cancellationVisible) android.view.View.VISIBLE else android.view.View.GONE
            if (cancellationVisible) {
                binding.classCancellationBox.classCancellationReason.text = context.getString(
                    R.string.classes_item_cancellation_reason_value,
                    item.cancellationReason
                )
                binding.classCancellationBox.classCancellationDate.text = context.getString(
                    R.string.classes_item_cancellation_date_value,
                    item.cancelledAt?.let(::formatDateTime) ?: context.getString(R.string.classes_unknown_date)
                )
            }

            binding.classStudentBox.root.visibility = if (isStudent) android.view.View.VISIBLE else android.view.View.GONE
            if (isStudent) {
                binding.classStudentBox.classEnrollmentStatus.text = studentEnrollmentSummary(item, context)
                val canEnroll = item.status == "PUBLISHED" && item.currentUserEnrollmentId == null
                val isBusy = busyActionKey == "enroll-${item.id}"
                binding.classStudentBox.classEnrollButton.visibility = if (canEnroll || isBusy) android.view.View.VISIBLE else android.view.View.GONE
                binding.classStudentBox.classEnrollButton.isEnabled = canEnroll && !isBusy
                binding.classStudentBox.classEnrollButton.text = context.getString(
                    if (isBusy) R.string.classes_enroll_loading_cta else R.string.classes_enroll_cta
                )
                binding.classStudentBox.classEnrollButton.setOnClickListener { onEnrollClick(item) }
            }
        }

        private fun studentEnrollmentSummary(item: ClassSessionSummary, context: android.content.Context): String {
            if (item.status == "CANCELLED" && item.currentUserEnrollmentStatus == "CONFIRMED") {
                return context.getString(R.string.classes_student_cancelled_confirmed)
            }

            return item.currentUserEnrollmentStatus?.let(::formatEnum)
                ?: context.getString(R.string.classes_student_not_enrolled)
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
            "PUBLISHED" -> binding.root.context.getString(R.string.classes_status_published)
            "CANCELLED" -> binding.root.context.getString(R.string.classes_status_cancelled)
            "CLOSED" -> binding.root.context.getString(R.string.classes_status_closed)
            "REQUESTED" -> binding.root.context.getString(R.string.classes_enrollment_requested)
            "CONFIRMED" -> binding.root.context.getString(R.string.classes_enrollment_confirmed)
            "REJECTED" -> binding.root.context.getString(R.string.classes_enrollment_rejected)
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
