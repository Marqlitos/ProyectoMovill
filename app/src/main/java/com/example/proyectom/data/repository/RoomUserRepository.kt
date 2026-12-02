package com.example.proyectom.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.proyectom.data.local.LocalAppDatabase
import com.example.proyectom.data.local.UserSyncOperation
import com.example.proyectom.data.local.toEntity
import com.example.proyectom.data.local.toUserProfile
import com.example.proyectom.model.UserProfile
import com.example.proyectom.worker.SyncScheduler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class RoomUserRepository(
    context: Context,
    private val localDatabase: LocalAppDatabase = LocalAppDatabase.getInstance(context),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firebaseDatabase: FirebaseDatabase = FirebaseDatabase.getInstance()
) : UserRepository {

    private val appContext = context.applicationContext
    private val userDao = localDatabase.userDao()
    private val usersReference = firebaseDatabase.getReference("users")

    override suspend fun registerUser(
        fullName: String,
        email: String,
        password: String,
        age: Int,
        phone: String
    ): Result<UserProfile> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid
                ?: throw IllegalStateException("No se pudo obtener el ID del usuario creado.")

            val userProfile = UserProfile(
                id = uid,
                fullName = fullName,
                email = email,
                age = age,
                phone = phone,
                profileImagePath = null
            )

            val syncVersion = 1L
            localDatabase.withTransaction {
                userDao.upsert(
                    userProfile.toEntity(
                        pendingOperation = UserSyncOperation.UPSERT,
                        syncVersion = syncVersion
                    )
                )
            }

            try {
                withTimeoutOrNull(4000L) {
                    usersReference.child(uid).setValue(userProfile).await()
                }?.also {
                    userDao.markSynced(uid, syncVersion)
                } ?: SyncScheduler.enqueueUserSync(appContext)
            } catch (syncError: Exception) {
                Log.w(TAG, "Perfil guardado en Room; se sincronizará al recuperar conexión.", syncError)
                SyncScheduler.enqueueUserSync(appContext)
            }

            Result.success(userProfile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun login(email: String, password: String): Result<UserProfile> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid
                ?: throw IllegalStateException("No se pudo obtener el ID del usuario.")

            val localUser = userDao.getUser(uid)
            val remoteUser = try {
                withTimeoutOrNull(4000L) {
                    usersReference.child(uid).get().await().getValue(UserProfile::class.java)
                }
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo leer el perfil remoto; usando caché local de Room.", e)
                null
            }

            val resolvedUser = if (localUser?.pendingOperation != null) {
                SyncScheduler.enqueueUserSync(appContext)
                localUser.toUserProfile()
            } else if (remoteUser != null) {
                val synced = remoteUser.copy(id = remoteUser.id.ifBlank { uid })
                userDao.upsert(synced.toEntity(syncVersion = localUser?.syncVersion ?: 0))
                synced
            } else {
                localUser?.toUserProfile()
                    ?: UserProfile(id = uid, fullName = "", email = email, age = 0, phone = "")
            }

            Result.success(resolvedUser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCurrentUser(): UserProfile? {
        val firebaseUser = auth.currentUser ?: return null
        val uid = firebaseUser.uid
        val localUser = userDao.getUser(uid)

        if (localUser != null) {
            if (localUser.pendingOperation != null) {
                SyncScheduler.enqueueUserSync(appContext)
            }
            return localUser.toUserProfile()
        }

        return try {
            val remoteUser = withTimeoutOrNull(3000L) {
                usersReference.child(uid).get().await().getValue(UserProfile::class.java)
            }
            if (remoteUser != null) {
                val synced = remoteUser.copy(id = remoteUser.id.ifBlank { uid })
                userDao.upsert(synced.toEntity())
                synced
            } else {
                UserProfile(
                    id = uid,
                    fullName = firebaseUser.displayName.orEmpty(),
                    email = firebaseUser.email.orEmpty(),
                    age = 0,
                    phone = ""
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo obtener el usuario desde Firebase.", e)
            null
        }
    }

    override suspend fun updateProfileImage(userId: String, profileImagePath: String): Result<UserProfile> {
        return try {
            val updatedUser = localDatabase.withTransaction {
                val existing = userDao.getUser(userId)
                val firebaseUser = auth.currentUser
                val baseProfile = existing?.toUserProfile() ?: UserProfile(
                    id = userId,
                    fullName = firebaseUser?.displayName.orEmpty(),
                    email = firebaseUser?.email.orEmpty(),
                    age = 0,
                    phone = ""
                )
                val updated = baseProfile.copy(profileImagePath = profileImagePath)
                val nextVersion = (existing?.syncVersion ?: 0) + 1
                userDao.upsert(
                    updated.toEntity(
                        pendingOperation = UserSyncOperation.UPSERT,
                        syncVersion = nextVersion
                    )
                )
                updated
            }

            SyncScheduler.enqueueUserSync(appContext)
            Result.success(updatedUser)
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo actualizar la foto de perfil en Room.", e)
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        auth.signOut()
    }

    private companion object {
        const val TAG = "RoomUserRepository"
    }
}
