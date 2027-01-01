package com.example.data

import com.example.model.AppNotification
import com.example.model.NotificationType
import com.example.model.formatRelativeTimeMillis
import com.example.model.parseIsoTimestampMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray

/**
 * Fetches broadcast marketplace notifications created automatically by the Supabase
 * `public.products` INSERT trigger (`public.notifications`).
 */
class NotificationsRepository(
    private val mainRepository: SupabaseRepository,
) {
    suspend fun fetchNotifications(limit: Int = 50): Result<List<AppNotification>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val safeLimit = limit.coerceIn(1, 100)
            val url = "${SupabaseConfig.url}/rest/v1/notifications?select=*&order=created_at.desc&limit=$safeLimit"
            val req = Request.Builder()
                .url(url)
                .get()
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Accept", "application/json")
                .build()

            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            SupabaseHttpClient.parseErrorMessage(res, raw, "Could not load notifications"),
                        ),
                    )
                }
                Result.success(parseNotificationsJson(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun parseNotificationsJson(raw: String): List<AppNotification> {
            val arr = JSONArray(raw)
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    if (id.isEmpty() || title.isEmpty()) continue
                    val createdMs = parseIsoTimestampMillis(obj.optString("created_at"))
                    val price = if (obj.has("price_inr") && !obj.isNull("price_inr")) {
                        obj.optLong("price_inr").takeIf { it > 0L }
                    } else {
                        null
                    }
                    val imageUrl = obj.optString("image_url").takeIf { it.startsWith("https://") }
                    val productId = obj.optString("product_id").takeIf { it.isNotBlank() && it != "null" }
                    val actorId = obj.optString("actor_id").takeIf { it.isNotBlank() && it != "null" }
                    add(
                        AppNotification(
                            id = id,
                            productId = productId,
                            actorId = actorId,
                            type = NotificationType.fromWire(obj.optString("type")),
                            title = title,
                            body = obj.optString("body").trim(),
                            city = obj.optString("city").trim(),
                            priceInr = price,
                            imageUrl = imageUrl,
                            createdTimestamp = createdMs,
                            timeLabel = formatRelativeTimeMillis(createdMs),
                        ),
                    )
                }
            }
        }
    }
}
