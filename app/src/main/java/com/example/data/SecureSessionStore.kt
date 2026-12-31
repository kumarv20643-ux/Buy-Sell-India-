package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AuthSession
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bsi_secure_session",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Persists the user's Supabase Auth session encrypted with an Android Keystore AES-256-GCM key.
 * Hardened against corrupt DataStore files and OEM Keystore exceptions on real Android devices.
 */
class SecureSessionStore(private val context: Context) {

    private val sessionKey = stringPreferencesKey("encrypted_session_v1")

    suspend fun load(): AuthSession? {
        return try {
            val encoded = context.sessionDataStore.data
                .catch { emit(emptyPreferences()) }
                .map { it[sessionKey] }
                .first() ?: return null
            val decrypted = decrypt(encoded) ?: run {
                safeClear()
                return null
            }
            val json = JSONObject(decrypted)
            val accessToken = json.optString("accessToken")
            val refreshToken = json.optString("refreshToken")
            val userId = json.optString("userId")
            if (accessToken.isBlank() || refreshToken.isBlank() || userId.isBlank()) return null
            AuthSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                userId = userId,
                displayName = json.optString("displayName", "Marketplace User"),
                phone = json.optString("phone", ""),
                city = json.optString("city", "Mumbai"),
                expiresAtEpochSec = json.optLong("expiresAtEpochSec", 0L),
                email = json.optString("email", ""),
                createdAt = json.optString("createdAt", ""),
                avatarUrl = json.optString("avatarUrl").takeIf { it.isNotBlank() && it != "null" },
            )
        } catch (_: Throwable) {
            safeClear()
            null
        }
    }

    suspend fun save(session: AuthSession) {
        try {
            val json = JSONObject().apply {
                put("accessToken", session.accessToken)
                put("refreshToken", session.refreshToken)
                put("userId", session.userId)
                put("displayName", session.displayName)
                put("phone", session.phone)
                put("city", session.city)
                put("expiresAtEpochSec", session.expiresAtEpochSec)
                put("email", session.email)
                put("createdAt", session.createdAt)
                put("avatarUrl", session.avatarUrl ?: JSONObject.NULL)
            }
            val encrypted = encrypt(json.toString()) ?: return
            context.sessionDataStore.edit { prefs ->
                prefs[sessionKey] = encrypted
            }
        } catch (_: IOException) {
            // Do not crash app on transient storage errors
        } catch (_: Throwable) {
            // Do not crash app on OEM Keystore issues
        }
    }

    suspend fun clear() {
        safeClear()
    }

    private suspend fun safeClear() {
        try {
            context.sessionDataStore.edit { prefs ->
                prefs.remove(sessionKey)
            }
        } catch (_: Throwable) {
            // Ignore IO / corruption errors while clearing session
        }
    }

    private fun getOrCreateKey(resetOnError: Boolean = true): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = try {
            keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        } catch (_: Throwable) {
            if (resetOnError) {
                runCatching { keyStore.deleteEntry(KEY_ALIAS) }
            }
            null
        }
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String? {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherText.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Throwable) {
            null
        }
    }

    private fun decrypt(encoded: String): String? {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= IV_LENGTH) return null
            val iv = combined.copyOfRange(0, IV_LENGTH)
            val cipherText = combined.copyOfRange(IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(resetOnError = false), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "buysellindia_session_aes_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val GCM_TAG_LENGTH = 128
    }
}
