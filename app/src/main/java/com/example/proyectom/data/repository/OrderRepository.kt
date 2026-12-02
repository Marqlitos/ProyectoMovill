package com.example.proyectom.data.repository

import com.example.proyectom.model.Order
import kotlinx.coroutines.flow.Flow

interface OrderRepository {
    fun observeOrders(): Flow<List<Order>>
    suspend fun saveOrder(order: Order): Result<Order>
}
