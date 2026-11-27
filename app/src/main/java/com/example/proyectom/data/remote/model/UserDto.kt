package com.example.proyectom.data.remote.model

import com.example.proyectom.model.UserProfile
import com.google.gson.annotations.SerializedName

data class UserDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("fullName") val fullName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("age") val age: Int? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("profileImagePath") val profileImagePath: String? = null
)

fun UserDto.toDomain(): UserProfile {
    return UserProfile(
        id = id.orEmpty(),
        fullName = fullName.orEmpty(),
        email = email.orEmpty(),
        age = age ?: 0,
        phone = phone.orEmpty(),
        profileImagePath = profileImagePath
    )
}

fun UserProfile.toDto(): UserDto {
    return UserDto(
        id = id,
        fullName = fullName,
        email = email,
        age = age,
        phone = phone,
        profileImagePath = profileImagePath
    )
}
