package com.example.proyectom

import com.example.proyectom.data.remote.NetworkModule
import com.google.gson.GsonBuilder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductApiTest {

    @Test
    fun testGetProductsFromApi() = runBlocking {
        val apiService = NetworkModule.productApiService
        val response = apiService.getProducts()

        println("Código HTTP recibido: ${response.code()}")
        assertTrue("La respuesta de la API no fue exitosa", response.isSuccessful)

        val products = response.body()
        assertNotNull("La lista de productos es nula", products)
        assertTrue("La lista de productos llegó vacía", !products.isNullOrEmpty())

        println("Total de productos recibidos: ${products?.size}\n")

        val prettyJson = GsonBuilder().setPrettyPrinting().create().toJson(products)
        println("=== JSON FORMATEADO DE PRODUCTOS ===")
        println(prettyJson)
        println("\n=======================================================\n")
    }
}
