package com.productivityhub.mobile.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.core.FeaturePreferences
import com.productivityhub.mobile.data.SuitePaths
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.concurrent.TimeUnit

class GitSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val featurePrefs = FeaturePreferences(applicationContext)
        if (!featurePrefs.isEnabled(FeatureModule.GIT_SYNC).first()) {
            return Result.success()
        }

        val config = GitCredentialsStore(applicationContext).load()
        if (!config.isConfigured) {
            return Result.success()
        }

        val paths = SuitePaths(File(applicationContext.filesDir, "suite"))
        val manager = GitSyncManager(paths)

        return when (manager.sync(config)) {
            is SyncResult.Success -> Result.success()
            is SyncResult.Offline -> Result.retry()
            is SyncResult.Conflict -> Result.failure()
            is SyncResult.NeedsConfig -> Result.success()
            is SyncResult.Error -> Result.retry()
        }
    }
}

object GitSyncScheduler {
    private const val WORK_NAME = "productivity_hub_git_sync"

    fun schedule(context: Context, intervalMinutes: Long = 30L) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<GitSyncWorker>(
            intervalMinutes.coerceAtLeast(15L),
            TimeUnit.MINUTES,
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
