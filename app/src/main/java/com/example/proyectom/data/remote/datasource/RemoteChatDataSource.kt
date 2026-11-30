package com.example.proyectom.data.remote.datasource

import com.example.proyectom.data.remote.NetworkModule
import com.example.proyectom.data.remote.api.ChatApiService
import com.example.proyectom.data.remote.model.toDomain
import com.example.proyectom.data.remote.model.toDto
import com.example.proyectom.model.ChatMessage
import com.example.proyectom.model.ChatSummary

class RemoteChatDataSource(
    private val apiService: ChatApiService = NetworkModule.chatApiService
) {
    suspend fun getUserChats(userId: String): Result<List<ChatSummary>> {
        return try {
            val response = apiService.getUserChats(userId)
            if (response.isSuccessful) {
                val list = response.body().orEmpty().map { it.toDomain() }
                Result.success(list)
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createOrGetChat(chatSummary: ChatSummary): Result<ChatSummary> {
        return try {
            val response = apiService.createOrGetChat(chatSummary.toDto())
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMessages(chatId: String): Result<List<ChatMessage>> {
        return try {
            val response = apiService.getMessages(chatId)
            if (response.isSuccessful) {
                val list = response.body().orEmpty().map { it.toDomain() }
                Result.success(list)
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendMessage(chatId: String, message: ChatMessage): Result<ChatMessage> {
        return try {
            val response = apiService.sendMessage(chatId, message.toDto())
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markChatAsRead(chatId: String, userId: String): Result<Unit> {
        return try {
            val response = apiService.markChatAsRead(chatId, userId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
