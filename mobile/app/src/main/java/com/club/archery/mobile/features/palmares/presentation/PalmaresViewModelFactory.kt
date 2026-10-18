package com.club.archery.mobile.features.palmares.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.club.archery.mobile.features.palmares.data.FataRepository

class PalmaresViewModelFactory(
    private val fataRepository: FataRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PalmaresViewModel::class.java)) {
            return PalmaresViewModel(fataRepository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
