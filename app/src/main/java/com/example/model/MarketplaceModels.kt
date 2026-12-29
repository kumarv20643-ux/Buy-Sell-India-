package com.example.model

import android.net.Uri
import androidx.annotation.DrawableRes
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
import java.text.NumberFormat
import java.util.Locale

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
    }
}

enum class ItemCondition(val label: String) {
    BRAND_NEW("Brand New"),
    LIKE_NEW("Like New"),
    GENTLY_USED("Gently Used"),
    REFURBISHED("Refurbished"),
}

enum class SortOption(val label: String) {
    NEWEST("Newest first"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low"),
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

data class Seller(
    val id: String,
    val name: String,
    val memberSince: String,
    val rating: Float,
    val listingsCount: Int,
    val city: String,
    val isVerified: Boolean,
    val phoneMasked: String,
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
    val imageUri: Uri? = null,
    val seller: Seller,
)

data class OfferRecord(
    val id: String,
    val productId: String,
    val productTitle: String,
    val offeredPriceInr: Long,
    val askingPriceInr: Long,
    val message: String,
    val type: OfferType,
    val timestampLabel: String,
)

enum class OfferType(val label: String) {
    OFFER("Offer Sent"),
    BUY_REQUEST("Buy Request"),
}

data class UserProfile(
    val name: String,
    val email: String,
    val phone: String,
    val city: String,
    val memberSince: String = "Member since 2026",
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

fun formatInr(amount: Long): String {
    return indianNumberFormat.format(amount)
}

fun formatCompactInr(amount: Long): String {
    return when {
        amount >= 10000000L -> {
            val cr = amount / 10000000.0
            "₹%.2f Cr".format(cr).replace(".00", "")
        }
        amount >= 100000L -> {
            val lk = amount / 100000.0
            "₹%.2f L".format(lk).replace(".00", "")
        }
        else -> formatInr(amount)
    }
}
