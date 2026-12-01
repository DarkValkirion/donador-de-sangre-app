package com.ipn.upiicsa.donatesdesangre.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FirebaseFirestore
import com.ipn.upiicsa.donatesdesangre.data.local.AppDatabase
import com.ipn.upiicsa.donatesdesangre.util.NetworkMonitor
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class CleanupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val db = AppDatabase.getInstance(applicationContext)
            val firestore = FirebaseFirestore.getInstance()
            val isOnline = NetworkMonitor(applicationContext).isOnline()

            val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(365)

            val oldCompletedRequestIds = db.solicitudDao().getOldCompletedRequestIds(cutoff)
            val donationsToDelete = db.donacionDao().getDonationsToCleanup(cutoff, oldCompletedRequestIds)

            if (donationsToDelete.isNotEmpty()) {
                db.donacionDao().deleteByIds(donationsToDelete)
            }
            if (oldCompletedRequestIds.isNotEmpty()) {
                db.solicitudDao().deleteByIds(oldCompletedRequestIds)
            }

            if (isOnline) {
                donationsToDelete.forEach { id ->
                    try { firestore.collection("donaciones").document(id).delete().await() } catch (_: Exception) {}
                }
                oldCompletedRequestIds.forEach { id ->
                    try { firestore.collection("solicitudes").document(id).delete().await() } catch (_: Exception) {}
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
