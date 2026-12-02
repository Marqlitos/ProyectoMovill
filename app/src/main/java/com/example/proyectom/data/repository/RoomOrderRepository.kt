package com.example.proyectom.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.proyectom.data.local.LocalAppDatabase
import com.example.proyectom.data.local.OrderSyncOperation
import com.example.proyectom.data.local.toEntity
import com.example.proyectom.data.local.toOrder
import com.example.proyectom.model.Order
import com.example.proyectom.worker.SyncScheduler
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomOrderRepository(
    context: Context,
    private val localDatabase: LocalAppDatabase = LocalAppDatabase.getInstance(context),
    private val gson: Gson = Gson()
) : OrderRepository {

    private val appContext = context.applicationContext
    private val orderDao = localDatabase.orderDao()

    override fun observeOrders(): Flow<List<Order>> =
        orderDao.observeOrders().map { entities ->
            entities.map { it.toOrder(gson) }
        }

    override suspend fun saveOrder(order: Order): Result<Order> {
        return try {
            localDatabase.withTransaction {
                val existing = orderDao.getOrder(order.id)
                orderDao.upsert(
                    order.toEntity(
                        gson = gson,
                        pendingOperation = OrderSyncOperation.UPSERT,
                        syncVersion = (existing?.syncVersion ?: 0L) + 1L
                    )
                )
            }
            SyncScheduler.enqueueOrderSync(appContext)
            Result.success(order)
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo guardar la orden en Room.", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "RoomOrderRepository"
    }
}
