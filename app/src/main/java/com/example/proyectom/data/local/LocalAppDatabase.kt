package com.example.proyectom.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY name COLLATE NOCASE")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY name COLLATE NOCASE")
    suspend fun getProducts(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE pendingOperation IS NOT NULL ORDER BY syncVersion")
    suspend fun getPendingProducts(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProduct(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: ProductEntity)

    @Query(
        """
        UPDATE products
        SET pendingOperation = NULL, imageUrl = COALESCE(:imageUrl, imageUrl)
        WHERE id = :id AND syncVersion = :syncVersion AND isDeleted = 0
        """
    )
    suspend fun markSynced(id: String, syncVersion: Long, imageUrl: String?): Int

    @Query(
        """
        DELETE FROM products
        WHERE id = :id AND syncVersion = :syncVersion
          AND isDeleted = 1 AND pendingOperation = 'DELETE'
        """
    )
    suspend fun removeSyncedTombstone(id: String, syncVersion: Long): Int

    @Query("DELETE FROM products WHERE pendingOperation IS NULL")
    suspend fun deleteAllSyncedProducts()

    @Query("DELETE FROM products WHERE pendingOperation IS NULL AND id NOT IN (:remoteIds)")
    suspend fun deleteSyncedProductsMissingRemotely(remoteIds: List<String>)
}

@Database(entities = [ProductEntity::class], version = 1, exportSchema = false)
abstract class LocalAppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao

    companion object {
        @Volatile
        private var instance: LocalAppDatabase? = null

        fun getInstance(context: Context): LocalAppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalAppDatabase::class.java,
                    "proyectom.db"
                ).build().also { instance = it }
            }
    }
}
