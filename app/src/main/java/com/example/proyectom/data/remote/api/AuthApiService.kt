package com.example.proyectom.data.remote.api

import com.example.proyectom.data.remote.model.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

data class LoginRequestDto(
    val email: String,
    val password: String
)

interface AuthApiService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<UserDto>

    @POST("auth/register")
    suspend fun register(@Body user: UserDto): Response<UserDto>
}
