package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repo.MediaRepository
import com.example.engine.ConversionManager

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.getInstance(application)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(application)
    val mediaRepository: MediaRepository = MediaRepository(
        mediaItemDao = database.mediaItemDao(),
        conversionJobDao = database.conversionJobDao(),
        exportPresetDao = database.exportPresetDao(),
    )
    val conversionManager: ConversionManager = ConversionManager(
        context = application,
        repository = mediaRepository,
        preferencesRepository = preferencesRepository,
    )
}

class FrameShiftApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
