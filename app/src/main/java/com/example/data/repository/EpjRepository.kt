package com.example.data.repository

import com.example.data.local.EpjDao
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.TokenStore
import com.example.data.local.toEntity
import com.example.data.local.toWishlistEntity
import com.example.data.model.AppConfig
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.CheckoutRequest
import com.example.data.model.CheckoutResult
import com.example.data.model.CouponValidation
import com.example.data.model.CustomerAddress
import com.example.data.model.DevoteeProfile
import com.example.data.model.HomePayload
import com.example.data.model.OrderDetail
import com.example.data.model.OrderSummary
import com.example.data.model.PaginatedProducts
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductDetail
import com.example.data.model.ProductItem
import com.example.data.model.ReviewsSummary
import com.example.data.model.SearchResult
import com.example.data.model.ShipmentTracking
import com.example.data.model.ShippingMethod
import com.example.data.remote.EpjApiService
import com.example.data.remote.EpjJsonParser
import com.example.data.remote.EpjNetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Response
import java.util.UUID

sealed class ApiOutcome<out T> {
    data class Success<T>(val data: T) : ApiOutcome<T>()
    data class Error(val message: String, val code: Int? = null) : ApiOutcome<Nothing>()
}

/**
 * Single Source of Truth repository synchronizing all 39 endpoints of
 * https://india.policyaihub.com/wp-json/epj/v1 with local Room SQLite storage.
 */
class EpjRepository(
    private val api: EpjApiService,
    private val dao: EpjDao,
    private val tokenStore: TokenStore
) {
    // Reactive Room Flows for offline-resilient UI & local DB persistence
    val categoriesFlow: Flow<List<CategoryItem>> = dao.observeCategories().map { list -> list.map { it.toModel() } }
    val productsFlow: Flow<List<ProductItem>> = dao.observeProducts().map { list -> list.map { it.toModel() } }
    val featuredFlow: Flow<List<ProductItem>> = dao.observeFeaturedProducts().map { list -> list.map { it.toModel() } }
    val newArrivalsFlow: Flow<List<ProductItem>> = dao.observeNewArrivals().map { list -> list.map { it.toModel() } }
    val bestsellersFlow: Flow<List<ProductItem>> = dao.observeBestsellers().map { list -> list.map { it.toModel() } }
    val poojasFlow: Flow<List<ProductItem>> = dao.observePoojas().map { list -> list.map { it.toModel() } }
    val cartItemsFlow = dao.observeCartItems().map { list -> list.map { it.toModel() } }
    val wishlistFlow: Flow<List<ProductItem>> = dao.observeWishlist().map { list -> list.map { it.toProductModel() } }
    val ordersFlow: Flow<List<OrderSummary>> = dao.observeOrders().map { list -> list.map { it.toModel() } }
    val addressesFlow: Flow<List<CustomerAddress>> = dao.observeAddresses().map { list -> list.map { it.toModel() } }
    val profileFlow: Flow<DevoteeProfile?> = dao.observeProfile().map { it?.toModel() }
    val paymentMethodsFlow: Flow<List<PaymentMethod>> = dao.observePaymentMethods().map { list -> list.map { it.toModel() } }
    val lastSyncFlow: Flow<Long?> = dao.observeSyncMeta("home_sync").map { it?.lastSyncedAt }
    val accessTokenFlow: Flow<String?> = tokenStore.accessTokenFlow
    val selectedMarketFlow: Flow<String> = tokenStore.selectedMarketFlow

    suspend fun preloadSession() = tokenStore.preload()

    suspend fun setMarket(marketCode: String) {
        tokenStore.saveMarket(marketCode)
    }

    private fun jsonBody(block: JSONObject.() -> Unit): RequestBody {
        val obj = JSONObject().apply(block)
        return obj.toString().toRequestBody(EpjNetworkClient.JSON_MEDIA_TYPE)
    }

    private suspend fun <T> executeCall(
        call: suspend () -> Response<ResponseBody>,
        fallbackError: String,
        parse: suspend (String) -> T
    ): ApiOutcome<T> = withContext(Dispatchers.IO) {
        try {
            val response = call()
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                ApiOutcome.Success(parse(raw))
            } else {
                val errBody = response.errorBody()?.string()
                val msg = EpjJsonParser.extractErrorMessage(
                    errBody,
                    "$fallbackError (HTTP ${response.code()})"
                )
                ApiOutcome.Error(msg, response.code())
            }
        } catch (e: Exception) {
            ApiOutcome.Error(e.localizedMessage ?: fallbackError)
        }
    }

    // 1. Config & Home
    suspend fun fetchConfig(): ApiOutcome<AppConfig> = executeCall(
        call = { api.getConfig(tokenStore.getMarketSync()) },
        fallbackError = "Unable to load store configuration"
    ) { raw ->
        EpjJsonParser.parseConfig(raw)
    }

    suspend fun fetchHome(currencySymbol: String): ApiOutcome<HomePayload> = executeCall(
        call = { api.getHome(tokenStore.getMarketSync()) },
        fallbackError = "Unable to load homepage feed"
    ) { raw ->
        val payload = EpjJsonParser.parseHome(raw, currencySymbol)
        if (payload.categories.isNotEmpty()) {
            dao.upsertCategories(payload.categories.map { it.toEntity() })
        }
        val allHomeProducts = buildList {
            addAll(payload.newArrivals)
            addAll(payload.poojas)
            addAll(payload.featured)
            addAll(payload.bestsellers)
        }.distinctBy { it.id }
        if (allHomeProducts.isNotEmpty()) {
            dao.upsertProducts(allHomeProducts.map { it.toEntity() })
        }
        dao.upsertSyncMeta(SyncMetadataEntity("home_sync", System.currentTimeMillis(), "Synced live"))
        payload
    }

    // 2. Categories
    suspend fun fetchCategories(): ApiOutcome<List<CategoryItem>> = executeCall(
        call = { api.getCategories(tokenStore.getMarketSync()) },
        fallbackError = "Unable to load categories"
    ) { raw ->
        val items = EpjJsonParser.parseCategories(raw)
        if (items.isNotEmpty()) {
            dao.upsertCategories(items.map { it.toEntity() })
        }
        items
    }

    suspend fun fetchCategoryDetail(id: Int): ApiOutcome<CategoryItem> = executeCall(
        call = { api.getCategoryDetail(id, tokenStore.getMarketSync()) },
        fallbackError = "Unable to load category details"
    ) { raw ->
        val cat = EpjJsonParser.parseCategoryDetail(raw)
            ?: throw IllegalStateException("Category not found")
        dao.upsertCategories(listOf(cat.toEntity()) + cat.subcategories.map { it.toEntity() })
        cat
    }

    // 3. Products & Reviews
    suspend fun fetchProducts(
        page: Int = 1,
        perPage: Int = 16,
        categoryId: Int? = null,
        orderBy: String? = null,
        order: String? = null,
        inStock: Boolean? = null,
        currencySymbol: String = "₹"
    ): ApiOutcome<PaginatedProducts> = executeCall(
        call = {
            api.getProducts(
                page = page,
                perPage = perPage,
                categoryId = categoryId,
                orderBy = orderBy,
                order = order,
                inStock = inStock,
                market = tokenStore.getMarketSync()
            )
        },
        fallbackError = "Unable to load products"
    ) { raw ->
        val paged = EpjJsonParser.parsePaginatedProducts(raw, currencySymbol)
        if (paged.products.isNotEmpty()) {
            dao.upsertProducts(paged.products.map { it.toEntity() })
        }
        paged
    }

    suspend fun fetchProductDetail(id: Int, currencySymbol: String): ApiOutcome<ProductDetail> = executeCall(
        call = { api.getProductDetail(id, tokenStore.getMarketSync()) },
        fallbackError = "Unable to load product details"
    ) { raw ->
        val detail = EpjJsonParser.parseProductDetail(raw, currencySymbol)
            ?: throw IllegalStateException("Product details unavailable")
        dao.upsertProducts(listOf(detail.product.toEntity()))
        detail
    }

    suspend fun fetchFeatured(currencySymbol: String): ApiOutcome<List<ProductItem>> = executeCall(
        call = { api.getFeaturedProducts(tokenStore.getMarketSync()) },
        fallbackError = "Unable to load featured offerings"
    ) { raw ->
        val items = EpjJsonParser.parseProductsList(raw, currencySymbol, markFeatured = true)
        if (items.isNotEmpty()) dao.upsertProducts(items.map { it.toEntity() })
        items
    }

    suspend fun fetchNewArrivals(currencySymbol: String): ApiOutcome<List<ProductItem>> = executeCall(
        call = { api.getNewArrivals(tokenStore.getMarketSync()) },
        fallbackError = "Unable to load new arrivals"
    ) { raw ->
        val items = EpjJsonParser.parseProductsList(raw, currencySymbol, markNewArrival = true)
        if (items.isNotEmpty()) dao.upsertProducts(items.map { it.toEntity() })
        items
    }

    suspend fun fetchBestsellers(currencySymbol: String): ApiOutcome<List<ProductItem>> = executeCall(
        call = { api.getBestsellers(tokenStore.getMarketSync()) },
        fallbackError = "Unable to load bestsellers"
    ) { raw ->
        val items = EpjJsonParser.parseProductsList(raw, currencySymbol, markBestseller = true)
        if (items.isNotEmpty()) dao.upsertProducts(items.map { it.toEntity() })
        items
    }

    suspend fun fetchRelatedProducts(productId: Int, currencySymbol: String): ApiOutcome<List<ProductItem>> = executeCall(
        call = { api.getRelatedProducts(productId, tokenStore.getMarketSync()) },
        fallbackError = "Unable to load related offerings"
    ) { raw ->
        EpjJsonParser.parseProductsList(raw, currencySymbol)
    }

    suspend fun fetchProductReviews(productId: Int): ApiOutcome<ReviewsSummary> = executeCall(
        call = { api.getProductReviews(productId) },
        fallbackError = "Unable to load reviews"
    ) { raw ->
        EpjJsonParser.parseReviews(raw, productId)
    }

    suspend fun submitProductReview(
        productId: Int,
        rating: Int,
        comment: String
    ): ApiOutcome<String> = executeCall(
        call = {
            api.submitProductReview(
                productId,
                jsonBody {
                    put("rating", rating.coerceIn(1, 5))
                    put("review", comment.trim())
                    put("comment", comment.trim())
                }
            )
        },
        fallbackError = "Unable to submit review"
    ) { raw ->
        EpjJsonParser.extractErrorMessage(raw, "Thank you! Your review has been submitted.")
    }

    // 4. Search
    suspend fun searchProducts(query: String, currencySymbol: String): ApiOutcome<SearchResult> = executeCall(
        call = { api.searchProducts(query = query.trim(), searchAlias = query.trim(), market = tokenStore.getMarketSync()) },
        fallbackError = "Search failed"
    ) { raw ->
        val res = EpjJsonParser.parseSearch(raw, query.trim(), currencySymbol)
        if (res.products.isNotEmpty()) {
            dao.upsertProducts(res.products.map { it.toEntity() })
        }
        res
    }

    // 5. Authentication
    suspend fun register(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        phone: String
    ): ApiOutcome<DevoteeProfile> = executeCall(
        call = {
            api.register(
                jsonBody {
                    put("first_name", firstName.trim())
                    put("last_name", lastName.trim())
                    put("name", "$firstName $lastName".trim())
                    put("email", email.trim())
                    put("password", password)
                    if (phone.isNotBlank()) put("phone", phone.trim())
                }
            )
        },
        fallbackError = "Registration failed"
    ) { raw ->
        val tokens = EpjJsonParser.parseAuthTokens(raw)
        if (tokens != null) {
            tokenStore.saveTokens(tokens.accessToken, tokens.refreshToken)
        }
        val profile = EpjJsonParser.parseProfile(raw) ?: DevoteeProfile(
            id = email.hashCode(),
            email = email.trim(),
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            displayName = "$firstName $lastName".trim(),
            phone = phone.trim()
        )
        dao.upsertProfile(profile.toEntity())
        profile
    }

    suspend fun login(email: String, password: String): ApiOutcome<DevoteeProfile> = executeCall(
        call = {
            api.login(
                jsonBody {
                    put("email", email.trim())
                    put("username", email.trim())
                    put("password", password)
                }
            )
        },
        fallbackError = "Sign in failed. Please check your credentials."
    ) { raw ->
        val tokens = EpjJsonParser.parseAuthTokens(raw)
            ?: throw IllegalStateException("Authentication succeeded without token")
        tokenStore.saveTokens(tokens.accessToken, tokens.refreshToken)
        val profile = EpjJsonParser.parseProfile(raw) ?: DevoteeProfile(
            id = email.hashCode(),
            email = email.trim(),
            displayName = email.substringBefore("@")
        )
        dao.upsertProfile(profile.toEntity())
        profile
    }

    suspend fun logout(): ApiOutcome<Unit> {
        val refresh = tokenStore.getRefreshTokenSync().orEmpty()
        runCatching {
            api.logout(jsonBody { if (refresh.isNotBlank()) put("refresh_token", refresh) })
        }
        tokenStore.clearAuthTokens()
        withContext(Dispatchers.IO) {
            dao.clearProfile()
            dao.clearOrders()
            dao.clearAddresses()
            dao.clearWishlist()
        }
        return ApiOutcome.Success(Unit)
    }

    suspend fun fetchAuthMe(): ApiOutcome<DevoteeProfile> = executeCall(
        call = { api.getAuthMe() },
        fallbackError = "Unable to verify session"
    ) { raw ->
        val profile = EpjJsonParser.parseProfile(raw)
            ?: throw IllegalStateException("Session expired")
        dao.upsertProfile(profile.toEntity())
        profile
    }

    // 6. Customer Profile & Addresses
    suspend fun fetchCustomerProfile(): ApiOutcome<DevoteeProfile> = executeCall(
        call = { api.getCustomerProfile() },
        fallbackError = "Unable to load devotee profile"
    ) { raw ->
        val profile = EpjJsonParser.parseProfile(raw)
            ?: throw IllegalStateException("Profile unavailable")
        dao.upsertProfile(profile.toEntity())
        profile
    }

    suspend fun updateCustomerProfile(
        firstName: String,
        lastName: String,
        phone: String,
        preferredMarket: String
    ): ApiOutcome<DevoteeProfile> = executeCall(
        call = {
            api.updateCustomerProfile(
                jsonBody {
                    put("first_name", firstName.trim())
                    put("last_name", lastName.trim())
                    put("phone", phone.trim())
                    put("preferred_market", preferredMarket)
                    put("preferences", JSONObject().apply { put("market", preferredMarket) })
                }
            )
        },
        fallbackError = "Unable to update profile"
    ) { raw ->
        val parsed = EpjJsonParser.parseProfile(raw) ?: DevoteeProfile(
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            phone = phone.trim(),
            preferredMarket = preferredMarket
        )
        dao.upsertProfile(parsed.toEntity())
        parsed
    }

    suspend fun fetchAddresses(): ApiOutcome<List<CustomerAddress>> = executeCall(
        call = { api.getCustomerAddresses() },
        fallbackError = "Unable to load addresses"
    ) { raw ->
        val list = EpjJsonParser.parseAddresses(raw)
        dao.clearAddresses()
        if (list.isNotEmpty()) dao.upsertAddresses(list.map { it.toEntity() })
        list
    }

    suspend fun saveAddress(address: CustomerAddress): ApiOutcome<List<CustomerAddress>> = executeCall(
        call = {
            api.saveCustomerAddress(
                jsonBody {
                    put("type", address.type)
                    put("first_name", address.firstName.trim())
                    put("last_name", address.lastName.trim())
                    put("address_1", address.line1.trim())
                    put("address_2", address.line2.trim())
                    put("city", address.city.trim())
                    put("state", address.state.trim())
                    put("postcode", address.postcode.trim())
                    put("country", address.country.trim().uppercase())
                    put("phone", address.phone.trim())
                    if (address.email.isNotBlank()) put("email", address.email.trim())
                    put("is_default", address.isDefault)
                }
            )
        },
        fallbackError = "Unable to save address"
    ) { raw ->
        val list = EpjJsonParser.parseAddresses(raw)
        if (list.isNotEmpty()) {
            dao.upsertAddresses(list.map { it.toEntity() })
            list
        } else {
            val saved = address.copy(id = address.id.ifBlank { "addr_${System.currentTimeMillis()}" })
            dao.upsertAddresses(listOf(saved.toEntity()))
            listOf(saved)
        }
    }

    suspend fun deleteAddress(id: String): ApiOutcome<Unit> = executeCall(
        call = { api.deleteCustomerAddress(id) },
        fallbackError = "Unable to remove address"
    ) {
        dao.deleteAddress(id)
    }

    // 7. Cart & Coupons
    suspend fun fetchCart(currencySymbol: String): ApiOutcome<CartState> = executeCall(
        call = { api.getCart(tokenStore.getMarketSync()) },
        fallbackError = "Unable to sync cart"
    ) { raw ->
        val state = EpjJsonParser.parseCart(raw, currencySymbol)
        syncCartToRoom(state)
        state
    }

    suspend fun addToCart(
        productId: Int,
        quantity: Int = 1,
        variationId: Int? = null,
        currencySymbol: String = "₹"
    ): ApiOutcome<CartState> = executeCall(
        call = {
            api.addToCart(
                jsonBody {
                    put("product_id", productId)
                    put("quantity", quantity.coerceAtLeast(1))
                    if (variationId != null && variationId > 0) {
                        put("variation_id", variationId)
                    }
                }
            )
        },
        fallbackError = "Unable to add item to cart"
    ) { raw ->
        val state = EpjJsonParser.parseCart(raw, currencySymbol)
        syncCartToRoom(state)
        state
    }

    suspend fun updateCartItem(
        itemKey: String,
        quantity: Int,
        currencySymbol: String = "₹"
    ): ApiOutcome<CartState> = executeCall(
        call = {
            api.updateCartItem(
                jsonBody {
                    put("item_key", itemKey)
                    put("key", itemKey)
                    put("quantity", quantity.coerceAtLeast(1))
                }
            )
        },
        fallbackError = "Unable to update cart quantity"
    ) { raw ->
        val state = EpjJsonParser.parseCart(raw, currencySymbol)
        syncCartToRoom(state)
        state
    }

    suspend fun removeCartItem(
        itemKey: String,
        currencySymbol: String = "₹"
    ): ApiOutcome<CartState> = executeCall(
        call = {
            api.removeCartItem(
                body = jsonBody {
                    put("item_key", itemKey)
                    put("key", itemKey)
                },
                itemKeyQuery = itemKey
            )
        },
        fallbackError = "Unable to remove item"
    ) { raw ->
        val state = EpjJsonParser.parseCart(raw, currencySymbol)
        syncCartToRoom(state)
        state
    }

    suspend fun clearCart(currencySymbol: String = "₹"): ApiOutcome<CartState> = executeCall(
        call = { api.clearCart() },
        fallbackError = "Unable to clear cart"
    ) {
        dao.clearCartItems()
        CartState(currencySymbol = currencySymbol)
    }

    private suspend fun syncCartToRoom(state: CartState) {
        dao.clearCartItems()
        if (state.items.isNotEmpty()) {
            dao.upsertCartItems(state.items.map { it.toEntity() })
        }
    }

    suspend fun validateCoupon(code: String, cartSubtotal: Double): ApiOutcome<CouponValidation> = executeCall(
        call = {
            api.validateCoupon(
                jsonBody {
                    put("code", code.trim().uppercase())
                    put("coupon_code", code.trim().uppercase())
                    put("cart_total", cartSubtotal)
                }
            )
        },
        fallbackError = "Coupon code is invalid or ineligible"
    ) { raw ->
        EpjJsonParser.parseCouponValidation(raw, code.trim().uppercase())
    }

    // 8. Shipping, Payment Methods & Checkout
    suspend fun fetchShippingMethods(
        country: String = "IN",
        state: String? = null,
        postcode: String? = null
    ): ApiOutcome<List<ShippingMethod>> = executeCall(
        call = {
            api.getShippingMethods(
                country = country,
                state = state?.takeIf { it.isNotBlank() },
                postcode = postcode?.takeIf { it.isNotBlank() },
                market = tokenStore.getMarketSync()
            )
        },
        fallbackError = "Unable to load shipping methods"
    ) { raw ->
        EpjJsonParser.parseShippingMethods(raw)
    }

    suspend fun fetchPaymentMethods(): ApiOutcome<List<PaymentMethod>> = executeCall(
        call = { api.getPaymentMethods(tokenStore.getMarketSync()) },
        fallbackError = "Unable to load payment methods"
    ) { raw ->
        val methods = EpjJsonParser.parsePaymentMethods(raw)
        if (methods.isNotEmpty()) {
            dao.clearPaymentMethods()
            dao.upsertPaymentMethods(methods.map { it.toEntity() })
        }
        methods
    }

    suspend fun checkout(request: CheckoutRequest): ApiOutcome<CheckoutResult> {
        val idempotencyKey = UUID.randomUUID().toString()
        return executeCall(
            call = {
                api.checkout(
                    idempotencyKey = idempotencyKey,
                    body = jsonBody {
                        put("payment_method", request.paymentMethodId)
                        put("shipping_method", request.shippingMethodId)
                        if (!request.couponCode.isNullOrBlank()) {
                            put("coupon_code", request.couponCode)
                        }
                        if (request.customerNote.isNotBlank()) {
                            put("customer_note", request.customerNote.trim())
                        }
                        put("billing", addressToJson(request.billingAddress))
                        put("shipping", addressToJson(request.shippingAddress))
                    }
                )
            },
            fallbackError = "Checkout could not be completed"
        ) { raw ->
            val result = EpjJsonParser.parseCheckoutResult(raw)
            dao.clearCartItems()
            result
        }
    }

    private fun addressToJson(a: CustomerAddress) = JSONObject().apply {
        put("first_name", a.firstName.trim())
        put("last_name", a.lastName.trim())
        put("address_1", a.line1.trim())
        put("address_2", a.line2.trim())
        put("city", a.city.trim())
        put("state", a.state.trim())
        put("postcode", a.postcode.trim())
        put("country", a.country.trim().uppercase())
        put("phone", a.phone.trim())
        put("email", a.email.trim())
    }

    // 9. Orders & Tracking
    suspend fun fetchOrders(
        currencySymbol: String,
        page: Int = 1,
        perPage: Int = 20
    ): ApiOutcome<List<OrderSummary>> = executeCall(
        call = { api.getCustomerOrders(page = page, perPage = perPage) },
        fallbackError = "Unable to load order history"
    ) { raw ->
        val orders = EpjJsonParser.parseOrders(raw, currencySymbol)
        if (page <= 1) {
            dao.clearOrders()
        }
        if (orders.isNotEmpty()) dao.upsertOrders(orders.map { it.toEntity() })
        orders
    }

    suspend fun fetchOrderDetail(orderId: Int, currencySymbol: String): ApiOutcome<OrderDetail> = executeCall(
        call = { api.getOrderDetail(orderId) },
        fallbackError = "Unable to load order details"
    ) { raw ->
        EpjJsonParser.parseOrderDetail(raw, currencySymbol)
            ?: throw IllegalStateException("Order #$orderId not found")
    }

    suspend fun cancelOrder(orderId: Int, reason: String = "Requested by devotee"): ApiOutcome<String> = executeCall(
        call = {
            api.cancelOrder(
                orderId,
                jsonBody { put("reason", reason) }
            )
        },
        fallbackError = "Unable to cancel order"
    ) { raw ->
        EpjJsonParser.extractErrorMessage(raw, "Order #$orderId cancelled.")
    }

    suspend fun fetchOrderTracking(orderId: Int): ApiOutcome<ShipmentTracking> = executeCall(
        call = { api.getOrderTracking(orderId) },
        fallbackError = "Tracking info not yet available"
    ) { raw ->
        EpjJsonParser.parseShipmentTracking(raw, orderId)
    }

    // 10. Wishlist
    suspend fun fetchWishlist(currencySymbol: String): ApiOutcome<List<ProductItem>> = executeCall(
        call = { api.getWishlist() },
        fallbackError = "Unable to load saved wishlist"
    ) { raw ->
        val products = EpjJsonParser.parseProductsList(raw, currencySymbol)
        dao.clearWishlist()
        if (products.isNotEmpty()) {
            dao.upsertWishlist(products.map { it.toWishlistEntity() })
        }
        products
    }

    suspend fun addToWishlist(product: ProductItem): ApiOutcome<Unit> = executeCall(
        call = {
            api.addToWishlist(jsonBody { put("product_id", product.id) })
        },
        fallbackError = "Unable to save to wishlist"
    ) {
        dao.upsertWishlist(listOf(product.toWishlistEntity()))
    }

    suspend fun removeFromWishlist(productId: Int): ApiOutcome<Unit> = executeCall(
        call = {
            api.removeFromWishlist(
                body = jsonBody { put("product_id", productId) },
                productIdQuery = productId
            )
        },
        fallbackError = "Unable to remove from wishlist"
    ) {
        dao.deleteWishlistItem(productId)
    }
}
