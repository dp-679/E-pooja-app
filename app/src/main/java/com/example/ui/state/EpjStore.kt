package com.example.ui.state

import com.example.data.model.AppConfig
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.CheckoutRequest
import com.example.data.model.CheckoutResult
import com.example.data.model.CouponValidation
import com.example.data.model.CustomerAddress
import com.example.data.model.DevoteeProfile
import com.example.data.model.HomeBanner
import com.example.data.model.OrderDetail
import com.example.data.model.OrderSummary
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductDetail
import com.example.data.model.ProductItem
import com.example.data.model.ReviewsSummary
import com.example.data.model.ShipmentTracking
import com.example.data.model.ShippingMethod

enum class MainTab {
    HOME,
    CATALOG,
    WISHLIST,
    CART,
    ACCOUNT
}

enum class ProductSortOption(val label: String, val orderBy: String?, val order: String?) {
    DEFAULT("Curated", null, null),
    PRICE_LOW("Price: Low to High", "price", "asc"),
    PRICE_HIGH("Price: High to Low", "price", "desc"),
    NEWEST("Newest First", "date", "desc"),
    POPULAR("Most Popular", "popularity", "desc")
}

sealed interface OverlayScreen {
    data class ProductDetailRoute(val productId: Int) : OverlayScreen
    data object CheckoutRoute : OverlayScreen
    data class OrderDetailRoute(val orderId: Int) : OverlayScreen
}

/**
 * Redux-inspired modular state slices combined in a single immutable root state.
 */
data class CatalogSlice(
    val config: AppConfig = AppConfig(),
    val selectedMarket: String = "IN",
    val banners: List<HomeBanner> = emptyList(),
    val categories: List<CategoryItem> = emptyList(),
    val selectedCategory: CategoryItem? = null,
    val subcategories: List<CategoryItem> = emptyList(),
    val featured: List<ProductItem> = emptyList(),
    val newArrivals: List<ProductItem> = emptyList(),
    val bestsellers: List<ProductItem> = emptyList(),
    val poojas: List<ProductItem> = emptyList(),
    val catalogProducts: List<ProductItem> = emptyList(),
    val catalogPage: Int = 1,
    val catalogTotalPages: Int = 1,
    val sortOption: ProductSortOption = ProductSortOption.DEFAULT,
    val inStockOnly: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<ProductItem> = emptyList(),
    val searchSuggestions: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingHome: Boolean = false,
    val isLoadingCatalog: Boolean = false,
    val lastSyncedAt: Long? = null,
    val error: String? = null
)

data class ProductDetailSlice(
    val productId: Int? = null,
    val detail: ProductDetail? = null,
    val related: List<ProductItem> = emptyList(),
    val reviews: ReviewsSummary = ReviewsSummary(),
    val selectedVariationId: Int? = null,
    val isLoading: Boolean = false,
    val isSubmittingReview: Boolean = false,
    val error: String? = null
)

data class AuthSlice(
    val isAuthenticated: Boolean = false,
    val profile: DevoteeProfile? = null,
    val addresses: List<CustomerAddress> = emptyList(),
    val isAuthBusy: Boolean = false,
    val isProfileUpdating: Boolean = false,
    val authError: String? = null
)

data class CartSlice(
    val cart: CartState = CartState(),
    val isSyncing: Boolean = false,
    val couponValidation: CouponValidation? = null,
    val isValidatingCoupon: Boolean = false,
    val error: String? = null
)

data class CheckoutSlice(
    val shippingMethods: List<ShippingMethod> = emptyList(),
    val paymentMethods: List<PaymentMethod> = emptyList(),
    val selectedShippingId: String? = null,
    val selectedPaymentId: String? = null,
    val isLoadingMethods: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val lastResult: CheckoutResult? = null,
    val error: String? = null
)

data class OrdersSlice(
    val orders: List<OrderSummary> = emptyList(),
    val ordersPage: Int = 1,
    val ordersHasMore: Boolean = false,
    val selectedOrderDetail: OrderDetail? = null,
    val tracking: ShipmentTracking? = null,
    val isLoadingOrders: Boolean = false,
    val isLoadingDetail: Boolean = false,
    val isCancelling: Boolean = false,
    val error: String? = null
)

data class WishlistSlice(
    val items: List<ProductItem> = emptyList(),
    val isSyncing: Boolean = false
) {
    val productIds: Set<Int> get() = items.map { it.id }.toSet()
}

data class EpjRootState(
    val activeTab: MainTab = MainTab.HOME,
    val overlayStack: List<OverlayScreen> = emptyList(),
    val catalog: CatalogSlice = CatalogSlice(),
    val productDetail: ProductDetailSlice = ProductDetailSlice(),
    val auth: AuthSlice = AuthSlice(),
    val cart: CartSlice = CartSlice(),
    val checkout: CheckoutSlice = CheckoutSlice(),
    val orders: OrdersSlice = OrdersSlice(),
    val wishlist: WishlistSlice = WishlistSlice(),
    val isOnline: Boolean = true,
    val snackbarMessage: String? = null
) {
    val activeOverlay: OverlayScreen? get() = overlayStack.lastOrNull()
    val currencySymbol: String get() = catalog.config.currencySymbol
}

sealed interface EpjAction {
    // Navigation
    data class SelectTab(val tab: MainTab) : EpjAction
    data class OpenProduct(val productId: Int) : EpjAction
    data object OpenCheckout : EpjAction
    data class OpenOrderDetail(val orderId: Int) : EpjAction
    data object NavigateBack : EpjAction
    data object ClearSnackbar : EpjAction

    // Catalog & Market
    data object RefreshAll : EpjAction
    data class SwitchMarket(val marketCode: String) : EpjAction
    data class SelectCategory(val category: CategoryItem?) : EpjAction
    data class ChangeSort(val sort: ProductSortOption) : EpjAction
    data class ToggleInStock(val inStockOnly: Boolean) : EpjAction
    data object LoadMoreProducts : EpjAction
    data class UpdateSearchQuery(val query: String) : EpjAction
    data class ExecuteSearch(val query: String) : EpjAction

    // Product Detail & Reviews
    data class SelectVariation(val variationId: Int?) : EpjAction
    data class SubmitReview(val productId: Int, val rating: Int, val comment: String) : EpjAction

    // Auth & Profile & Addresses
    data class Login(val email: String, val password: String) : EpjAction
    data class Register(
        val firstName: String,
        val lastName: String,
        val email: String,
        val password: String,
        val phone: String
    ) : EpjAction
    data object Logout : EpjAction
    data class UpdateProfile(
        val firstName: String,
        val lastName: String,
        val phone: String,
        val preferredMarket: String
    ) : EpjAction
    data class SaveAddress(val address: CustomerAddress) : EpjAction
    data class DeleteAddress(val id: String) : EpjAction

    // Cart & Coupons
    data object RefreshCart : EpjAction
    data class AddToCart(val product: ProductItem, val quantity: Int = 1, val variationId: Int? = null) : EpjAction
    data class UpdateCartQuantity(val itemKey: String, val quantity: Int) : EpjAction
    data class RemoveCartItem(val itemKey: String) : EpjAction
    data object ClearCart : EpjAction
    data class ValidateCoupon(val code: String) : EpjAction
    data object ClearCoupon : EpjAction

    // Checkout & Payments
    data class RefreshShippingMethods(val country: String, val state: String, val postcode: String) : EpjAction
    data class SelectShippingMethod(val methodId: String) : EpjAction
    data class SelectPaymentMethod(val methodId: String) : EpjAction
    data class PlaceOrder(val request: CheckoutRequest) : EpjAction
    data object DismissCheckoutResult : EpjAction

    // Orders & Tracking
    data object RefreshOrders : EpjAction
    data object LoadMoreOrders : EpjAction
    data class CancelOrder(val orderId: Int) : EpjAction
    data class RefreshOrderTracking(val orderId: Int) : EpjAction

    // Wishlist
    data class ToggleWishlist(val product: ProductItem) : EpjAction
}
