package com.example.data.model

data class MarketConfig(
    val code: String,
    val name: String,
    val currency: String,
    val currencySymbol: String
)

data class AppConfig(
    val storeName: String = "E-Pooja",
    val activeMarket: String = "IN",
    val currency: String = "INR",
    val currencySymbol: String = "₹",
    val supportedMarkets: List<MarketConfig> = listOf(
        MarketConfig("IN", "India", "INR", "₹"),
        MarketConfig("US", "United States", "USD", "$"),
        MarketConfig("UK", "United Kingdom", "GBP", "£")
    ),
    val featureFlags: Map<String, Boolean> = emptyMap()
)

data class HomeBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String,
    val badge: String = "",
    val ctaLabel: String = "Explore",
    val targetCategoryId: Int? = null,
    val targetProductId: Int? = null
)

data class CategoryItem(
    val id: Int,
    val name: String,
    val slug: String,
    val description: String = "",
    val imageUrl: String = "",
    val parentId: Int = 0,
    val count: Int = 0,
    val subcategories: List<CategoryItem> = emptyList()
)

data class ProductItem(
    val id: Int,
    val name: String,
    val slug: String = "",
    val sku: String = "",
    val price: Double = 0.0,
    val regularPrice: Double = 0.0,
    val salePrice: Double? = null,
    val formattedPrice: String = "",
    val currencySymbol: String = "₹",
    val imageUrl: String = "",
    val shortDescription: String = "",
    val categoryName: String = "",
    val categoryId: Int = 0,
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
    val inStock: Boolean = true,
    val isFeatured: Boolean = false,
    val isNewArrival: Boolean = false,
    val isBestseller: Boolean = false,
    val isPooja: Boolean = false
)

data class ProductAttribute(
    val name: String,
    val options: List<String>
)

data class ProductVariation(
    val id: Int,
    val label: String,
    val price: Double,
    val regularPrice: Double,
    val inStock: Boolean = true,
    val attributes: Map<String, String> = emptyMap()
)

data class ProductDetail(
    val product: ProductItem,
    val fullDescription: String = "",
    val galleryImages: List<String> = emptyList(),
    val attributes: List<ProductAttribute> = emptyList(),
    val variations: List<ProductVariation> = emptyList(),
    val tags: List<String> = emptyList()
)

data class ProductReview(
    val id: Int,
    val productId: Int,
    val reviewerName: String,
    val rating: Int,
    val comment: String,
    val dateCreated: String,
    val verified: Boolean = false
)

data class ReviewsSummary(
    val averageRating: Double = 0.0,
    val totalCount: Int = 0,
    val reviews: List<ProductReview> = emptyList()
)

data class SearchResult(
    val query: String,
    val products: List<ProductItem> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val total: Int = 0
)

data class HomePayload(
    val banners: List<HomeBanner> = emptyList(),
    val categories: List<CategoryItem> = emptyList(),
    val newArrivals: List<ProductItem> = emptyList(),
    val poojas: List<ProductItem> = emptyList(),
    val featured: List<ProductItem> = emptyList(),
    val bestsellers: List<ProductItem> = emptyList()
)

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String = "",
    val expiresIn: Long = 3600L
)

data class DevoteeProfile(
    val id: Int = 0,
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val displayName: String = "",
    val phone: String = "",
    val preferredMarket: String = "IN",
    val avatarUrl: String = "",
    val role: String = "customer",
    val ordersCount: Int = 0,
    val totalSpent: String = ""
) {
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { displayName.ifBlank { email.substringBefore("@").ifBlank { "Devotee" } } }
}

data class CustomerAddress(
    val id: String,
    val type: String = "shipping", // billing or shipping
    val firstName: String = "",
    val lastName: String = "",
    val line1: String = "",
    val line2: String = "",
    val city: String = "",
    val state: String = "",
    val postcode: String = "",
    val country: String = "IN",
    val phone: String = "",
    val email: String = "",
    val isDefault: Boolean = false
) {
    val formattedSummary: String
        get() = listOf(line1, line2, city, state, postcode, country)
            .filter { it.isNotBlank() }
            .joinToString(", ")
}

data class CartLineItem(
    val itemKey: String,
    val productId: Int,
    val variationId: Int = 0,
    val name: String,
    val imageUrl: String = "",
    val quantity: Int,
    val unitPrice: Double,
    val lineTotal: Double,
    val variantLabel: String = ""
)

data class CartState(
    val items: List<CartLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discountTotal: Double = 0.0,
    val shippingTotal: Double = 0.0,
    val taxTotal: Double = 0.0,
    val grandTotal: Double = 0.0,
    val currencySymbol: String = "₹",
    val appliedCoupon: String? = null,
    val itemCount: Int = 0
)

data class CouponValidation(
    val code: String,
    val valid: Boolean,
    val discountAmount: Double = 0.0,
    val discountType: String = "fixed",
    val minimumSpend: Double = 0.0,
    val message: String = ""
)

data class ShippingMethod(
    val id: String,
    val title: String,
    val description: String = "",
    val cost: Double = 0.0,
    val estimatedDays: String = ""
)

data class PaymentMethod(
    val id: String,
    val title: String,
    val description: String = "",
    val enabled: Boolean = true,
    val supportsMarket: Boolean = true,
    val badge: String = ""
)

data class CheckoutRequest(
    val billingAddress: CustomerAddress,
    val shippingAddress: CustomerAddress,
    val paymentMethodId: String,
    val shippingMethodId: String,
    val couponCode: String? = null,
    val customerNote: String = ""
)

data class CheckoutResult(
    val orderId: Int,
    val orderNumber: String,
    val status: String,
    val total: String,
    val paymentUrl: String = "",
    val message: String = "Order placed successfully"
)

data class OrderLineItem(
    val productId: Int,
    val name: String,
    val quantity: Int,
    val total: Double,
    val imageUrl: String = ""
)

data class OrderSummary(
    val id: Int,
    val orderNumber: String,
    val status: String,
    val dateCreated: String,
    val total: Double,
    val currencySymbol: String = "₹",
    val itemCount: Int = 0,
    val paymentMethodTitle: String = "",
    val canCancel: Boolean = false
)

data class OrderDetail(
    val summary: OrderSummary,
    val items: List<OrderLineItem> = emptyList(),
    val shippingAddress: String = "",
    val billingAddress: String = "",
    val subtotal: Double = 0.0,
    val shippingTotal: Double = 0.0,
    val discountTotal: Double = 0.0,
    val customerNote: String = ""
)

data class TrackingEvent(
    val status: String,
    val location: String,
    val timestamp: String,
    val description: String
)

data class ShipmentTracking(
    val orderId: Int,
    val carrier: String = "",
    val trackingNumber: String = "",
    val trackingUrl: String = "",
    val currentStatus: String = "",
    val estimatedDelivery: String = "",
    val events: List<TrackingEvent> = emptyList()
)

data class PaginatedProducts(
    val products: List<ProductItem>,
    val page: Int,
    val totalPages: Int,
    val totalItems: Int
)
