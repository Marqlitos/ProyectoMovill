package com.example.proyectom.ui.navigation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.proyectom.R
import com.example.proyectom.data.repository.FirebaseChatRepository
import com.example.proyectom.ui.screens.AddProductScreen
import com.example.proyectom.ui.screens.CatalogScreen
import com.example.proyectom.ui.screens.ChatScreen
import com.example.proyectom.ui.screens.ChatsListScreen
import com.example.proyectom.ui.screens.CheckoutScreen
import com.example.proyectom.ui.screens.EditProductScreen
import com.example.proyectom.ui.screens.HistoryScreen
import com.example.proyectom.ui.screens.HomeScreen
import com.example.proyectom.ui.screens.LoginScreen
import com.example.proyectom.ui.screens.ProfileScreen
import com.example.proyectom.ui.screens.RegisterScreen
import com.example.proyectom.ui.screens.SettingsScreen
import com.example.proyectom.viewmodel.AuthViewModel
import com.example.proyectom.viewmodel.SalesViewModel

@Composable
fun SalesNavGraph(
    salesViewModel: SalesViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    windowSizeClass: WindowSizeClass? = null
) {
    val navController = rememberNavController()
    val chatRepository = remember { FirebaseChatRepository() }

    val isExpanded = windowSizeClass?.widthSizeClass != null &&
            windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    Row(modifier = Modifier.fillMaxSize()) {
        if (isExpanded) {
            NavigationRail {
                NavigationRailItem(
                    selected = currentRoute == "home",
                    onClick = { navController.navigate("home") },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Inicio") }
                )
                NavigationRailItem(
                    selected = currentRoute == "catalog",
                    onClick = { navController.navigate("catalog") },
                    icon = { Icon(Icons.Default.Store, contentDescription = "Catálogo") },
                    label = { Text(stringResource(R.string.menu_catalog_title)) }
                )
                NavigationRailItem(
                    selected = currentRoute == "chats",
                    onClick = { navController.navigate("chats") },
                    icon = { Icon(Icons.Default.Email, contentDescription = "Mensajes") },
                    label = { Text("Mensajes") }
                )
                NavigationRailItem(
                    selected = currentRoute == "checkout",
                    onClick = { navController.navigate("checkout") },
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Checkout") },
                    label = { Text(stringResource(R.string.menu_checkout_title)) }
                )
                NavigationRailItem(
                    selected = currentRoute == "history",
                    onClick = { navController.navigate("history") },
                    icon = { Icon(Icons.Default.List, contentDescription = "Historial") },
                    label = { Text(stringResource(R.string.menu_history_title)) }
                )
                NavigationRailItem(
                    selected = currentRoute == "settings",
                    onClick = { navController.navigate("settings") },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Ajustes") },
                    label = { Text(stringResource(R.string.menu_settings_title)) }
                )
                NavigationRailItem(
                    selected = currentRoute == "profile",
                    onClick = {
                        if (authViewModel.uiState.value.isAuthenticated) {
                            navController.navigate("profile")
                        } else {
                            navController.navigate("login")
                        }
                    },
                    icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Perfil") },
                    label = { Text(stringResource(R.string.menu_profile_title)) }
                )
            }
        }

        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.weight(1f)
        ) {
            composable("home") {
                HomeScreen(
                    onNavigateToCatalog = { navController.navigate("catalog") },
                    onNavigateToCheckout = { navController.navigate("checkout") },
                    onNavigateToHistory = { navController.navigate("history") },
                    onNavigateToSettings = { navController.navigate("settings") },
                    onNavigateToProfile = {
                        if (authViewModel.uiState.value.isAuthenticated) {
                            navController.navigate("profile")
                        } else {
                            navController.navigate("login")
                        }
                    },
                    onNavigateToChats = { navController.navigate("chats") },
                    chatRepository = chatRepository
                )
            }
            composable("login") {
                LoginScreen(
                    authViewModel = authViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRegister = { navController.navigate("register") },
                    onAuthSuccess = {
                        navController.navigate("profile") {
                            popUpTo("home") { inclusive = false }
                        }
                    }
                )
            }
            composable("register") {
                RegisterScreen(
                    authViewModel = authViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToLogin = { navController.popBackStack() },
                    onRegisterSuccess = {
                        navController.navigate("profile") {
                            popUpTo("home") { inclusive = false }
                        }
                    }
                )
            }
            composable("profile") {
                ProfileScreen(
                    authViewModel = authViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToLogin = { navController.navigate("login") },
                    onLogoutSuccess = {
                        navController.navigate("login") {
                            popUpTo("home") { inclusive = false }
                        }
                    }
                )
            }
            composable("catalog") {
                CatalogScreen(
                    viewModel = salesViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCheckout = { navController.navigate("checkout") },
                    onNavigateToAddProduct = { navController.navigate("addProduct") },
                    onNavigateToEditProduct = { productId -> navController.navigate("editProduct/$productId") },
                    onNavigateToChat = { chatId -> navController.navigate("chat/$chatId") },
                    chatRepository = chatRepository
                )
            }
            composable("addProduct") {
                AddProductScreen(
                    viewModel = salesViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("editProduct/{productId}") { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: ""
                EditProductScreen(
                    productId = productId,
                    viewModel = salesViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("checkout") {
                CheckoutScreen(
                    viewModel = salesViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOrderSuccess = { navController.navigate("history") }
                )
            }
            composable("history") {
                HistoryScreen(
                    viewModel = salesViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("settings") {
                SettingsScreen(
                    viewModel = salesViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("chats") {
                ChatsListScreen(
                    chatRepository = chatRepository,
                    onOpenChat = { chatId -> navController.navigate("chat/$chatId") },
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("chat/{chatId}") { backStackEntry ->
                val chatId = backStackEntry.arguments?.getString("chatId").orEmpty()
                ChatScreen(
                    chatId = chatId,
                    chatRepository = chatRepository,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}