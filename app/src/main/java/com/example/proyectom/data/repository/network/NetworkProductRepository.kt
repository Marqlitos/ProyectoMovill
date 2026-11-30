package com.example.proyectom.data.repository.network

import com.example.proyectom.data.remote.datasource.RemoteProductDataSource
import com.example.proyectom.data.repository.ProductRepository
import com.example.proyectom.model.Product
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class NetworkProductRepository(
    private val remoteDataSource: RemoteProductDataSource = RemoteProductDataSource()
) : ProductRepository {

    override suspend fun getProducts(): List<Product> {
        return remoteDataSource.getProducts().getOrDefault(emptyList())
    }

    override fun observeProducts(): Flow<List<Product>> = flow {
        emit(getProducts())
    }

    override suspend fun createProduct(product: Product): Result<Product> {
        return remoteDataSource.addProduct(product)
    }

    override suspend fun updateProduct(product: Product): Result<Product> {
        return remoteDataSource.updateProduct(product)
    }

    override suspend fun deleteProduct(productId: String): Result<Unit> {
        return remoteDataSource.deleteProduct(productId).map { }
    }
}
