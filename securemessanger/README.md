# CipherChat — Encrypted Chat App
### Kotlin + Jetpack Compose | PKI Encryption | Android Keystore

---

## Features

| Feature | Implementation |
|---------|---------------|
| ✅ Encrypted messages | AES-256-GCM, random IV per message |
| ✅ PKI key exchange | RSA-2048 via Android Keystore |
| ✅ Read-only messages | `DisableSelection` + gesture absorption in Compose |
| ✅ Encrypted ciphertext viewer | Toggle to see raw Base64 AES-GCM payload |
| ✅ Key info screen | Displays RSA public keys + protocol details |
| ✅ Session key management | Per-conversation AES key, RSA-encrypted at rest |
| ✅ Dark security aesthetic | Custom Compose theme, cipher-green palette |

---

## Architecture

```
app/
├── crypto/
│   └── CryptoEngine.kt          # RSA-2048 + AES-256-GCM engine
├── model/
│   └── Models.kt                # ChatMessage, User, Conversation, KeyExchangePayload
├── viewmodel/
│   └── ChatViewModel.kt         # State management + crypto orchestration
└── ui/
    ├── theme/Theme.kt           # Dark cipher-green Compose theme
    ├── navigation/Navigation.kt # NavHost with 4 screens
    └── screens/
        ├── IdentitySetupScreen.kt  # Name input → RSA key generation
        ├── ContactListScreen.kt    # Conversation list
        ├── ChatScreen.kt           # Messages + input + read-only toggle
        └── KeyInfoScreen.kt        # RSA keys + protocol explanation
```

---

## Encryption System (PKI Hybrid)

### Phase 1 — Initial Contact (RSA Public-Key Exchange)
```
Alice                            Bob
  │  generateRSAKeyPair()          │  generateRSAKeyPair()
  │  ──── pubKey_Alice ──────────► │
  │  ◄─── pubKey_Bob  ─────────── │
  │                                │
  │  generateAESSessionKey()       │
  │  encryptSessionKey(key, pubKey_Bob)
  │  ──── encryptedSessionKey ───► │
  │                                │  decryptSessionKey(blob, privKey_Bob)
```

### Phase 2 — Messaging (AES-256-GCM Symmetric)
```
encryptMessage(plaintext, sessionKey)
  → randomIV (12 bytes)
  → ciphertext = AES-GCM(plaintext, sessionKey, IV)
  → payload = base64(IV ++ ciphertext ++ tag)

decryptMessage(payload, sessionKey)
  → IV = payload[0..12]
  → plaintext = AES-GCM-decrypt(payload[12..], sessionKey, IV)
```

### Key Storage
- **RSA Private Key**: Android Keystore (hardware-backed, never extractable)
- **RSA Public Key**: Shared freely (Base64 encoded)
- **AES Session Key**: In-memory during session; RSA-encrypted blob stored in Conversation

---

## Read-Only Messages

When a sender marks a message as read-only:
1. `isReadOnly = true` is stored in `ChatMessage`
2. The bubble renders with `DisableSelection {}` (blocks long-press selection)
3. `pointerInput` with `detectTapGestures()` absorbs all touch events
4. A red `READ-ONLY` badge is shown on the bubble

> Note: On Android, preventing screenshots requires `WindowManager.LayoutParams.FLAG_SECURE` set on the Activity window. To enable this for specific screens, call:
> ```kotlin
> window.setFlags(FLAG_SECURE, FLAG_SECURE)
> ```

---

## Setup Instructions

### Requirements
- Android Studio Hedgehog (2023.1.1) or newer
- Android SDK 26+ (minSdk)
- Kotlin 1.9+

### Steps
1. Clone / open the project in Android Studio
2. Sync Gradle
3. Run on a device or emulator (API 26+)

### Dependencies (libs.versions.toml)
Add these to your version catalog if not present:
```toml
[libraries]
androidx-navigation-compose = { module = "androidx.navigation:navigation-compose", version = "2.7.7" }
androidx-lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version = "2.7.0" }
androidx-compose-material-icons-extended = { module = "androidx.compose.material:material-icons-extended" }
```

---

## Screen Flow

```
IdentitySetupScreen
  └── Enter display name
  └── RSA-2048 key pair generated → Android Keystore
        │
        ▼
ContactListScreen
  └── 3 demo contacts (Alice, Bob, Carol)
  └── Tap contact → PKI key exchange → AES session key
        │
        ▼
ChatScreen
  ├── Send encrypted messages (AES-256-GCM)
  ├── Toggle read-only 🔒 (blocks copy/selection)
  ├── Eye icon → see raw AES-GCM ciphertext
  └── Key icon → KeyInfoScreen
        │
        ▼
KeyInfoScreen
  ├── RSA public keys (yours + contact's)
  ├── AES session key (masked)
  └── Protocol details + how-it-works
```
