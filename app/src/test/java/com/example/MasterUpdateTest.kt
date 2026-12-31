package com.example

import com.example.model.CategoryCatalog
import com.example.model.FeaturedPlan
import com.example.model.ItemCondition
import com.example.model.MarketplaceCategory
import com.example.model.MembershipPlan
import com.example.model.UserProfile
import com.example.util.ProhibitedContentFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MasterUpdateTest {

    @Test
    fun marketplaceHasAll22MainCategoriesPlusAll() {
        val mainCategories = MarketplaceCategory.entries.filter { it != MarketplaceCategory.ALL }
        assertEquals(22, mainCategories.size)
        val ids = mainCategories.map { it.id }.toSet()
        assertEquals(22, ids.size)
    }

    @Test
    fun everyMainCategoryHasSubcategoriesWithUniqueIds() {
        val allSubIds = mutableSetOf<String>()
        MarketplaceCategory.entries
            .filter { it != MarketplaceCategory.ALL }
            .forEach { category ->
                val subs = CategoryCatalog.subcategoriesFor(category)
                assertTrue("Expected subcategories for ${category.id}", subs.isNotEmpty())
                subs.forEach { sub ->
                    assertTrue("Duplicate subcategory id ${sub.id}", allSubIds.add(sub.id))
                    assertTrue(sub.nameEn.isNotBlank())
                    assertTrue(sub.nameHi.isNotBlank())
                }
            }
    }

    @Test
    fun legacyCategoryAndConditionWireMappingWorks() {
        assertEquals(MarketplaceCategory.MOBILE_TABLETS, MarketplaceCategory.fromWire("MOBILES"))
        assertEquals(MarketplaceCategory.CARS, MarketplaceCategory.fromWire("VEHICLES"))
        assertEquals(MarketplaceCategory.HOME_FURNITURE, MarketplaceCategory.fromWire("HOME"))
        assertEquals(MarketplaceCategory.FASHION_CLOTHING, MarketplaceCategory.fromWire("FASHION"))
        assertEquals(MarketplaceCategory.HOME_APPLIANCES, MarketplaceCategory.fromWire("APPLIANCES"))
        assertEquals(MarketplaceCategory.BOOKS_EDUCATION, MarketplaceCategory.fromWire("BOOKS"))

        assertEquals(5, ItemCondition.entries.size)
        assertEquals(ItemCondition.LIKE_NEW, ItemCondition.fromWire("BRAND_NEW"))
        assertEquals(ItemCondition.GOOD, ItemCondition.fromWire("GENTLY_USED"))
        assertEquals(ItemCondition.EXCELLENT, ItemCondition.fromWire("REFURBISHED"))
    }

    @Test
    fun prohibitedContentFilterCatchesDisallowedItemsOnly() {
        assertNotNull(ProhibitedContentFilter.findViolation("Selling illegal weapon", "Contact fast"))
        assertNotNull(ProhibitedContentFilter.findViolation("Fake currency notes", "Cheap rate"))
        assertEquals(null, ProhibitedContentFilter.findViolation("iPhone 13 128GB", "Bill and box available in Lucknow"))
        assertEquals(null, ProhibitedContentFilter.findViolation("Hero Splendor Plus", "Good mileage, single owner"))
    }

    @Test
    fun userProfileAdminFlagIsStrict() {
        assertFalse(UserProfile(userId = "1", name = "Normal", phone = "9999999999", city = "Lucknow", role = "USER").isAdmin)
        assertFalse(UserProfile(userId = "2", name = "Empty", phone = "9999999999", city = "Lucknow", role = "").isAdmin)
        assertTrue(UserProfile(userId = "3", name = "Admin", phone = "9999999999", city = "Lucknow", role = "ADMIN").isAdmin)
        assertTrue(UserProfile(userId = "4", name = "AdminLower", phone = "9999999999", city = "Lucknow", role = "admin").isAdmin)
    }

    @Test
    fun monetizationPlansMatchSpecification() {
        assertEquals(listOf(49, 99, 199), FeaturedPlan.entries.map { it.priceInr })
        assertEquals(listOf(3, 7, 15), FeaturedPlan.entries.map { it.durationDays })
        assertEquals(listOf(99, 499, 899), MembershipPlan.entries.map { it.priceInr })
        assertEquals(listOf(1, 6, 12), MembershipPlan.entries.map { it.durationMonths })
    }

    @Test
    fun crashDiagnosticsFormatsAndTruncatesLongTraces() {
        val hugeMessage = "X".repeat(20_000)
        val report = CrashDiagnostics.formatCrashReport(
            threadName = "main",
            throwable = RuntimeException(hugeMessage),
            appVersion = "1.0.0 (1)",
            device = "TestDevice",
            timestampMs = 1700000000000L,
        )
        assertTrue(report.contains("Thread: main"))
        assertTrue(report.contains("RuntimeException"))
        assertTrue(report.endsWith("...[truncated]"))
        assertTrue(report.length < 13_000)
    }
}
