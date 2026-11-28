package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ProviderCredentials(
  val apiKey: String,
  val accessToken: String = "",
)

interface SecureCredentialStore {
  val configuredProviders: Flow<Set<String>>

  fun saveCredentials(providerId: String, credentials: ProviderCredentials)

  fun getCredentials(providerId: String): ProviderCredentials?

  fun hasCredentials(providerId: String): Boolean

  fun clearCredentials(providerId: String)
}

/**
 * Encrypts API credentials with an Android Keystore-backed AES-256-GCM key
 * before persisting ciphertext + IV in MODE_PRIVATE SharedPreferences.
 * Credentials are never written to Room SQLite columns or logged.
 */
class AndroidKeystoreCredentialStore(context: Context) : SecureCredentialStore {
  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val configuredState = MutableStateFlow(loadConfiguredProviderIds())

  override val configuredProviders: Flow<Set<String>> = configuredState.asStateFlow()

  override fun saveCredentials(providerId: String, credentials: ProviderCredentials) {
    require(providerId.isNotBlank()) { "providerId must not be blank" }
    require(credentials.apiKey.isNotBlank()) { "API key must not be blank" }

    val encryptedKey = encryptString(credentials.apiKey.trim())
    val encryptedToken =
      if (credentials.accessToken.isNotBlank()) encryptString(credentials.accessToken.trim()) else null

    val editor = prefs.edit()
    editor.putString(keyPref(providerId), encryptedKey)
    if (encryptedToken != null) {
      editor.putString(tokenPref(providerId), encryptedToken)
    } else {
      editor.remove(tokenPref(providerId))
    }
    editor.apply()
    configuredState.value = loadConfiguredProviderIds()
  }

  override fun getCredentials(providerId: String): ProviderCredentials? {
    val encryptedKey = prefs.getString(keyPref(providerId), null) ?: return null
    val apiKey = decryptString(encryptedKey) ?: return null
    val token = prefs.getString(tokenPref(providerId), null)?.let { decryptString(it) }.orEmpty()
    return ProviderCredentials(apiKey = apiKey, accessToken = token)
  }

  override fun hasCredentials(providerId: String): Boolean {
    return prefs.contains(keyPref(providerId))
  }

  override fun clearCredentials(providerId: String) {
    prefs.edit().remove(keyPref(providerId)).remove(tokenPref(providerId)).apply()
    configuredState.value = loadConfiguredProviderIds()
  }

  private fun loadConfiguredProviderIds(): Set<String> {
    return prefs.all.keys
      .filter { it.startsWith(KEY_PREFIX) }
      .map { it.removePrefix(KEY_PREFIX) }
      .toSet()
  }

  private fun keyPref(providerId: String): String = "$KEY_PREFIX$providerId"

  private fun tokenPref(providerId: String): String = "$TOKEN_PREFIX$providerId"

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator =
      KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  private fun encryptString(plaintext: String): String {
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
    val iv = cipher.iv
    val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
    val ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP)
    val cipherBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    return "$ivBase64:$cipherBase64"
  }

  private fun decryptString(payload: String): String? {
    val parts = payload.split(":")
    if (parts.size != 2) return null
    return runCatching {
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
      }
      .getOrNull()
  }

  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "bharattrade_provider_credentials_aes256"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFS_NAME = "bharattrade_encrypted_provider_creds"
    private const val KEY_PREFIX = "enc_key_"
    private const val TOKEN_PREFIX = "enc_token_"
  }
}

/**
 * In-memory credential store for deterministic JVM unit tests.
 */
class InMemoryCredentialStore : SecureCredentialStore {
  private val storage = mutableMapOf<String, ProviderCredentials>()
  private val configuredState = MutableStateFlow<Set<String>>(emptySet())

  override val configuredProviders: Flow<Set<String>> = configuredState.asStateFlow()

  override fun saveCredentials(providerId: String, credentials: ProviderCredentials) {
    require(providerId.isNotBlank())
    require(credentials.apiKey.isNotBlank())
    storage[providerId] = credentials
    configuredState.value = storage.keys.toSet()
  }

  override fun getCredentials(providerId: String): ProviderCredentials? = storage[providerId]

  override fun hasCredentials(providerId: String): Boolean = storage.containsKey(providerId)

  override fun clearCredentials(providerId: String) {
    storage.remove(providerId)
    configuredState.value = storage.keys.toSet()
  }
}
