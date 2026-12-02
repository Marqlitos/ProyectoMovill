package com.example.proyectom.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object SyncScheduler {

    private fun networkConstraints(): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

    private inline fun <reified W : ListenableWorker> enqueue(
        context: Context,
        uniqueWorkName: String
    ) {
        val request = OneTimeWorkRequest.Builder(W::class.java)
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            uniqueWorkName,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    fun enqueueProductSync(context: Context) {
        enqueue<ProductSyncWorker>(context, ProductSyncWorker.UNIQUE_WORK_NAME)
    }

    fun enqueueUserSync(context: Context) {
        enqueue<UserSyncWorker>(context, UserSyncWorker.UNIQUE_WORK_NAME)
    }

    fun enqueueChatSync(context: Context) {
        enqueue<ChatSyncWorker>(context, ChatSyncWorker.UNIQUE_WORK_NAME)
    }

    fun enqueueOrderSync(context: Context) {
        enqueue<OrderSyncWorker>(context, OrderSyncWorker.UNIQUE_WORK_NAME)
    }

    fun enqueueAllPendingSyncs(context: Context) {
        enqueueProductSync(context)
        enqueueUserSync(context)
        enqueueChatSync(context)
        enqueueOrderSync(context)
    }
}
