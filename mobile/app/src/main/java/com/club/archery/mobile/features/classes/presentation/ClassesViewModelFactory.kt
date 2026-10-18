package com.club.archery.mobile.features.classes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.club.archery.mobile.features.auth.data.AuthRepository
import com.club.archery.mobile.features.classes.data.ClassRepository

class ClassesViewModelFactory(
    private val classRepository: ClassRepository,
    private val authRepository: AuthRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ClassesViewModel::class.java)) {
            return ClassesViewModel(
                classRepository = classRepository,
                authRepository = authRepository
            ) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
