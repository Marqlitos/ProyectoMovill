package com.example.proyectom.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.proyectom.model.UserProfile

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val age: Int,
    val phone: String,
    val profileImagePath: String? = null,
    val pendingOperation: String? = null,
    val syncVersion: Long = 0
)

object UserSyncOperation {
    const val UPSERT = "UPSERT"
}

fun UserEntity.toUserProfile(): UserProfile = UserProfile(
    id = id,
    fullName = fullName,
    email = email,
    age = age,
    phone = phone,
    profileImagePath = profileImagePath
)

fun UserProfile.toEntity(
    pendingOperation: String? = null,
    syncVersion: Long = 0
): UserEntity = UserEntity(
    id = id,
    fullName = fullName,
    email = email,
    age = age,
    phone = phone,
    profileImagePath = profileImagePath,
    pendingOperation = pendingOperation,
    syncVersion = syncVersion
)
