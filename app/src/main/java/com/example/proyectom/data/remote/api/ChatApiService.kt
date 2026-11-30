package com.example.proyectom.data.remote.api

import com.example.proyectom.data.remote.model.ChatMessageDto
import com.example.proyectom.data.remote.model.ChatSummaryDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ChatApiService {

    @GET("chats")
    suspend fun getUserChats(@Query("userId") userId: String): Response<List<ChatSummaryDto>>

    @POST("chats")
    suspend fun createOrGetChat(@Body chatSummary: ChatSummaryDto): Response<ChatSummaryDto>

    @GET("chats/{chatId}/messages")
    suspend fun getMessages(@Path("chatId") chatId: String): Response<List<ChatMessageDto>>

    @POST("chats/{chatId}/messages")
    suspend fun sendMessage(
        @Path("chatId") chatId: String,
        @Body message: ChatMessageDto
    ): Response<ChatMessageDto>

    @PATCH("chats/{chatId}/read")
    suspend fun markChatAsRead(
        @Path("chatId") chatId: String,
        @Query("userId") userId: String
    ): Response<Unit>
}
