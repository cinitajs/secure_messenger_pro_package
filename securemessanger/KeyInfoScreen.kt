package com.example.encryptedchat.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.encryptedchat.ui.theme.*
import com.example.encryptedchat.viewmodel.ChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyInfoScreen(
    viewModel: ChatViewModel,
    conversationId: String,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentUser = uiState.currentUser ?: return
    val conversation = uiState.conversations[conversationId] ?: return
    val contact = conversation.participants.firstOrNull { it.id != currentUser.id } ?: return
    val clipboard = LocalClipboardManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                title = {
                    Text(
                        "Encryption Details",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Session Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(CipherGreen.copy(alpha = 0.15f), Color(0xFF00503A).copy(alpha = 0.1f))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Lock, null, tint = CipherGreen, modifier = Modifier.size(20.dp))
                        Text(
                            "Secure Session Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = CipherGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "This conversation uses a PKI-based hybrid encryption system.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Protocol info
            InfoCard(
                title = "Encryption Protocol",
                items = listOf(
                    "Key Exchange" to "RSA-2048 (Android Keystore)",
                    "Padding" to "OAEP + SHA-256 + MGF1",
                    "Message Encryption" to "AES-256-GCM",
                    "IV Size" to "96-bit (random per message)",
                    "Auth Tag" to "128-bit GCM tag",
                    "Key Storage" to "Android Hardware Keystore"
                )
            )

            // My public key
            KeyCard(
                title = "Your RSA Public Key",
                subtitle = "Share this with contacts to receive messages",
                icon = Icons.Default.Key,
                keyValue = currentUser.publicKeyBase64,
                onCopy = { clipboard.setText(AnnotatedString(currentUser.publicKeyBase64)) }
            )

            // Contact public key
            KeyCard(
                title = "${contact.displayName}'s RSA Public Key",
                subtitle = "Used to encrypt the session key for them",
                icon = Icons.Default.Key,
                keyValue = contact.publicKeyBase64,
                onCopy = { clipboard.setText(AnnotatedString(contact.publicKeyBase64)) },
                accentColor = AccentBlue
            )

            // Session key (masked)
            KeyCard(
                title = "AES Session Key",
                subtitle = "Symmetric key used to encrypt messages. Never transmitted in plaintext.",
                icon = Icons.Default.Lock,
                keyValue = conversation.sessionKeyBase64.replace(Regex("(?<=.{8}).(?=.{8})"), "•"),
                onCopy = null,
                accentColor = LockGold
            )

            // How it works
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "How It Works",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    listOf(
                        "1. RSA Key Generation" to "Each user generates an RSA-2048 key pair. The private key is secured in the Android Keystore and never leaves the device.",
                        "2. Key Exchange" to "When starting a chat, an AES-256 session key is generated and encrypted with the recipient's RSA public key.",
                        "3. Message Encryption" to "Each message is encrypted with AES-256-GCM using a random 96-bit IV. The IV is prepended to the ciphertext.",
                        "4. Decryption" to "The recipient uses their RSA private key to decrypt the session key, then uses it to decrypt each message."
                    ).forEach { (step, desc) ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(step, style = MaterialTheme.typography.labelSmall, color = CipherGreen, fontWeight = FontWeight.Bold)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, items: List<Pair<String, String>>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            items.forEach { (key, value) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(key, style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
                    Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun KeyCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyValue: String,
    onCopy: (() -> Unit)?,
    accentColor: Color = CipherGreen
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, null, tint = accentColor, modifier = Modifier.size(18.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                }
                if (onCopy != null) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ContentCopy, "Copy", tint = OnDarkMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(10.dp)
            ) {
                Text(
                    keyValue.take(120) + if (keyValue.length > 120) "…" else "",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 14.sp
                    ),
                    color = accentColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}
