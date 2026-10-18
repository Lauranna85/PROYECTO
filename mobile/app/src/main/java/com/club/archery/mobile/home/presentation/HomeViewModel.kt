package com.club.archery.mobile.home.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.club.archery.mobile.R

class HomeViewModel : ViewModel() {

    private val _uiState = MutableLiveData(HomeUiState(slides = buildSlides()))

    val uiState: LiveData<HomeUiState> = _uiState

    private fun buildSlides(): List<HomeCarouselSlideModel> = listOf(
        HomeCarouselSlideModel(
            titleResId = R.string.home_slide_range_title,
            primaryTagResId = R.string.home_slide_range_tag_primary,
            secondaryTagResId = R.string.home_slide_range_tag_secondary,
            imageResId = R.drawable.bg_home_slide_range,
            iconResId = R.drawable.ic_home_slide_range,
            illustrationResId = R.drawable.ill_home_slide_range
        ),
        HomeCarouselSlideModel(
            titleResId = R.string.home_slide_training_title,
            primaryTagResId = R.string.home_slide_training_tag_primary,
            secondaryTagResId = R.string.home_slide_training_tag_secondary,
            imageResId = R.drawable.bg_home_slide_training,
            iconResId = R.drawable.ic_home_slide_training,
            illustrationResId = R.drawable.ill_home_slide_training
        ),
        HomeCarouselSlideModel(
            titleResId = R.string.home_slide_community_title,
            primaryTagResId = R.string.home_slide_community_tag_primary,
            secondaryTagResId = R.string.home_slide_community_tag_secondary,
            imageResId = R.drawable.bg_home_slide_community,
            iconResId = R.drawable.ic_home_slide_community,
            illustrationResId = R.drawable.ill_home_slide_community
        )
    )
}

data class HomeUiState(
    val slides: List<HomeCarouselSlideModel> = emptyList()
)

data class HomeCarouselSlideModel(
    val titleResId: Int,
    val primaryTagResId: Int,
    val secondaryTagResId: Int,
    val imageResId: Int,
    val iconResId: Int,
    val illustrationResId: Int
)
