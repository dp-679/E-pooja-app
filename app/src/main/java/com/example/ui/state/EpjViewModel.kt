package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.EpjDatabase
import com.example.data.local.TokenStore
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.CheckoutRequest
import com.example.data.model.CustomerAddress
import com.example.data.model.ProductItem
import com.example.data.remote.EpjNetworkClient
import com.example.data.remote.NetworkMonitor
import com.example.data.repository.ApiOutcome
import com.example.data.repository.EpjRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EpjViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenStore = TokenStore(application)
    private val database = EpjDatabase.getInstance(application)
    private val apiService = EpjNetworkClient.createService(tokenStore)
    private val repository = EpjRepository(apiService, database.epjDao(), tokenStore)

    private val _state = MutableStateFlow(EpjRootState())
    val state: StateFlow<EpjRootState> = _state.asStateFlow()

    init {
        observeConnectivity()
        observeRoomSlices()
        bootstrap()
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            NetworkMonitor.observeIsOnline(getApplication()).collect { online ->
                _state.update { it.copy(isOnline = online) }
            }
        }
    }

    private fun observeRoomSlices() {
        viewModelScope.launch {
            repository.categoriesFlow.collect { cats ->
                if (cats.isNotEmpty()) {
                    _state.update { s ->
                        s.copy(catalog = s.catalog.copy(categories = cats))
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.featuredFlow.collect { list ->
                if (list.isNotEmpty()) {
                    _state.update { s -> s.copy(catalog = s.catalog.copy(featured = list)) }
                }
            }
        }
        viewModelScope.launch {
            repository.newArrivalsFlow.collect { list ->
                if (list.isNotEmpty()) {
                    _state.update { s -> s.copy(catalog = s.catalog.copy(newArrivals = list)) }
                }
            }
        }
        viewModelScope.launch {
            repository.bestsellersFlow.collect { list ->
                if (list.isNotEmpty()) {
                    _state.update { s -> s.copy(catalog = s.catalog.copy(bestsellers = list)) }
                }
            }
        }
        viewModelScope.launch {
            repository.poojasFlow.collect { list ->
                if (list.isNotEmpty()) {
                    _state.update { s -> s.copy(catalog = s.catalog.copy(poojas = list)) }
                }
            }
        }
        viewModelScope.launch {
            repository.productsFlow.collect { list ->
                _state.update { s ->
                    if (s.catalog.catalogProducts.isEmpty() && list.isNotEmpty()) {
                        s.copy(catalog = s.catalog.copy(catalogProducts = list))
                    } else s
                }
            }
        }
        viewModelScope.launch {
            repository.cartItemsFlow.collect { items ->
                _state.update { s ->
                    val current = s.cart.cart
                    if (current.items.isEmpty() && items.isNotEmpty()) {
                        val sub = items.sumOf { it.lineTotal }
                        s.copy(
                            cart = s.cart.copy(
                                cart = current.copy(
                                    items = items,
                                    subtotal = sub,
                                    grandTotal = sub,
                                    itemCount = items.sumOf { it.quantity }
                                )
                            )
                        )
                    } else s
                }
            }
        }
        viewModelScope.launch {
            repository.wishlistFlow.collect { items ->
                _state.update { s -> s.copy(wishlist = s.wishlist.copy(items = items)) }
            }
        }
        viewModelScope.launch {
            repository.ordersFlow.collect { orders ->
                _state.update { s -> s.copy(orders = s.orders.copy(orders = orders)) }
            }
        }
        viewModelScope.launch {
            repository.addressesFlow.collect { addrs ->
                _state.update { s -> s.copy(auth = s.auth.copy(addresses = addrs)) }
            }
        }
        viewModelScope.launch {
            repository.profileFlow.collect { profile ->
                _state.update { s ->
                    if (profile != null) {
                        s.copy(auth = s.auth.copy(profile = profile))
                    } else s
                }
            }
        }
        viewModelScope.launch {
            repository.paymentMethodsFlow.collect { methods ->
                if (methods.isNotEmpty()) {
                    _state.update { s ->
                        s.copy(
                            checkout = s.checkout.copy(
                                paymentMethods = methods,
                                selectedPaymentId = s.checkout.selectedPaymentId ?: methods.firstOrNull()?.id
                            )
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.lastSyncFlow.collect { ts ->
                _state.update { s -> s.copy(catalog = s.catalog.copy(lastSyncedAt = ts)) }
            }
        }
        viewModelScope.launch {
            repository.accessTokenFlow.collect { token ->
                _state.update { s ->
                    s.copy(auth = s.auth.copy(isAuthenticated = !token.isNullOrBlank()))
                }
            }
        }
        viewModelScope.launch {
            repository.selectedMarketFlow.collect { market ->
                _state.update { s ->
                    s.copy(catalog = s.catalog.copy(selectedMarket = market))
                }
            }
        }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            repository.preloadSession()
            val hasToken = !tokenStore.getAccessTokenSync().isNullOrBlank()
            _state.update { s -> s.copy(auth = s.auth.copy(isAuthenticated = hasToken)) }
            refreshStorefront()
            if (hasToken) {
                refreshAuthenticatedData()
            }
        }
    }

    fun dispatch(action: EpjAction) {
        when (action) {
            is EpjAction.SelectTab -> {
                _state.update { it.copy(activeTab = action.tab, overlayStack = emptyList()) }
                when (action.tab) {
                    MainTab.CATALOG -> if (_state.value.catalog.catalogProducts.isEmpty()) loadCatalogProducts(reset = true)
                    MainTab.CART -> refreshCart()
                    MainTab.WISHLIST -> if (_state.value.auth.isAuthenticated) refreshWishlist()
                    MainTab.ACCOUNT -> if (_state.value.auth.isAuthenticated) refreshAuthenticatedData()
                    MainTab.HOME -> Unit
                }
            }
            is EpjAction.OpenProduct -> {
                _state.update { s ->
                    s.copy(overlayStack = s.overlayStack + OverlayScreen.ProductDetailRoute(action.productId))
                }
                loadProductDetail(action.productId)
            }
            EpjAction.OpenCheckout -> {
                _state.update { s ->
                    s.copy(
                        overlayStack = s.overlayStack + OverlayScreen.CheckoutRoute,
                        checkout = s.checkout.copy(error = null)
                    )
                }
                loadCheckoutMethods()
            }
            is EpjAction.OpenOrderDetail -> {
                _state.update { s ->
                    s.copy(overlayStack = s.overlayStack + OverlayScreen.OrderDetailRoute(action.orderId))
                }
                loadOrderDetail(action.orderId)
            }
            EpjAction.NavigateBack -> {
                _state.update { s ->
                    if (s.overlayStack.isNotEmpty()) {
                        s.copy(overlayStack = s.overlayStack.dropLast(1))
                    } else if (s.activeTab != MainTab.HOME) {
                        s.copy(activeTab = MainTab.HOME)
                    } else s
                }
            }
            EpjAction.ClearSnackbar -> _state.update { it.copy(snackbarMessage = null) }

            EpjAction.RefreshAll -> {
                viewModelScope.launch {
                    refreshStorefront()
                    if (_state.value.auth.isAuthenticated) refreshAuthenticatedData()
                }
            }
            is EpjAction.SwitchMarket -> switchMarket(action.marketCode)
            is EpjAction.SelectCategory -> selectCategory(action.category)
            is EpjAction.ChangeSort -> {
                _state.update { s -> s.copy(catalog = s.catalog.copy(sortOption = action.sort)) }
                loadCatalogProducts(reset = true)
            }
            is EpjAction.ToggleInStock -> {
                _state.update { s -> s.copy(catalog = s.catalog.copy(inStockOnly = action.inStockOnly)) }
                loadCatalogProducts(reset = true)
            }
            EpjAction.LoadMoreProducts -> loadCatalogProducts(reset = false)
            is EpjAction.UpdateSearchQuery -> {
                _state.update { s -> s.copy(catalog = s.catalog.copy(searchQuery = action.query)) }
            }
            is EpjAction.ExecuteSearch -> executeSearch(action.query)

            is EpjAction.SelectVariation -> {
                _state.update { s -> s.copy(productDetail = s.productDetail.copy(selectedVariationId = action.variationId)) }
            }
            is EpjAction.SubmitReview -> submitReview(action.productId, action.rating, action.comment)

            is EpjAction.Login -> performLogin(action.email, action.password)
            is EpjAction.Register -> performRegister(
                action.firstName, action.lastName, action.email, action.password, action.phone
            )
            EpjAction.Logout -> performLogout()
            is EpjAction.UpdateProfile -> performUpdateProfile(
                action.firstName, action.lastName, action.phone, action.preferredMarket
            )
            is EpjAction.SaveAddress -> performSaveAddress(action.address)
            is EpjAction.DeleteAddress -> performDeleteAddress(action.id)

            EpjAction.RefreshCart -> refreshCart()
            is EpjAction.AddToCart -> performAddToCart(action.product, action.quantity, action.variationId)
            is EpjAction.UpdateCartQuantity -> performUpdateCartQty(action.itemKey, action.quantity)
            is EpjAction.RemoveCartItem -> performRemoveCartItem(action.itemKey)
            EpjAction.ClearCart -> performClearCart()
            is EpjAction.ValidateCoupon -> performValidateCoupon(action.code)
            EpjAction.ClearCoupon -> {
                _state.update { s ->
                    s.copy(
                        cart = s.cart.copy(
                            couponValidation = null,
                            cart = s.cart.cart.copy(appliedCoupon = null)
                        ),
                        snackbarMessage = "Coupon cleared"
                    )
                }
            }

            is EpjAction.RefreshShippingMethods -> loadShippingMethods(action.country, action.state, action.postcode)
            is EpjAction.SelectShippingMethod -> {
                _state.update { s -> s.copy(checkout = s.checkout.copy(selectedShippingId = action.methodId)) }
            }
            is EpjAction.SelectPaymentMethod -> {
                _state.update { s -> s.copy(checkout = s.checkout.copy(selectedPaymentId = action.methodId)) }
            }
            is EpjAction.PlaceOrder -> performCheckout(action.request)
            EpjAction.DismissCheckoutResult -> {
                _state.update { s ->
                    s.copy(
                        checkout = s.checkout.copy(lastResult = null),
                        overlayStack = s.overlayStack.filterNot { it is OverlayScreen.CheckoutRoute }
                    )
                }
            }

            EpjAction.RefreshOrders -> refreshOrders(reset = true)
            EpjAction.LoadMoreOrders -> refreshOrders(reset = false)
            is EpjAction.CancelOrder -> performCancelOrder(action.orderId)
            is EpjAction.RefreshOrderTracking -> loadOrderTracking(action.orderId)

            is EpjAction.ToggleWishlist -> performToggleWishlist(action.product)
        }
    }

    private suspend fun refreshStorefront() {
        _state.update { s -> s.copy(catalog = s.catalog.copy(isLoadingHome = true, error = null)) }
        val configOutcome = repository.fetchConfig()
        val symbol = when (configOutcome) {
            is ApiOutcome.Success -> {
                _state.update { s ->
                    s.copy(
                        catalog = s.catalog.copy(
                            config = configOutcome.data,
                            selectedMarket = tokenStore.getMarketSync()
                        )
                    )
                }
                configOutcome.data.currencySymbol
            }
            is ApiOutcome.Error -> _state.value.currencySymbol
        }

        viewModelScope.launch {
            val homeJob = async { repository.fetchHome(symbol) }
            val catsJob = async { repository.fetchCategories() }
            val featuredJob = async { repository.fetchFeatured(symbol) }
            val newArrJob = async { repository.fetchNewArrivals(symbol) }
            val bestJob = async { repository.fetchBestsellers(symbol) }
            val cartJob = async { repository.fetchCart(symbol) }
            val payJob = async { repository.fetchPaymentMethods() }

            val homeRes = homeJob.await()
            val catsRes = catsJob.await()
            val featuredRes = featuredJob.await()
            val newArrRes = newArrJob.await()
            val bestRes = bestJob.await()
            val cartRes = cartJob.await()
            val payRes = payJob.await()

            _state.update { s ->
                val homePayload = (homeRes as? ApiOutcome.Success)?.data
                val categories = (catsRes as? ApiOutcome.Success)?.data?.takeIf { it.isNotEmpty() }
                    ?: homePayload?.categories?.takeIf { it.isNotEmpty() }
                    ?: s.catalog.categories
                val featured = (featuredRes as? ApiOutcome.Success)?.data?.takeIf { it.isNotEmpty() }
                    ?: homePayload?.featured?.takeIf { it.isNotEmpty() }
                    ?: s.catalog.featured
                val newArrivals = (newArrRes as? ApiOutcome.Success)?.data?.takeIf { it.isNotEmpty() }
                    ?: homePayload?.newArrivals?.takeIf { it.isNotEmpty() }
                    ?: s.catalog.newArrivals
                val bestsellers = (bestRes as? ApiOutcome.Success)?.data?.takeIf { it.isNotEmpty() }
                    ?: homePayload?.bestsellers?.takeIf { it.isNotEmpty() }
                    ?: s.catalog.bestsellers
                val poojas = homePayload?.poojas?.takeIf { it.isNotEmpty() } ?: s.catalog.poojas
                val banners = homePayload?.banners?.takeIf { it.isNotEmpty() } ?: s.catalog.banners

                val errorMsg = if (homeRes is ApiOutcome.Error && categories.isEmpty() && featured.isEmpty()) {
                    homeRes.message
                } else null

                val updatedCart = (cartRes as? ApiOutcome.Success)?.data ?: s.cart.cart
                val updatedPay = (payRes as? ApiOutcome.Success)?.data?.takeIf { it.isNotEmpty() }
                    ?: s.checkout.paymentMethods

                s.copy(
                    catalog = s.catalog.copy(
                        banners = banners,
                        categories = categories,
                        featured = featured,
                        newArrivals = newArrivals,
                        bestsellers = bestsellers,
                        poojas = poojas,
                        isLoadingHome = false,
                        error = errorMsg
                    ),
                    cart = s.cart.copy(cart = updatedCart),
                    checkout = s.checkout.copy(
                        paymentMethods = updatedPay,
                        selectedPaymentId = s.checkout.selectedPaymentId ?: updatedPay.firstOrNull()?.id
                    )
                )
            }
            loadCatalogProducts(reset = true)
        }
    }

    private fun refreshAuthenticatedData() {
        viewModelScope.launch {
            val symbol = _state.value.currencySymbol
            listOf(
                async {
                    when (val me = repository.fetchAuthMe()) {
                        is ApiOutcome.Success -> _state.update { s ->
                            s.copy(auth = s.auth.copy(profile = me.data, isAuthenticated = true))
                        }
                        is ApiOutcome.Error -> if (me.code == 401) {
                            repository.logout()
                            _state.update { s -> s.copy(auth = AuthSlice(isAuthenticated = false)) }
                        }
                    }
                },
                async {
                    when (val prof = repository.fetchCustomerProfile()) {
                        is ApiOutcome.Success -> _state.update { s ->
                            s.copy(auth = s.auth.copy(profile = prof.data))
                        }
                        is ApiOutcome.Error -> Unit
                    }
                },
                async { repository.fetchAddresses() },
                async { repository.fetchOrders(symbol) },
                async { repository.fetchWishlist(symbol) }
            ).awaitAll()
        }
    }

    private fun switchMarket(marketCode: String) {
        viewModelScope.launch {
            repository.setMarket(marketCode)
            _state.update { s ->
                s.copy(
                    catalog = s.catalog.copy(selectedMarket = marketCode),
                    snackbarMessage = "Market switched to $marketCode — syncing prices"
                )
            }
            refreshStorefront()
        }
    }

    private fun selectCategory(category: CategoryItem?) {
        _state.update { s ->
            s.copy(
                activeTab = MainTab.CATALOG,
                overlayStack = emptyList(),
                catalog = s.catalog.copy(
                    selectedCategory = category,
                    subcategories = category?.subcategories.orEmpty(),
                    searchQuery = "",
                    searchResults = emptyList()
                )
            )
        }
        if (category != null) {
            viewModelScope.launch {
                when (val detail = repository.fetchCategoryDetail(category.id)) {
                    is ApiOutcome.Success -> _state.update { s ->
                        s.copy(
                            catalog = s.catalog.copy(
                                selectedCategory = detail.data,
                                subcategories = detail.data.subcategories
                            )
                        )
                    }
                    is ApiOutcome.Error -> Unit
                }
            }
        }
        loadCatalogProducts(reset = true)
    }

    private fun loadCatalogProducts(reset: Boolean) {
        val catSlice = _state.value.catalog
        if (catSlice.isLoadingCatalog) return
        val targetPage = if (reset) 1 else catSlice.catalogPage + 1
        if (!reset && targetPage > catSlice.catalogTotalPages) return

        viewModelScope.launch {
            _state.update { s -> s.copy(catalog = s.catalog.copy(isLoadingCatalog = true)) }
            val res = repository.fetchProducts(
                page = targetPage,
                perPage = 16,
                categoryId = catSlice.selectedCategory?.id,
                orderBy = catSlice.sortOption.orderBy,
                order = catSlice.sortOption.order,
                inStock = if (catSlice.inStockOnly) true else null,
                currencySymbol = _state.value.currencySymbol
            )
            when (res) {
                is ApiOutcome.Success -> _state.update { s ->
                    val merged = if (reset) res.data.products else (s.catalog.catalogProducts + res.data.products).distinctBy { it.id }
                    s.copy(
                        catalog = s.catalog.copy(
                            catalogProducts = merged,
                            catalogPage = res.data.page,
                            catalogTotalPages = res.data.totalPages,
                            isLoadingCatalog = false,
                            error = null
                        )
                    )
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(catalog = s.catalog.copy(isLoadingCatalog = false, error = res.message))
                }
            }
        }
    }

    private fun executeSearch(query: String) {
        val clean = query.trim()
        _state.update { s ->
            s.copy(
                activeTab = MainTab.CATALOG,
                catalog = s.catalog.copy(searchQuery = clean, isSearching = clean.isNotEmpty())
            )
        }
        if (clean.isEmpty()) {
            _state.update { s ->
                s.copy(catalog = s.catalog.copy(searchResults = emptyList(), searchSuggestions = emptyList(), isSearching = false))
            }
            return
        }
        viewModelScope.launch {
            when (val res = repository.searchProducts(clean, _state.value.currencySymbol)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(
                        catalog = s.catalog.copy(
                            searchResults = res.data.products,
                            searchSuggestions = res.data.suggestions,
                            isSearching = false
                        )
                    )
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(
                        catalog = s.catalog.copy(isSearching = false),
                        snackbarMessage = res.message
                    )
                }
            }
        }
    }

    private fun loadProductDetail(productId: Int) {
        viewModelScope.launch {
            _state.update { s ->
                s.copy(productDetail = ProductDetailSlice(productId = productId, isLoading = true))
            }
            val symbol = _state.value.currencySymbol
            val detailJob = async { repository.fetchProductDetail(productId, symbol) }
            val relatedJob = async { repository.fetchRelatedProducts(productId, symbol) }
            val reviewsJob = async { repository.fetchProductReviews(productId) }

            val detailRes = detailJob.await()
            val relatedRes = relatedJob.await()
            val reviewsRes = reviewsJob.await()

            _state.update { s ->
                val detail = (detailRes as? ApiOutcome.Success)?.data
                s.copy(
                    productDetail = s.productDetail.copy(
                        detail = detail,
                        related = (relatedRes as? ApiOutcome.Success)?.data.orEmpty(),
                        reviews = (reviewsRes as? ApiOutcome.Success)?.data ?: s.productDetail.reviews,
                        selectedVariationId = detail?.variations?.firstOrNull()?.id,
                        isLoading = false,
                        error = (detailRes as? ApiOutcome.Error)?.message
                    )
                )
            }
        }
    }

    private fun submitReview(productId: Int, rating: Int, comment: String) {
        if (!_state.value.auth.isAuthenticated) {
            _state.update { it.copy(snackbarMessage = "Please sign in on the Devotee tab to submit a review.") }
            return
        }
        if (comment.trim().length < 4) {
            _state.update { it.copy(snackbarMessage = "Please enter a brief review comment.") }
            return
        }
        viewModelScope.launch {
            _state.update { s -> s.copy(productDetail = s.productDetail.copy(isSubmittingReview = true)) }
            when (val res = repository.submitProductReview(productId, rating, comment)) {
                is ApiOutcome.Success -> {
                    val refreshed = repository.fetchProductReviews(productId)
                    _state.update { s ->
                        s.copy(
                            productDetail = s.productDetail.copy(
                                isSubmittingReview = false,
                                reviews = (refreshed as? ApiOutcome.Success)?.data ?: s.productDetail.reviews
                            ),
                            snackbarMessage = res.data
                        )
                    }
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(
                        productDetail = s.productDetail.copy(isSubmittingReview = false),
                        snackbarMessage = res.message
                    )
                }
            }
        }
    }

    private fun performLogin(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _state.update { s -> s.copy(auth = s.auth.copy(authError = "Email and password are required.")) }
            return
        }
        viewModelScope.launch {
            _state.update { s -> s.copy(auth = s.auth.copy(isAuthBusy = true, authError = null)) }
            when (val res = repository.login(email, password)) {
                is ApiOutcome.Success -> {
                    _state.update { s ->
                        s.copy(
                            auth = s.auth.copy(
                                isAuthenticated = true,
                                profile = res.data,
                                isAuthBusy = false,
                                authError = null
                            ),
                            snackbarMessage = "Namaste, ${res.data.fullName}!"
                        )
                    }
                    refreshAuthenticatedData()
                    refreshCart()
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(auth = s.auth.copy(isAuthBusy = false, authError = res.message))
                }
            }
        }
    }

    private fun performRegister(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        phone: String
    ) {
        if (firstName.isBlank() || email.isBlank() || password.length < 6) {
            _state.update { s ->
                s.copy(auth = s.auth.copy(authError = "Enter your name, valid email, and password (6+ characters)."))
            }
            return
        }
        viewModelScope.launch {
            _state.update { s -> s.copy(auth = s.auth.copy(isAuthBusy = true, authError = null)) }
            when (val res = repository.register(firstName, lastName, email, password, phone)) {
                is ApiOutcome.Success -> {
                    _state.update { s ->
                        s.copy(
                            auth = s.auth.copy(
                                isAuthenticated = true,
                                profile = res.data,
                                isAuthBusy = false,
                                authError = null
                            ),
                            snackbarMessage = "Account created! Welcome, ${res.data.fullName}."
                        )
                    }
                    refreshAuthenticatedData()
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(auth = s.auth.copy(isAuthBusy = false, authError = res.message))
                }
            }
        }
    }

    private fun performLogout() {
        viewModelScope.launch {
            repository.logout()
            _state.update { s ->
                s.copy(
                    auth = AuthSlice(isAuthenticated = false),
                    orders = OrdersSlice(),
                    wishlist = WishlistSlice(),
                    snackbarMessage = "Signed out safely."
                )
            }
        }
    }

    private fun performUpdateProfile(
        firstName: String,
        lastName: String,
        phone: String,
        preferredMarket: String
    ) {
        viewModelScope.launch {
            _state.update { s -> s.copy(auth = s.auth.copy(isProfileUpdating = true)) }
            when (val res = repository.updateCustomerProfile(firstName, lastName, phone, preferredMarket)) {
                is ApiOutcome.Success -> {
                    repository.setMarket(preferredMarket)
                    _state.update { s ->
                        s.copy(
                            auth = s.auth.copy(profile = res.data, isProfileUpdating = false),
                            snackbarMessage = "Devotee profile updated and saved."
                        )
                    }
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(
                        auth = s.auth.copy(isProfileUpdating = false),
                        snackbarMessage = res.message
                    )
                }
            }
        }
    }

    private fun performSaveAddress(address: CustomerAddress) {
        if (address.line1.isBlank() || address.city.isBlank() || address.postcode.isBlank()) {
            _state.update { it.copy(snackbarMessage = "Street address, city, and postal code are required.") }
            return
        }
        viewModelScope.launch {
            when (val res = repository.saveAddress(address)) {
                is ApiOutcome.Success -> {
                    repository.fetchAddresses()
                    _state.update { it.copy(snackbarMessage = "Address saved to your account.") }
                }
                is ApiOutcome.Error -> _state.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    private fun performDeleteAddress(id: String) {
        viewModelScope.launch {
            when (val res = repository.deleteAddress(id)) {
                is ApiOutcome.Success -> _state.update { it.copy(snackbarMessage = "Address removed.") }
                is ApiOutcome.Error -> _state.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    private fun refreshCart() {
        viewModelScope.launch {
            _state.update { s -> s.copy(cart = s.cart.copy(isSyncing = true, error = null)) }
            when (val res = repository.fetchCart(_state.value.currencySymbol)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(cart = s.cart.copy(cart = res.data, isSyncing = false))
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(cart = s.cart.copy(isSyncing = false, error = res.message))
                }
            }
        }
    }

    private fun performAddToCart(product: ProductItem, quantity: Int, variationId: Int?) {
        viewModelScope.launch {
            _state.update { s -> s.copy(cart = s.cart.copy(isSyncing = true)) }
            when (val res = repository.addToCart(product.id, quantity, variationId, _state.value.currencySymbol)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(
                        cart = s.cart.copy(cart = res.data, isSyncing = false),
                        snackbarMessage = "Added \"${product.name}\" to cart"
                    )
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(
                        cart = s.cart.copy(isSyncing = false),
                        snackbarMessage = res.message
                    )
                }
            }
        }
    }

    private fun performUpdateCartQty(itemKey: String, quantity: Int) {
        if (quantity <= 0) {
            performRemoveCartItem(itemKey)
            return
        }
        viewModelScope.launch {
            _state.update { s -> s.copy(cart = s.cart.copy(isSyncing = true)) }
            when (val res = repository.updateCartItem(itemKey, quantity, _state.value.currencySymbol)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(cart = s.cart.copy(cart = res.data, isSyncing = false))
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(cart = s.cart.copy(isSyncing = false), snackbarMessage = res.message)
                }
            }
        }
    }

    private fun performRemoveCartItem(itemKey: String) {
        viewModelScope.launch {
            _state.update { s -> s.copy(cart = s.cart.copy(isSyncing = true)) }
            when (val res = repository.removeCartItem(itemKey, _state.value.currencySymbol)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(cart = s.cart.copy(cart = res.data, isSyncing = false), snackbarMessage = "Item removed")
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(cart = s.cart.copy(isSyncing = false), snackbarMessage = res.message)
                }
            }
        }
    }

    private fun performClearCart() {
        viewModelScope.launch {
            _state.update { s -> s.copy(cart = s.cart.copy(isSyncing = true)) }
            when (val res = repository.clearCart(_state.value.currencySymbol)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(
                        cart = CartSlice(cart = CartState(currencySymbol = _state.value.currencySymbol)),
                        snackbarMessage = "Cart cleared"
                    )
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(cart = s.cart.copy(isSyncing = false), snackbarMessage = res.message)
                }
            }
        }
    }

    private fun performValidateCoupon(code: String) {
        val clean = code.trim().uppercase()
        if (clean.isBlank()) {
            _state.update { it.copy(snackbarMessage = "Enter a coupon code first.") }
            return
        }
        viewModelScope.launch {
            _state.update { s -> s.copy(cart = s.cart.copy(isValidatingCoupon = true)) }
            when (val res = repository.validateCoupon(clean, _state.value.cart.cart.subtotal)) {
                is ApiOutcome.Success -> {
                    _state.update { s ->
                        s.copy(
                            cart = s.cart.copy(isValidatingCoupon = false, couponValidation = res.data),
                            snackbarMessage = res.data.message.ifBlank {
                                if (res.data.valid) "Coupon $clean validated!" else "Coupon $clean is not eligible."
                            }
                        )
                    }
                    refreshCart()
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(cart = s.cart.copy(isValidatingCoupon = false), snackbarMessage = res.message)
                }
            }
        }
    }

    private fun loadCheckoutMethods() {
        val defaultAddr = _state.value.auth.addresses.firstOrNull()
        loadShippingMethods(
            country = defaultAddr?.country?.ifBlank { _state.value.catalog.selectedMarket } ?: _state.value.catalog.selectedMarket,
            state = defaultAddr?.state.orEmpty(),
            postcode = defaultAddr?.postcode.orEmpty()
        )
        viewModelScope.launch {
            _state.update { s -> s.copy(checkout = s.checkout.copy(isLoadingMethods = true)) }
            when (val payRes = repository.fetchPaymentMethods()) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(
                        checkout = s.checkout.copy(
                            paymentMethods = payRes.data,
                            selectedPaymentId = s.checkout.selectedPaymentId ?: payRes.data.firstOrNull()?.id,
                            isLoadingMethods = false
                        )
                    )
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(checkout = s.checkout.copy(isLoadingMethods = false))
                }
            }
        }
    }

    private fun loadShippingMethods(country: String, state: String, postcode: String) {
        viewModelScope.launch {
            _state.update { s -> s.copy(checkout = s.checkout.copy(isLoadingMethods = true)) }
            when (val res = repository.fetchShippingMethods(country, state, postcode)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(
                        checkout = s.checkout.copy(
                            shippingMethods = res.data,
                            selectedShippingId = s.checkout.selectedShippingId ?: res.data.firstOrNull()?.id,
                            isLoadingMethods = false
                        )
                    )
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(checkout = s.checkout.copy(isLoadingMethods = false))
                }
            }
        }
    }

    private fun performCheckout(request: CheckoutRequest) {
        if (request.shippingAddress.line1.isBlank() || request.shippingAddress.city.isBlank() || request.shippingAddress.postcode.isBlank()) {
            _state.update { s -> s.copy(checkout = s.checkout.copy(error = "Please complete your shipping address.")) }
            return
        }
        if (request.paymentMethodId.isBlank()) {
            _state.update { s -> s.copy(checkout = s.checkout.copy(error = "Please select a payment method.")) }
            return
        }
        viewModelScope.launch {
            _state.update { s -> s.copy(checkout = s.checkout.copy(isPlacingOrder = true, error = null)) }
            when (val res = repository.checkout(request)) {
                is ApiOutcome.Success -> {
                    _state.update { s ->
                        s.copy(
                            checkout = s.checkout.copy(isPlacingOrder = false, lastResult = res.data),
                            cart = CartSlice(cart = CartState(currencySymbol = _state.value.currencySymbol)),
                            snackbarMessage = "Order ${res.data.orderNumber} placed!"
                        )
                    }
                    if (_state.value.auth.isAuthenticated) {
                        refreshOrders()
                    }
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(checkout = s.checkout.copy(isPlacingOrder = false, error = res.message))
                }
            }
        }
    }

    private fun refreshOrders(reset: Boolean = true) {
        val slice = _state.value.orders
        if (slice.isLoadingOrders) return
        val nextPage = if (reset) 1 else slice.ordersPage + 1
        viewModelScope.launch {
            _state.update { s -> s.copy(orders = s.orders.copy(isLoadingOrders = true, error = null)) }
            when (val res = repository.fetchOrders(_state.value.currencySymbol, page = nextPage, perPage = 20)) {
                is ApiOutcome.Success -> _state.update { s ->
                    val merged = if (reset) res.data else (s.orders.orders + res.data).distinctBy { it.id }
                    s.copy(
                        orders = s.orders.copy(
                            orders = merged,
                            ordersPage = nextPage,
                            ordersHasMore = res.data.size >= 20,
                            isLoadingOrders = false
                        )
                    )
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(orders = s.orders.copy(isLoadingOrders = false, error = res.message))
                }
            }
        }
    }

    private fun loadOrderDetail(orderId: Int) {
        viewModelScope.launch {
            _state.update { s -> s.copy(orders = s.orders.copy(isLoadingDetail = true, selectedOrderDetail = null, tracking = null, error = null)) }
            val detailJob = async { repository.fetchOrderDetail(orderId, _state.value.currencySymbol) }
            val trackJob = async { repository.fetchOrderTracking(orderId) }
            val detailRes = detailJob.await()
            val trackRes = trackJob.await()
            _state.update { s ->
                s.copy(
                    orders = s.orders.copy(
                        selectedOrderDetail = (detailRes as? ApiOutcome.Success)?.data,
                        tracking = (trackRes as? ApiOutcome.Success)?.data,
                        isLoadingDetail = false,
                        error = (detailRes as? ApiOutcome.Error)?.message
                    )
                )
            }
        }
    }

    private fun loadOrderTracking(orderId: Int) {
        viewModelScope.launch {
            when (val res = repository.fetchOrderTracking(orderId)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(orders = s.orders.copy(tracking = res.data), snackbarMessage = "Tracking refreshed")
                }
                is ApiOutcome.Error -> _state.update { it.copy(snackbarMessage = res.message) }
            }
        }
    }

    private fun performCancelOrder(orderId: Int) {
        viewModelScope.launch {
            _state.update { s -> s.copy(orders = s.orders.copy(isCancelling = true)) }
            when (val res = repository.cancelOrder(orderId)) {
                is ApiOutcome.Success -> {
                    _state.update { s ->
                        s.copy(
                            orders = s.orders.copy(isCancelling = false),
                            snackbarMessage = res.data
                        )
                    }
                    loadOrderDetail(orderId)
                    refreshOrders()
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(
                        orders = s.orders.copy(isCancelling = false),
                        snackbarMessage = res.message
                    )
                }
            }
        }
    }

    private fun refreshWishlist() {
        viewModelScope.launch {
            _state.update { s -> s.copy(wishlist = s.wishlist.copy(isSyncing = true)) }
            when (val res = repository.fetchWishlist(_state.value.currencySymbol)) {
                is ApiOutcome.Success -> _state.update { s ->
                    s.copy(wishlist = s.wishlist.copy(items = res.data, isSyncing = false))
                }
                is ApiOutcome.Error -> _state.update { s ->
                    s.copy(wishlist = s.wishlist.copy(isSyncing = false))
                }
            }
        }
    }

    private fun performToggleWishlist(product: ProductItem) {
        if (!_state.value.auth.isAuthenticated) {
            _state.update { it.copy(snackbarMessage = "Sign in on the Devotee tab to save offerings to your wishlist.") }
            return
        }
        val exists = product.id in _state.value.wishlist.productIds
        viewModelScope.launch {
            val outcome = if (exists) {
                repository.removeFromWishlist(product.id)
            } else {
                repository.addToWishlist(product)
            }
            when (outcome) {
                is ApiOutcome.Success -> _state.update {
                    it.copy(
                        snackbarMessage = if (exists) "Removed from saved offerings" else "Saved \"${product.name}\" to wishlist"
                    )
                }
                is ApiOutcome.Error -> _state.update { it.copy(snackbarMessage = outcome.message) }
            }
        }
    }
}
