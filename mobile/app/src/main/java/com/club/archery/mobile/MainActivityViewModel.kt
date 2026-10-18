package com.club.archery.mobile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.club.archery.mobile.core.navigation.AppDestination
import com.club.archery.mobile.features.auth.data.AuthRepository
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class MainActivityViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _screenState = MutableLiveData(
        MainScreenState.fromSession(authRepository.sessionState.value)
    )
    val screenState: LiveData<MainScreenState> = _screenState

    init {
        authRepository.sessionState
            .onEach { sessionState ->
                val currentDestination = _screenState.value?.destination ?: AppDestination.Auth
                val resolvedDestination = when {
                    !sessionState.isAuthenticated -> AppDestination.Auth
                    currentDestination == AppDestination.Auth -> AppDestination.Home
                    else -> currentDestination
                }

                _screenState.value = MainScreenState(
                    destination = resolvedDestination,
                    isAuthenticated = sessionState.isAuthenticated,
                    isSessionBootstrapping = sessionState.isBootstrapping
                )
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            authRepository.bootstrapSession()
        }
    }

    fun selectDestinationByMenuItem(menuItemId: Int) {
        selectDestination(AppDestination.fromMenuItemId(menuItemId))
    }

    fun selectDestination(destination: AppDestination) {
        val isAuthenticated = _screenState.value?.isAuthenticated == true
        if (!isAuthenticated && destination != AppDestination.Auth) {
            _screenState.value = _screenState.value?.copy(destination = AppDestination.Auth)
            return
        }

        if (_screenState.value?.destination == destination) {
            return
        }

        _screenState.value = _screenState.value?.copy(destination = destination)
    }
}

data class MainScreenState(
    val destination: AppDestination = AppDestination.Auth,
    val isAuthenticated: Boolean = false,
    val isSessionBootstrapping: Boolean = false
) {
    companion object {
        fun fromSession(sessionState: com.club.archery.mobile.features.auth.data.AuthSessionState): MainScreenState {
            val destination = if (sessionState.isAuthenticated) AppDestination.Home else AppDestination.Auth
            return MainScreenState(
                destination = destination,
                isAuthenticated = sessionState.isAuthenticated,
                isSessionBootstrapping = sessionState.isBootstrapping
            )
        }
    }
}
