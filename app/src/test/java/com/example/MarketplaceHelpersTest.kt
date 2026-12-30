package com.example

import com.example.data.LocationHelper
import com.example.data.SupabaseAuthClient
import com.example.model.formatDistanceKm
import com.example.util.ContactActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketplaceHelpersTest {

    @Test
    fun `indian mobile validation accepts valid numbers and strips +91`() {
        assertEquals("9876543210", SupabaseAuthClient.validateIndianMobile("9876543210"))
        assertEquals("9876543210", SupabaseAuthClient.validateIndianMobile("+91 98765-43210"))
        assertEquals("6000011111", SupabaseAuthClient.validateIndianMobile("916000011111"))
    }

    @Test
    fun `indian mobile validation rejects invalid numbers`() {
        assertNull(SupabaseAuthClient.validateIndianMobile("1234567890"))
        assertNull(SupabaseAuthClient.validateIndianMobile("98765"))
        assertNull(SupabaseAuthClient.validateIndianMobile(""))
    }

    @Test
    fun `mobile auth email mapping is deterministic`() {
        assertEquals(
            "phone.919876543210@buysellindia.app",
            SupabaseAuthClient.mobileToAuthEmail("9876543210"),
        )
    }

    @Test
    fun `haversine distance between Mumbai and Pune is realistic`() {
        val km = LocationHelper.distanceKm(19.0760, 72.8777, 18.5204, 73.8567)
        assertTrue("Expected ~118-125 km, got $km", km in 110.0..135.0)
    }

    @Test
    fun `distance formatting covers meters and kilometers`() {
        assertEquals("500 m", formatDistanceKm(0.5))
        assertEquals("3.4 km", formatDistanceKm(3.42))
        assertEquals("42 km", formatDistanceKm(42.8))
    }

    @Test
    fun `contact phone sanitizer returns 10 digits or null`() {
        assertNotNull(ContactActions.sanitizeIndianPhone("+91 98200 12345"))
        assertEquals("9820012345", ContactActions.sanitizeIndianPhone("919820012345"))
        assertNull(ContactActions.sanitizeIndianPhone("12345"))
    }
}
