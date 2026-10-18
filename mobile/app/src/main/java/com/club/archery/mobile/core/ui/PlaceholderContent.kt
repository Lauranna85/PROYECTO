package com.club.archery.mobile.core.ui

import androidx.annotation.StringRes

data class PlaceholderContent(
    @StringRes val titleResId: Int,
    @StringRes val summaryResId: Int,
    @StringRes val primaryLabelResId: Int,
    @StringRes val secondaryLabelResId: Int
)
