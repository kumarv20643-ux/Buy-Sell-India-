package com.example.data

import com.example.model.AdminBlockedRecord
import com.example.model.AdminDashboardStats
import com.example.model.AdminReportRecord
import com.example.model.AdminUserRecord
import com.example.model.ItemCondition
import com.example.model.LocalBusinessAd
import com.example.model.MarketplaceCategory
import com.example.model.MonetizationOrderRecord
import com.example.model.Product
import com.example.model.ProductStatus
import com.example.model.Seller
import com.example.model.SubcategoryOption
import com.example.model.VerificationRequestRecord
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

/**
 * Admin-only repository backed strictly by Supabase RLS (`public.is_admin(auth.uid())`)
 * and server-verified RPCs. Non-admin users receive empty/denied responses from Supabase.
 */
class AdminRepository(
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

    suspend fun fetchDashboardStats(): Result<AdminDashboardStats> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/rpc/admin_dashboard_stats"
            val req = headers(Request.Builder().url(url).post("{}".toRequestBody(jsonMedia)), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Admin stats unavailable")),
                    )
                }
                val o = JSONObject(raw)
                Result.success(
                    AdminDashboardStats(
                        totalUsers = o.optInt("total_users"),
                        totalProducts = o.optInt("total_products"),
                        activeProducts = o.optInt("active_products"),
                        soldProducts = o.optInt("sold_products"),
                        reportedItems = o.optInt("reported_items"),
                        pendingVerifications = o.optInt("pending_verifications"),
                        pendingAds = o.optInt("pending_ads"),
                        pendingOrders = o.optInt("pending_orders"),
                    ),
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Failed to load stats.")))
        }
    }

    suspend fun fetchAllUsers(): Result<List<AdminUserRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/profiles?select=id,display_name,phone,city,role,is_banned,is_verified_seller,verification_status,membership_tier&order=created_at.desc&limit=100"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Denied")))
                }
                val arr = JSONArray(raw)
                Result.success(
                    buildList {
                        for (i in 0 until arr.length()) {
                            runCatching {
                                val o = arr.getJSONObject(i)
                                AdminUserRecord(
                                    id = o.optString("id"),
                                    displayName = o.optString("display_name", "User"),
                                    phone = o.optString("phone"),
                                    city = o.optString("city"),
                                    role = o.optString("role", "USER"),
                                    isBanned = o.optBoolean("is_banned", false),
                                    isVerifiedSeller = o.optBoolean("is_verified_seller", false),
                                    verificationStatus = o.optString("verification_status", "NONE"),
                                    membershipTier = o.optString("membership_tier", "FREE"),
                                )
                            }.getOrNull()?.let { add(it) }
                        }
                    },
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Failed to load users.")))
        }
    }

    suspend fun updateUserFlags(
        userId: String,
        isBanned: Boolean? = null,
        isVerifiedSeller: Boolean? = null,
        verificationStatus: String? = null,
        membershipTier: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                if (isBanned != null) put("is_banned", isBanned)
                if (isVerifiedSeller != null) put("is_verified_seller", isVerifiedSeller)
                if (verificationStatus != null) put("verification_status", verificationStatus)
                if (membershipTier != null) put("membership_tier", membershipTier)
            }
            val url = "${SupabaseConfig.url}/rest/v1/profiles?id=eq.${enc(userId)}"
            val req = headers(Request.Builder().url(url).patch(payload.toString().toRequestBody(jsonMedia)), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val raw = res.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Update failed")))
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Update failed.")))
        }
    }

    suspend fun fetchAllProducts(): Result<List<Product>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/products?order=created_at.desc&limit=100"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Denied")))
                }
                val arr = JSONArray(raw)
                Result.success(
                    buildList {
                        for (i in 0 until arr.length()) {
                            runCatching {
                                val o = arr.getJSONObject(i)
                                val createdMs = parseIsoTimestampMillis(o.optString("created_at"))
                                Product(
                                    id = o.optString("id"),
                                    title = o.optString("title"),
                                    priceInr = o.optLong("price_inr"),
                                    category = MarketplaceCategory.fromWire(o.optString("category_id").ifBlank { o.optString("category") }),
                                    subcategoryId = o.optString("subcategory_id"),
                                    condition = ItemCondition.fromWire(o.optString("condition")),
                                    city = o.optString("city"),
                                    locality = o.optString("locality"),
                                    postedLabel = formatRelativeTimeMillis(createdMs),
                                    postedTimestamp = createdMs,
                                    description = o.optString("description"),
                                    brand = o.optString("brand"),
                                    warrantyInfo = o.optString("warranty_info"),
                                    imageUrl = o.optString("image_url").takeIf { it.startsWith("https://") },
                                    isFeatured = o.optBoolean("featured", false),
                                    status = ProductStatus.fromWire(o.optString("status")),
                                    seller = Seller(
                                        id = o.optString("seller_id"),
                                        name = o.optString("seller_name"),
                                        city = o.optString("seller_city"),
                                    ),
                                )
                            }.getOrNull()?.let { add(it) }
                        }
                    },
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Failed to load listings.")))
        }
    }

    suspend fun moderateProduct(productId: String, status: ProductStatus? = null, featured: Boolean? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val token = mainRepository.getValidAccessToken()
                val payload = JSONObject().apply {
                    if (status != null) put("status", status.name)
                    if (featured != null) put("featured", featured)
                }
                val url = "${SupabaseConfig.url}/rest/v1/products?id=eq.${enc(productId)}"
                val req = headers(Request.Builder().url(url).patch(payload.toString().toRequestBody(jsonMedia)), token).build()
                SupabaseHttpClient.client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        val raw = res.body?.string().orEmpty()
                        return@withContext Result.failure(IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Failed")))
                    }
                    Result.success(Unit)
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Failed.")))
            }
        }

    suspend fun deleteProductAdmin(productId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/products?id=eq.${enc(productId)}"
            val req = headers(Request.Builder().url(url).delete(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext Result.failure(IllegalStateException("Delete failed"))
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Delete failed.")))
        }
    }

    suspend fun upsertSubcategory(sub: SubcategoryOption): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                put("id", sub.id.trim().lowercase().replace(Regex("[^a-z0-9_]+"), "_"))
                put("category_id", sub.categoryId)
                put("name_en", sub.nameEn.trim().take(80))
                put("name_hi", sub.nameHi.trim().ifBlank { sub.nameEn.trim() }.take(80))
                put("is_active", sub.isActive)
            }
            val url = "${SupabaseConfig.url}/rest/v1/subcategories"
            val req = headers(
                Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                token,
                prefer = "resolution=merge-duplicates",
            ).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val raw = res.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Failed")))
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Failed.")))
        }
    }

    suspend fun fetchAllAds(): Result<List<LocalBusinessAd>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/local_business_ads?order=created_at.desc&limit=100"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                Result.success(
                    buildList {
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
                    },
                )
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun updateAdStatus(adId: String, status: String): Result<Unit> =
        patchTableStatus("local_business_ads", adId, "status", status)

    suspend fun fetchAllOrders(): Result<List<MonetizationOrderRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/monetization_orders?order=created_at.desc&limit=100"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                Result.success(
                    buildList {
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
                    },
                )
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: String): Result<Unit> =
        patchTableStatus("monetization_orders", orderId, "status", status)

    suspend fun fetchAllVerifications(): Result<List<VerificationRequestRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/verification_requests?order=created_at.desc&limit=100"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                Result.success(
                    buildList {
                        for (i in 0 until arr.length()) {
                            runCatching {
                                val o = arr.getJSONObject(i)
                                VerificationRequestRecord(
                                    id = o.optString("id"),
                                    userId = o.optString("user_id"),
                                    businessName = o.optString("business_name"),
                                    documentNote = o.optString("document_note"),
                                    status = o.optString("status"),
                                    createdLabel = formatDisplayDate(o.optString("created_at")),
                                )
                            }.getOrNull()?.let { add(it) }
                        }
                    },
                )
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun resolveVerification(reqId: String, userId: String, approve: Boolean): Result<Unit> {
        val status = if (approve) "VERIFIED" else "REJECTED"
        val r1 = patchTableStatus("verification_requests", reqId, "status", status)
        if (r1.isFailure) return r1
        return updateUserFlags(userId = userId, isVerifiedSeller = approve, verificationStatus = status)
    }

    suspend fun fetchAllReports(): Result<List<AdminReportRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/problem_reports?order=created_at.desc&limit=100"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                Result.success(
                    buildList {
                        for (i in 0 until arr.length()) {
                            runCatching {
                                val o = arr.getJSONObject(i)
                                AdminReportRecord(
                                    id = o.optString("id"),
                                    userId = o.optString("user_id"),
                                    listingId = o.optString("listing_id").takeIf { it.isNotBlank() && it != "null" },
                                    category = o.optString("category"),
                                    description = o.optString("description"),
                                    status = o.optString("status"),
                                    appVersion = o.optString("app_version"),
                                    deviceInfo = o.optString("device_info"),
                                    createdLabel = formatDisplayDate(o.optString("created_at")),
                                )
                            }.getOrNull()?.let { add(it) }
                        }
                    },
                )
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun updateReportStatus(reportId: String, status: String): Result<Unit> =
        patchTableStatus("problem_reports", reportId, "status", status)

    suspend fun fetchAllBlockedUsers(): Result<List<AdminBlockedRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val url = "${SupabaseConfig.url}/rest/v1/blocked_users?order=created_at.desc&limit=100"
            val req = headers(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                Result.success(
                    buildList {
                        for (i in 0 until arr.length()) {
                            runCatching {
                                val o = arr.getJSONObject(i)
                                AdminBlockedRecord(
                                    blockerId = o.optString("blocker_id"),
                                    blockedUserId = o.optString("blocked_user_id"),
                                    blockedUserName = o.optString("blocked_user_name"),
                                    createdLabel = formatDisplayDate(o.optString("created_at")),
                                )
                            }.getOrNull()?.let { add(it) }
                        }
                    },
                )
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun upsertAppConfig(key: String, value: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().apply {
                put("key", key.trim().take(60))
                put("value", value.trim().take(500))
            }
            val url = "${SupabaseConfig.url}/rest/v1/app_config"
            val req = headers(
                Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                token,
                prefer = "resolution=merge-duplicates",
            ).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext Result.failure(IllegalStateException("Save failed"))
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Save failed.")))
        }
    }

    private suspend fun patchTableStatus(
        table: String,
        id: String,
        field: String,
        value: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = mainRepository.getValidAccessToken()
            val payload = JSONObject().put(field, value)
            val url = "${SupabaseConfig.url}/rest/v1/$table?id=eq.${enc(id)}"
            val req = headers(Request.Builder().url(url).patch(payload.toString().toRequestBody(jsonMedia)), token).build()
            SupabaseHttpClient.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val raw = res.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Update failed")))
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Update failed.")))
        }
    }
}
