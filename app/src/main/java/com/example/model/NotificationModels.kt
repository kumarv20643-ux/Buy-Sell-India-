package com.example.model

enum class NotificationType {
    NEW_PRODUCT,
    CHAT,
    INQUIRY,
    SAVED_UPDATE,
    ACCOUNT;

    companion object {
        fun fromWire(raw: String?): NotificationType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NEW_PRODUCT
    }
}

data class AppNotification(
    val id: String,
    val productId: String?,
    val actorId: String?,
    val type: NotificationType,
    val title: String,
    val body: String,
    val city: String,
    val priceInr: Long?,
    val imageUrl: String?,
    val createdTimestamp: Long,
    val timeLabel: String,
) {
    val isUnread: Boolean get() = false // computed dynamically against lastSeenMs
}

object NotificationFeedHelper {
    /**
     * Builds broadcast product notifications directly from live active listings
     * as a seamless fallback before the Supabase `public.notifications` table/trigger is deployed.
     */
    fun buildFromProducts(products: List<Product>, limit: Int = 40): List<AppNotification> =
        products
            .filter { it.isActive && it.id.isNotBlank() }
            .sortedByDescending { it.postedTimestamp }
            .take(limit)
            .map { product ->
                AppNotification(
                    id = "prod_${product.id}",
                    productId = product.id,
                    actorId = product.seller.id.takeIf { it.isNotBlank() },
                    type = NotificationType.NEW_PRODUCT,
                    title = product.title,
                    body = "${product.seller.name} • ${product.city} • ${formatInr(product.priceInr)}",
                    city = product.city,
                    priceInr = product.priceInr,
                    imageUrl = product.imageUrl,
                    createdTimestamp = product.postedTimestamp,
                    timeLabel = formatRelativeTimeMillis(product.postedTimestamp),
                )
            }

    fun countUnread(notifications: List<AppNotification>, lastSeenMs: Long): Int {
        if (lastSeenMs <= 0L) return notifications.size
        return notifications.count { it.createdTimestamp > lastSeenMs }
    }

    fun latestTimestamp(notifications: List<AppNotification>): Long =
        notifications.maxOfOrNull { it.createdTimestamp } ?: 0L
}
