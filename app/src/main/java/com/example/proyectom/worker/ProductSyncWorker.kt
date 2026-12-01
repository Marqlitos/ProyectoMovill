package com.example.proyectom.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.proyectom.data.local.LocalAppDatabase
import com.example.proyectom.data.local.ProductSyncOperation
import com.example.proyectom.data.local.toProduct
import com.example.proyectom.util.ProductImageUploader
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class ProductSyncWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        val productDao = LocalAppDatabase.getInstance(applicationContext).productDao()
        val productsReference = FirebaseDatabase.getInstance().getReference("products")

        return try {
            while (true) {
                val pendingProducts = productDao.getPendingProducts()
                if (pendingProducts.isEmpty()) break

                for (pendingProduct in pendingProducts) {
                    when (pendingProduct.pendingOperation) {
                        ProductSyncOperation.UPSERT -> {
                            var product = pendingProduct.toProduct()
                            if (product.imagePath.isNotBlank() && product.imageUrl.isBlank()) {
                                val imageUrl = ProductImageUploader.upload(
                                    product.imagePath,
                                    product.id
                                ).getOrElse { throw it }
                                product = product.copy(imageUrl = imageUrl)
                            }

                            productsReference.child(product.id).setValue(product).await()
                            productDao.markSynced(
                                id = product.id,
                                syncVersion = pendingProduct.syncVersion,
                                imageUrl = product.imageUrl.takeIf { it.isNotBlank() }
                            )
                        }

                        ProductSyncOperation.DELETE -> {
                            productsReference.child(pendingProduct.id).removeValue().await()
                            ProductImageUploader.delete(pendingProduct.id).onFailure { error ->
                                Log.w(TAG, "No se pudo borrar la imagen remota del producto.", error)
                            }
                            productDao.removeSyncedTombstone(
                                id = pendingProduct.id,
                                syncVersion = pendingProduct.syncVersion
                            )
                        }

                        else -> {
                            Log.e(
                                TAG,
                                "Operación local desconocida para el producto ${pendingProduct.id}."
                            )
                            return Result.failure()
                        }
                    }
                }
            }

            Result.success()
        } catch (error: Exception) {
            Log.e(TAG, "No se pudo sincronizar el catálogo con Firebase; se reintentará.", error)
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "product_catalog_sync"
        private const val TAG = "ProductSyncWorker"
    }
}
