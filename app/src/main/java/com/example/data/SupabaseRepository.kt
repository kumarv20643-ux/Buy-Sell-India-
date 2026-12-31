package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.AuthSession
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.ItemCondition
import com.example.model.LocalBusinessAd
import com.example.model.MarketplaceCategory
import com.example.model.OfferRecord
import com.example.model.OfferStatus
import com.example.model.OfferType
import com.example.model.Product
import com.example.model.Seller
import com.example.model.SubcategoryOption
import com.example.model.UserLocation
import com.example.model.UserProfile
import com.example.model.formatChatTimeMillis
import com.example.model.formatRelativeTimeMillis
import com.example.model.parseIsoTimestampMillis
import com.example.util.ProhibitedContentFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.UUID

class SupabaseRepository(
    private val authClient: SupabaseAuthClient,
    private val sessionStore: SecureSessionStore,
    initialSession: AuthSession,
) {
    @Volatile
    private var session: AuthSession = initialSession

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val jpegMedia = "image/jpeg".toMediaType()

    val currentUserId: String
        get() = session.userId

    val currentSession: AuthSession
        get() = session

    suspend fun updateSession(updated: AuthSession) {
        session = updated
        sessionStore.save(updated)
    }

    internal suspend fun getValidAccessToken(): String = validToken()

    private suspend fun validToken(): String {
        if (session.isExpiredOrNearExpiry) {
            val refreshed = authClient.refreshSession(session)
            refreshed.getOrNull()?.let { updated ->
                session = updated
                sessionStore.save(updated)
            }
        }
        return session.accessToken
    }

    private fun baseHeaders(requestBuilder: Request.Builder, token: String, prefer: String? = null): Request.Builder {
        requestBuilder
            .addHeader("apikey", SupabaseConfig.anonKey)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Accept", "application/json")
        if (prefer != null) {
            requestBuilder.addHeader("Prefer", prefer)
        }
        return requestBuilder
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    // --- Profile ---

    suspend fun fetchProfile(): Result<UserProfile> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/profiles?id=eq.${enc(session.userId)}&select=*"
            val request = baseHeaders(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Failed to load profile")),
                    )
                }
                val arr = JSONArray(raw)
                if (arr.length() == 0) {
                    return@withContext Result.success(
                        UserProfile(
                            userId = session.userId,
                            name = session.displayName,
                            phone = session.phone,
                            city = session.city,
                            email = session.email,
                            createdAt = session.createdAt,
                            avatarUrl = session.avatarUrl,
                            isVerified = true,
                        ),
                    )
                }
                val obj = arr.getJSONObject(0)
                Result.success(
                    UserProfile(
                        userId = obj.optString("id", session.userId),
                        name = obj.optString("display_name", session.displayName),
                        phone = obj.optString("phone", session.phone),
                        city = obj.optString("city", session.city),
                        state = obj.optString("state", ""),
                        district = obj.optString("district", ""),
                        village = obj.optString("village", ""),
                        email = session.email,
                        createdAt = obj.optString("created_at").ifBlank { session.createdAt },
                        avatarUrl = obj.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" } ?: session.avatarUrl,
                        isVerified = true,
                        role = obj.optString("role", "USER").ifBlank { "USER" },
                        isBanned = obj.optBoolean("is_banned", false),
                        isVerifiedSeller = obj.optBoolean("is_verified_seller", false),
                        verificationStatus = obj.optString("verification_status", "NONE").ifBlank { "NONE" },
                        membershipTier = obj.optString("membership_tier", "FREE").ifBlank { "FREE" },
                        membershipExpiresAt = obj.optString("membership_expires_at").takeIf { it.isNotBlank() && it != "null" },
                    ),
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Failed to load profile")))
        }
    }

    suspend fun updateProfile(
        displayName: String,
        phone: String,
        city: String,
        state: String = "",
        district: String = "",
        village: String = "",
        avatarUrl: String? = null,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val safeName = displayName.trim()
                val safeCity = city.trim()
                val safePhone = SupabaseAuthClient.validateIndianMobile(phone)
                    ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid 10-digit Indian mobile number."))
                require(safeName.length in 2..80) { "Enter a valid name (2-80 characters)." }
                require(safeCity.length in 1..40) { "Choose a valid city." }

                val token = validToken()
                val payload = JSONObject().apply {
                    put("id", session.userId)
                    put("display_name", safeName)
                    put("phone", safePhone)
                    put("city", safeCity)
                    if (state.isNotBlank()) put("state", state.trim().take(60))
                    if (district.isNotBlank()) put("district", district.trim().take(60))
                    if (village.isNotBlank()) put("village", village.trim().take(80))
                    if (!avatarUrl.isNullOrBlank() && avatarUrl.startsWith("https://")) put("avatar_url", avatarUrl)
                }
                val url = "${SupabaseConfig.url}/rest/v1/profiles"
                val request = baseHeaders(
                    Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                    token,
                    prefer = "resolution=merge-duplicates",
                ).build()

                SupabaseHttpClient.client.newCall(request).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not update profile")),
                        )
                    }
                    session = session.copy(
                        displayName = safeName,
                        phone = safePhone,
                        city = safeCity,
                        avatarUrl = avatarUrl ?: session.avatarUrl,
                    )
                    sessionStore.save(session)
                    Result.success(Unit)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // --- Listings ---

    suspend fun fetchActiveListings(): Result<List<Product>> =
        fetchListingsQuery("status=eq.ACTIVE&order=created_at.desc&limit=100")

    suspend fun fetchMyListings(): Result<List<Product>> =
        fetchListingsQuery("seller_id=eq.${enc(session.userId)}&order=created_at.desc&limit=100")

    private suspend fun fetchListingsQuery(query: String): Result<List<Product>> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/products?$query"
            val request = baseHeaders(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Failed to load listings")),
                    )
                }
                val arr = JSONArray(raw)
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        runCatching { arr.getJSONObject(i).toProduct(session.userId) }
                            .getOrNull()
                            ?.let { add(it) }
                    }
                }
                Result.success(items)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Failed to load listings")))
        }
    }

    suspend fun fetchDynamicSubcategories(): Result<List<SubcategoryOption>> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/subcategories?order=sort_order.asc"
            val request = baseHeaders(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) return@withContext Result.success(emptyList())
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        runCatching {
                            val o = arr.getJSONObject(i)
                            SubcategoryOption(
                                id = o.optString("id"),
                                categoryId = o.optString("category_id"),
                                nameEn = o.optString("name_en"),
                                nameHi = o.optString("name_hi"),
                                isActive = o.optBoolean("is_active", true),
                            )
                        }.getOrNull()?.takeIf { it.id.isNotBlank() && it.nameEn.isNotBlank() }?.let { add(it) }
                    }
                }
                Result.success(list)
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun fetchActiveLocalAds(): Result<List<LocalBusinessAd>> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/local_business_ads?status=eq.ACTIVE&order=created_at.desc&limit=10"
            val request = baseHeaders(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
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
                                city = o.optString("city", "All India"),
                                contactPhone = o.optString("contact_phone"),
                                targetUrl = o.optString("target_url").takeIf { it.startsWith("https://") },
                                placement = o.optString("placement", "HOME_FEED"),
                                status = o.optString("status", "ACTIVE"),
                            )
                        }.getOrNull()?.takeIf { it.id.isNotBlank() }?.let { add(it) }
                    }
                }
                Result.success(list)
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun uploadProductPhoto(context: Context, imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val compressedBytes = compressImageUri(context, imageUri)
                ?: return@withContext Result.failure(IllegalStateException("Could not read selected photo."))
            val token = validToken()
            val objectPath = "${session.userId}/${UUID.randomUUID()}.jpg"
            val uploadUrl = "${SupabaseConfig.url}/storage/v1/object/product-photos/$objectPath"
            val request = Request.Builder()
                .url(uploadUrl)
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("x-upsert", "true")
                .post(compressedBytes.toRequestBody(jpegMedia))
                .build()

            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Photo upload failed")),
                    )
                }
                val publicUrl = "${SupabaseConfig.url}/storage/v1/object/public/product-photos/$objectPath"
                Result.success(publicUrl)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to upload product photo."))
        }
    }

    suspend fun createListing(
        sellerName: String,
        sellerCity: String,
        sellerPhone: String?,
        allowCalls: Boolean,
        allowWhatsapp: Boolean = true,
        showPhone: Boolean = true,
        sellerAvatarUrl: String? = null,
        title: String,
        brand: String,
        model: String = "",
        category: MarketplaceCategory,
        subcategoryId: String = "",
        condition: ItemCondition,
        priceInr: Long,
        city: String,
        locality: String,
        state: String = "",
        district: String = "",
        village: String = "",
        pinCode: String = "",
        fullAddress: String = "",
        location: UserLocation?,
        description: String,
        warrantyInfo: String,
        imageUrl: String?,
        negotiable: Boolean,
        featured: Boolean,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val trimmedTitle = title.trim()
            val trimmedDesc = description.trim()
            require(category != MarketplaceCategory.ALL) { "Choose a product category." }
            require(trimmedTitle.length in 3..100) { "Title must be 3-100 characters." }
            require(priceInr in 1..100_000_000L) { "Enter a valid price in ₹." }
            require(trimmedDesc.length in 10..2000) { "Description must be 10-2000 characters." }
            require(ProhibitedContentFilter.isAllowed(trimmedTitle, trimmedDesc, brand, model)) {
                "This listing appears to contain prohibited or restricted items."
            }

            val needsPhone = allowCalls || allowWhatsapp || showPhone
            val sanitizedPhone = if (needsPhone && !sellerPhone.isNullOrBlank()) {
                SupabaseAuthClient.validateIndianMobile(sellerPhone)
            } else {
                null
            }

            val cleanPin = pinCode.filter { it.isDigit() }.take(6)
            val payload = JSONObject().apply {
                put("seller_id", session.userId)
                put("seller_name", sellerName.trim().ifBlank { "Marketplace Seller" }.take(80))
                put("seller_city", sellerCity.trim().ifBlank { city }.take(40))
                if (sanitizedPhone != null) put("seller_phone", sanitizedPhone) else put("seller_phone", JSONObject.NULL)
                put("allow_calls", allowCalls && sanitizedPhone != null)
                put("allow_whatsapp", allowWhatsapp && sanitizedPhone != null)
                put("show_phone", showPhone && sanitizedPhone != null)
                if (!sellerAvatarUrl.isNullOrBlank() && sellerAvatarUrl.startsWith("https://")) {
                    put("seller_avatar_url", sellerAvatarUrl)
                }
                put("title", trimmedTitle)
                put("brand", brand.trim().take(60))
                put("model", model.trim().take(80))
                put("category", category.name)
                put("category_id", category.id)
                put("subcategory_id", subcategoryId.trim().take(80))
                put("condition", condition.name)
                put("price_inr", priceInr)
                put("city", city.trim().take(40))
                put("locality", locality.trim().take(80))
                put("state", state.trim().take(60))
                put("district", district.trim().take(60))
                put("village", village.trim().take(80))
                put("pin_code", cleanPin)
                put("full_address", fullAddress.trim().take(240))
                if (location != null) {
                    put("latitude", location.latitude)
                    put("longitude", location.longitude)
                }
                put("description", trimmedDesc)
                if (warrantyInfo.isNotBlank()) put("warranty_info", warrantyInfo.trim().take(120))
                if (!imageUrl.isNullOrBlank() && imageUrl.startsWith("https://")) put("image_url", imageUrl)
                put("negotiable", negotiable)
                // Normal uploads are free and never self-featured; featured status requires verified plan/admin
                put("featured", false)
                put("status", "ACTIVE")
            }

            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/products"
            val request = baseHeaders(
                Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                token,
                prefer = "return=representation",
            ).build()

            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not publish listing")),
                    )
                }
                val arr = JSONArray(raw)
                val newId = if (arr.length() > 0) arr.getJSONObject(0).optString("id") else ""
                Result.success(newId)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Could not publish listing.")))
        }
    }

    suspend fun updateListing(
        listingId: String,
        sellerName: String,
        sellerPhone: String?,
        allowCalls: Boolean,
        allowWhatsapp: Boolean,
        showPhone: Boolean,
        title: String,
        brand: String,
        model: String,
        category: MarketplaceCategory,
        subcategoryId: String,
        condition: ItemCondition,
        priceInr: Long,
        city: String,
        locality: String,
        state: String,
        district: String,
        village: String,
        pinCode: String,
        fullAddress: String,
        location: UserLocation?,
        description: String,
        warrantyInfo: String,
        imageUrl: String?,
        negotiable: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val trimmedTitle = title.trim()
            val trimmedDesc = description.trim()
            require(category != MarketplaceCategory.ALL) { "Choose a product category." }
            require(trimmedTitle.length in 3..100) { "Title must be 3-100 characters." }
            require(priceInr in 1..100_000_000L) { "Enter a valid price in ₹." }
            require(trimmedDesc.length in 10..2000) { "Description must be 10-2000 characters." }
            require(ProhibitedContentFilter.isAllowed(trimmedTitle, trimmedDesc, brand, model)) {
                "This listing appears to contain prohibited or restricted items."
            }

            val needsPhone = allowCalls || allowWhatsapp || showPhone
            val sanitizedPhone = if (needsPhone && !sellerPhone.isNullOrBlank()) {
                SupabaseAuthClient.validateIndianMobile(sellerPhone)
            } else {
                null
            }
            val payload = JSONObject().apply {
                put("seller_name", sellerName.trim().ifBlank { "Marketplace Seller" }.take(80))
                if (sanitizedPhone != null) put("seller_phone", sanitizedPhone) else put("seller_phone", JSONObject.NULL)
                put("allow_calls", allowCalls && sanitizedPhone != null)
                put("allow_whatsapp", allowWhatsapp && sanitizedPhone != null)
                put("show_phone", showPhone && sanitizedPhone != null)
                put("title", trimmedTitle)
                put("brand", brand.trim().take(60))
                put("model", model.trim().take(80))
                put("category", category.name)
                put("category_id", category.id)
                put("subcategory_id", subcategoryId.trim().take(80))
                put("condition", condition.name)
                put("price_inr", priceInr)
                put("city", city.trim().take(40))
                put("locality", locality.trim().take(80))
                put("state", state.trim().take(60))
                put("district", district.trim().take(60))
                put("village", village.trim().take(80))
                put("pin_code", pinCode.filter { it.isDigit() }.take(6))
                put("full_address", fullAddress.trim().take(240))
                if (location != null) {
                    put("latitude", location.latitude)
                    put("longitude", location.longitude)
                }
                put("description", trimmedDesc)
                if (warrantyInfo.isNotBlank()) put("warranty_info", warrantyInfo.trim().take(120))
                if (!imageUrl.isNullOrBlank() && imageUrl.startsWith("https://")) put("image_url", imageUrl)
                put("negotiable", negotiable)
            }

            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/products?id=eq.${enc(listingId)}&seller_id=eq.${enc(session.userId)}"
            val request = baseHeaders(
                Request.Builder().url(url).patch(payload.toString().toRequestBody(jsonMedia)),
                token,
            ).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not update listing")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SupabaseHttpClient.friendlyNetworkError(e, "Could not update listing.")))
        }
    }

    suspend fun updateListingStatus(listingId: String, sold: Boolean): Result<Unit> =
        updateListingState(
            listingId = listingId,
            status = if (sold) com.example.model.ProductStatus.SOLD else com.example.model.ProductStatus.ACTIVE,
        )

    suspend fun updateListingState(listingId: String, status: com.example.model.ProductStatus): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val token = validToken()
                val url = "${SupabaseConfig.url}/rest/v1/products?id=eq.${enc(listingId)}&seller_id=eq.${enc(session.userId)}"
                val payload = JSONObject().put("status", status.name)
                val request = baseHeaders(
                    Request.Builder().url(url).patch(payload.toString().toRequestBody(jsonMedia)),
                    token,
                ).build()

                SupabaseHttpClient.client.newCall(request).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not update listing")),
                        )
                    }
                    Result.success(Unit)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun deleteListing(listingId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/products?id=eq.${enc(listingId)}&seller_id=eq.${enc(session.userId)}"
            val request = baseHeaders(Request.Builder().url(url).delete(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not delete listing")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Saved Products (Wishlist) ---

    suspend fun fetchSavedIds(): Result<Set<String>> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/saved_products?user_id=eq.${enc(session.userId)}&select=product_id"
            val request = baseHeaders(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Failed to load saved items")),
                    )
                }
                val arr = JSONArray(raw)
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    set.add(arr.getJSONObject(i).optString("product_id"))
                }
                Result.success(set)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleSaved(productId: String, currentlySaved: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val request = if (currentlySaved) {
                val url = "${SupabaseConfig.url}/rest/v1/saved_products?user_id=eq.${enc(session.userId)}&product_id=eq.${enc(productId)}"
                baseHeaders(Request.Builder().url(url).delete(), token).build()
            } else {
                val url = "${SupabaseConfig.url}/rest/v1/saved_products"
                val payload = JSONObject().apply {
                    put("user_id", session.userId)
                    put("product_id", productId)
                }
                baseHeaders(
                    Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                    token,
                    prefer = "resolution=ignore-duplicates",
                ).build()
            }
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not update saved items")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Offers ---

    suspend fun fetchOffers(): Result<List<OfferRecord>> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val uid = enc(session.userId)
            val url = "${SupabaseConfig.url}/rest/v1/offers?or=(buyer_id.eq.$uid,seller_id.eq.$uid)&order=created_at.desc"
            val request = baseHeaders(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Failed to load offers")),
                    )
                }
                val arr = JSONArray(raw)
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        add(arr.getJSONObject(i).toOffer(session.userId))
                    }
                }
                Result.success(items)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitOffer(
        product: Product,
        buyerName: String,
        offeredPriceInr: Long,
        message: String,
        type: OfferType,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(!product.isSold) { "This listing has already been sold." }
            require(product.seller.id != session.userId) { "You cannot make an offer on your own listing." }
            require(offeredPriceInr in 1..100_000_000L) { "Enter a valid offer amount in ₹." }

            val safeMessage = message.trim()
                .ifEmpty {
                    if (type == OfferType.BUY_REQUEST) "Interested to buy at this price." else "Let me know if this works."
                }
                .take(500)

            val payload = JSONObject().apply {
                put("product_id", product.id)
                put("product_title", product.title.take(100))
                put("buyer_id", session.userId)
                put("buyer_name", buyerName.trim().ifBlank { "Buyer" }.take(80))
                put("seller_id", product.seller.id)
                put("seller_name", product.seller.name.trim().ifBlank { "Seller" }.take(80))
                put("offered_price_inr", offeredPriceInr)
                put("asking_price_inr", product.priceInr.coerceIn(1L, 100_000_000L))
                put("message", safeMessage)
                put("offer_type", type.name)
                put("status", OfferStatus.PENDING.name)
            }

            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/offers"
            val request = baseHeaders(
                Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                token,
            ).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not send offer")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun respondToOffer(offerId: String, accept: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/offers?id=eq.${enc(offerId)}&seller_id=eq.${enc(session.userId)}"
            val payload = JSONObject().put(
                "status",
                if (accept) OfferStatus.ACCEPTED.name else OfferStatus.DECLINED.name,
            )
            val request = baseHeaders(
                Request.Builder().url(url).patch(payload.toString().toRequestBody(jsonMedia)),
                token,
            ).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not update offer")),
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Conversations & Chat ---

    suspend fun fetchConversations(): Result<List<Conversation>> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val uid = enc(session.userId)
            val url = "${SupabaseConfig.url}/rest/v1/conversations?or=(buyer_id.eq.$uid,seller_id.eq.$uid)&order=last_message_at.desc"
            val request = baseHeaders(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Failed to load chats")),
                    )
                }
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        add(arr.getJSONObject(i).toConversation(session.userId))
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrCreateConversation(product: Product, buyerName: String): Result<Conversation> =
        withContext(Dispatchers.IO) {
            try {
                require(product.seller.id != session.userId) { "This is your own listing." }
                val token = validToken()
                val existingUrl =
                    "${SupabaseConfig.url}/rest/v1/conversations?product_id=eq.${enc(product.id)}&buyer_id=eq.${enc(session.userId)}&limit=1"
                val getReq = baseHeaders(Request.Builder().url(existingUrl).get(), token).build()
                SupabaseHttpClient.client.newCall(getReq).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (res.isSuccessful) {
                        val arr = JSONArray(raw)
                        if (arr.length() > 0) {
                            return@withContext Result.success(arr.getJSONObject(0).toConversation(session.userId))
                        }
                    }
                }

                val payload = JSONObject().apply {
                    put("product_id", product.id)
                    put("product_title", product.title.take(100))
                    put("product_price_inr", product.priceInr)
                    if (!product.imageUrl.isNullOrBlank()) put("product_image_url", product.imageUrl)
                    put("buyer_id", session.userId)
                    put("buyer_name", buyerName.trim().ifBlank { "Buyer" }.take(80))
                    put("seller_id", product.seller.id)
                    put("seller_name", product.seller.name.trim().ifBlank { "Seller" }.take(80))
                    if (!product.seller.phone.isNullOrBlank() && product.seller.allowCalls) {
                        put("seller_phone", product.seller.phone)
                    }
                    put("last_message", "Started a conversation")
                }

                val createUrl = "${SupabaseConfig.url}/rest/v1/conversations"
                val postReq = baseHeaders(
                    Request.Builder().url(createUrl).post(payload.toString().toRequestBody(jsonMedia)),
                    token,
                    prefer = "return=representation",
                ).build()
                SupabaseHttpClient.client.newCall(postReq).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Could not start chat")),
                        )
                    }
                    val arr = JSONArray(raw)
                    Result.success(arr.getJSONObject(0).toConversation(session.userId))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchMessages(conversationId: String): Result<List<ChatMessage>> = withContext(Dispatchers.IO) {
        try {
            val token = validToken()
            val url = "${SupabaseConfig.url}/rest/v1/messages?conversation_id=eq.${enc(conversationId)}&order=created_at.asc&limit=200"
            val request = baseHeaders(Request.Builder().url(url).get(), token).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Failed to load messages")),
                    )
                }
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        add(arr.getJSONObject(i).toChatMessage(session.userId))
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        senderName: String,
        body: String,
    ): Result<ChatMessage> = withContext(Dispatchers.IO) {
        try {
            val trimmed = body.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 1000) { "Message must be 1-1000 characters." }

            val token = validToken()
            val payload = JSONObject().apply {
                put("conversation_id", conversationId)
                put("sender_id", session.userId)
                put("sender_name", senderName.trim().ifBlank { "User" }.take(80))
                put("body", trimmed)
            }
            val url = "${SupabaseConfig.url}/rest/v1/messages"
            val request = baseHeaders(
                Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)),
                token,
                prefer = "return=representation",
            ).build()
            SupabaseHttpClient.client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(SupabaseHttpClient.parseErrorMessage(res, raw, "Message failed to send")),
                    )
                }
                val arr = JSONArray(raw)
                Result.success(arr.getJSONObject(0).toChatMessage(session.userId))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- JSON Mappers & Image Compression ---

    private fun JSONObject.toProduct(currentUserId: String): Product {
        val createdMs = parseIsoTimestampMillis(optString("created_at"))
        val sellerId = optString("seller_id")
        val phone = optString("seller_phone").takeIf { it.isNotBlank() && it != "null" }
        val allowCalls = optBoolean("allow_calls", phone != null)
        val allowWhatsapp = optBoolean("allow_whatsapp", allowCalls)
        val showPhone = optBoolean("show_phone", allowCalls)
        val sellerAvatar = optString("seller_avatar_url").takeIf { it.startsWith("https://") }
        val imageUrl = optString("image_url").takeIf { it.startsWith("https://") }
        val lat = if (has("latitude") && !isNull("latitude")) optDouble("latitude") else null
        val lon = if (has("longitude") && !isNull("longitude")) optDouble("longitude") else null
        val original = if (has("original_price_inr") && !isNull("original_price_inr")) optLong("original_price_inr") else null

        return Product(
            id = optString("id"),
            title = optString("title"),
            priceInr = optLong("price_inr"),
            originalPriceInr = original,
            category = MarketplaceCategory.fromWire(
                optString("category_id").ifBlank { optString("category") },
            ),
            subcategoryId = optString("subcategory_id", ""),
            condition = ItemCondition.fromWire(optString("condition")),
            city = optString("city"),
            locality = optString("locality").ifBlank { optString("city") },
            state = optString("state", ""),
            district = optString("district", ""),
            village = optString("village", ""),
            pinCode = optString("pin_code", ""),
            fullAddress = optString("full_address", ""),
            latitude = lat,
            longitude = lon,
            postedLabel = formatRelativeTimeMillis(createdMs),
            postedTimestamp = createdMs,
            description = optString("description"),
            brand = optString("brand").ifBlank { "Independent" },
            model = optString("model", ""),
            warrantyInfo = optString("warranty_info").takeIf { it.isNotBlank() && it != "null" }
                ?: "Ask seller for details",
            imageUrl = imageUrl,
            isFeatured = optBoolean("featured", false),
            featuredPlan = optString("featured_plan").takeIf { it.isNotBlank() && it != "null" },
            featuredUntil = optString("featured_until").takeIf { it.isNotBlank() && it != "null" },
            isNegotiable = optBoolean("negotiable", true),
            status = com.example.model.ProductStatus.fromWire(optString("status")),
            isOwnerListing = sellerId == currentUserId,
            seller = Seller(
                id = sellerId,
                name = optString("seller_name").ifBlank { "Marketplace Seller" },
                city = optString("seller_city").ifBlank { optString("city") },
                phone = phone,
                allowCalls = allowCalls,
                allowWhatsapp = allowWhatsapp,
                showPhone = showPhone,
                avatarUrl = sellerAvatar,
                isVerified = true,
            ),
        )
    }

    private fun JSONObject.toOffer(currentUserId: String): OfferRecord {
        val createdMs = parseIsoTimestampMillis(optString("created_at"))
        val sellerId = optString("seller_id")
        return OfferRecord(
            id = optString("id"),
            listingId = optString("product_id"),
            productTitle = optString("product_title"),
            buyerId = optString("buyer_id"),
            buyerName = optString("buyer_name"),
            sellerId = sellerId,
            sellerName = optString("seller_name"),
            offeredPriceInr = optLong("offered_price_inr"),
            askingPriceInr = optLong("asking_price_inr"),
            message = optString("message"),
            type = OfferType.fromWire(optString("offer_type")),
            status = OfferStatus.fromWire(optString("status")),
            timestampLabel = formatRelativeTimeMillis(createdMs),
            isIncoming = sellerId == currentUserId,
            createdTimestamp = createdMs,
        )
    }

    private fun JSONObject.toConversation(currentUserId: String): Conversation {
        val updatedMs = parseIsoTimestampMillis(optString("last_message_at"))
        val buyerId = optString("buyer_id")
        return Conversation(
            id = optString("id"),
            productId = optString("product_id"),
            productTitle = optString("product_title"),
            productPriceInr = optLong("product_price_inr"),
            productImageUrl = optString("product_image_url").takeIf { it.startsWith("https://") },
            buyerId = buyerId,
            buyerName = optString("buyer_name"),
            sellerId = optString("seller_id"),
            sellerName = optString("seller_name"),
            sellerPhone = optString("seller_phone").takeIf { it.isNotBlank() && it != "null" },
            lastMessage = optString("last_message"),
            lastMessageAtLabel = formatRelativeTimeMillis(updatedMs),
            lastMessageTimestamp = updatedMs,
            isBuyer = buyerId == currentUserId,
        )
    }

    private fun JSONObject.toChatMessage(currentUserId: String): ChatMessage {
        val createdMs = parseIsoTimestampMillis(optString("created_at"))
        val senderId = optString("sender_id")
        return ChatMessage(
            id = optString("id"),
            conversationId = optString("conversation_id"),
            senderId = senderId,
            senderName = optString("sender_name"),
            body = optString("body"),
            createdTimestamp = createdMs,
            timeLabel = formatChatTimeMillis(createdMs),
            isMine = senderId == currentUserId,
        )
    }

    /**
     * Two-pass streaming bitmap decoder that never loads full raw camera photos into heap RAM,
     * preventing OutOfMemoryError crashes on budget Android devices.
     */
    internal fun compressImageUri(
        context: Context,
        uri: Uri,
        maxDimPx: Int = 1280,
        quality: Int = 80,
    ): ByteArray? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > maxDimPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val ratio = (maxDimPx.toFloat() / maxOf(decoded.width, decoded.height).toFloat()).coerceAtMost(1f)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                decoded
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()
            out.toByteArray()
        } catch (_: Throwable) {
            null
        }
    }
}
