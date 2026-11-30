package com.example.proyectom.data.repository.network

import com.example.proyectom.data.remote.datasource.RemoteUserDataSource
import com.example.proyectom.data.repository.UserRepository
import com.example.proyectom.model.UserProfile

class NetworkUserRepository(
    private val remoteDataSource: RemoteUserDataSource = RemoteUserDataSource()
) : UserRepository {

    private var currentUserSession: UserProfile? = null

    override suspend fun registerUser(
        fullName: String,
        email: String,
        password: String,
        age: Int,
        phone: String
    ): Result<UserProfile> {
        val userToRegister = UserProfile(
            id = "USR-${System.currentTimeMillis()}",
            fullName = fullName,
            email = email,
            age = age,
            phone = phone,
            profileImagePath = null
        )
        val result = remoteDataSource.register(userToRegister)
        result.onSuccess { registeredUser ->
            currentUserSession = registeredUser
        }
        return result
    }

    override suspend fun login(email: String, password: String): Result<UserProfile> {
        val result = remoteDataSource.login(email, password)
        result.onSuccess { user ->
            currentUserSession = user
        }
        return result
    }

    override suspend fun getCurrentUser(): UserProfile? {
        return currentUserSession
    }

    override suspend fun updateProfileImage(userId: String, profileImagePath: String): Result<UserProfile> {
        val current = currentUserSession
            ?: return Result.failure(IllegalStateException("No hay sesión activa"))
        val updated = current.copy(profileImagePath = profileImagePath)
        currentUserSession = updated
        return Result.success(updated)
    }

    override suspend fun logout() {
        currentUserSession = null
    }
}
