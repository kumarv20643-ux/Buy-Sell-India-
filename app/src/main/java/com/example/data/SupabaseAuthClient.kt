package com.example.data

import com.example.model.AuthSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Authenticates users with Indian Mobile Number (+91) and Password via Supabase Auth.
 *
 * Internally maps 10-digit Indian mobile numbers to a deterministic Auth identifier
 * (`phone.91XXXXXXXXXX@buysellindia.app`) so Login/Signup works directly with Supabase's
 * standard Auth without requiring paid third-party SMS OTP gateways.
 */
class SupabaseAuthClient {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun signUp(
        fullName: String,
        mobileDigits: String,
        password: String,
        city: String,
    ): Result<AuthSession> = withContext(Dispatchers.IO) {
        try {
            if (!SupabaseConfig.isConfigured) {
                return@withContext Result.failure(IllegalStateException(SupabaseConfig.configurationErrorMessage()))
            }
            val normalizedPhone = validateIndianMobile(mobileDigits)
                ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid 10-digit Indian mobile number."))
            val cleanName = fullName.trim()
            if (cleanName.length < 2) {
                return@withContext Result.failure(IllegalArgumentException("Enter your full name (at least 2 characters)."))
            }
            if (password.length < 8) {
                return@withContext Result.failure(IllegalArgumentException("Password must be at least 8 characters long."))
            }
            val cleanCity = city.trim().ifBlank { "Mumbai" }.take(40)

            val payload = JSONObject().apply {
                put("email", mobileToAuthEmail(normalizedPhone))
                put("password", password)
                put(
                    "data",
                    JSONObject().apply {
                        put("full_name", cleanName.take(80))
                        put("phone", normalizedPhone)
                        put("city", cleanCity)
                    },
                )
            }

            val request = Request.Builder()
                .url("${SupabaseConfig.url}/auth/v1/signup")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            SupabaseHttpClient.client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = SupabaseHttpClient.parseErrorMessage(response, raw, "Sign up failed")
                    // If rate limited or already registered, seamlessly try signing in instead!
                    if (msg.contains("rate limit", ignoreCase = true) || msg.contains("already registered", ignoreCase = true)) {
                        val fallbackSignIn = signInInternal(normalizedPhone, password)
                        if (fallbackSignIn.isSuccess) {
                            return@withContext Result.success(fallbackSignIn.getOrThrow())
                        }
                    }
                    val friendly = if (msg.contains("already registered", ignoreCase = true) || msg.contains("rate limit", ignoreCase = true)) {
                        "Account exists or rate limited. Trying login..."
                    } else {
                        msg
                    }
                    return@withContext Result.failure(IllegalStateException(friendly))
                }
                val json = JSONObject(raw)
                val accessToken = json.optString("access_token")
                if (accessToken.isBlank()) {
                    // Happens if "Confirm email" is still toggled ON in Supabase Dashboard
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Account created, but email confirmation is enabled in Supabase. Turn off 'Confirm email' under Authentication -> Providers -> Email.",
                        ),
                    )
                }
                Result.success(parseSession(json, cleanName, normalizedPhone, cleanCity))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Network error while signing up.")))
        }
    }

    suspend fun signIn(
        mobileDigits: String,
        password: String,
    ): Result<AuthSession> = withContext(Dispatchers.IO) {
        try {
            if (!SupabaseConfig.isConfigured) {
                return@withContext Result.failure(IllegalStateException(SupabaseConfig.configurationErrorMessage()))
            }
            val normalizedPhone = validateIndianMobile(mobileDigits)
                ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid 10-digit Indian mobile number."))
            if (password.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter your password."))
            }

            val payload = JSONObject().apply {
                put("email", mobileToAuthEmail(normalizedPhone))
                put("password", password)
            }

            val request = Request.Builder()
                .url("${SupabaseConfig.url}/auth/v1/token?grant_type=password")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            SupabaseHttpClient.client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = SupabaseHttpClient.parseErrorMessage(response, raw, "Invalid login credentials")
                    val friendly = if (msg.contains("invalid login", ignoreCase = true)) {
                        "Incorrect mobile number or password."
                    } else {
                        msg
                    }
                    return@withContext Result.failure(IllegalStateException(friendly))
                }
                val json = JSONObject(raw)
                Result.success(parseSession(json, "Marketplace User", normalizedPhone, "Mumbai"))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Network error while logging in.")))
        }
    }

    internal suspend fun signInInternal(
        normalizedPhone: String,
        password: String,
    ): Result<AuthSession> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("email", mobileToAuthEmail(normalizedPhone))
                put("password", password)
            }
            val request = Request.Builder()
                .url("${SupabaseConfig.url}/auth/v1/token?grant_type=password")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            SupabaseHttpClient.client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Please check your password or use Log In."))
                }
                val json = JSONObject(raw)
                Result.success(parseSession(json, "Marketplace User", normalizedPhone, "Mumbai"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshSession(current: AuthSession): Result<AuthSession> = withContext(Dispatchers.IO) {
        try {
            if (!SupabaseConfig.isConfigured) {
                return@withContext Result.failure(IllegalStateException(SupabaseConfig.configurationErrorMessage()))
            }
            val payload = JSONObject().apply {
                put("refresh_token", current.refreshToken)
            }
            val request = Request.Builder()
                .url("${SupabaseConfig.url}/auth/v1/token?grant_type=refresh_token")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            SupabaseHttpClient.client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(response, raw, "Session expired")),
                    )
                }
                val json = JSONObject(raw)
                Result.success(parseSession(json, current.displayName, current.phone, current.city))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changePassword(
        currentSession: AuthSession,
        currentPassword: String,
        newPassword: String,
    ): Result<AuthSession> = withContext(Dispatchers.IO) {
        try {
            if (!SupabaseConfig.isConfigured) {
                return@withContext Result.failure(IllegalStateException(SupabaseConfig.configurationErrorMessage()))
            }
            if (currentPassword.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter your current password."))
            }
            if (newPassword.length < 8) {
                return@withContext Result.failure(IllegalArgumentException("New password must be at least 8 characters long."))
            }
            // Re-verify current password before allowing password update
            val normalizedPhone = validateIndianMobile(currentSession.phone)
                ?: return@withContext Result.failure(IllegalStateException("Registered mobile number is invalid."))
            val verifyRes = signInInternal(normalizedPhone, currentPassword)
            if (verifyRes.isFailure) {
                return@withContext Result.failure(IllegalStateException("Current password is incorrect."))
            }
            val verifiedSession = verifyRes.getOrThrow()

            val payload = JSONObject().apply {
                put("password", newPassword)
            }
            val request = Request.Builder()
                .url("${SupabaseConfig.url}/auth/v1/user")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer ${verifiedSession.accessToken}")
                .addHeader("Content-Type", "application/json")
                .put(payload.toString().toRequestBody(jsonMedia))
                .build()

            SupabaseHttpClient.client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(response, raw, "Could not update password")),
                    )
                }
                Result.success(verifiedSession)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Network error while changing password."))
        }
    }

    suspend fun deleteAccount(accessToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!SupabaseConfig.isConfigured) {
                return@withContext Result.failure(IllegalStateException(SupabaseConfig.configurationErrorMessage()))
            }
            if (accessToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("You must be signed in to delete your account."))
            }
            val request = Request.Builder()
                .url("${SupabaseConfig.url}/rest/v1/rpc/delete_my_account")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .post("{}".toRequestBody(jsonMedia))
                .build()

            SupabaseHttpClient.client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = SupabaseHttpClient.parseErrorMessage(response, raw, "Could not delete account")
                    val friendly = if (response.code == 404 || msg.contains("delete_my_account", ignoreCase = true)) {
                        "Run the updated supabase/schema.sql in Supabase SQL Editor to enable permanent account deletion."
                    } else {
                        msg
                    }
                    return@withContext Result.failure(IllegalStateException(friendly))
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Network error while deleting account."))
        }
    }

    suspend fun signOut(accessToken: String): Unit = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured || accessToken.isBlank()) return@withContext
        try {
            val request = Request.Builder()
                .url("${SupabaseConfig.url}/auth/v1/logout")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .post("".toRequestBody(jsonMedia))
                .build()
            SupabaseHttpClient.client.newCall(request).execute().close()
        } catch (_: Exception) {
            // Local session will still be cleared safely.
        }
    }

    private fun parseSession(
        json: JSONObject,
        fallbackName: String,
        fallbackPhone: String,
        fallbackCity: String,
    ): AuthSession {
        val accessToken = json.optString("access_token")
        val refreshToken = json.optString("refresh_token")
        val expiresIn = json.optLong("expires_in", 3600L)
        val expiresAt = json.optLong("expires_at", (System.currentTimeMillis() / 1000L) + expiresIn)
        val user = json.optJSONObject("user")
        val metadata = user?.optJSONObject("user_metadata")
        val userId = user?.optString("id").orEmpty()
        val displayName = metadata?.optString("full_name")?.takeIf { it.isNotBlank() } ?: fallbackName
        val phone = metadata?.optString("phone")?.takeIf { it.isNotBlank() } ?: fallbackPhone
        val city = metadata?.optString("city")?.takeIf { it.isNotBlank() } ?: fallbackCity
        val email = user?.optString("email").orEmpty()
        val createdAt = user?.optString("created_at").orEmpty()
        val avatarUrl = metadata?.optString("avatar_url")?.takeIf { it.isNotBlank() && it != "null" }
        return AuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            displayName = displayName,
            phone = phone,
            city = city,
            expiresAtEpochSec = expiresAt,
            email = email,
            createdAt = createdAt,
            avatarUrl = avatarUrl,
        )
    }

    companion object {
        private val indianMobileRegex = Regex("^[6-9]\\d{9}$")

        fun sanitizeMobileDigits(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return if (digits.length == 12 && digits.startsWith("91")) {
                digits.substring(2)
            } else {
                digits.take(10)
            }
        }

        fun validateIndianMobile(raw: String): String? {
            val digits = sanitizeMobileDigits(raw)
            return if (indianMobileRegex.matches(digits)) digits else null
        }

        fun mobileToAuthEmail(tenDigits: String): String = "phone.91${tenDigits}@buysellindia.app"
    }
}
