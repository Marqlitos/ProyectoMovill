package com.example.proyectom.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.proyectom.data.local.LocalAppDatabase
import com.example.proyectom.data.local.UserSyncOperation
import com.example.proyectom.data.local.toUserProfile
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class UserSyncWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        val userDao = LocalAppDatabase.getInstance(applicationContext).userDao()
        val usersReference = FirebaseDatabase.getInstance().getReference("users")

        return try {
            while (true) {
                val pendingUsers = userDao.getPendingUsers()
                if (pendingUsers.isEmpty()) break

                for (pendingUser in pendingUsers) {
                    when (pendingUser.pendingOperation) {
                        UserSyncOperation.UPSERT -> {
                            usersReference
                                .child(pendingUser.id)
                                .setValue(pendingUser.toUserProfile())
                                .await()
                            userDao.markSynced(
                                id = pendingUser.id,
                                syncVersion = pendingUser.syncVersion
                            )
                        }

                        else -> {
                            Log.e(
                                TAG,
                                "Operación local desconocida para el usuario ${pendingUser.id}."
                            )
                            return Result.failure()
                        }
                    }
                }
            }

            Result.success()
        } catch (error: Exception) {
            Log.e(TAG, "No se pudo sincronizar los usuarios con Firebase; se reintentará.", error)
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "user_profile_sync"
        private const val TAG = "UserSyncWorker"
    }
}
