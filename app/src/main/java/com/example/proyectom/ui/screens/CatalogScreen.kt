package com.example.proyectom.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.proyectom.R
import com.example.proyectom.data.repository.ChatRepository
import com.example.proyectom.data.repository.RoomChatRepository
import com.example.proyectom.model.Product
import com.example.proyectom.ui.util.LayoutMode
import com.example.proyectom.ui.util.WindowSizeUtils
import com.example.proyectom.viewmodel.SalesViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    viewModel: SalesViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToCheckout: () -> Unit,
    onNavigateToAddProduct: () -> Unit,
    onNavigateToEditProduct: (String) -> Unit,
    onNavigateToChat: (String) -> Unit,
    chatRepository: ChatRepository = LocalContext.current.let { context ->
        remember(context) { RoomChatRepository(context) }
    },
    windowSizeClass: WindowSizeClass? = null
) {
    val layoutMode = LayoutMode.from(windowSizeClass?.widthSizeClass)
    val gridColumns = WindowSizeUtils.getGridColumns(layoutMode)
    val contentMaxWidth = WindowSizeUtils.getContentMaxWidth(layoutMode)
    val useLargeProductCards = layoutMode != LayoutMode.Compact

    val products by viewModel.products.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val totalItemsCount = cartItems.sumOf {
        it.quantity
    }

    val currentUser = FirebaseAuth.getInstance().currentUser
    val currentUserId = currentUser?.uid.orEmpty()
    val currentUserName = currentUser?.displayName ?: currentUser?.email ?: "Usuario"
    val scope = rememberCoroutineScope()

    var selectedProductForOptions by remember { mutableStateOf<Product?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.catalog_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    BadgedBox(
                        badge = {
                            if (totalItemsCount > 0) {
                                Badge { Text("$totalItemsCount") }
                            }
                        }
                    ) {
                        IconButton(onClick = onNavigateToCheckout) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = stringResource(R.string.menu_checkout_title))
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddProduct,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_product))
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            val widthModifier = if (contentMaxWidth != Dp.Unspecified) {
                Modifier.widthIn(max = contentMaxWidth)
            } else {
                Modifier
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                modifier = Modifier
                    .fillMaxHeight()
                    .then(widthModifier)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.catalog_instruction),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(products) { product ->
                    ProductItemCard(
                        product = product,
                        onCardClick = { selectedProductForOptions = product },
                        onAddToCart = { viewModel.addToCart(product) },
                        onEditClick = { onNavigateToEditProduct(product.id) },
                        largeLayout = useLargeProductCards,
                        showMessageButton = true,
                        onMessageSeller = {
                            val targetSellerId = product.sellerId.ifBlank { "vendedor_tienda" }
                            val targetSellerName = product.sellerName.ifBlank { "Vendedor Tienda" }
                            scope.launch {
                                val chatId = chatRepository.getOrCreateChat(
                                    productId = product.id,
                                    productName = product.name,
                                    buyerId = currentUserId,
                                    buyerName = currentUserName,
                                    sellerId = targetSellerId,
                                    sellerName = targetSellerName
                                )
                                onNavigateToChat(chatId)
                            }
                        }
                    )
                }
            }
        }

        // Opciones al presionar un producto
        selectedProductForOptions?.let { product ->
            ModalBottomSheet(
                onDismissRequest = { selectedProductForOptions = null }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val imageModel: Any? = when {
                            product.imageUrl.isNotBlank() -> product.imageUrl
                            product.imagePath.isNotBlank() -> File(product.imagePath)
                            else -> null
                        }

                        if (imageModel != null) {
                            AsyncImage(
                                model = imageModel,
                                contentDescription = product.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$${String.format(Locale.getDefault(), "%.2f", product.price)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (product.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = product.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                    Text(
                        text = stringResource(R.string.select_option),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Opción 1: Agregar al carrito
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.add_to_cart)) },
                        supportingContent = { Text(stringResource(R.string.add_to_cart_desc)) },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                viewModel.addToCart(product)
                                selectedProductForOptions = null
                            }
                    )

                    // Opción 2: Enviar mensaje al vendedor
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.send_message_to_seller)) },
                        supportingContent = { Text(stringResource(R.string.chat_with_seller_desc)) },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val targetSellerId = product.sellerId.ifBlank { "vendedor_tienda" }
                                val targetSellerName = product.sellerName.ifBlank { "Vendedor Tienda" }
                                selectedProductForOptions = null
                                scope.launch {
                                    val chatId = chatRepository.getOrCreateChat(
                                        productId = product.id,
                                        productName = product.name,
                                        buyerId = currentUserId,
                                        buyerName = currentUserName,
                                        sellerId = targetSellerId,
                                        sellerName = targetSellerName
                                    )
                                    onNavigateToChat(chatId)
                                }
                            }
                    )

                    // Opción 3: Editar producto
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.edit_delete_post)) },
                        supportingContent = { Text(stringResource(R.string.edit_product_desc)) },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedProductForOptions = null
                                onNavigateToEditProduct(product.id)
                            }
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun ProductItemCard(
    product: Product,
    onCardClick: () -> Unit,
    onAddToCart: () -> Unit,
    onEditClick: () -> Unit,
    largeLayout: Boolean = false,
    showMessageButton: Boolean = false,
    onMessageSeller: () -> Unit = {}
) {
    val imageModel: Any? = when {
        product.imageUrl.isNotBlank() -> product.imageUrl
        product.imagePath.isNotBlank() -> File(product.imagePath)
        else -> null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (largeLayout) Modifier.aspectRatio(1f) else Modifier)
            .clickable(onClick = onCardClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        if (largeLayout) {
            // Diseño de tarjeta cuadrada grande (para pantallas grandes / modo horizontal)
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Foto prominente ocupando la parte superior
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (imageModel != null) {
                            AsyncImage(
                                model = imageModel,
                                contentDescription = product.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .align(Alignment.Center),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Abajo solo el nombre y el precio
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .padding(end = 40.dp) // Espacio para que el botón flotante no tape el texto
                    ) {
                        Text(
                            text = product.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%.2f", product.price)}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                    }
                }

                // Botón para agregar al carrito en la esquina inferior derecha de cada cuadrado
                FilledIconButton(
                    onClick = onAddToCart,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(40.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = stringResource(R.string.add_to_cart),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            // Diseño compacto en lista (para móviles verticales)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = product.name,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = product.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = product.description.ifBlank { "Categoría: ${product.category}" },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$${String.format(Locale.getDefault(), "%.2f", product.price)}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onAddToCart,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(stringResource(R.string.add), fontSize = 12.sp)
                    }

                    if (showMessageButton) {
                        OutlinedButton(
                            onClick = onMessageSeller,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(stringResource(R.string.message), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
