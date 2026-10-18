package com.club.archery.mobile.core.navigation

import androidx.annotation.StringRes
import android.view.View
import com.club.archery.mobile.R

sealed class AppDestination(
    val menuItemId: Int,
    @StringRes val titleResId: Int,
    @StringRes val subtitleResId: Int,
    val tag: String
) {
    data object Home : AppDestination(
        menuItemId = R.id.menu_home,
        titleResId = R.string.home_title,
        subtitleResId = R.string.home_subtitle,
        tag = "home"
    )

    data object Auth : AppDestination(
        menuItemId = View.NO_ID,
        titleResId = R.string.auth_title,
        subtitleResId = R.string.auth_summary,
        tag = "auth"
    )

    data object Profile : AppDestination(
        menuItemId = R.id.menu_profile,
        titleResId = R.string.profile_title,
        subtitleResId = R.string.profile_summary,
        tag = "profile"
    )

    data object Reservations : AppDestination(
        menuItemId = R.id.menu_reservations,
        titleResId = R.string.reservations_title,
        subtitleResId = R.string.reservations_summary,
        tag = "reservations"
    )

    data object Classes : AppDestination(
        menuItemId = R.id.menu_classes,
        titleResId = R.string.classes_title,
        subtitleResId = R.string.classes_summary,
        tag = "classes"
    )

    data object Palmares : AppDestination(
        menuItemId = R.id.menu_palmares,
        titleResId = R.string.palmares_title,
        subtitleResId = R.string.palmares_summary,
        tag = "palmares"
    )

    companion object {
        fun fromMenuItemId(menuItemId: Int): AppDestination = when (menuItemId) {
            R.id.menu_profile -> Profile
            R.id.menu_reservations -> Reservations
            R.id.menu_classes -> Classes
            R.id.menu_palmares -> Palmares
            else -> Home
        }
    }
}
