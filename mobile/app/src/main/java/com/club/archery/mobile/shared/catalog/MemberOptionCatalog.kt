package com.club.archery.mobile.shared.catalog

import androidx.annotation.StringRes
import com.club.archery.mobile.R

data class MemberOptionItem(
    val value: String,
    @StringRes val labelResId: Int
)

object MemberOptionCatalog {
    val memberTypes: List<MemberOptionItem> = listOf(
        MemberOptionItem("STUDENT", R.string.profile_member_type_student),
        MemberOptionItem("MONITOR", R.string.profile_member_type_monitor)
    )

    val bowTypes: List<MemberOptionItem> = listOf(
        MemberOptionItem("", R.string.auth_option_not_reported),
        MemberOptionItem("RECURVE", R.string.profile_bow_type_recurve),
        MemberOptionItem("TRADITIONAL", R.string.profile_bow_type_traditional),
        MemberOptionItem("COMPOUND", R.string.profile_bow_type_compound)
    )

    val bowCategories: List<MemberOptionItem> = listOf(
        MemberOptionItem("", R.string.auth_option_not_reported),
        MemberOptionItem("OLYMPIC", R.string.profile_bow_category_olympic),
        MemberOptionItem("BAREBOW", R.string.profile_bow_category_barebow),
        MemberOptionItem("TRADITIONAL", R.string.profile_bow_category_traditional),
        MemberOptionItem("COMPOUND", R.string.profile_bow_category_compound)
    )

    val competitionCategories: List<MemberOptionItem> = listOf(
        MemberOptionItem("", R.string.auth_option_not_reported),
        MemberOptionItem("U15", R.string.profile_competition_category_u15),
        MemberOptionItem("U18", R.string.profile_competition_category_u18),
        MemberOptionItem("U21", R.string.profile_competition_category_u21),
        MemberOptionItem("SENIOR", R.string.profile_competition_category_senior),
        MemberOptionItem("VETERAN_OVER_50", R.string.profile_competition_category_veteran_over_50),
    )

    fun normalizeCompetitionCategory(category: String?): String? = when (category) {
        null, "" -> null
        "CADET" -> "U18"
        "NOVICE", "DISABLED" -> null
        else -> category
    }

    fun resolveBowCategories(bowType: String?): List<MemberOptionItem> = when (bowType) {
        "RECURVE" -> bowCategories.filter { it.value == "" || it.value == "OLYMPIC" || it.value == "BAREBOW" }
        "TRADITIONAL" -> bowCategories.filter { it.value == "TRADITIONAL" }
        "COMPOUND" -> bowCategories.filter { it.value == "COMPOUND" }
        else -> emptyList()
    }

    fun shouldShowBowCategoryChoice(bowType: String?): Boolean = bowType == "RECURVE"

    fun normalizeBowCategory(bowType: String?, bowCategory: String?): String = when (bowType) {
        "RECURVE" -> if (bowCategory == "OLYMPIC" || bowCategory == "BAREBOW") bowCategory else ""
        "TRADITIONAL" -> "TRADITIONAL"
        "COMPOUND" -> "COMPOUND"
        else -> ""
    }
}
