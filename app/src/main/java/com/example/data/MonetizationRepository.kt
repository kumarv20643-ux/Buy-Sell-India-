package com.example.data

import com.example.model.FeaturedPlan
import com.example.model.LocalBusinessAd
import com.example.model.MembershipPlan
import com.example.model.MonetizationOrderRecord
import com.example.model.VerificationRequestRecord
import com.example.model.formatDisplayDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Handles monetization intents (Featured Boost, Premium Membership, Verified Seller request,
 * Local Business Ad submission) cleanly in Supabase.
 *
 * SECURITY RULE: Never marks an order as PAID from the Android client. All orders are saved
 * with status = 'PENDING_GATEWAY' until verified by a real server-side payment webhook.
 */
class MonetizationRepository(
    private val mainRepository: SupabaseRepository,
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun headers(builder: Request.Builder, token: String, prefer: String? = null): Request.Builder {
        builder
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Accept", "application/json")
        if (prefer != null) builder.addHeader("Prefer", prefer)
        return builder
    }

    suspend fun createFeaturedOrder(listingId: String, plan: FeaturedPlan): Result<Unit> =
        createPendingOrder(
            orderType = "FEATURED",
            planCode = plan.code,
            amountInr = plan.priceInr,
            listingId = listingId,
            notes = "${plan.durationDays}-day featured listing request",
        )

    suspend fun createMembershipOrder(plan: MembershipPlan): Result<Unit> =
        createPendingOrder(
            orderType = "MEMBERSHIP",
            planCode = plan.code,
            amountInr = plan.priceInr,
            listingId = null,
            notes = "${plan.durationMonths}-month premium seller membership request",
        )

    private suspend fun createPendingOrder(
        orderType: String,
        planCode: String,
        amountInr: Int,
        listingId: String?,
        notes: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                put("user_id", mainRepository.currentUserId)
                if (!listingId.isNullOrBlank()) put("listing_id", listingId)
                put("order_type", orderType)
                put("plan_code", planCode)
                put("amount_inr", amountInr)
                put("status", "PENDING_GATEWAY")
                put("gateway_ref", "")
                put("notes", notes.take(300))
            }
            val url = "${SupabaseConfig.url}/rest/v1/monetization_orders"
            val req = headers(Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not save order request")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Network error.")))
        }
    }

    suspend fun fetchMyOrders(): Result<List<MonetizationOrderRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url =
                "${SupabaseConfig.url}/rest/v1/monetization_orders?user_id=eq.${enc(mainRepository.currentUserId)}&order=created_at.desc&limit=30"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        runCatching {
                            val o = arr.getJSONObject(i)
                            MonetizationOrderRecord(
                                id = o.optString("id"),
                                userId = o.optString("user_id"),
                                listingId = o.optString("listing_id").takeIf { it.isNotBlank() && it != "null" },
                                orderType = o.optString("order_type"),
                                planCode = o.optString("plan_code"),
                                amountInr = o.optInt("amount_inr"),
                                status = o.optString("status"),
                                gatewayRef = o.optString("gateway_ref"),
                                notes = o.optString("notes"),
                                createdLabel = formatDisplayDate(o.optString("created_at")),
                            )
                        }.getOrNull()?.let { add(it) }
                    }
                }
                Result.success(list)
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun submitVerificationRequest(
        businessName: String,
        documentNote: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanNote = documentNote.trim()
            require(cleanNote.length >= 10) { "Add verification details (at least 10 characters)." }
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                put("user_id", mainRepository.currentUserId)
                put("business_name", businessName.trim().take(100))
                put("document_note", cleanNote.take(400))
                put("status", "PENDING")
            }
            val url = "${SupabaseConfig.url}/rest/v1/verification_requests"
            val req = headers(Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not submit verification")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Network error.")))
        }
    }

    suspend fun submitLocalBusinessAd(
        businessName: String,
        headline: String,
        description: String,
        city: String,
        contactPhone: String,
        targetUrl: String,
        placement: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanBiz = businessName.trim()
            val cleanHeadline = headline.trim()
            require(cleanBiz.length >= 2) { "Enter business name." }
            require(cleanHeadline.length >= 4) { "Enter ad headline (4+ characters)." }
            val cleanUrl = targetUrl.trim().takeIf { it.isNotBlank() }
            if (cleanUrl != null) {
                require(SupabaseHttpClient.isValidHttpsUrl(cleanUrl)) { "Target URL must start with https://" }
            }
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                put("owner_id", mainRepository.currentUserId)
                put("business_name", cleanBiz.take(100))
                put("headline", cleanHeadline.take(120))
                put("description", description.trim().take(400))
                put("city", city.trim().ifBlank { "All India" }.take(60))
                put("contact_phone", contactPhone.filter { it.isDigit() || it == '+' }.take(20))
                if (cleanUrl != null) put("target_url", cleanUrl)
                put("placement", if (placement == "SEARCH_FEED") "SEARCH_FEED" else "HOME_FEED")
                put("status", "PENDING")
            }
            val url = "${SupabaseConfig.url}/rest/v1/local_business_ads"
            val req = headers(Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not submit ad")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Network error.")))
        }
    }

    suspend fun fetchMyVerificationRequests(): Result<List<VerificationRequestRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url =
                "${SupabaseConfig.url}/rest/v1/verification_requests?user_id=eq.${enc(mainRepository.currentUserId)}&order=created_at.desc&limit=10"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        runCatching {
                            val o = arr.getJSONObject(i)
                            VerificationRequestRecord(
                                id = o.optString("id"),
                                userId = o.optString("user_id"),
                                businessName = o.optString("business_name"),
                                documentNote = o.optString("document_note"),
                                status = o.optString("status", "PENDING"),
                                createdLabel = formatDisplayDate(o.optString("created_at")),
                            )
                        }.getOrNull()?.let { add(it) }
                    }
                }
                Result.success(list)
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun fetchMyLocalAds(): Result<List<LocalBusinessAd>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url =
                "${SupabaseConfig.url}/rest/v1/local_business_ads?owner_id=eq.${enc(mainRepository.currentUserId)}&order=created_at.desc&limit=20"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        runCatching {
                            val o = arr.getJSONObject(i)
                            LocalBusinessAd(
                                id = o.optString("id"),
                                businessName = o.optString("business_name"),
                                headline = o.optString("headline"),
                                description = o.optString("description"),
                                city = o.optString("city"),
                                contactPhone = o.optString("contact_phone"),
                                targetUrl = o.optString("target_url").takeIf { it.startsWith("https://") },
                                placement = o.optString("placement"),
                                status = o.optString("status"),
                                createdLabel = formatDisplayDate(o.optString("created_at")),
                            )
                        }.getOrNull()?.let { add(it) }
                    }
                }
                Result.success(list)
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }
}
