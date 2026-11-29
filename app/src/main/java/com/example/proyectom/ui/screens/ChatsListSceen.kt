package com.example.proyectom.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onOpenChat: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val chats by chatRepository.observeUserChats(currentUserId).collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mensajes / Chats") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                    }
                }
            )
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
                        onClick = { onOpenChat(chat.chatId) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun ChatSummaryRow(
    chat: ChatSummary,
    currentUserId: String,
    onClick: () -> Unit
) {
    val isBuyer = chat.buyerId == currentUserId
    val otherPersonName = if (isBuyer) "Vendedor: ${chat.sellerName}" else "Comprador: ${chat.buyerName}"
    val isUnread = (isBuyer && chat.unreadByBuyer) || (!isBuyer && chat.unreadBySeller)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(
                if (isUnread) Modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = chat.productName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal
                )
                if (isUnread) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Badge { Text("NUEVO") }
                }
            }
            Text(
                text = otherPersonName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = chat.lastMessage,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}