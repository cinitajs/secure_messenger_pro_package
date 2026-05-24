package com.example.encryptedchat.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.encryptedchat.model.User
import com.example.encryptedchat.ui.theme.CipherGreen
import com.example.encryptedchat.ui.theme.DarkSurface2
import com.example.encryptedchat.ui.theme.OnDarkMuted
import com.example.encryptedchat.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactListScreen(
    viewModel: ChatViewModel,
    onContactSelected: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentUser = uiState.currentUser ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "CipherChat",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "Logged in as ${currentUser.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CipherGreen
                        )
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CipherGreen.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = "Secure",
                            tint = CipherGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Active conversations first
            val convList = uiState.conversations.values.toList()
            if (convList.isNotEmpty()) {
                item {
                    SectionHeader("Recent Conversations")
                }
                items(convList) { conv ->
                    val contact = conv.participants.firstOrNull { it.id != currentUser.id }
                    if (contact != null) {
                        ConversationCard(
                            contact = contact,
                            lastMessage = conv.lastMessage?.decryptedContent,
                            lastTime = conv.lastMessage?.timestamp,
                            onClick = {
                                viewModel.setActiveConversation(conv.id)
                                onContactSelected(conv.id)
                            }
                        )
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }

            item { SectionHeader("Contacts") }

            items(uiState.contacts) { contact ->
                ContactCard(
                    contact = contact,
                    onClick = {
                        val convId = viewModel.startConversation(contact)
                        onContactSelected(convId)
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = OnDarkMuted,
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
    )
}

@Composable
private fun ConversationCard(
    contact: User,
    lastMessage: String?,
    lastTime: Long?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface2
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarCircle(contact)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (lastMessage != null) {
                    Text(
                        lastMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnDarkMuted,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (lastTime != null) {
                    Text(
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastTime)),
                        style = MaterialTheme.typography.labelSmall,
                        color = OnDarkMuted
                    )
                }
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = CipherGreen,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ContactCard(contact: User, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarCircle(contact)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Tap to start encrypted session",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnDarkMuted
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CipherGreen.copy(alpha = 0.15f)
            ) {
                Text(
                    "NEW",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = CipherGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AvatarCircle(user: User, size: Int = 44) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color(user.avatarColor).copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = user.displayName.firstOrNull()?.uppercase() ?: "?",
            color = Color(user.avatarColor),
            fontWeight = FontWeight.Bold,
            fontSize = (size * 0.4f).sp
        )
    }
}
