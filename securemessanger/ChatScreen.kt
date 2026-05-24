package com.example.encryptedchat.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.encryptedchat.model.ChatMessage
import com.example.encryptedchat.ui.theme.*
import com.example.encryptedchat.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    conversationId: String,
    onBack: () -> Unit,
    onShowKeyInfo: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val conversation = uiState.conversations[conversationId]
    val contact = viewModel.getContactForConversation(conversationId)
    val listState = rememberLazyListState()

    var messageText by remember { mutableStateOf("") }
    var isReadOnly by remember { mutableStateOf(false) }
    var showEncryptedView by remember { mutableStateOf(false) }

    val messages = conversation?.messages ?: emptyList()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (contact != null) AvatarCircle(contact, size = 36)
                        Column {
                            Text(
                                contact?.displayName ?: "Chat",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(CipherGreen)
                                )
                                Text(
                                    "Encrypted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CipherGreen
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showEncryptedView = !showEncryptedView }) {
                        Icon(
                            if (showEncryptedView) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle raw view",
                            tint = if (showEncryptedView) CipherGreen else OnDarkMuted
                        )
                    }
                    IconButton(onClick = onShowKeyInfo) {
                        Icon(Icons.Default.Key, "Key Info", tint = OnDarkMuted)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            ChatInputBar(
                text = messageText,
                isReadOnly = isReadOnly,
                onTextChange = { messageText = it },
                onReadOnlyToggle = { isReadOnly = !isReadOnly },
                onSend = {
                    if (messageText.isNotBlank()) {
                        viewModel.sendMessage(conversationId, messageText.trim(), isReadOnly)
                        messageText = ""
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                MessageBubble(
                    message = message,
                    showEncrypted = showEncryptedView
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    showEncrypted: Boolean
) {
    val isSystem = message.senderId == "system"
    val isOwn = message.isOwnMessage

    if (isSystem) {
        // System message centered
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CipherGreen.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Lock, null, tint = CipherGreen, modifier = Modifier.size(12.dp))
                    Text(
                        message.decryptedContent ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = CipherGreen,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start
    ) {
        // Timestamp
        Text(
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp)),
            style = MaterialTheme.typography.labelSmall,
            color = OnDarkMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )

        val bubbleColor = if (isOwn) {
            Brush.linearGradient(listOf(CipherGreen, Color(0xFF00C47A)))
        } else {
            Brush.linearGradient(listOf(Color(0xFF1C2030), Color(0xFF242840)))
        }
        val textColor = if (isOwn) DarkSurface else MaterialTheme.colorScheme.onSurface

        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isOwn) 18.dp else 4.dp,
                        bottomEnd = if (isOwn) 4.dp else 18.dp
                    )
                )
                .background(bubbleColor)
                .padding(12.dp, 8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val displayText = if (showEncrypted) {
                    message.encryptedContent.take(60) + "…"
                } else {
                    message.decryptedContent ?: "[Encrypted]"
                }

                if (message.isReadOnly && !showEncrypted) {
                    // Read-only: prevent selection
                    DisableSelection {
                        Text(
                            displayText,
                            color = textColor,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.pointerInput(Unit) {
                                detectTapGestures() // Absorb all gestures
                            }
                        )
                    }
                } else if (showEncrypted) {
                    Text(
                        displayText,
                        color = if (isOwn) DarkSurface.copy(alpha = 0.8f) else CipherGreen.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    )
                } else {
                    SelectionContainer {
                        Text(
                            displayText,
                            color = textColor,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                // Badges row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Lock,
                        null,
                        tint = if (isOwn) DarkSurface.copy(alpha = 0.6f) else CipherGreen.copy(alpha = 0.6f),
                        modifier = Modifier.size(10.dp)
                    )
                    if (message.isReadOnly) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = AccentRed.copy(alpha = 0.25f)
                        ) {
                            Text(
                                "READ-ONLY",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = AccentRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (showEncrypted) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = LockGold.copy(alpha = 0.2f)
                        ) {
                            Text(
                                "AES-256-GCM",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = LockGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatInputBar(
    text: String,
    isReadOnly: Boolean,
    onTextChange: (String) -> Unit,
    onReadOnlyToggle: () -> Unit,
    onSend: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        Column {
            if (isReadOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AccentRed.copy(alpha = 0.1f))
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Block, null, tint = AccentRed, modifier = Modifier.size(14.dp))
                    Text(
                        "Read-only mode: Recipient cannot copy or screenshot",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentRed
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Read-only toggle
                IconButton(
                    onClick = onReadOnlyToggle,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isReadOnly) AccentRed.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                ) {
                    Icon(
                        if (isReadOnly) Icons.Default.Block else Icons.Default.RemoveRedEye,
                        contentDescription = "Toggle read-only",
                        tint = if (isReadOnly) AccentRed else OnDarkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Text input
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            "Message (will be encrypted)…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = OnDarkMuted
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CipherGreen,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    maxLines = 4
                )

                // Send
                IconButton(
                    onClick = onSend,
                    enabled = text.isNotBlank(),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (text.isNotBlank()) CipherGreen
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                ) {
                    Icon(
                        Icons.Default.Send,
                        "Send",
                        tint = if (text.isNotBlank()) DarkSurface else OnDarkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
