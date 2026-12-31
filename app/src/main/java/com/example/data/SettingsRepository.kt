package com.example.data

import android.content.Context
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import com.example.model.AppLanguage
import com.example.model.AppUpdateInfo
import com.example.model.BlockedUser
import com.example.model.PreferredContact
import com.example.model.ProblemReportCategory
import com.example.model.ProblemReportRecord
import com.example.model.SearchHistoryItem
import com.example.model.SupportConfig
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.formatDisplayDate
import com.example.model.formatRelativeTimeMillis
import com.example.model.parseIsoTimestampMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID

/**
 * Handles Supabase backend operations for all Settings sections:
 * user_settings, blocked_users, search_history, recently_viewed,
 * problem_reports, support-attachments, avatar uploads, and admin app_config.
 */
class SettingsRepository(
    private val mainRepository: SupabaseRepository,
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val jpegMedia = "image/jpeg".toMediaType()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun headers(builder: Request.Builder, token: String, prefer: String? = null): Request.Builder {
        builder
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Accept", "application/json")
        if (prefer != null) builder.addHeader("Prefer", prefer)
        return builder
    }

    // --- User Settings ---

    suspend fun fetchUserSettings(): Result<UserSettings?> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val uid = enc(mainRepository.currentUserId)
            val url = "${SupabaseConfig.url}/rest/v1/user_settings?user_id=eq.$uid&select=*"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not load settings")),
                    )
                }
                val arr = JSONArray(raw)
                if (arr.length() == 0) return@withContext Result.success(null)
                val obj = arr.getJSONObject(0)
                Result.success(
                    UserSettings(
                        language = AppLanguage.fromCode(obj.optString("language_code", "en")),
                        themeMode = ThemeMode.fromWire(obj.optString("theme_mode", "SYSTEM")),
                        notificationsEnabled = obj.optBoolean("notif_enabled", true),
                        notifChat = obj.optBoolean("notif_chat", true),
                        notifInquiry = obj.optBoolean("notif_inquiry", true),
                        notifProductUpdates = obj.optBoolean("notif_product_updates", true),
                        notifSavedUpdates = obj.optBoolean("notif_saved_updates", true),
                        notifAccount = obj.optBoolean("notif_account", true),
                        locationState = obj.optString("location_state", ""),
                        locationDistrict = obj.optString("location_district", ""),
                        locationCityVillage = obj.optString("location_city_village", ""),
                        nearbyRadiusKm = obj.optInt("nearby_radius_km", 10),
                        locationPermissionPref = obj.optBoolean("location_permission_pref", false),
                        showPhoneNumber = obj.optBoolean("show_phone_number", true),
                        allowCalls = obj.optBoolean("allow_calls", true),
                        allowWhatsapp = obj.optBoolean("allow_whatsapp", true),
                        preferredContact = PreferredContact.fromWire(obj.optString("preferred_contact", "CHAT")),
                    ),
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveUserSettings(s: UserSettings): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                put("user_id", mainRepository.currentUserId)
                put("language_code", s.language.code)
                put("theme_mode", s.themeMode.name)
                put("notif_enabled", s.notificationsEnabled)
                put("notif_chat", s.notifChat)
                put("notif_inquiry", s.notifInquiry)
                put("notif_product_updates", s.notifProductUpdates)
                put("notif_saved_updates", s.notifSavedUpdates)
                put("notif_account", s.notifAccount)
                put("location_state", s.locationState.trim().take(60))
                put("location_district", s.locationDistrict.trim().take(60))
                put("location_city_village", s.locationCityVillage.trim().take(80))
                put("nearby_radius_km", if (s.nearbyRadiusKm in listOf(0, 5, 10, 25, 100)) s.nearbyRadiusKm else 10)
                put("location_permission_pref", s.locationPermissionPref)
                put("show_phone_number", s.showPhoneNumber)
                put("allow_calls", s.allowCalls)
                put("allow_whatsapp", s.allowWhatsapp)
                put("preferred_contact", s.preferredContact.name)
            }
            val url = "${SupabaseConfig.url}/rest/v1/user_settings"
            val req = headers(
                Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                token,
                prefer = "resolution=merge-duplicates",
            ).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not sync settings")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Avatar Upload ---

    suspend fun uploadAvatar(context: Context, imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bytes = mainRepository.compressImageUriResult(context, imageUri, maxDimPx = 640, quality = 82)
                .getOrElse { err ->
                    return@withContext Result.failure(
                        IllegalStateException(err.localizedMessage ?: "Could not read selected photo."),
                    )
                }
            val token = mainRepository.getValidAccessToken()
            val objectPath = "${mainRepository.currentUserId}/avatar_${System.currentTimeMillis()}.jpg"
            val uploadUrl = "${SupabaseConfig.url}/storage/v1/object/product-photos/$objectPath"
            val req = Request.Builder()
                .url(uploadUrl)
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("x-upsert", "true")
                .post(bytes.toRequestBody(jpegMedia))
                .build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Avatar upload failed")),
                    )
                }
                val publicUrl = "${SupabaseConfig.url}/storage/v1/object/public/product-photos/$objectPath"
                Result.success(publicUrl)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to upload profile photo."))
        }
    }

    // --- Blocked Users ---

    suspend fun fetchBlockedUsers(): Result<List<BlockedUser>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val uid = enc(mainRepository.currentUserId)
            val url = "${SupabaseConfig.url}/rest/v1/blocked_users?blocker_id=eq.$uid&order=created_at.desc"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not load blocked users")),
                    )
                }
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val createdIso = obj.optString("created_at")
                        add(
                            BlockedUser(
                                userId = obj.optString("blocked_user_id"),
                                name = obj.optString("blocked_user_name").ifBlank { "User" },
                                blockedAtLabel = formatDisplayDate(createdIso),
                                createdTimestamp = parseIsoTimestampMillis(createdIso),
                            ),
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUserId: String, targetName: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(targetUserId.isNotBlank() && targetUserId != mainRepository.currentUserId) {
                "Cannot block this user."
            }
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                put("blocker_id", mainRepository.currentUserId)
                put("blocked_user_id", targetUserId)
                put("blocked_user_name", targetName.trim().ifBlank { "User" }.take(80))
            }
            val url = "${SupabaseConfig.url}/rest/v1/blocked_users"
            val req = headers(
                Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                token,
                prefer = "resolution=ignore-duplicates",
            ).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not block user")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUserId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url =
                "${SupabaseConfig.url}/rest/v1/blocked_users?blocker_id=eq.${enc(mainRepository.currentUserId)}&blocked_user_id=eq.${enc(targetUserId)}"
            val req = headers(Request.Builder().url(url).delete(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not unblock user")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Search History ---

    suspend fun fetchSearchHistory(): Result<List<SearchHistoryItem>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url =
                "${SupabaseConfig.url}/rest/v1/search_history?user_id=eq.${enc(mainRepository.currentUserId)}&order=created_at.desc&limit=30"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not load search history")),
                    )
                }
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            SearchHistoryItem(
                                id = obj.optString("id"),
                                query = obj.optString("query"),
                                createdTimestamp = parseIsoTimestampMillis(obj.optString("created_at")),
                            ),
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addSearchQuery(query: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim().take(100)
            if (trimmed.isEmpty()) return@withContext Result.success(Unit)
            val token = mainRepository.getValidAccessToken()
            // Remove older duplicate first to keep history tidy
            val delUrl =
                "${SupabaseConfig.url}/rest/v1/search_history?user_id=eq.${enc(mainRepository.currentUserId)}&query=eq.${enc(trimmed)}"
            headers(Request.Builder().url(delUrl).delete(), token).build().let {
                SupabaseHttpClient.client.newCall(it).execute().close()
            }
            val payload = JSONObject().apply {
                put("user_id", mainRepository.currentUserId)
                put("query", trimmed)
            }
            val url = "${SupabaseConfig.url}/rest/v1/search_history"
            val req = headers(Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val raw = res.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not save search")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSearchQuery(query: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url =
                "${SupabaseConfig.url}/rest/v1/search_history?user_id=eq.${enc(mainRepository.currentUserId)}&query=eq.${enc(query)}"
            val req = headers(Request.Builder().url(url).delete(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val raw = res.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not delete search item")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAllSearchHistory(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/search_history?user_id=eq.${enc(mainRepository.currentUserId)}"
            val req = headers(Request.Builder().url(url).delete(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val raw = res.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not clear history")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Recently Viewed ---

    suspend fun fetchRecentlyViewedIds(): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url =
                "${SupabaseConfig.url}/rest/v1/recently_viewed?user_id=eq.${enc(mainRepository.currentUserId)}&select=product_id&order=viewed_at.desc&limit=40"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not load recently viewed")),
                    )
                }
                val arr = JSONArray(raw)
                val ids = buildList {
                    for (i in 0 until arr.length()) {
                        val id = arr.getJSONObject(i).optString("product_id")
                        if (id.isNotBlank()) add(id)
                    }
                }
                Result.success(ids)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordRecentlyViewed(productId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                put("user_id", mainRepository.currentUserId)
                put("product_id", productId)
                put("viewed_at", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.format(java.util.Date()))
            }
            val url = "${SupabaseConfig.url}/rest/v1/recently_viewed"
            val req = headers(
                Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                token,
                prefer = "resolution=merge-duplicates",
            ).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val raw = res.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not track view")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Problem Reports ---

    suspend fun uploadSupportScreenshot(context: Context, imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bytes = mainRepository.compressImageUri(context, imageUri, maxDimPx = 1280, quality = 78)
                ?: return@withContext Result.failure(IllegalStateException("Could not read screenshot."))
            val token = mainRepository.getValidAccessToken()
            val objectPath = "${mainRepository.currentUserId}/${UUID.randomUUID()}.jpg"
            val uploadUrl = "${SupabaseConfig.url}/storage/v1/object/support-attachments/$objectPath"
            val req = Request.Builder()
                .url(uploadUrl)
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("x-upsert", "true")
                .post(bytes.toRequestBody(jpegMedia))
                .build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Screenshot upload failed")),
                    )
                }
                // Private bucket object reference URL (accessible to owner/admin via signed URL)
                Result.success("${SupabaseConfig.url}/storage/v1/object/authenticated/support-attachments/$objectPath")
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to upload screenshot."))
        }
    }

    suspend fun submitProblemReport(
        category: ProblemReportCategory,
        description: String,
        screenshotUrl: String?,
        listingId: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanDesc = description.trim()
            require(cleanDesc.length in 10..2000) { "Description must be 10-2000 characters." }
            val token = mainRepository.getValidAccessToken()
            val deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE}".take(120)
            val appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})".take(40)
            val payload = JSONObject().apply {
                put("user_id", mainRepository.currentUserId)
                put("category", category.name)
                put("description", cleanDesc)
                if (!screenshotUrl.isNullOrBlank() && screenshotUrl.startsWith("https://")) {
                    put("screenshot_url", screenshotUrl)
                }
                if (!listingId.isNullOrBlank()) {
                    put("listing_id", listingId)
                }
                put("app_version", appVersion)
                put("device_info", deviceInfo)
                put("status", "OPEN")
            }
            val url = "${SupabaseConfig.url}/rest/v1/problem_reports"
            val req = headers(Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not submit report")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Could not submit report.")))
        }
    }

    suspend fun fetchMyProblemReports(): Result<List<ProblemReportRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url =
                "${SupabaseConfig.url}/rest/v1/problem_reports?user_id=eq.${enc(mainRepository.currentUserId)}&order=created_at.desc&limit=20"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not load reports")),
                    )
                }
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val ms = parseIsoTimestampMillis(obj.optString("created_at"))
                        add(
                            ProblemReportRecord(
                                id = obj.optString("id"),
                                category = ProblemReportCategory.fromWire(obj.optString("category")),
                                description = obj.optString("description"),
                                status = obj.optString("status", "OPEN"),
                                createdTimestamp = ms,
                                createdLabel = formatRelativeTimeMillis(ms),
                            ),
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Admin-Configured Support Contact & Real App Update Check ---

    suspend fun fetchAppConfigMap(): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/app_config?select=key,value"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "App config unavailable")),
                    )
                }
                val arr = JSONArray(raw)
                val map = mutableMapOf<String, String>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val k = obj.optString("key")
                    val v = obj.optString("value").trim()
                    if (k.isNotBlank() && v.isNotBlank()) {
                        map[k] = v
                    }
                }
                Result.success(map)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSupportConfig(): Result<SupportConfig> {
        return fetchAppConfigMap().map { map ->
            SupportConfig(
                email = map["support_email"]?.takeIf { it.contains("@") },
                phone = map["support_phone"]?.takeIf { it.isNotBlank() },
                hours = map["support_hours"]?.takeIf { it.isNotBlank() },
            )
        }
    }

    suspend fun fetchAppUpdateInfo(): Result<AppUpdateInfo> {
        return fetchAppConfigMap().map { map ->
            AppUpdateInfo(
                latestVersionName = map["latest_version_name"]?.takeIf { it.isNotBlank() },
                latestVersionCode = map["latest_version_code"]?.toIntOrNull(),
                updateUrl = map["update_url"]?.takeIf { it.startsWith("https://") },
            )
        }
    }
}
