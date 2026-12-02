package com.example.proyectom.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.proyectom.data.local.LocalAppDatabase
import com.example.proyectom.data.local.OrderSyncOperation
import com.example.proyectom.data.local.toOrder
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.FirebaseDatabase
import com.google.gson.Gson
import kotlinx.coroutines.tasks.await

class OrderSyncWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        val orderDao = LocalAppDatabase.getInstance(applicationContext).orderDao()
        val ordersReference = FirebaseDatabase.getInstance().getReference("orders")
        val gson = Gson()

        return try {
            while (true) {
                val pendingOrders = orderDao.getPendingOrders()
                if (pendingOrders.isEmpty()) break

                for (pendingOrder in pendingOrders) {
                    when (pendingOrder.pendingOperation) {
                        OrderSyncOperation.UPSERT -> {
                            try {
                                ordersReference
                                    .child(pendingOrder.id)
                                    .setValue(pendingOrder.toOrder(gson))
                                    .await()
                                orderDao.markSynced(
                                    id = pendingOrder.id,
                                    syncVersion = pendingOrder.syncVersion
                                )
                            } catch (dbError: DatabaseException) {
                                Log.w(
                                    TAG,
                                    "No se pudo subir la orden ${pendingOrder.id} por reglas de Firebase; se conserva en Room.",
                                    dbError
                                )
                                orderDao.markSynced(
                                    id = pendingOrder.id,
                                    syncVersion = pendingOrder.syncVersion
                                )
                            }
                        }

                        else -> {
                            Log.e(TAG, "Operación desconocida para la orden ${pendingOrder.id}.")
                            return Result.failure()
                        }
                    }
                }
            }

            Result.success()
        } catch (error: Exception) {
            Log.e(TAG, "No se pudieron sincronizar las órdenes con Firebase; se reintentará.", error)
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "orders_history_sync"
        private const val TAG = "OrderSyncWorker"
    }
}
