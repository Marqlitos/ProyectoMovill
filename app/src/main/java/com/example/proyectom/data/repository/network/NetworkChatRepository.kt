package com.example.proyectom.data.repository.network

import com.example.proyectom.data.remote.datasource.RemoteChatDataSource
import com.example.proyectom.data.repository.ChatRepository
import com.example.proyectom.model.ChatMessage
import com.example.proyectom.model.ChatSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class NetworkChatRepository(
    private val remoteDataSource: RemoteChatDataSource = RemoteChatDataSource()
) : ChatRepository {

    override suspend fun getOrCreateChat(
        productId: String,
        productName: String,
        buyerId: String,
        buyerName: String,
        sellerId: String,
        sellerName: String
    ): String {
        val chatId = "${productId}_${buyerId}_${sellerId}"
        val summary = ChatSummary(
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
        remoteDataSource.createOrGetChat(summary)
        return chatId
    }

    override fun observeUserChats(userId: String): Flow<List<ChatSummary>> = flow {
        val result = remoteDataSource.getUserChats(userId)
        emit(result.getOrDefault(emptyList()))
    }

    override fun observeMessages(chatId: String): Flow<List<ChatMessage>> = flow {
        val result = remoteDataSource.getMessages(chatId)
        emit(result.getOrDefault(emptyList()))
    }

    override suspend fun sendMessage(
        chatId: String,
        senderId: String,
        senderName: String,
        text: String
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return

        val message = ChatMessage(
            messageId = "MSG-${System.currentTimeMillis()}",
            senderId = senderId,
            senderName = senderName,
            text = cleanText,
            timestamp = System.currentTimeMillis()
        )
        remoteDataSource.sendMessage(chatId, message)
    }

    override suspend fun markChatAsRead(chatId: String, userId: String) {
        remoteDataSource.markChatAsRead(chatId, userId)
    }
}
