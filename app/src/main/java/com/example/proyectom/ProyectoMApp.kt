package com.example.proyectom

import android.app.Application
import com.google.firebase.database.FirebaseDatabase

class ProyectoMApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Habilita la persistencia offline en disco para Firebase Realtime Database
        FirebaseDatabase.getInstance().setPersistenceEnabled(true)
    }
}
