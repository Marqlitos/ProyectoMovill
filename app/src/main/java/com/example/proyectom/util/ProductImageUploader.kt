package com.example.proyectom.util

import androidx.core.net.toUri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.io.File

/**
 * Sube las fotos de los productos a Firebase Storage y devuelve la URL pública
 * de descarga, que es lo que se guarda en la base de datos para que cualquier
 * dispositivo pueda ver la imagen.
 */
object ProductImageUploader {

    private const val CARPETA = "products"

    private val storage by lazy { FirebaseStorage.getInstance() }

    suspend fun upload(localPath: String, productId: String): Result<String> {
        if (localPath.isBlank()) {
            return Result.failure(IllegalArgumentException("La ruta de la imagen está vacía."))
        }
        val file = File(localPath)
        if (!file.exists()) {
            return Result.failure(IllegalArgumentException("La imagen no existe en el dispositivo."))
        }

        return try {
            val reference = storage.reference
                .child(CARPETA)
                .child("${productId}.jpg")
            reference.putFile(file.toUri()).await()
            val downloadUrl = reference.downloadUrl.await().toString()
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun delete(productId: String): Result<Unit> {
        if (productId.isBlank()) return Result.success(Unit)
        return try {
            storage.reference.child(CARPETA).child("$productId.jpg").delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            // Si el objeto no existe o no hay permisos, no se considera un fallo bloqueante.
            Result.failure(e)
        }
    }
}
