package com.example.proyectom

import android.app.Application
import com.example.proyectom.worker.SyncScheduler

class ProyectoMApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // La persistencia offline se maneja con Room (SQLite) y sincronización diferida con WorkManager.
        SyncScheduler.enqueueAllPendingSyncs(this)
    }
}
