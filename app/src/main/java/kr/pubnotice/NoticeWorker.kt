package kr.pubnotice

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class NoticeWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        return try {
            if (!Prefs.notifyEnabled(applicationContext) || !Prefs.inWindow(applicationContext)) {
                return Result.success()
            }
            Checker.run(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

object Scheduler {
    fun start(c: Context) {
        val minutes = maxOf(15, Prefs.intervalMin(c)).toLong()
        val req = PeriodicWorkRequestBuilder<NoticeWorker>(minutes, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            )
            .build()
        WorkManager.getInstance(c)
            .enqueueUniquePeriodicWork("notice-check", ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}
