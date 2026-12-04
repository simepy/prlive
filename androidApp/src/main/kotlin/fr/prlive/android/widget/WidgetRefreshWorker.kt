package fr.prlive.android.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import fr.prlive.android.prLiveApp
import fr.prlive.shared.util.catchingNonCancellation
import java.util.concurrent.TimeUnit

/** Refreshes widget data every 15 minutes (the shortest period allowed by WorkManager). */
class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        applicationContext.prLiveApp.let { app -> app.localStore.reloadCity()?.let { city -> catchingNonCancellation { app.repository.refresh(city) } } }
        PRWidgetUpdater.updateAllNow(applicationContext)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "pr_widget_refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
