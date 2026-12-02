package com.example.proyectom.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.proyectom.model.CartItem
import com.example.proyectom.model.Order
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val itemsJson: String,
    val paymentMethod: String,
    val expressDelivery: Boolean,
    val giftWrap: Boolean,
    val taxInvoice: Boolean,
    val deliveryTime: String,
    val totalAmount: Double,
    val date: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val pendingOperation: String? = null,
    val syncVersion: Long = 0
)

object OrderSyncOperation {
    const val UPSERT = "UPSERT"
}

private val cartItemListType = object : TypeToken<List<CartItem>>() {}.type

fun OrderEntity.toOrder(gson: Gson): Order {
    val parsedItems: List<CartItem> = try {
        gson.fromJson(itemsJson, cartItemListType) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
    return Order(
        id = id,
        customerName = customerName,
        items = parsedItems,
        paymentMethod = paymentMethod,
        expressDelivery = expressDelivery,
        giftWrap = giftWrap,
        taxInvoice = taxInvoice,
        deliveryTime = deliveryTime,
        totalAmount = totalAmount,
        date = date
    )
}

fun Order.toEntity(
    gson: Gson,
    createdAtMillis: Long = System.currentTimeMillis(),
    pendingOperation: String? = null,
    syncVersion: Long = 0
): OrderEntity = OrderEntity(
    id = id,
    customerName = customerName,
    itemsJson = gson.toJson(items),
    paymentMethod = paymentMethod,
    expressDelivery = expressDelivery,
    giftWrap = giftWrap,
    taxInvoice = taxInvoice,
    deliveryTime = deliveryTime,
    totalAmount = totalAmount,
    date = date,
    createdAtMillis = createdAtMillis,
    pendingOperation = pendingOperation,
    syncVersion = syncVersion
)
