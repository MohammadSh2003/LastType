package com.example

import android.app.Application
import com.example.data.clipboard.ClipboardHelper
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DraftRepository

class AppContainer(application: Application) {
    private val database: AppDatabase = AppDatabase.getInstance(application)
    val draftRepository: DraftRepository = DraftRepository(database.draftDao())
    val userPreferences: UserPreferencesRepository = UserPreferencesRepository(application)
    val clipboardHelper: ClipboardHelper = ClipboardHelper(application)
}

class CopyNevisApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
