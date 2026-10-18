package com.club.archery.mobile

import android.app.Application
import com.club.archery.mobile.core.data.AppContainer

class ArcheryClubApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(applicationContext)
    }
}
