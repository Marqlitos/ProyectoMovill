package com.example.proyectom.data.remote.datasource

import com.example.proyectom.data.remote.NetworkModule
import com.example.proyectom.data.remote.api.AuthApiService
import com.example.proyectom.data.remote.api.LoginRequestDto
import com.example.proyectom.data.remote.model.toDomain
import com.example.proyectom.data.remote.model.toDto
import com.example.proyectom.model.UserProfile

class RemoteUserDataSource(
    private val apiService: AuthApiService = NetworkModule.authApiService
) {
    suspend fun login(email: String, password: String): Result<UserProfile> {
        return try {
            val response = apiService.login(LoginRequestDto(email, password))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(userProfile: UserProfile): Result<UserProfile> {
        return try {
            val response = apiService.register(userProfile.toDto())
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
