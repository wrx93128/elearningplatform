package com.example.e_learning_platform.course.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.e_learning_platform.course.api.CourseApiService
import java.util.concurrent.TimeUnit

/** Zadanie w tle (WorkManager) sprawdzające, czy na serwerze pojawiły się nowe materiały. */
class NewMaterialsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val checker = NewMaterialsChecker(
            apiService = CourseApiService.default,
            snapshotStore = SharedPrefsCourseSnapshotStore(applicationContext)
        )
        val result = checker.check()
        if (result.isFailure) {
            return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
        MaterialsNotifier(applicationContext).notify(result.getOrDefault(emptyList()))
        return Result.success()
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}

object NewMaterialsScheduler {

    private const val PERIODIC_WORK_NAME = "new_materials_periodic_check"
    private const val ONE_TIME_WORK_NAME = "new_materials_check_now"

    /** Minimalny interwał dozwolony przez WorkManager to 15 minut. */
    private const val CHECK_INTERVAL_MINUTES = 15L

    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun schedulePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<NewMaterialsWorker>(
            CHECK_INTERVAL_MINUTES, TimeUnit.MINUTES
        )
            .setConstraints(networkConstraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun checkNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<NewMaterialsWorker>()
            .setConstraints(networkConstraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            ONE_TIME_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).apply {
            cancelUniqueWork(PERIODIC_WORK_NAME)
            cancelUniqueWork(ONE_TIME_WORK_NAME)
        }
    }
}
