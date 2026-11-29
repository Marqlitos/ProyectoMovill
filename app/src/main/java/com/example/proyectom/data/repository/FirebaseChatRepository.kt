package com.example.proyectom.data.repository

import com.example.proyectom.model.ChatMessage
import com.example.proyectom.model.ChatSummary
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface ChatRepository {
    suspend fun getOrCreateChat(
        productId: String,
        productName: String,
        buyerId: String,
        buyerName: String,
        sellerId: String,
        sellerName: String
    ): String

    fun observeUserChats(userId: String): Flow<List<ChatSummary>>
    fun observeMessages(chatId: String): Flow<List<ChatMessage>>
    suspend fun sendMessage(chatId: String, senderId: String, senderName: String, text: String)
    suspend fun markChatAsRead(chatId: String, userId: String)
}

class FirebaseChatRepository(
    database: FirebaseDatabase = FirebaseDatabase.getInstance()
) : ChatRepository {

    private val chatsRef = database.getReference("chats").apply {
        // Mantiene el nodo 'chats' (resúmenes y mensajes) sincronizado localmente en disco automáticamente
        keepSynced(true)
    }

    override suspend fun getOrCreateChat(
        productId: String,
        productName: String,
        buyerId: String,
        buyerName: String,
        sellerId: String,
        sellerName: String
    ): String {
        val chatId = "${productId}_${buyerId}_${sellerId}"
        val chatNode = chatsRef.child(chatId)
        val snapshot = chatNode.get().await()

        if (!snapshot.exists()) {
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
            chatNode.setValue(summary).await()
        }
        return chatId
    }

    override fun observeUserChats(userId: String): Flow<List<ChatSummary>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(ChatSummary::class.java)
                }.filter { chat ->
                    chat.buyerId == userId || chat.sellerId == userId
                }.sortedByDescending { it.lastTimestamp }

                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        chatsRef.addValueEventListener(listener)
        awaitClose { chatsRef.removeEventListener(listener) }
    }

    override fun observeMessages(chatId: String): Flow<List<ChatMessage>> = callbackFlow {
        val messagesRef = chatsRef.child(chatId).child("messages")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val messages = snapshot.children.mapNotNull { child ->
                    child.getValue(ChatMessage::class.java)
                }.sortedBy { it.timestamp }

                trySend(messages)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        messagesRef.addValueEventListener(listener)
        awaitClose { messagesRef.removeEventListener(listener) }
    }

    override suspend fun sendMessage(
        chatId: String,
        senderId: String,
        senderName: String,
        text: String
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return

        val chatNode = chatsRef.child(chatId)
        val snapshot = chatNode.get().await()
        val buyerId = snapshot.child("buyerId").getValue(String::class.java).orEmpty()
        val sellerId = snapshot.child("sellerId").getValue(String::class.java).orEmpty()

        val newMsgRef = chatNode.child("messages").push()
        val now = System.currentTimeMillis()

        val message = ChatMessage(
            messageId = newMsgRef.key ?: now.toString(),
            senderId = senderId,
            senderName = senderName,
            text = cleanText,
            timestamp = now
        )

        newMsgRef.setValue(message).await()

        val updates = mutableMapOf<String, Any>(
            "lastMessage" to cleanText,
            "lastTimestamp" to now,
            "lastSenderId" to senderId
        )

        if (senderId == buyerId) {
            updates["unreadBySeller"] = true
            updates["unreadByBuyer"] = false
        } else if (senderId == sellerId) {
            updates["unreadByBuyer"] = true
            updates["unreadBySeller"] = false
        } else {
            updates["unreadByBuyer"] = true
            updates["unreadBySeller"] = true
        }

        chatNode.updateChildren(updates).await()
    }

    override suspend fun markChatAsRead(chatId: String, userId: String) {
        val chatNode = chatsRef.child(chatId)
        val snapshot = chatNode.get().await()
        if (snapshot.exists()) {
            val buyerId = snapshot.child("buyerId").getValue(String::class.java).orEmpty()
            val sellerId = snapshot.child("sellerId").getValue(String::class.java).orEmpty()

            val updates = mutableMapOf<String, Any>()
            if (userId == buyerId) {
                updates["unreadByBuyer"] = false
            }
            if (userId == sellerId) {
                updates["unreadBySeller"] = false
            }
            if (updates.isNotEmpty()) {
                chatNode.updateChildren(updates).await()
            }
        }
    }
}
