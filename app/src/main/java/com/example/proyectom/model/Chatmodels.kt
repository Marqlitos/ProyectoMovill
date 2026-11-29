package com.example.proyectom.model

data class ChatSummary(
    val chatId: String = "",
    val productId: String = "",
    val productName: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val lastMessage: String = "",
    val lastTimestamp: Long = 0L,
    val lastSenderId: String = "",
    val unreadByBuyer: Boolean = false,
    val unreadBySeller: Boolean = false
)

data class ChatMessage(
    val messageId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val timestamp: Long = 0L
)
