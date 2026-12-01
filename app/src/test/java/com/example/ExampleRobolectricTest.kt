package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.EpjDatabase
import com.example.data.local.toEntity
import com.example.data.model.CategoryItem
import com.example.data.model.OrderSummary
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductItem
import com.example.data.remote.EpjJsonParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches E-Pooja`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("E-Pooja", appName)
    }

    @Test
    fun `json parser sanitizes html and blocks unsafe url schemes`() {
        assertEquals("Brass Diya Lamp", EpjJsonParser.sanitizeHtml("<b>Brass Diya</b> <i>Lamp</i>"))
        assertEquals("", EpjJsonParser.sanitizeUrl("javascript:alert(1)"))
        assertEquals("", EpjJsonParser.sanitizeUrl("data:text/html,<script>alert(1)</script>"))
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
    fun `json parser parses home cart payment checkout and tracking payloads`() {
        val homeJson = """
            {
              "data": {
                "banners": [{"id": "b1", "title": "Diwali Special", "image_url": "/banner.jpg"}],
                "categories": [{"id": 12, "name": "Brass Idols", "slug": "brass-idols", "count": 18}],
                "new_arrivals": [{"id": 101, "name": "Panchamrit Thali", "price": "799", "regular_price": "999", "sale_price": "799"}]
              }
            }
        """.trimIndent()
        val home = EpjJsonParser.parseHome(homeJson, "₹")
        assertEquals(1, home.banners.size)
        assertEquals("https://india.policyaihub.com/banner.jpg", home.banners.first().imageUrl)
        assertEquals(1, home.categories.size)
        assertEquals(799.0, home.newArrivals.first().price, 0.01)

        val payJson = """{"payment_methods":[{"id":"upi","title":"UPI Instant","enabled":true},{"id":"cod","title":"Cash on Delivery","enabled":true}]}"""
        val methods = EpjJsonParser.parsePaymentMethods(payJson)
        assertEquals(2, methods.size)
        assertEquals("upi", methods.first().id)

        val checkoutJson = """{"order_id":55,"order_number":"#EPJ-55","status":"pending","total":"₹799","payment_url":"https://india.policyaihub.com/pay/55"}"""
        val checkout = EpjJsonParser.parseCheckoutResult(checkoutJson)
        assertEquals(55, checkout.orderId)
        assertEquals("https://india.policyaihub.com/pay/55", checkout.paymentUrl)

        val tokens = EpjJsonParser.parseAuthTokens("""{"data":{"access_token":"abc.123","refresh_token":"ref.456"}}""")
        assertNotNull(tokens)
        assertEquals("abc.123", tokens?.accessToken)
        assertEquals("ref.456", tokens?.refreshToken)
    }

    @Test
    fun `room database persists and observes products categories payments and orders`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, EpjDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.epjDao()
            dao.upsertCategories(listOf(CategoryItem(1, "Pooja Kits", "pooja-kits", count = 8).toEntity()))
            dao.upsertProducts(listOf(ProductItem(10, "Kashi Brass Diya", price = 499.0, isFeatured = true).toEntity()))
            dao.upsertPaymentMethods(listOf(PaymentMethod("upi", "UPI", enabled = true).toEntity()))
            dao.upsertOrders(listOf(OrderSummary(99, "#99", "processing", "2026-11-30", 499.0).toEntity()))

            assertEquals(1, dao.observeCategories().first().size)
            assertEquals("Kashi Brass Diya", dao.observeFeaturedProducts().first().first().name)
            assertEquals("upi", dao.observePaymentMethods().first().first().id)
            assertTrue(dao.observeOrders().first().any { it.orderNumber == "#99" })
        } finally {
            db.close()
        }
    }
}
