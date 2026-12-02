package com.example.proyectom.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.proyectom.data.local.ChatMessageEntity
import com.example.proyectom.data.local.ChatSummaryEntity
import com.example.proyectom.data.local.ChatSyncOperation
import com.example.proyectom.data.local.LocalAppDatabase
import com.example.proyectom.data.local.toChatMessage
import com.example.proyectom.data.local.toChatSummary
import com.example.proyectom.data.local.toEntity
import com.example.proyectom.model.ChatMessage
import com.example.proyectom.model.ChatSummary
import com.example.proyectom.worker.SyncScheduler
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

class RoomChatRepository(
    context: Context,
    private val localDatabase: LocalAppDatabase = LocalAppDatabase.getInstance(context),
    private val firebaseDatabase: FirebaseDatabase = FirebaseDatabase.getInstance()
) : ChatRepository {

    private val appContext = context.applicationContext
    private val chatDao = localDatabase.chatDao()
    private val chatsRef = firebaseDatabase.getReference("chats")
    private val connectionRef = firebaseDatabase.getReference(".info/connected")

    override suspend fun getOrCreateChat(
        productId: String,
        productName: String,
        buyerId: String,
        buyerName: String,
        sellerId: String,
        sellerName: String
    ): String {
        val chatId = "${productId}_${buyerId}_${sellerId}"

        val existingLocal = chatDao.getChat(chatId)
        if (existingLocal != null) {
            return chatId
        }

        val remoteSnapshot = try {
            withTimeoutOrNull(2000L) {
                chatsRef.child(chatId).get().await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo consultar el chat remoto; se creará localmente en Room.", e)
            null
        }

        if (remoteSnapshot != null && remoteSnapshot.exists()) {
            val remoteSummary = remoteSnapshot.getValue(ChatSummary::class.java)
            if (remoteSummary != null) {
                localDatabase.withTransaction {
                    chatDao.upsertChat(
                        remoteSummary.copy(chatId = remoteSummary.chatId.ifBlank { chatId }).toEntity()
                    )
                    cacheMessagesSnapshot(chatId, remoteSnapshot.child("messages"))
                }
                return chatId
            }
        }

        val newSummary = ChatSummary(
            chatId = chatId,
            productId = productId,
            productName = productName,
            buyerId = buyerId,
            buyerName = buyerName,
            sellerId = sellerId,
            sellerName = sellerName,
            lastMessage = "Conversación iniciada",
            lastTimestamp = System.currentTimeMillis()
        )

        localDatabase.withTransaction {
            if (chatDao.getChat(chatId) == null) {
                chatDao.upsertChat(
                    newSummary.toEntity(
                        pendingOperation = ChatSyncOperation.UPSERT,
                        syncVersion = 1L
                    )
                )
            }
        }

        SyncScheduler.enqueueChatSync(appContext)
        return chatId
    }

    override fun observeUserChats(userId: String): Flow<List<ChatSummary>> = callbackFlow {
        suspend fun cacheChatsSnapshot(snapshot: DataSnapshot) {
            localDatabase.withTransaction {
                for (child in snapshot.children) {
                    val summary = child.getValue(ChatSummary::class.java) ?: continue
                    val resolvedChatId = summary.chatId.ifBlank { child.key.orEmpty() }
                    if (resolvedChatId.isBlank()) continue

                    if (summary.buyerId == userId || summary.sellerId == userId) {
                        val existing = chatDao.getChat(resolvedChatId)
                        if (existing?.pendingOperation == null) {
                            chatDao.upsertChat(
                                summary.copy(chatId = resolvedChatId).toEntity(
                                    syncVersion = existing?.syncVersion ?: 0L
                                )
                            )
                        }
                        cacheMessagesSnapshot(resolvedChatId, child.child("messages"))
                    }
                }
            }
        }

        val connectionListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val connected = snapshot.getValue(Boolean::class.java) == true
                if (connected) {
                    launch(Dispatchers.IO) {
                        if (chatDao.getPendingChats().isNotEmpty() || chatDao.getPendingMessages().isNotEmpty()) {
                            SyncScheduler.enqueueChatSync(appContext)
                        }
                        try {
                            cacheChatsSnapshot(chatsRef.get().await())
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "No se pudo refrescar chats al reconectar.", e)
                        }
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Error observando conexión de chats.", error.toException())
            }
        }

        val chatsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                launch(Dispatchers.IO) {
                    try {
                        cacheChatsSnapshot(snapshot)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Error guardando chats en Room.", e)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Error observando chats en Firebase.", error.toException())
            }
        }

        connectionRef.addValueEventListener(connectionListener)
        chatsRef.addValueEventListener(chatsListener)

        launch(Dispatchers.IO) {
            if (chatDao.getPendingChats().isNotEmpty() || chatDao.getPendingMessages().isNotEmpty()) {
                SyncScheduler.enqueueChatSync(appContext)
            }
        }

        try {
            chatDao.observeUserChats(userId).collect { entities ->
                send(entities.map(ChatSummaryEntity::toChatSummary))
            }
        } finally {
            connectionRef.removeEventListener(connectionListener)
            chatsRef.removeEventListener(chatsListener)
        }
    }

    override fun observeMessages(chatId: String): Flow<List<ChatMessage>> = callbackFlow {
        val messagesRef = chatsRef.child(chatId).child("messages")

        val messagesListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                launch(Dispatchers.IO) {
                    try {
                        localDatabase.withTransaction {
                            cacheMessagesSnapshot(chatId, snapshot)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Error guardando mensajes en Room.", e)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Error observando mensajes en Firebase.", error.toException())
            }
        }

        messagesRef.addValueEventListener(messagesListener)

        launch(Dispatchers.IO) {
            if (chatDao.getPendingMessages().isNotEmpty()) {
                SyncScheduler.enqueueChatSync(appContext)
            }
        }

        try {
            chatDao.observeMessages(chatId).collect { entities ->
                send(entities.map(ChatMessageEntity::toChatMessage))
            }
        } finally {
            messagesRef.removeEventListener(messagesListener)
        }
    }

    override suspend fun sendMessage(
        chatId: String,
        senderId: String,
        senderName: String,
        text: String
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return

        val now = System.currentTimeMillis()
        val messageId = UUID.randomUUID().toString()

        localDatabase.withTransaction {
            val chat = chatDao.getChat(chatId)
            val newMessage = ChatMessage(
                messageId = messageId,
                senderId = senderId,
                senderName = senderName,
                text = cleanText,
                timestamp = now
            )

            chatDao.upsertMessage(
                newMessage.toEntity(
                    chatId = chatId,
                    pendingOperation = ChatSyncOperation.UPSERT,
                    syncVersion = 1L
                )
            )

            if (chat != null) {
                val unreadByBuyer = when (senderId) {
                    chat.buyerId -> false
                    chat.sellerId -> true
                    else -> true
                }
                val unreadBySeller = when (senderId) {
                    chat.buyerId -> true
                    chat.sellerId -> false
                    else -> true
                }

                chatDao.upsertChat(
                    chat.copy(
                        lastMessage = cleanText,
                        lastTimestamp = now,
                        lastSenderId = senderId,
                        unreadByBuyer = unreadByBuyer,
                        unreadBySeller = unreadBySeller,
                        pendingOperation = ChatSyncOperation.UPSERT,
                        syncVersion = chat.syncVersion + 1
                    )
                )
            }
        }

        SyncScheduler.enqueueChatSync(appContext)
    }

    override suspend fun markChatAsRead(chatId: String, userId: String) {
        var updated = false
        localDatabase.withTransaction {
            val chat = chatDao.getChat(chatId) ?: return@withTransaction
            val newUnreadByBuyer = if (userId == chat.buyerId) false else chat.unreadByBuyer
            val newUnreadBySeller = if (userId == chat.sellerId) false else chat.unreadBySeller

            if (newUnreadByBuyer != chat.unreadByBuyer || newUnreadBySeller != chat.unreadBySeller) {
                chatDao.upsertChat(
                    chat.copy(
                        unreadByBuyer = newUnreadByBuyer,
                        unreadBySeller = newUnreadBySeller,
                        pendingOperation = ChatSyncOperation.UPSERT,
                        syncVersion = chat.syncVersion + 1
                    )
                )
                updated = true
            }
        }

        if (updated) {
            SyncScheduler.enqueueChatSync(appContext)
        }
    }

    private suspend fun cacheMessagesSnapshot(chatId: String, messagesSnapshot: DataSnapshot) {
        for (msgChild in messagesSnapshot.children) {
            val message = msgChild.getValue(ChatMessage::class.java) ?: continue
            val resolvedMsgId = message.messageId.ifBlank { msgChild.key.orEmpty() }
            if (resolvedMsgId.isBlank()) continue

            val existingMsg = chatDao.getMessage(resolvedMsgId)
            if (existingMsg?.pendingOperation == null) {
                chatDao.upsertMessage(
                    message.copy(messageId = resolvedMsgId).toEntity(
                        chatId = chatId,
                        syncVersion = existingMsg?.syncVersion ?: 0L
                    )
                )
            }
        }
    }

    private companion object {
        const val TAG = "RoomChatRepository"
    }
}
