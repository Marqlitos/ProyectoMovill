package com.example.proyectom.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.proyectom.data.local.ChatSyncOperation
import com.example.proyectom.data.local.LocalAppDatabase
import com.example.proyectom.data.local.toChatMessage
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class ChatSyncWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        val chatDao = LocalAppDatabase.getInstance(applicationContext).chatDao()
        val chatsReference = FirebaseDatabase.getInstance().getReference("chats")

        return try {
            while (true) {
                val pendingChats = chatDao.getPendingChats()
                val pendingMessages = chatDao.getPendingMessages()
                if (pendingChats.isEmpty() && pendingMessages.isEmpty()) break

                for (pendingChat in pendingChats) {
                    if (pendingChat.pendingOperation != ChatSyncOperation.UPSERT) {
                        Log.e(TAG, "Operación desconocida para chat ${pendingChat.chatId}.")
                        return Result.failure()
                    }

                    val summaryUpdates = mapOf<String, Any>(
                        "chatId" to pendingChat.chatId,
                        "productId" to pendingChat.productId,
                        "productName" to pendingChat.productName,
                        "buyerId" to pendingChat.buyerId,
                        "buyerName" to pendingChat.buyerName,
                        "sellerId" to pendingChat.sellerId,
                        "sellerName" to pendingChat.sellerName,
                        "lastMessage" to pendingChat.lastMessage,
                        "lastTimestamp" to pendingChat.lastTimestamp,
                        "lastSenderId" to pendingChat.lastSenderId,
                        "unreadByBuyer" to pendingChat.unreadByBuyer,
                        "unreadBySeller" to pendingChat.unreadBySeller
                    )

                    chatsReference
                        .child(pendingChat.chatId)
                        .updateChildren(summaryUpdates)
                        .await()

                    chatDao.markChatSynced(
                        chatId = pendingChat.chatId,
                        syncVersion = pendingChat.syncVersion
                    )
                }

                for (pendingMessage in pendingMessages) {
                    if (pendingMessage.pendingOperation != ChatSyncOperation.UPSERT) {
                        Log.e(TAG, "Operación desconocida para mensaje ${pendingMessage.messageId}.")
                        return Result.failure()
                    }

                    chatsReference
                        .child(pendingMessage.chatId)
                        .child("messages")
                        .child(pendingMessage.messageId)
                        .setValue(pendingMessage.toChatMessage())
                        .await()

                    chatDao.markMessageSynced(
                        messageId = pendingMessage.messageId,
                        syncVersion = pendingMessage.syncVersion
                    )
                }
            }

            Result.success()
        } catch (error: Exception) {
            Log.e(TAG, "No se pudieron sincronizar los chats con Firebase; se reintentará.", error)
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "chat_messages_sync"
        private const val TAG = "ChatSyncWorker"
    }
}
