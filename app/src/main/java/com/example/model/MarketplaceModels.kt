package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class MarketplaceCategory(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tintColor: Color,
    val bgColor: Color,
) {
    ALL("all", "All", Icons.Outlined.AutoAwesome, Color(0xFF0B4FD8), Color(0xFFEAF2FF)),
    MOBILES("mobiles", "Mobiles", Icons.Outlined.Smartphone, Color(0xFF0B4FD8), Color(0xFFE7F0FF)),
    VEHICLES("vehicles", "Vehicles", Icons.Outlined.TwoWheeler, Color(0xFF0F766E), Color(0xFFE6F7F5)),
    ELECTRONICS("electronics", "Electronics", Icons.Outlined.Devices, Color(0xFF2563EB), Color(0xFFEBF1FF)),
    HOME("home", "Home & Living", Icons.Outlined.Chair, Color(0xFFB45309), Color(0xFFFEF3E2)),
    FASHION("fashion", "Fashion", Icons.Outlined.Checkroom, Color(0xFFBE185D), Color(0xFFFCE7F3)),
    APPLIANCES("appliances", "Appliances", Icons.Outlined.ElectricBolt, Color(0xFF0369A1), Color(0xFFE0F2FE)),
    BOOKS("books", "Books & Sports", Icons.AutoMirrored.Outlined.MenuBook, Color(0xFF4338CA), Color(0xFFEEF2FF));

    companion object {
        val listingCategories: List<MarketplaceCategory>
            get() = entries.filter { it != ALL }

        fun fromWire(raw: String?): MarketplaceCategory =
            listingCategories.firstOrNull { it.name == raw } ?: MOBILES
    }
}

enum class ItemCondition(val label: String) {
    BRAND_NEW("Brand New"),
    LIKE_NEW("Like New"),
    GENTLY_USED("Gently Used"),
    REFURBISHED("Refurbished");

    companion object {
        fun fromWire(raw: String?): ItemCondition =
            entries.firstOrNull { it.name == raw } ?: LIKE_NEW
    }
}

enum class SortOption(val label: String) {
    NEWEST("Newest first"),
    NEAREST("Nearest first"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low"),
}

enum class NearbyRadiusOption(val label: String, val maxKm: Double?) {
    ALL("All distance", null),
    KM_5("5 km", 5.0),
    KM_25("25 km", 25.0),
    KM_100("100 km", 100.0),
}

enum class OfferType(val label: String) {
    OFFER("Offer"),
    BUY_REQUEST("Buy Request");

    companion object {
        fun fromWire(raw: String?): OfferType =
            entries.firstOrNull { it.name == raw } ?: OFFER
    }
}

enum class OfferStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    DECLINED("Declined");

    companion object {
        fun fromWire(raw: String?): OfferStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

val IndianCities = listOf(
    "All India",
    "Mumbai",
    "Delhi NCR",
    "Bengaluru",
    "Hyderabad",
    "Pune",
    "Chennai",
    "Kolkata",
    "Ahmedabad",
    "Jaipur",
    "Lucknow",
    "Patna",
    "Indore",
    "Surat",
)

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val displayName: String,
    val phone: String,
    val city: String,
    val expiresAtEpochSec: Long,
) {
    val isExpiredOrNearExpiry: Boolean
        get() = (System.currentTimeMillis() / 1000L) >= (expiresAtEpochSec - 60L)
}

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String = "Current GPS",
)

data class Seller(
    val id: String,
    val name: String,
    val city: String,
    val phone: String? = null,
    val allowCalls: Boolean = true,
    val isVerified: Boolean = true,
)

data class Product(
    val id: String,
    val title: String,
    val priceInr: Long,
    val originalPriceInr: Long? = null,
    val category: MarketplaceCategory,
    val condition: ItemCondition,
    val city: String,
    val locality: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceKm: Double? = null,
    val postedLabel: String,
    val postedTimestamp: Long,
    val description: String,
    val brand: String,
    val warrantyInfo: String,
    val imageUrl: String? = null,
    val isFeatured: Boolean = false,
    val isNegotiable: Boolean = true,
    val isSold: Boolean = false,
    val isOwnerListing: Boolean = false,
    @DrawableRes val imageRes: Int? = null,
    val seller: Seller,
)

data class OfferRecord(
    val id: String,
    val listingId: String,
    val productTitle: String,
    val buyerId: String,
    val buyerName: String,
    val sellerId: String,
    val sellerName: String,
    val offeredPriceInr: Long,
    val askingPriceInr: Long,
    val message: String,
    val type: OfferType,
    val status: OfferStatus,
    val timestampLabel: String,
    val isIncoming: Boolean,
    val createdTimestamp: Long,
)

data class Conversation(
    val id: String,
    val productId: String,
    val productTitle: String,
    val productPriceInr: Long,
    val productImageUrl: String?,
    val buyerId: String,
    val buyerName: String,
    val sellerId: String,
    val sellerName: String,
    val sellerPhone: String?,
    val lastMessage: String,
    val lastMessageAtLabel: String,
    val lastMessageTimestamp: Long,
    val isBuyer: Boolean,
) {
    val counterpartName: String
        get() = if (isBuyer) sellerName else buyerName
}

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val createdTimestamp: Long,
    val timeLabel: String,
    val isMine: Boolean,
)

data class UserProfile(
    val userId: String,
    val name: String,
    val phone: String,
    val city: String,
    val avatarUrl: String? = null,
    val isVerified: Boolean = true,
) {
    val initials: String
        get() = name.trim()
            .split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "BS" }
}

private val indianNumberFormat: NumberFormat
    get() = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("en").setRegion("IN").build()).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

fun formatInr(amount: Long): String = indianNumberFormat.format(amount)

fun formatDistanceKm(km: Double): String {
    return if (km < 1.0) {
        val meters = (km * 1000).toInt().coerceAtLeast(50)
        "$meters m"
    } else if (km < 10.0) {
        String.format(Locale.US, "%.1f km", km)
    } else {
        "${km.toInt()} km"
    }
}

fun parseIsoTimestampMillis(raw: String?): Long {
    if (raw.isNullOrBlank()) return System.currentTimeMillis()
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
    )
    // Trim excessive fractional digits beyond milliseconds for SimpleDateFormat compatibility
    val normalized = raw.replace(Regex("\\.(\\d{3})\\d+"), ".$1")
        .replace(Regex("\\+00:00$"), "Z")
    for (pattern in patterns) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = sdf.parse(normalized)
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
            // Try next format
        }
    }
    return System.currentTimeMillis()
}

fun formatRelativeTimeMillis(epochMs: Long): String {
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 30 -> "${days}d ago"
        else -> "${days / 30}mo ago"
    }
}

fun formatChatTimeMillis(epochMs: Long): String {
    val sdf = SimpleDateFormat("hh:mm a", Locale.US)
    return sdf.format(epochMs)
}
