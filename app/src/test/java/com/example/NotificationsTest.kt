package com.example

import com.example.data.NotificationsRepository
import com.example.model.ItemCondition
import com.example.model.MarketplaceCategory
import com.example.model.NotificationFeedHelper
import com.example.model.NotificationType
import com.example.model.Product
import com.example.model.ProductStatus
import com.example.model.Seller
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationsTest {

    @Test
    fun parsesSupabaseNotificationJsonAndFiltersInvalidRows() {
        val raw = """
            [
              {
                "id": "n-1",
                "product_id": "p-10",
                "actor_id": "u-5",
                "type": "NEW_PRODUCT",
                "title": "MTR 25W Charger",
                "body": "Vijay • Jaunpur • ₹250",
                "city": "Jaunpur",
                "price_inr": 250,
                "image_url": "https://example.com/charger.jpg",
                "created_at": "2027-01-01T00:00:00Z"
              },
              {
                "id": "",
                "title": "Invalid empty id"
              }
            ]
        """.trimIndent()

        val parsed = NotificationsRepository.parseNotificationsJson(raw)
        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("n-1", item.id)
        assertEquals("p-10", item.productId)
        assertEquals("u-5", item.actorId)
        assertEquals(NotificationType.NEW_PRODUCT, item.type)
        assertEquals("MTR 25W Charger", item.title)
        assertEquals(250L, item.priceInr)
        assertEquals("https://example.com/charger.jpg", item.imageUrl)
        assertTrue(item.createdTimestamp > 0L)
    }

    @Test
    fun buildsFallbackNotificationsSortedNewestFirstAndCountsUnread() {
        val seller = Seller(id = "s-1", name = "Vijay", city = "Lucknow", phone = null, allowCalls = false)
        val older = Product(
            id = "p-1",
            title = "Old Phone",
            priceInr = 4000,
            originalPriceInr = null,
            category = MarketplaceCategory.MOBILE_TABLETS,
            condition = ItemCondition.GOOD,
            city = "Lucknow",
            locality = "Hazratganj",
            latitude = null,
            longitude = null,
            postedLabel = "1h ago",
            postedTimestamp = 1_000L,
            description = "Clean old phone",
            brand = "Samsung",
            warrantyInfo = "None",
            imageUrl = null,
            status = ProductStatus.ACTIVE,
            seller = seller,
        )
        val newer = older.copy(id = "p-2", title = "New Charger", postedTimestamp = 5_000L)
        val sold = older.copy(id = "p-3", title = "Sold Item", postedTimestamp = 9_000L, status = ProductStatus.SOLD)

        val feed = NotificationFeedHelper.buildFromProducts(listOf(older, sold, newer))
        assertEquals(2, feed.size)
        assertEquals("prod_p-2", feed[0].id)
        assertEquals("prod_p-1", feed[1].id)

        assertEquals(2, NotificationFeedHelper.countUnread(feed, 0L))
        assertEquals(1, NotificationFeedHelper.countUnread(feed, 2_000L))
        assertEquals(0, NotificationFeedHelper.countUnread(feed, 5_000L))
    }
}
