package com.example.proyectom.data.remote.model

import com.example.proyectom.model.ChatMessage
import com.example.proyectom.model.ChatSummary
import com.google.gson.annotations.SerializedName

data class ChatSummaryDto(
    @SerializedName("chatId") val chatId: String? = null,
    @SerializedName("productId") val productId: String? = null,
    @SerializedName("productName") val productName: String? = null,
    @SerializedName("buyerId") val buyerId: String? = null,
    @SerializedName("buyerName") val buyerName: String? = null,
    @SerializedName("sellerId") val sellerId: String? = null,
    @SerializedName("sellerName") val sellerName: String? = null,
    @SerializedName("lastMessage") val lastMessage: String? = null,
    @SerializedName("lastTimestamp") val lastTimestamp: Long? = null,
    @SerializedName("lastSenderId") val lastSenderId: String? = null,
    @SerializedName("unreadByBuyer") val unreadByBuyer: Boolean? = null,
    @SerializedName("unreadBySeller") val unreadBySeller: Boolean? = null
)

data class ChatMessageDto(
    @SerializedName("messageId") val messageId: String? = null,
    @SerializedName("senderId") val senderId: String? = null,
    @SerializedName("senderName") val senderName: String? = null,
    @SerializedName("text") val text: String? = null,
    @SerializedName("timestamp") val timestamp: Long? = null
)

fun ChatSummaryDto.toDomain(): ChatSummary {
    return ChatSummary(
        chatId = chatId.orEmpty(),
        productId = productId.orEmpty(),
        productName = productName.orEmpty(),
        buyerId = buyerId.orEmpty(),
        buyerName = buyerName.orEmpty(),
        sellerId = sellerId.orEmpty(),
        sellerName = sellerName.orEmpty(),
        lastMessage = lastMessage.orEmpty(),
        lastTimestamp = lastTimestamp ?: 0L,
        lastSenderId = lastSenderId.orEmpty(),
        unreadByBuyer = unreadByBuyer ?: false,
        unreadBySeller = unreadBySeller ?: false
    )
}

fun ChatSummary.toDto(): ChatSummaryDto {
    return ChatSummaryDto(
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
}

fun ChatMessageDto.toDomain(): ChatMessage {
    return ChatMessage(
        messageId = messageId.orEmpty(),
        senderId = senderId.orEmpty(),
        senderName = senderName.orEmpty(),
        text = text.orEmpty(),
        timestamp = timestamp ?: 0L
    )
}

fun ChatMessage.toDto(): ChatMessageDto {
    return ChatMessageDto(
        messageId = messageId,
        senderId = senderId,
        senderName = senderName,
        text = text,
        timestamp = timestamp
    )
}
