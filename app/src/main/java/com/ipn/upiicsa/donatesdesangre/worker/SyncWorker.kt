package com.ipn.upiicsa.donatesdesangre.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ipn.upiicsa.donatesdesangre.data.local.AppDatabase
import com.ipn.upiicsa.donatesdesangre.data.local.UserPreferences
import com.ipn.upiicsa.donatesdesangre.data.repository.AppRepository

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val repo = AppRepository(
                applicationContext,
                AppDatabase.getInstance(applicationContext),
                UserPreferences(applicationContext)
            )
            repo.syncPendingChanges()
            repo.refreshRemoteData()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
