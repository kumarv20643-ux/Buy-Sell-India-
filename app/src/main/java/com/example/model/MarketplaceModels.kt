package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale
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
    BOOKS("books", "Books & Sports", Icons.Outlined.MenuBook, Color(0xFF4338CA), Color(0xFFEEF2FF));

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
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low"),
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
)

// --- Firestore DTO Models (1:1 parity with firestore.rules; no `is`-prefixed Booleans!) ---

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val city: String = "Mumbai",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerCity: String = "",
    val sellerEmailVerified: Boolean = false,
    val title: String = "",
    val brand: String = "",
    val category: String = MarketplaceCategory.MOBILES.name,
    val condition: String = ItemCondition.LIKE_NEW.name,
    val priceInr: Long = 0L,
    val originalPriceInr: Long? = null,
    val city: String = "",
    val locality: String = "",
    val description: String = "",
    val warrantyInfo: String? = null,
    val negotiable: Boolean = true,
    val featured: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreWishlistItem(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val title: String = "",
    val priceInr: Long = 0L,
    val city: String = "",
    val category: String = MarketplaceCategory.MOBILES.name,
    val condition: String = ItemCondition.LIKE_NEW.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreOffer(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val offeredPriceInr: Long = 0L,
    val askingPriceInr: Long = 0L,
    val message: String = "",
    val offerType: String = OfferType.OFFER.name,
    val status: String = OfferStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

// --- UI Domain Models ---

data class Seller(
    val id: String,
    val name: String,
    val city: String,
    val isVerified: Boolean,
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
    val postedLabel: String,
    val postedTimestamp: Long,
    val description: String,
    val brand: String,
    val warrantyInfo: String,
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

data class UserProfile(
    val userId: String,
    val name: String,
    val email: String,
    val phone: String,
    val city: String,
    val photoUrl: String? = null,
    val isVerified: Boolean = false,
) {
    val initials: String
        get() = name.trim()
            .split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "BS" }
}

fun FirestoreListing.toDomain(currentUserId: String): Product {
    val resolvedTimestamp = updatedAt ?: createdAt ?: Timestamp.now()
    return Product(
        id = id,
        title = title,
        priceInr = priceInr,
        originalPriceInr = originalPriceInr,
        category = MarketplaceCategory.fromWire(category),
        condition = ItemCondition.fromWire(condition),
        city = city,
        locality = locality.ifBlank { city },
        postedLabel = formatRelativeTime(createdAt ?: resolvedTimestamp),
        postedTimestamp = (createdAt ?: resolvedTimestamp).toDate().time,
        description = description,
        brand = brand.ifBlank { "Independent" },
        warrantyInfo = warrantyInfo.orEmpty().ifBlank { "Ask seller for details" },
        isFeatured = featured,
        isNegotiable = negotiable,
        isSold = status == "SOLD",
        isOwnerListing = sellerId == currentUserId,
        seller = Seller(
            id = sellerId,
            name = sellerName.ifBlank { "Marketplace Seller" },
            city = sellerCity.ifBlank { city },
            isVerified = sellerEmailVerified,
        ),
    )
}

fun FirestoreOffer.toDomain(currentUserId: String): OfferRecord {
    val ts = createdAt ?: updatedAt ?: Timestamp.now()
    return OfferRecord(
        id = id,
        listingId = listingId,
        productTitle = listingTitle,
        buyerId = buyerId,
        buyerName = buyerName,
        sellerId = sellerId,
        sellerName = sellerName,
        offeredPriceInr = offeredPriceInr,
        askingPriceInr = askingPriceInr,
        message = message,
        type = OfferType.fromWire(offerType),
        status = OfferStatus.fromWire(status),
        timestampLabel = formatRelativeTime(ts),
        isIncoming = sellerId == currentUserId,
        createdTimestamp = ts.toDate().time,
    )
}

private fun formatRelativeTime(timestamp: Timestamp): String {
    val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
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

private val indianNumberFormat: NumberFormat
    get() = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("en").setRegion("IN").build()).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

fun formatInr(amount: Long): String = indianNumberFormat.format(amount)
