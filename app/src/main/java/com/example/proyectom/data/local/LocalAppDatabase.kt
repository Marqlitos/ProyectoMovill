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

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUser(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUser(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE pendingOperation IS NOT NULL ORDER BY syncVersion")
    suspend fun getPendingUsers(): List<UserEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)

    @Query(
        """
        UPDATE users
        SET pendingOperation = NULL
        WHERE id = :id AND syncVersion = :syncVersion
        """
    )
    suspend fun markSynced(id: String, syncVersion: Long): Int
}

@Dao
interface ChatDao {
    @Query(
        """
        SELECT * FROM chat_summaries
        WHERE buyerId = :userId OR sellerId = :userId
        ORDER BY lastTimestamp DESC
        """
    )
    fun observeUserChats(userId: String): Flow<List<ChatSummaryEntity>>

    @Query("SELECT * FROM chat_summaries WHERE chatId = :chatId LIMIT 1")
    suspend fun getChat(chatId: String): ChatSummaryEntity?

    @Query("SELECT * FROM chat_summaries WHERE pendingOperation IS NOT NULL ORDER BY syncVersion")
    suspend fun getPendingChats(): List<ChatSummaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChat(chat: ChatSummaryEntity)

    @Query(
        """
        UPDATE chat_summaries
        SET pendingOperation = NULL
        WHERE chatId = :chatId AND syncVersion = :syncVersion
        """
    )
    suspend fun markChatSynced(chatId: String, syncVersion: Long): Int

    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY timestamp ASC")
    fun observeMessages(chatId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE messageId = :messageId LIMIT 1")
    suspend fun getMessage(messageId: String): ChatMessageEntity?

    @Query("SELECT * FROM chat_messages WHERE pendingOperation IS NOT NULL ORDER BY timestamp ASC")
    suspend fun getPendingMessages(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Query(
        """
        UPDATE chat_messages
        SET pendingOperation = NULL
        WHERE messageId = :messageId AND syncVersion = :syncVersion
        """
    )
    suspend fun markMessageSynced(messageId: String, syncVersion: Long): Int
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getOrder(id: String): OrderEntity?

    @Query("SELECT * FROM orders WHERE pendingOperation IS NOT NULL ORDER BY createdAtMillis ASC")
    suspend fun getPendingOrders(): List<OrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(order: OrderEntity)

    @Query(
        """
        UPDATE orders
        SET pendingOperation = NULL
        WHERE id = :id AND syncVersion = :syncVersion
        """
    )
    suspend fun markSynced(id: String, syncVersion: Long): Int
}

@Database(
    entities = [
        ProductEntity::class,
        UserEntity::class,
        ChatSummaryEntity::class,
        ChatMessageEntity::class,
        OrderEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LocalAppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun userDao(): UserDao
    abstract fun chatDao(): ChatDao
    abstract fun orderDao(): OrderDao

    companion object {
        @Volatile
        private var instance: LocalAppDatabase? = null

        fun getInstance(context: Context): LocalAppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalAppDatabase::class.java,
                    "proyectom.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
