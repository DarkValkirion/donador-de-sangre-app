package com.ipn.upiicsa.donatesdesangre

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.ipn.upiicsa.donatesdesangre.data.local.AppDatabase
import com.ipn.upiicsa.donatesdesangre.data.local.UserPreferences
import com.ipn.upiicsa.donatesdesangre.data.repository.AppRepository
import com.ipn.upiicsa.donatesdesangre.worker.CleanupWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class DonatesApp : Application() {
    lateinit var repository: AppRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        val prefs = UserPreferences(this)
        repository = AppRepository(this, db, prefs)

        CoroutineScope(Dispatchers.Main).launch {
            val isDark = prefs.darkModeFlow.first()
            AppCompatDelegate.setDefaultNightMode(
                if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        val cleanupWork = PeriodicWorkRequestBuilder<CleanupWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "daily_365_cleanup",
            ExistingPeriodicWorkPolicy.KEEP,
            cleanupWork
        )
    }
}
