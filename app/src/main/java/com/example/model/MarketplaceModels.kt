package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ChildFriendly
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PedalBike
import androidx.compose.material.icons.outlined.Pets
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
    MOBILE_TABLETS("mobile_tablets", "Mobile & Tablets", R.string.cat_mobile_tablets, Icons.Outlined.Smartphone, Color(0xFF0B4FD8), Color(0xFFE7F0FF)),
    ELECTRONICS("electronics", "Electronics", R.string.cat_electronics, Icons.Outlined.Devices, Color(0xFF2563EB), Color(0xFFEBF1FF)),
    LAPTOP_COMPUTERS("laptop_computers", "Laptop & Computers", R.string.cat_laptop_computers, Icons.Outlined.Laptop, Color(0xFF1D4ED8), Color(0xFFE8EEFF)),
    CARS("cars", "Cars", R.string.cat_cars, Icons.Outlined.DirectionsCar, Color(0xFF0F766E), Color(0xFFE6F7F5)),
    BIKE_SCOOTER("bike_scooter", "Bike & Scooter", R.string.cat_bike_scooter, Icons.Outlined.TwoWheeler, Color(0xFF0D9488), Color(0xFFE4F8F6)),
    CYCLE("cycle", "Cycle", R.string.cat_cycle, Icons.Outlined.PedalBike, Color(0xFF059669), Color(0xFFE6F7F0)),
    HOME_FURNITURE("home_furniture", "Home & Furniture", R.string.cat_home_furniture, Icons.Outlined.Chair, Color(0xFFB45309), Color(0xFFFEF3E2)),
    HOME_APPLIANCES("home_appliances", "Home Appliances", R.string.cat_home_appliances, Icons.Outlined.ElectricBolt, Color(0xFF0369A1), Color(0xFFE0F2FE)),
    FASHION_CLOTHING("fashion_clothing", "Fashion & Clothing", R.string.cat_fashion_clothing, Icons.Outlined.Checkroom, Color(0xFFBE185D), Color(0xFFFCE7F3)),
    BOOKS_EDUCATION("books_education", "Books & Education", R.string.cat_books_education, Icons.AutoMirrored.Outlined.MenuBook, Color(0xFF4338CA), Color(0xFFEEF2FF)),
    SPORTS_FITNESS("sports_fitness", "Sports & Fitness", R.string.cat_sports_fitness, Icons.Outlined.FitnessCenter, Color(0xFFDC2626), Color(0xFFFEE2E2)),
    AGRICULTURE_FARMING("agriculture_farming", "Agriculture & Farming", R.string.cat_agriculture_farming, Icons.Outlined.Agriculture, Color(0xFF15803D), Color(0xFFDCFCE7)),
    ANIMALS_LIVESTOCK("animals_livestock", "Animals & Livestock", R.string.cat_animals_livestock, Icons.Outlined.Pets, Color(0xFF92400E), Color(0xFFFEF3C7)),
    INDUSTRIAL_COMMERCIAL("industrial_commercial", "Industrial & Commercial", R.string.cat_industrial_commercial, Icons.Outlined.Factory, Color(0xFF334155), Color(0xFFE2E8F0)),
    TOOLS_HARDWARE("tools_hardware", "Tools & Hardware", R.string.cat_tools_hardware, Icons.Outlined.Handyman, Color(0xFF475569), Color(0xFFF1F5F9)),
    BABY_KIDS("baby_kids", "Baby & Kids Products", R.string.cat_baby_kids, Icons.Outlined.ChildFriendly, Color(0xFFDB2777), Color(0xFFFCE7F3)),
    MUSICAL_INSTRUMENTS("musical_instruments", "Musical Instruments", R.string.cat_musical_instruments, Icons.Outlined.MusicNote, Color(0xFF7C3AED), Color(0xFFEDE9FE)),
    KITCHEN_DINING("kitchen_dining", "Kitchen & Dining", R.string.cat_kitchen_dining, Icons.Outlined.Kitchen, Color(0xFFC2410C), Color(0xFFFFEDD5)),
    BUILDING_MATERIAL("building_material", "Building & Construction", R.string.cat_building_material, Icons.Outlined.Construction, Color(0xFF57534E), Color(0xFFE7E5E4)),
    PROPERTY_REAL_ESTATE("property_real_estate", "Property & Real Estate", R.string.cat_property_real_estate, Icons.Outlined.HomeWork, Color(0xFF0E7490), Color(0xFFCFFAFE)),
    SERVICES("services", "Services", R.string.cat_services, Icons.Outlined.Build, Color(0xFF4F46E5), Color(0xFFE0E7FF)),
    OTHER_USED("other_used", "Other Used Items", R.string.cat_other_used, Icons.Outlined.Category, Color(0xFF64748B), Color(0xFFF1F5F9));

    companion object {
        val listingCategories: List<MarketplaceCategory>
            get() = entries.filter { it != ALL }

        fun fromWire(raw: String?): MarketplaceCategory {
            val normalized = raw?.trim().orEmpty().uppercase(Locale.US)
            return when (normalized) {
                "MOBILES", "MOBILE_TABLETS" -> MOBILE_TABLETS
                "VEHICLES", "CARS" -> CARS
                "ELECTRONICS" -> ELECTRONICS
                "HOME", "HOME_FURNITURE" -> HOME_FURNITURE
                "FASHION", "FASHION_CLOTHING" -> FASHION_CLOTHING
                "APPLIANCES", "HOME_APPLIANCES" -> HOME_APPLIANCES
                "BOOKS", "BOOKS_EDUCATION" -> BOOKS_EDUCATION
                else -> listingCategories.firstOrNull {
                    it.name == normalized || it.id.equals(raw, ignoreCase = true)
                } ?: OTHER_USED
            }
        }
    }
}

enum class ItemCondition(val label: String, @StringRes val labelRes: Int) {
    LIKE_NEW("Like New", R.string.cond_like_new),
    EXCELLENT("Excellent", R.string.cond_excellent),
    GOOD("Good", R.string.cond_good),
    FAIR("Fair", R.string.cond_fair),
    FOR_PARTS("For Parts/Repair", R.string.cond_for_parts);

    companion object {
        fun fromWire(raw: String?): ItemCondition {
            val normalized = raw?.trim().orEmpty().uppercase(Locale.US)
            return when (normalized) {
                "BRAND_NEW", "LIKE_NEW" -> LIKE_NEW
                "REFURBISHED", "EXCELLENT" -> EXCELLENT
                "GENTLY_USED", "GOOD" -> GOOD
                "FAIR" -> FAIR
                "FOR_PARTS", "FOR_PARTS_REPAIR" -> FOR_PARTS
                else -> GOOD
            }
        }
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
    val subcategoryId: String = "",
    val condition: ItemCondition,
    val city: String,
    val locality: String,
    val state: String = "",
    val district: String = "",
    val village: String = "",
    val pinCode: String = "",
    val fullAddress: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceKm: Double? = null,
    val postedLabel: String,
    val postedTimestamp: Long,
    val description: String,
    val brand: String,
    val model: String = "",
    val warrantyInfo: String,
    val imageUrl: String? = null,
    val isFeatured: Boolean = false,
    val featuredPlan: String? = null,
    val featuredUntil: String? = null,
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
    val role: String = "USER",
    val isBanned: Boolean = false,
    val isVerifiedSeller: Boolean = false,
    val verificationStatus: String = "NONE",
    val membershipTier: String = "FREE",
    val membershipExpiresAt: String? = null,
) {
    val isAdmin: Boolean
        get() = role.equals("ADMIN", ignoreCase = true) && !isBanned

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
