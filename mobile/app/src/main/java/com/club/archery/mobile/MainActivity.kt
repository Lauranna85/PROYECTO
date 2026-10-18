package com.club.archery.mobile

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.club.archery.mobile.core.navigation.AppDestination
import com.club.archery.mobile.core.navigation.MainNavigator
import com.club.archery.mobile.databinding.ActivityMainBinding
import com.club.archery.mobile.features.auth.presentation.AuthFragment
import com.club.archery.mobile.features.palmares.presentation.PalmaresFragment
import com.club.archery.mobile.features.classes.presentation.ClassesFragment
import com.club.archery.mobile.features.profile.presentation.ProfileFragment
import com.club.archery.mobile.features.reservations.presentation.ReservationsFragment
import com.club.archery.mobile.home.presentation.HomeFragment

class MainActivity : AppCompatActivity(), MainNavigator {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainActivityViewModel by viewModels {
        MainActivityViewModelFactory((application as ArcheryClubApplication).appContainer.authRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupBottomNavigation()
        observeViewModel(savedInstanceState == null)
    }

    override fun openDestination(destination: AppDestination) {
        if (destination.menuItemId != View.NO_ID && binding.bottomNavigation.selectedItemId != destination.menuItemId) {
            binding.bottomNavigation.selectedItemId = destination.menuItemId
        }
        viewModel.selectDestination(destination)
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            viewModel.selectDestinationByMenuItem(item.itemId)
            true
        }
    }

    private fun observeViewModel(shouldRenderInitialDestination: Boolean) {
        var renderInitialDestination = shouldRenderInitialDestination
        viewModel.screenState.observe(this) { state ->
            supportActionBar?.title = getString(state.destination.titleResId)
            binding.toolbarSubtitle.text = getString(state.destination.subtitleResId)
            binding.bottomNavigation.visibility = if (state.isAuthenticated) View.VISIBLE else View.GONE

            if (state.isAuthenticated && state.destination.menuItemId != View.NO_ID && binding.bottomNavigation.selectedItemId != state.destination.menuItemId) {
                binding.bottomNavigation.selectedItemId = state.destination.menuItemId
            }

            if (renderInitialDestination || currentDestinationTag() != state.destination.tag) {
                renderDestination(state.destination)
                renderInitialDestination = false
            }
        }
    }

    private fun renderDestination(destination: AppDestination) {
        supportFragmentManager
            .beginTransaction()
            .replace(binding.fragmentContainer.id, createFragment(destination), destination.tag)
            .commit()
    }

    private fun createFragment(destination: AppDestination): Fragment = when (destination) {
        AppDestination.Home -> HomeFragment.newInstance()
        AppDestination.Auth -> AuthFragment.newInstance()
        AppDestination.Profile -> ProfileFragment.newInstance()
        AppDestination.Reservations -> ReservationsFragment.newInstance()
        AppDestination.Classes -> ClassesFragment.newInstance()
        AppDestination.Palmares -> PalmaresFragment.newInstance()
    }

    private fun currentDestinationTag(): String? =
        supportFragmentManager.findFragmentById(binding.fragmentContainer.id)?.tag
}
