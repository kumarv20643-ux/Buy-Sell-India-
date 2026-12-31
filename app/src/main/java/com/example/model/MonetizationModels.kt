package com.example.model

enum class FeaturedPlan(
    val code: String,
    val priceInr: Int,
    val durationDays: Int,
    val labelEn: String,
    val labelHi: String,
) {
    DAYS_3("FEATURED_3D", 49, 3, "3 Days Boost", "3 दिन बूस्ट"),
    DAYS_7("FEATURED_7D", 99, 7, "7 Days Boost", "7 दिन बूस्ट"),
    DAYS_15("FEATURED_15D", 199, 15, "15 Days Boost", "15 दिन बूस्ट");

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.HINDI) labelHi else labelEn
}

enum class MembershipPlan(
    val code: String,
    val priceInr: Int,
    val durationMonths: Int,
    val labelEn: String,
    val labelHi: String,
) {
    MONTHLY("PREMIUM_MONTHLY", 99, 1, "1 Month Premium", "1 महीना प्रीमियम"),
    SIX_MONTHS("PREMIUM_6M", 499, 6, "6 Months Premium", "6 महीने प्रीमियम"),
    YEARLY("PREMIUM_YEARLY", 899, 12, "1 Year Premium", "1 साल प्रीमियम");

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.HINDI) labelHi else labelEn
}

data class FeatureFlags(
    val adsEnabled: Boolean = true,
    val transactionCommissionEnabled: Boolean = false,
    val paymentGatewayConfigured: Boolean = false,
)

data class LocalBusinessAd(
    val id: String,
    val businessName: String,
    val headline: String,
    val description: String,
    val city: String,
    val contactPhone: String,
    val targetUrl: String? = null,
    val placement: String = "HOME_FEED",
    val status: String = "PENDING",
    val createdLabel: String = "",
)

data class MonetizationOrderRecord(
    val id: String,
    val userId: String,
    val listingId: String?,
    val orderType: String,
    val planCode: String,
    val amountInr: Int,
    val status: String,
    val gatewayRef: String,
    val notes: String,
    val createdLabel: String,
)

data class VerificationRequestRecord(
    val id: String,
    val userId: String,
    val businessName: String,
    val documentNote: String,
    val status: String,
    val createdLabel: String,
)

data class AdminDashboardStats(
    val totalUsers: Int = 0,
    val totalProducts: Int = 0,
    val activeProducts: Int = 0,
    val soldProducts: Int = 0,
    val reportedItems: Int = 0,
    val pendingVerifications: Int = 0,
    val pendingAds: Int = 0,
    val pendingOrders: Int = 0,
)

data class AdminUserRecord(
    val id: String,
    val displayName: String,
    val phone: String,
    val city: String,
    val role: String,
    val isBanned: Boolean,
    val isVerifiedSeller: Boolean,
    val verificationStatus: String,
    val membershipTier: String,
)

data class AdminReportRecord(
    val id: String,
    val userId: String,
    val listingId: String?,
    val category: String,
    val description: String,
    val status: String,
    val appVersion: String,
    val deviceInfo: String,
    val createdLabel: String,
)

data class AdminBlockedRecord(
    val blockerId: String,
    val blockedUserId: String,
    val blockedUserName: String,
    val createdLabel: String,
)
