package com.example.proyectom.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.proyectom.data.local.LocalAppDatabase
import com.example.proyectom.data.local.ProductEntity
import com.example.proyectom.data.local.ProductSyncOperation
import com.example.proyectom.data.local.toEntity
import com.example.proyectom.data.local.toProduct
import com.example.proyectom.model.Product
import com.example.proyectom.worker.ProductSyncWorker
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class RoomProductRepository(
    context: Context,
    private val localDatabase: LocalAppDatabase = LocalAppDatabase.getInstance(context),
    private val firebaseDatabase: FirebaseDatabase = FirebaseDatabase.getInstance()
) : ProductRepository {

    private val productDao = localDatabase.productDao()
    private val productReference = firebaseDatabase.getReference("products")
    private val connectionReference = firebaseDatabase.getReference(".info/connected")
    private val workManager = WorkManager.getInstance(context.applicationContext)

    override suspend fun getProducts(): List<Product> =
        productDao.getProducts().map(ProductEntity::toProduct)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeProducts(): Flow<List<Product>> = callbackFlow {
        val isConnected = AtomicBoolean(false)
        suspend fun cacheRemoteSnapshot(snapshot: DataSnapshot) {
            val remoteProducts = snapshot.children.mapNotNull { child ->
                val product = child.getValue(Product::class.java) ?: return@mapNotNull null
                product.copy(id = product.id.ifBlank { child.key.orEmpty() })
            }.filter { it.id.isNotBlank() }

            localDatabase.withTransaction {
                remoteProducts.forEach { product ->
                    val existing = productDao.getProduct(product.id)
                    if (existing?.pendingOperation == null) {
                        productDao.upsert(
                            product.toEntity(syncVersion = existing?.syncVersion ?: 0)
                        )
                    }
                }

                if (isConnected.get()) {
                    val remoteIds = remoteProducts.map(Product::id)
                    if (remoteIds.isEmpty()) {
                        productDao.deleteAllSyncedProducts()
                    } else {
                        productDao.deleteSyncedProductsMissingRemotely(remoteIds)
                    }
                }
            }
        }

        val connectionListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val connected = snapshot.getValue(Boolean::class.java) == true
                isConnected.set(connected)
                if (connected) {
                    launch(Dispatchers.IO) {
                        if (productDao.getPendingProducts().isNotEmpty()) {
                            enqueueSync()
                        }
                        try {
                            cacheRemoteSnapshot(productReference.get().await())
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e(TAG, "No se pudo actualizar el catálogo al reconectar.", error)
                        }
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "No se pudo consultar la conexión con Firebase.", error.toException())
            }
        }

        val productsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                launch(Dispatchers.IO) {
                    try {
                        cacheRemoteSnapshot(snapshot)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        Log.e(TAG, "No se pudo actualizar el catálogo local desde Firebase.", error)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "No se pudo observar el catálogo de Firebase.", error.toException())
            }
        }

        connectionReference.addValueEventListener(connectionListener)
        productReference.addValueEventListener(productsListener)
        launch(Dispatchers.IO) {
            if (productDao.getPendingProducts().isNotEmpty()) {
                enqueueSync()
            }
        }

        try {
            productDao.observeProducts().collect { products ->
                send(products.map(ProductEntity::toProduct))
            }
        } finally {
            connectionReference.removeEventListener(connectionListener)
            productReference.removeEventListener(productsListener)
        }
    }

    override suspend fun createProduct(product: Product): Result<Product> {
        val productWithId = product.copy(id = product.id.ifBlank { UUID.randomUUID().toString() })
        return saveProduct(productWithId)
    }

    override suspend fun updateProduct(product: Product): Result<Product> {
        if (product.id.isBlank()) {
            return Result.failure(IllegalArgumentException("El producto debe tener un identificador."))
        }
        return saveProduct(product)
    }

    override suspend fun deleteProduct(productId: String): Result<Unit> {
        if (productId.isBlank()) {
            return Result.failure(IllegalArgumentException("El producto debe tener un identificador."))
        }

        return try {
            localDatabase.withTransaction {
                val existing = productDao.getProduct(productId)
                val tombstone = (existing?.toProduct() ?: Product(id = productId)).toEntity(
                    pendingOperation = ProductSyncOperation.DELETE,
                    syncVersion = (existing?.syncVersion ?: 0) + 1,
                    isDeleted = true
                )
                productDao.upsert(tombstone)
            }
            enqueueSync()
            Result.success(Unit)
        } catch (error: Exception) {
            Log.e(TAG, "No se pudo eliminar el producto localmente.", error)
            Result.failure(error)
        }
    }

    private suspend fun saveProduct(product: Product): Result<Product> = try {
        localDatabase.withTransaction {
            val existing = productDao.getProduct(product.id)
            productDao.upsert(
                product.toEntity(
                    pendingOperation = ProductSyncOperation.UPSERT,
                    syncVersion = (existing?.syncVersion ?: 0) + 1
                )
            )
        }
        enqueueSync()
        Result.success(product)
    } catch (error: Exception) {
        Log.e(TAG, "No se pudo guardar el producto localmente.", error)
        Result.failure(error)
    }

    private fun enqueueSync() {
        val request = OneTimeWorkRequestBuilder<ProductSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(
                androidx.work.BackoffPolicy.EXPONENTIAL,
                30,
                TimeUnit.SECONDS
            )
            .build()

        workManager.enqueueUniqueWork(
            ProductSyncWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    private companion object {
        const val TAG = "RoomProductRepository"
    }
}
