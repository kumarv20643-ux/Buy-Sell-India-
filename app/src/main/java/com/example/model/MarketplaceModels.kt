package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class AppLanguage(val code: String, @StringRes val labelRes: Int) {
    ENGLISH("en", R.string.lang_english),
    HINDI("hi", R.string.lang_hindi);

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ENGLISH
    }
}

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark);

    companion object {
        fun fromWire(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class ProductStatus(@StringRes val labelRes: Int) {
    ACTIVE(R.string.status_active),
    SOLD(R.string.status_sold),
    INACTIVE(R.string.status_inactive);

    companion object {
        fun fromWire(raw: String?): ProductStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class PreferredContact(@StringRes val labelRes: Int, @StringRes val subRes: Int) {
    CHAT(R.string.contact_pref_chat, R.string.contact_pref_chat_sub),
    CALL(R.string.contact_pref_call, R.string.contact_pref_call_sub),
    WHATSAPP(R.string.contact_pref_whatsapp, R.string.contact_pref_whatsapp_sub);

    companion object {
        fun fromWire(raw: String?): PreferredContact =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CHAT
    }
}

enum class ProblemReportCategory(@StringRes val labelRes: Int) {
    APP_BUG(R.string.report_cat_bug),
    LOGIN_ISSUE(R.string.report_cat_login),
    UPLOAD_ISSUE(R.string.report_cat_upload),
    CHAT_ISSUE(R.string.report_cat_chat),
    COMPLAINT(R.string.report_cat_complaint),
    OTHER(R.string.report_cat_other);

    companion object {
        fun fromWire(raw: String?): ProblemReportCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: APP_BUG
    }
}

enum class MarketplaceCategory(
    val id: String,
    val label: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val tintColor: Color,
    val bgColor: Color,
) {
    ALL("all", "All", R.string.cat_all, Icons.Outlined.AutoAwesome, Color(0xFF0B4FD8), Color(0xFFEAF2FF)),
    MOBILES("mobiles", "Mobiles", R.string.cat_mobiles, Icons.Outlined.Smartphone, Color(0xFF0B4FD8), Color(0xFFE7F0FF)),
    VEHICLES("vehicles", "Vehicles", R.string.cat_vehicles, Icons.Outlined.TwoWheeler, Color(0xFF0F766E), Color(0xFFE6F7F5)),
    ELECTRONICS("electronics", "Electronics", R.string.cat_electronics, Icons.Outlined.Devices, Color(0xFF2563EB), Color(0xFFEBF1FF)),
    HOME("home", "Home & Living", R.string.cat_home, Icons.Outlined.Chair, Color(0xFFB45309), Color(0xFFFEF3E2)),
    FASHION("fashion", "Fashion", R.string.cat_fashion, Icons.Outlined.Checkroom, Color(0xFFBE185D), Color(0xFFFCE7F3)),
    APPLIANCES("appliances", "Appliances", R.string.cat_appliances, Icons.Outlined.ElectricBolt, Color(0xFF0369A1), Color(0xFFE0F2FE)),
    BOOKS("books", "Books & Sports", R.string.cat_books, Icons.AutoMirrored.Outlined.MenuBook, Color(0xFF4338CA), Color(0xFFEEF2FF));

    companion object {
        val listingCategories: List<MarketplaceCategory>
            get() = entries.filter { it != ALL }

        fun fromWire(raw: String?): MarketplaceCategory =
            listingCategories.firstOrNull { it.name == raw } ?: MOBILES
    }
}

enum class ItemCondition(val label: String, @StringRes val labelRes: Int) {
    BRAND_NEW("Brand New", R.string.cond_brand_new),
    LIKE_NEW("Like New", R.string.cond_like_new),
    GENTLY_USED("Gently Used", R.string.cond_gently_used),
    REFURBISHED("Refurbished", R.string.cond_refurbished);

    companion object {
        fun fromWire(raw: String?): ItemCondition =
            entries.firstOrNull { it.name == raw } ?: LIKE_NEW
    }
}

enum class SortOption(val label: String, @StringRes val labelRes: Int) {
    NEWEST("Newest first", R.string.sort_newest),
    NEAREST("Nearest first", R.string.sort_nearest),
    PRICE_LOW("Price: Low to High", R.string.sort_price_low),
    PRICE_HIGH("Price: High to Low", R.string.sort_price_high),
}

enum class NearbyRadiusOption(val label: String, @StringRes val labelRes: Int, val maxKm: Double?, val wireKm: Int) {
    ALL("All distance", R.string.radius_all, null, 0),
    KM_5("5 km", R.string.radius_5, 5.0, 5),
    KM_10("10 km", R.string.radius_10, 10.0, 10),
    KM_25("25 km", R.string.radius_25, 25.0, 25),
    KM_100("100 km", R.string.radius_100, 100.0, 100);

    companion object {
        fun fromWireKm(km: Int): NearbyRadiusOption =
            entries.firstOrNull { it.wireKm == km } ?: KM_10
    }
}

enum class OfferType(val label: String, @StringRes val labelRes: Int) {
    OFFER("Offer", R.string.offer_type_offer),
    BUY_REQUEST("Buy Request", R.string.offer_type_buy_request);

    companion object {
        fun fromWire(raw: String?): OfferType =
            entries.firstOrNull { it.name == raw } ?: OFFER
    }
}

enum class OfferStatus(val label: String, @StringRes val labelRes: Int) {
    PENDING("Pending", R.string.offer_status_pending),
    ACCEPTED("Accepted", R.string.offer_status_accepted),
    DECLINED("Declined", R.string.offer_status_declined);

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

val IndianStates = listOf(
    "Andhra Pradesh",
    "Arunachal Pradesh",
    "Assam",
    "Bihar",
    "Chhattisgarh",
    "Delhi",
    "Goa",
    "Gujarat",
    "Haryana",
    "Himachal Pradesh",
    "Jharkhand",
    "Karnataka",
    "Kerala",
    "Madhya Pradesh",
    "Maharashtra",
    "Manipur",
    "Meghalaya",
    "Mizoram",
    "Nagaland",
    "Odisha",
    "Punjab",
    "Rajasthan",
    "Sikkim",
    "Tamil Nadu",
    "Telangana",
    "Tripura",
    "Uttar Pradesh",
    "Uttarakhand",
    "West Bengal",
)

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val displayName: String,
    val phone: String,
    val city: String,
    val expiresAtEpochSec: Long,
    val email: String = "",
    val createdAt: String = "",
    val avatarUrl: String? = null,
) {
    val isExpiredOrNearExpiry: Boolean
        get() = (System.currentTimeMillis() / 1000L) >= (expiresAtEpochSec - 60L)
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val notifChat: Boolean = true,
    val notifInquiry: Boolean = true,
    val notifProductUpdates: Boolean = true,
    val notifSavedUpdates: Boolean = true,
    val notifAccount: Boolean = true,
    val locationState: String = "",
    val locationDistrict: String = "",
    val locationCityVillage: String = "",
    val nearbyRadiusKm: Int = 10,
    val locationPermissionPref: Boolean = false,
    val showPhoneNumber: Boolean = true,
    val allowCalls: Boolean = true,
    val allowWhatsapp: Boolean = true,
    val preferredContact: PreferredContact = PreferredContact.CHAT,
)

data class BlockedUser(
    val userId: String,
    val name: String,
    val blockedAtLabel: String,
    val createdTimestamp: Long,
)

data class SearchHistoryItem(
    val id: String,
    val query: String,
    val createdTimestamp: Long,
)

data class ProblemReportRecord(
    val id: String,
    val category: ProblemReportCategory,
    val description: String,
    val status: String,
    val createdTimestamp: Long,
    val createdLabel: String,
)

data class SupportConfig(
    val email: String? = null,
    val phone: String? = null,
    val hours: String? = null,
) {
    val hasAnyContact: Boolean
        get() = !email.isNullOrBlank() || !phone.isNullOrBlank()
}

data class AppUpdateInfo(
    val latestVersionName: String? = null,
    val latestVersionCode: Int? = null,
    val updateUrl: String? = null,
) {
    val isConfigured: Boolean
        get() = latestVersionCode != null && !latestVersionName.isNullOrBlank()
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
    val allowWhatsapp: Boolean = true,
    val showPhone: Boolean = true,
    val avatarUrl: String? = null,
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
    val status: ProductStatus = ProductStatus.ACTIVE,
    val isOwnerListing: Boolean = false,
    @DrawableRes val imageRes: Int? = null,
    val seller: Seller,
) {
    val isSold: Boolean get() = status == ProductStatus.SOLD
    val isInactive: Boolean get() = status == ProductStatus.INACTIVE
    val isActive: Boolean get() = status == ProductStatus.ACTIVE
}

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
    val counterpartId: String
        get() = if (isBuyer) sellerId else buyerId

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
    val state: String = "",
    val district: String = "",
    val village: String = "",
    val email: String = "",
    val createdAt: String = "",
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

fun formatDisplayDate(rawIso: String?): String {
    if (rawIso.isNullOrBlank()) return ""
    val ms = parseIsoTimestampMillis(rawIso)
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))
}

fun formatEpochDateTime(epochSec: Long): String {
    if (epochSec <= 0L) return ""
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(epochSec * 1000L))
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
