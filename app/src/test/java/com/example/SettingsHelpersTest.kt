package com.example

import com.example.data.AppPreferencesStore
import com.example.model.AppLanguage
import com.example.model.NearbyRadiusOption
import com.example.model.PreferredContact
import com.example.model.ProductStatus
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.formatDisplayDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsHelpersTest {

    @Test
    fun `user settings JSON round trip preserves all fields`() {
        val original = UserSettings(
            language = AppLanguage.HINDI,
            themeMode = ThemeMode.DARK,
            notificationsEnabled = false,
            notifChat = true,
            notifInquiry = false,
            notifProductUpdates = true,
            notifSavedUpdates = false,
            notifAccount = true,
            locationState = "Uttar Pradesh",
            locationDistrict = "Lucknow",
            locationCityVillage = "Gomti Nagar",
            nearbyRadiusKm = 10,
            locationPermissionPref = true,
            showPhoneNumber = false,
            allowCalls = false,
            allowWhatsapp = true,
            preferredContact = PreferredContact.WHATSAPP,
        )

        val encoded = AppPreferencesStore.encodeUserSettings(original)
        val decoded = AppPreferencesStore.decodeUserSettings(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `corrupt or blank settings json falls back safely to defaults`() {
        assertEquals(UserSettings(), AppPreferencesStore.decodeUserSettings(null))
        assertEquals(UserSettings(), AppPreferencesStore.decodeUserSettings(""))
        assertEquals(UserSettings(), AppPreferencesStore.decodeUserSettings("{invalid"))
    }

    @Test
    fun `string list JSON round trip preserves order and skips blanks`() {
        val items = listOf("iPhone 15", "Royal Enfield", "  ", "Laptop")
        val encoded = AppPreferencesStore.encodeStringList(items)
        val decoded = AppPreferencesStore.decodeStringList(encoded)
        assertEquals(listOf("iPhone 15", "Royal Enfield", "Laptop"), decoded)
    }

    @Test
    fun `enum wire parsers handle valid and fallback values`() {
        assertEquals(AppLanguage.HINDI, AppLanguage.fromCode("hi"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))

        assertEquals(ThemeMode.LIGHT, ThemeMode.fromWire("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromWire("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromWire("other"))

        assertEquals(ProductStatus.ACTIVE, ProductStatus.fromWire("ACTIVE"))
        assertEquals(ProductStatus.SOLD, ProductStatus.fromWire("sold"))
        assertEquals(ProductStatus.INACTIVE, ProductStatus.fromWire("INACTIVE"))
        assertEquals(ProductStatus.ACTIVE, ProductStatus.fromWire("BAD"))

        assertEquals(PreferredContact.CALL, PreferredContact.fromWire("CALL"))
        assertEquals(PreferredContact.WHATSAPP, PreferredContact.fromWire("WHATSAPP"))
        assertEquals(PreferredContact.CHAT, PreferredContact.fromWire("UNKNOWN"))

        assertEquals(NearbyRadiusOption.KM_10, NearbyRadiusOption.fromWireKm(10))
        assertEquals(NearbyRadiusOption.ALL, NearbyRadiusOption.fromWireKm(0))
        assertEquals(10, NearbyRadiusOption.KM_10.wireKm)
    }

    @Test
    fun `formatDisplayDate handles ISO timestamps and blanks safely`() {
        assertEquals("", formatDisplayDate(null))
        assertEquals("", formatDisplayDate(""))
        val formatted = formatDisplayDate("2025-03-14T10:30:00Z")
        assertTrue("Expected formatted year 2025, got '$formatted'", formatted.contains("2025"))
    }
}
