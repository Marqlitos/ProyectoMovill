package com.example.proyectom.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.example.proyectom.ui.util.LayoutMode
import com.example.proyectom.viewmodel.AuthViewModel
import com.example.proyectom.viewmodel.SalesViewModel

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun SalesNavGraph(
    salesViewModel: SalesViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    windowSizeClass: WindowSizeClass? = null
) {
    val navController = rememberNavController()
    val chatRepository = remember { FirebaseChatRepository() }

    val layoutMode = LayoutMode.from(windowSizeClass?.widthSizeClass)

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    val destinations = listOf(
        NavDestination("home", "Inicio", Icons.Default.Home),
        NavDestination("catalog", stringResource(R.string.menu_catalog_title), Icons.Default.Store),
        NavDestination("chats", "Mensajes", Icons.Default.Email),
        NavDestination("checkout", stringResource(R.string.menu_checkout_title), Icons.Default.ShoppingCart),
        NavDestination("history", stringResource(R.string.menu_history_title), Icons.Default.List),
        NavDestination("settings", stringResource(R.string.menu_settings_title), Icons.Default.Settings),
        NavDestination("profile", stringResource(R.string.menu_profile_title), Icons.Default.AccountCircle)
    )

    val onNavigate: (String) -> Unit = { route ->
        when (route) {
            "profile" -> {
                if (authViewModel.uiState.value.isAuthenticated) {
                    navController.navigate("profile")
                } else {
                    navController.navigate("login")
                }
            }
            else -> navController.navigate(route)
        }
    }

    val navContent: @Composable () -> Unit = {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize()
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
                    chatRepository = chatRepository,
                    windowSizeClass = windowSizeClass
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

    when (layoutMode) {
        LayoutMode.Expanded -> {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(modifier = Modifier.width(260.dp)) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.app_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        destinations.forEach { destination ->
                            NavigationDrawerItem(
                                label = { Text(destination.label) },
                                icon = {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = destination.label
                                    )
                                },
                                selected = currentRoute == destination.route,
                                onClick = { onNavigate(destination.route) },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                        }
                    }
                }
            ) {
                navContent()
            }
        }

        LayoutMode.Medium -> {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail {
                    destinations.forEach { destination ->
                        NavigationRailItem(
                            selected = currentRoute == destination.route,
                            onClick = { onNavigate(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    navContent()
                }
            }
        }

        LayoutMode.Compact -> navContent()
    }
}
