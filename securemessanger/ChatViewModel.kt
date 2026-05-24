package com.example.encryptedchat.viewmodel

import androidx.lifecycle.ViewModel
import com.example.encryptedchat.crypto.CryptoEngine
import com.example.encryptedchat.model.ChatMessage
import com.example.encryptedchat.model.Conversation
import com.example.encryptedchat.model.KeyExchangePayload
import com.example.encryptedchat.model.MessageStatus
import com.example.encryptedchat.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.crypto.SecretKey

data class ChatUiState(
    val currentUser: User? = null,
    val contacts: List<User> = emptyList(),
    val conversations: Map<String, Conversation> = emptyMap(),
    val activeConversationId: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val sessionEstablished: Boolean = false
)

class ChatViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    // In-memory session keys: conversationId -> SecretKey
    private val sessionKeys = mutableMapOf<String, SecretKey>()

    // ─── Initialisation ───────────────────────────────────────────────────────

    /**
     * Sets up the local user identity and generates their RSA key pair in the Keystore.
     */
    fun initializeUser(userId: String, displayName: String) {
        try {
            CryptoEngine.generateRSAKeyPair(userId)
            val publicKey = CryptoEngine.getPublicKeyBase64(userId)
            val user = User(
                id = userId,
                displayName = displayName,
                publicKeyBase64 = publicKey
            )
            _uiState.update { it.copy(currentUser = user) }
            loadDemoContacts(userId)
        } catch (e: Exception) {
            _uiState.update { it.copy(error = "Key generation failed: ${e.message}") }
        }
    }

    private fun loadDemoContacts(currentUserId: String) {
        // Demo: pre-generate RSA keys for simulated contacts
        val alice = createDemoUser("alice_001", "Alice Chen", 0xFF00BCD4)
        val bob = createDemoUser("bob_002", "Bob Martinez", 0xFFFF5722)
        val carol = createDemoUser("carol_003", "Carol Smith", 0xFF4CAF50)

        val contacts = listOf(alice, bob, carol).filter { it.id != currentUserId }
        _uiState.update { it.copy(contacts = contacts) }
    }

    private fun createDemoUser(id: String, name: String, color: Long): User {
        CryptoEngine.generateRSAKeyPair(id)
        val pubKey = CryptoEngine.getPublicKeyBase64(id)
        return User(id = id, displayName = name, publicKeyBase64 = pubKey, avatarColor = color)
    }

    // ─── Key Exchange (PKI Phase) ─────────────────────────────────────────────

    /**
     * Initiates a conversation with a contact.
     * Generates an AES session key, encrypts it with the contact's RSA public key,
     * and simulates the key exchange handshake.
     */
    fun startConversation(contact: User): String {
        val currentUser = _uiState.value.currentUser ?: return ""
        val conversationId = "${currentUser.id}_${contact.id}"

        if (_uiState.value.conversations.containsKey(conversationId)) {
            return conversationId
        }

        // 1. Generate AES-256 session key
        val sessionKey = CryptoEngine.generateAESSessionKey()
        sessionKeys[conversationId] = sessionKey

        // 2. Encrypt session key with contact's RSA public key (for them to decrypt)
        val contactPublicKey = CryptoEngine.decodePublicKey(contact.publicKeyBase64)
        val encryptedForContact = CryptoEngine.encryptSessionKey(sessionKey, contactPublicKey)

        // 3. Encrypt session key with own RSA public key (for local storage)
        val myPublicKey = CryptoEngine.decodePublicKey(currentUser.publicKeyBase64)
        val encryptedForMe = CryptoEngine.encryptSessionKey(sessionKey, myPublicKey)

        val keyPayload = KeyExchangePayload(
            senderId = currentUser.id,
            senderPublicKeyBase64 = currentUser.publicKeyBase64,
            encryptedSessionKeyBase64 = encryptedForContact
        )

        val conversation = Conversation(
            id = conversationId,
            participants = listOf(currentUser, contact),
            sessionKeyBase64 = CryptoEngine.sessionKeyToBase64(sessionKey),
            encryptedSessionKeyForMe = encryptedForMe,
            messages = listOf(buildSystemMessage(conversationId, currentUser.id, contact.id))
        )

        _uiState.update {
            it.copy(
                conversations = it.conversations + (conversationId to conversation),
                activeConversationId = conversationId,
                sessionEstablished = true
            )
        }

        return conversationId
    }

    private fun buildSystemMessage(convId: String, senderId: String, recipientId: String): ChatMessage {
        val key = sessionKeys[convId]!!
        val systemText = "🔐 End-to-end encrypted session established. RSA-2048 key exchange complete. AES-256-GCM active."
        val encrypted = CryptoEngine.encryptMessage(systemText, key)
        return ChatMessage(
            senderId = "system",
            recipientId = recipientId,
            encryptedContent = encrypted,
            decryptedContent = systemText,
            isReadOnly = true,
            status = MessageStatus.DELIVERED
        )
    }

    // ─── Messaging ────────────────────────────────────────────────────────────

    fun sendMessage(
        conversationId: String,
        plaintext: String,
        isReadOnly: Boolean = false
    ) {
        val currentUser = _uiState.value.currentUser ?: return
        val conversation = _uiState.value.conversations[conversationId] ?: return
        val sessionKey = sessionKeys[conversationId]
            ?: CryptoEngine.base64ToSessionKey(conversation.sessionKeyBase64)

        val encrypted = CryptoEngine.encryptMessage(plaintext, sessionKey)
        val contact = conversation.participants.first { it.id != currentUser.id }

        val message = ChatMessage(
            senderId = currentUser.id,
            recipientId = contact.id,
            encryptedContent = encrypted,
            decryptedContent = plaintext,
            isReadOnly = isReadOnly,
            status = MessageStatus.DELIVERED,
            isOwnMessage = true
        )

        val updated = conversation.copy(
            messages = conversation.messages + message,
            lastMessage = message
        )
        _uiState.update {
            it.copy(conversations = it.conversations + (conversationId to updated))
        }

        // Simulate reply after delay
        simulateReply(conversationId, contact, plaintext, sessionKey)
    }

    private fun simulateReply(
        conversationId: String,
        contact: User,
        originalText: String,
        sessionKey: SecretKey
    ) {
        val replies = listOf(
            "Got it! 🔒 Your message came through encrypted.",
            "Roger that. This channel is secure.",
            "Received. AES-GCM decryption successful on my end.",
            "Understood. The PKI handshake worked perfectly!",
            "Message decrypted. Looking into it now.",
        )
        val replyText = replies.random()
        val encrypted = CryptoEngine.encryptMessage(replyText, sessionKey)
        val currentUser = _uiState.value.currentUser ?: return

        val replyMsg = ChatMessage(
            senderId = contact.id,
            recipientId = currentUser.id,
            encryptedContent = encrypted,
            decryptedContent = replyText,
            isReadOnly = false,
            status = MessageStatus.DELIVERED,
            isOwnMessage = false
        )

        val conversation = _uiState.value.conversations[conversationId] ?: return
        val updated = conversation.copy(
            messages = conversation.messages + replyMsg,
            lastMessage = replyMsg
        )
        _uiState.update {
            it.copy(conversations = it.conversations + (conversationId to updated))
        }
    }

    fun setActiveConversation(conversationId: String?) {
        _uiState.update { it.copy(activeConversationId = conversationId) }
    }

    fun getActiveConversation(): Conversation? {
        val id = _uiState.value.activeConversationId ?: return null
        return _uiState.value.conversations[id]
    }

    fun getContactForConversation(conversationId: String): User? {
        val currentUser = _uiState.value.currentUser ?: return null
        return _uiState.value.conversations[conversationId]
            ?.participants
            ?.firstOrNull { it.id != currentUser.id }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
