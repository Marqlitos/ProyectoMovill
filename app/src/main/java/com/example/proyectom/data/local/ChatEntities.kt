package com.example.proyectom.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.proyectom.model.ChatMessage
import com.example.proyectom.model.ChatSummary

@Entity(tableName = "chat_summaries")
data class ChatSummaryEntity(
    @PrimaryKey val chatId: String,
    val productId: String,
    val productName: String,
    val buyerId: String,
    val buyerName: String,
    val sellerId: String,
    val sellerName: String,
    val lastMessage: String,
    val lastTimestamp: Long,
    val lastSenderId: String,
    val unreadByBuyer: Boolean,
    val unreadBySeller: Boolean,
    val pendingOperation: String? = null,
    val syncVersion: Long = 0
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["chatId"])]
)
data class ChatMessageEntity(
    @PrimaryKey val messageId: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestamp: Long,
    val pendingOperation: String? = null,
    val syncVersion: Long = 0
)

object ChatSyncOperation {
    const val UPSERT = "UPSERT"
}

fun ChatSummaryEntity.toChatSummary(): ChatSummary = ChatSummary(
    chatId = chatId,
    productId = productId,
    productName = productName,
    buyerId = buyerId,
    buyerName = buyerName,
    sellerId = sellerId,
    sellerName = sellerName,
    lastMessage = lastMessage,
    lastTimestamp = lastTimestamp,
    lastSenderId = lastSenderId,
    unreadByBuyer = unreadByBuyer,
    unreadBySeller = unreadBySeller
)

fun ChatSummary.toEntity(
    pendingOperation: String? = null,
    syncVersion: Long = 0
): ChatSummaryEntity = ChatSummaryEntity(
    chatId = chatId,
    productId = productId,
    productName = productName,
    buyerId = buyerId,
    buyerName = buyerName,
    sellerId = sellerId,
    sellerName = sellerName,
    lastMessage = lastMessage,
    lastTimestamp = lastTimestamp,
    lastSenderId = lastSenderId,
    unreadByBuyer = unreadByBuyer,
    unreadBySeller = unreadBySeller,
    pendingOperation = pendingOperation,
    syncVersion = syncVersion
)

fun ChatMessageEntity.toChatMessage(): ChatMessage = ChatMessage(
    messageId = messageId,
    senderId = senderId,
    senderName = senderName,
    text = text,
    timestamp = timestamp
)

fun ChatMessage.toEntity(
    chatId: String,
    pendingOperation: String? = null,
    syncVersion: Long = 0
): ChatMessageEntity = ChatMessageEntity(
    messageId = messageId,
    chatId = chatId,
    senderId = senderId,
    senderName = senderName,
    text = text,
    timestamp = timestamp,
    pendingOperation = pendingOperation,
    syncVersion = syncVersion
)
