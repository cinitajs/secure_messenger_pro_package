package com.example.encryptedchat.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import android.util.Base64

/**
 * PKI-based homemade encryption system:
 * 1. RSA-2048 (via Android Keystore) for initial key exchange
 * 2. AES-256-GCM for symmetric message encryption
 */
object CryptoEngine {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val RSA_ALIAS_PREFIX = "EncChat_RSA_"
    private const val RSA_ALGORITHM = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"
    private const val AES_ALGORITHM = "AES/GCM/NoPadding"
    private const val AES_KEY_SIZE = 256
    private const val GCM_IV_SIZE = 12
    private const val GCM_TAG_SIZE = 128

    // ─── RSA Key Management (Android Keystore) ────────────────────────────────

    /**
     * Generates an RSA-2048 key pair in the Android Keystore for the given user alias.
     */
    fun generateRSAKeyPair(userAlias: String): KeyPair {
        val alias = RSA_ALIAS_PREFIX + userAlias
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }

        if (!keyStore.containsAlias(alias)) {
            val keyPairGenerator = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_RSA, KEYSTORE_PROVIDER
            )
            keyPairGenerator.initialize(
                KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setKeySize(2048)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
                    .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
                    .build()
            )
            return keyPairGenerator.generateKeyPair()
        }

        val privateKey = keyStore.getKey(alias, null) as PrivateKey
        val publicKey = keyStore.getCertificate(alias).publicKey
        return KeyPair(publicKey, privateKey)
    }

    /**
     * Retrieves the RSA public key for a given user alias (Base64 encoded for sharing).
     */
    fun getPublicKeyBase64(userAlias: String): String {
        val pair = generateRSAKeyPair(userAlias)
        return Base64.encodeToString(pair.public.encoded, Base64.NO_WRAP)
    }

    /**
     * Decodes a Base64 public key string into a PublicKey object.
     */
    fun decodePublicKey(base64Key: String): PublicKey {
        val keyBytes = Base64.decode(base64Key, Base64.NO_WRAP)
        return KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(keyBytes))
    }

    // ─── Session Key Exchange ─────────────────────────────────────────────────

    /**
     * Generates a fresh AES-256 session key for a conversation.
     */
    fun generateAESSessionKey(): SecretKey {
        val kg = KeyGenerator.getInstance("AES")
        kg.init(AES_KEY_SIZE)
        return kg.generateKey()
    }

    /**
     * Encrypts the AES session key with the recipient's RSA public key.
     * Returns Base64-encoded encrypted key blob.
     */
    fun encryptSessionKey(sessionKey: SecretKey, recipientPublicKey: PublicKey): String {
        val cipher = Cipher.getInstance(RSA_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, recipientPublicKey)
        val encryptedKey = cipher.doFinal(sessionKey.encoded)
        return Base64.encodeToString(encryptedKey, Base64.NO_WRAP)
    }

    /**
     * Decrypts the AES session key using the local user's RSA private key.
     */
    fun decryptSessionKey(encryptedKeyBase64: String, userAlias: String): SecretKey {
        val alias = RSA_ALIAS_PREFIX + userAlias
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val privateKey = keyStore.getKey(alias, null) as PrivateKey

        val cipher = Cipher.getInstance(RSA_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, privateKey)
        val keyBytes = cipher.doFinal(Base64.decode(encryptedKeyBase64, Base64.NO_WRAP))
        return SecretKeySpec(keyBytes, "AES")
    }

    // ─── AES-GCM Message Encryption ───────────────────────────────────────────

    /**
     * Encrypts a plaintext message with AES-256-GCM.
     * Returns a Base64-encoded blob: [12-byte IV][ciphertext+tag]
     */
    fun encryptMessage(plaintext: String, sessionKey: SecretKey): String {
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, sessionKey)
        val iv = cipher.iv // 12 bytes GCM IV
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        // Prepend IV to ciphertext
        val combined = iv + ciphertext
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    /**
     * Decrypts an AES-256-GCM encrypted message blob.
     */
    fun decryptMessage(encryptedBase64: String, sessionKey: SecretKey): String {
        val combined = Base64.decode(encryptedBase64, Base64.NO_WRAP)
        val iv = combined.copyOfRange(0, GCM_IV_SIZE)
        val ciphertext = combined.copyOfRange(GCM_IV_SIZE, combined.size)

        val cipher = Cipher.getInstance(AES_ALGORITHM)
        val spec = GCMParameterSpec(GCM_TAG_SIZE, iv)
        cipher.init(Cipher.DECRYPT_MODE, sessionKey, spec)
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    // ─── Session Key Serialization ────────────────────────────────────────────

    fun sessionKeyToBase64(key: SecretKey): String =
        Base64.encodeToString(key.encoded, Base64.NO_WRAP)

    fun base64ToSessionKey(base64: String): SecretKey =
        SecretKeySpec(Base64.decode(base64, Base64.NO_WRAP), "AES")
}
