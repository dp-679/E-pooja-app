package com.example

import com.example.data.model.CustomerAddress
import com.example.data.model.DevoteeProfile
import com.example.data.remote.EpjJsonParser
import com.example.ui.components.formatCurrency
import com.example.ui.state.EpjRootState
import com.example.ui.state.OverlayScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `sanitizeUrl allows https upgrades http resolves relative and blocks unsafe schemes`() {
        assertEquals("", EpjJsonParser.sanitizeUrl("javascript:alert(1)"))
        assertEquals("", EpjJsonParser.sanitizeUrl("data:text/html,<script>alert(1)</script>"))
        assertEquals("", EpjJsonParser.sanitizeUrl("file:///etc/passwd"))
        assertEquals(
            "https://india.policyaihub.com/wp-content/uploads/diya.jpg",
            EpjJsonParser.sanitizeUrl("/wp-content/uploads/diya.jpg")
        )
        assertEquals(
            "https://india.policyaihub.com/img.png",
            EpjJsonParser.sanitizeUrl("http://india.policyaihub.com/img.png")
        )
    }

    @Test
    fun `currency formatting formats whole and fractional amounts cleanly`() {
        assertEquals("₹499", formatCurrency(499.0, "₹"))
        assertEquals("₹1,250.50", formatCurrency(1250.5, "₹"))
        assertEquals("$49.99", formatCurrency(49.99, "$"))
    }

    @Test
    fun `profile fullName and address summary format cleanly`() {
        val profile = DevoteeProfile(
            firstName = "Aarav",
            lastName = "Sharma",
            email = "aarav@example.com"
        )
        assertEquals("Aarav Sharma", profile.fullName)

        val fallbackProfile = DevoteeProfile(email = "devotee@example.com")
        assertEquals("devotee", fallbackProfile.fullName)

        val addr = CustomerAddress(
            id = "addr_1",
            line1 = "12 Temple Road",
            city = "Varanasi",
            state = "UP",
            postcode = "221001",
            country = "IN"
        )
        assertEquals("12 Temple Road, Varanasi, UP, 221001, IN", addr.formattedSummary)
    }

    @Test
    fun `root state overlay stack exposes top overlay cleanly`() {
        val empty = EpjRootState()
        assertNull(empty.activeOverlay)

        val withOverlay = empty.copy(
            overlayStack = listOf(OverlayScreen.ProductDetailRoute(101), OverlayScreen.CheckoutRoute)
        )
        assertEquals(OverlayScreen.CheckoutRoute, withOverlay.activeOverlay)
    }
}
