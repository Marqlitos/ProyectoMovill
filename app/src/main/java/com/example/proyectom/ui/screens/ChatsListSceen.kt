package com.example.proyectom.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.proyectom.data.repository.ChatRepository
import com.example.proyectom.model.ChatSummary
import com.google.firebase.auth.FirebaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsListScreen(
    chatRepository: ChatRepository,
    isExpanded: Boolean = false,
    initialChatId: String? = null,
    onOpenDrawer: () -> Unit = {},
    onOpenChat: (String) -> Unit
) {
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val chats by chatRepository.observeUserChats(currentUserId).collectAsState(initial = emptyList())
    var selectedChatId by remember(initialChatId) { mutableStateOf(initialChatId) }

    if (isExpanded) {
        // MODO WHATSAPP WEB (Pantalla grande / teléfono girado)
        Row(modifier = Modifier.fillMaxSize()) {
            // Panel izquierdo: Cabecera con botón hamburguesa + Lista de conversaciones
            Surface(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TopAppBar(
                        title = { Text("Mensajes", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = onOpenDrawer) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Abrir menú"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    )
                    HorizontalDivider()

                    if (chats.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sin conversaciones",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(chats, key = { it.chatId }) { chat ->
                                ChatSummaryRow(
                                    chat = chat,
                                    currentUserId = currentUserId,
                                    isSelected = chat.chatId == selectedChatId,
                                    onClick = { selectedChatId = chat.chatId }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            VerticalDivider()

            // Panel derecho: Conversación activa o pantalla de bienvenida
            Box(
                modifier = Modifier
                    .weight(0.64f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                val activeChat = chats.find { it.chatId == selectedChatId }
                val activeId = selectedChatId

                if (activeId != null) {
                    val chatTitle = activeChat?.let {
                        val otherName = if (it.buyerId == currentUserId) it.sellerName else it.buyerName
                        "${it.productName} • $otherName"
                    } ?: "Chat del producto"

                    ChatScreen(
                        chatId = activeId,
                        chatRepository = chatRepository,
                        title = chatTitle,
                        showBackButton = false,
                        onBack = { selectedChatId = null }
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Selecciona una conversación",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Elige un chat de la izquierda para responder mensajes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    } else {
        // MODO MÓVIL VERTICAL (Una sola columna)
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Mensajes") })
            }
        ) { padding ->
            if (chats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Aún no tienes mensajes en tu cuenta.")
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    items(chats, key = { it.chatId }) { chat ->
                        ChatSummaryRow(
                            chat = chat,
                            currentUserId = currentUserId,
                            isSelected = false,
                            onClick = { onOpenChat(chat.chatId) }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatSummaryRow(
    chat: ChatSummary,
    currentUserId: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isBuyer = chat.buyerId == currentUserId
    val otherPersonName = if (isBuyer) "Vendedor: ${chat.sellerName}" else "Comprador: ${chat.buyerName}"
    val initial = (if (isBuyer) chat.sellerName else chat.buyerName)
        .firstOrNull()?.uppercase() ?: "U"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surface
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chat.productName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = otherPersonName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = chat.lastMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
