package com.example.stockflow

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object RestockScheduler {

    private const val UNIQUE_WORK_NAME = "stockflow_low_stock_check"

    fun scheduleCheck(context: Context, delaySeconds: Long = 2L) {
        val request = OneTimeWorkRequestBuilder<RestockWorker>()
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
