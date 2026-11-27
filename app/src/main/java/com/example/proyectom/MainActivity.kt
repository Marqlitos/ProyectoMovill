package com.example.proyectom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectom.ui.navigation.SalesNavGraph
import com.example.proyectom.ui.theme.ProyectoMTheme
import com.example.proyectom.viewmodel.SalesViewModel

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val salesViewModel: SalesViewModel = viewModel()
            val isDarkMode by salesViewModel.isDarkMode.collectAsState()
            val windowSizeClass = calculateWindowSizeClass(this)

            ProyectoMTheme(darkTheme = isDarkMode) {
                SalesNavGraph(
                    salesViewModel = salesViewModel,
                    windowSizeClass = windowSizeClass
                )
            }
        }
    }
}
