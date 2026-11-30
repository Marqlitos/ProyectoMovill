package com.example.proyectom

import android.app.Application
import com.google.firebase.database.FirebaseDatabase

class ProyectoMApp : Application() {
    override fun onCreate() {
        //pa activar la persistencia
        super.onCreate()
        FirebaseDatabase.getInstance().setPersistenceEnabled(true)
    }
}
