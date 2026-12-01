package com.example.proyectom.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.proyectom.model.Product

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double,
    val category: String,
    val description: String,
    val imagePath: String,
    val imageUrl: String,
    val sellerId: String,
    val sellerName: String,
    val isDeleted: Boolean = false,
    val pendingOperation: String? = null,
    val syncVersion: Long = 0
)

object ProductSyncOperation {
    const val UPSERT = "UPSERT"
    const val DELETE = "DELETE"
}

fun ProductEntity.toProduct(): Product = Product(
    id = id,
    name = name,
    price = price,
    category = category,
    description = description,
    imagePath = imagePath,
    imageUrl = imageUrl,
    sellerId = sellerId,
    sellerName = sellerName
)

fun Product.toEntity(
    pendingOperation: String? = null,
    syncVersion: Long = 0,
    isDeleted: Boolean = false
): ProductEntity = ProductEntity(
    id = id,
    name = name,
    price = price,
    category = category,
    description = description,
    imagePath = imagePath,
    imageUrl = imageUrl,
    sellerId = sellerId,
    sellerName = sellerName,
    isDeleted = isDeleted,
    pendingOperation = pendingOperation,
    syncVersion = syncVersion
)
