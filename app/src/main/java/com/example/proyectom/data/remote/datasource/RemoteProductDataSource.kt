package com.example.proyectom.data.remote.datasource

import com.example.proyectom.data.remote.NetworkModule
import com.example.proyectom.data.remote.api.ProductApiService
import com.example.proyectom.data.remote.model.toDomain
import com.example.proyectom.data.remote.model.toDto
import com.example.proyectom.model.Product

class RemoteProductDataSource(
    private val apiService: ProductApiService = NetworkModule.productApiService
) {
    suspend fun getProducts(): Result<List<Product>> {
        return try {
            val response = apiService.getProducts()
            if (response.isSuccessful) {
                val dtoList = response.body().orEmpty()
                Result.success(dtoList.map { it.toDomain() })
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addProduct(product: Product): Result<Product> {
        return try {
            val response = apiService.addProduct(product.toDto())
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProduct(product: Product): Result<Product> {
        return try {
            val response = apiService.updateProduct(product.id, product.toDto())
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Boolean> {
        return try {
            val response = apiService.deleteProduct(productId)
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                Result.failure(Exception("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
