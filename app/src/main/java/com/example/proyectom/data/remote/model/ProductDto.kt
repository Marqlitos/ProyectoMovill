package com.example.proyectom.data.remote.model

import com.example.proyectom.model.Product
import com.google.gson.annotations.SerializedName

data class ProductDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("price") val price: Double? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("imagePath") val imagePath: String? = null,
    @SerializedName("imageUrl") val imageUrl: String? = null
)

fun ProductDto.toDomain(): Product {
    return Product(
        id = id.orEmpty(),
        name = name.orEmpty(),
        price = price ?: 0.0,
        category = category.orEmpty(),
        description = description.orEmpty(),
        imagePath = imagePath.orEmpty(),
        imageUrl = imageUrl.orEmpty()
    )
}

fun Product.toDto(): ProductDto {
    return ProductDto(
        id = id,
        name = name,
        price = price,
        category = category,
        description = description,
        imagePath = imagePath,
        imageUrl = imageUrl
    )
}
