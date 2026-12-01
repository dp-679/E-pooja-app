package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CartLineItem
import com.example.data.model.CheckoutRequest
import com.example.data.model.CustomerAddress
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductCard
import com.example.ui.components.RemoteOrFallbackImage
import com.example.ui.components.formatCurrency
import com.example.ui.state.EpjAction
import com.example.ui.state.EpjRootState
import com.example.ui.state.MainTab

@Composable
fun WishlistScreen(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("wishlist_screen")
    ) {
        Text(
            text = "Saved Offerings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        if (!state.auth.isAuthenticated) {
            EmptyStateView(
                title = "Sign In to Sync Wishlist",
                subtitle = "Keep your favorite idols, pooja kits, and sacred essentials synced across devices.",
                imageRes = R.drawable.img_devotee_sanctuary,
                ctaLabel = stringResource(R.string.sign_in),
                onCtaClick = { onAction(EpjAction.SelectTab(MainTab.ACCOUNT)) }
            )
        } else if (state.wishlist.items.isEmpty()) {
            EmptyStateView(
                title = "Your Sanctuary List is Empty",
                subtitle = "Tap the heart icon on any sacred offering to bookmark it for upcoming rituals.",
                ctaLabel = "Explore Offerings",
                onCtaClick = { onAction(EpjAction.SelectTab(MainTab.CATALOG)) }
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.wishlist.items, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        isWishlisted = true,
                        onClick = { onAction(EpjAction.OpenProduct(product.id)) },
                        onToggleWishlist = { onAction(EpjAction.ToggleWishlist(product)) },
                        onAddToCart = { onAction(EpjAction.AddToCart(product)) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val cartSlice = state.cart
    val cart = cartSlice.cart
    var couponCode by remember { mutableStateOf(cart.appliedCoupon.orEmpty()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("cart_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Offering Cart", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "${cart.itemCount} item(s) • Server-verified totals",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (cart.items.isNotEmpty()) {
                TextButton(
                    onClick = { onAction(EpjAction.ClearCart) },
                    modifier = Modifier.testTag("cart_clear_btn")
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (cartSlice.isSyncing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (cart.items.isEmpty()) {
            EmptyStateView(
                title = "Your Pooja Basket is Empty",
                subtitle = "Add brass diyas, sacred kits, incense, or rudraksha from the live catalog.",
                ctaLabel = "Browse Catalog",
                onCtaClick = { onAction(EpjAction.SelectTab(MainTab.CATALOG)) }
            )
        } else {
            PullToRefreshBox(
                isRefreshing = cartSlice.isSyncing,
                onRefresh = { onAction(EpjAction.RefreshCart) },
                modifier = Modifier.weight(1f)
            ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cart.items, key = { it.itemKey }) { item ->
                    CartItemRow(
                        item = item,
                        currencySymbol = cart.currencySymbol,
                        onIncrement = { onAction(EpjAction.UpdateCartQuantity(item.itemKey, item.quantity + 1)) },
                        onDecrement = { onAction(EpjAction.UpdateCartQuantity(item.itemKey, item.quantity - 1)) },
                        onRemove = { onAction(EpjAction.RemoveCartItem(item.itemKey)) },
                        onOpenProduct = { if (item.productId > 0) onAction(EpjAction.OpenProduct(item.productId)) }
                    )
                }

                // Coupon Validation Card (POST /coupons/validate)
                item(key = "coupon_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text("Apply Auspicious Coupon", style = MaterialTheme.typography.titleSmall)
                                }
                                if (cartSlice.couponValidation != null || !cart.appliedCoupon.isNullOrBlank()) {
                                    TextButton(
                                        onClick = {
                                            couponCode = ""
                                            onAction(EpjAction.ClearCoupon)
                                        },
                                        modifier = Modifier.testTag("clear_coupon_btn")
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove coupon", modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Remove")
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = couponCode,
                                    onValueChange = { couponCode = it.uppercase() },
                                    placeholder = { Text("Enter coupon code") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("coupon_input")
                                )
                                Button(
                                    onClick = { onAction(EpjAction.ValidateCoupon(couponCode)) },
                                    enabled = !cartSlice.isValidatingCoupon && couponCode.isNotBlank(),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("apply_coupon_btn")
                                ) {
                                    Text(if (cartSlice.isValidatingCoupon) "Checking…" else "Apply")
                                }
                            }
                            cartSlice.couponValidation?.let { cv ->
                                Text(
                                    text = cv.message.ifBlank {
                                        if (cv.valid) "Coupon ${cv.code} valid!" else "Coupon ${cv.code} not eligible."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (cv.valid) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Authoritative Server Totals Breakdown
                item(key = "totals_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Order Summary", style = MaterialTheme.typography.titleMedium)
                            SummaryRow("Subtotal", formatCurrency(cart.subtotal, cart.currencySymbol))
                            if (cart.discountTotal > 0) {
                                SummaryRow(
                                    "Discount",
                                    "-${formatCurrency(cart.discountTotal, cart.currencySymbol)}",
                                    highlight = true
                                )
                            }
                            SummaryRow(
                                "Shipping",
                                if (cart.shippingTotal > 0) formatCurrency(cart.shippingTotal, cart.currencySymbol) else "Calculated at checkout"
                            )
                            if (cart.taxTotal > 0) {
                                SummaryRow("Tax", formatCurrency(cart.taxTotal, cart.currencySymbol))
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    text = formatCurrency(cart.grandTotal, cart.currencySymbol),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item(key = "checkout_cta") {
                    Button(
                        onClick = { onAction(EpjAction.OpenCheckout) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("proceed_checkout_btn")
                    ) {
                        Icon(Icons.Filled.ShoppingCartCheckout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.checkout))
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartLineItem,
    currencySymbol: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
    onOpenProduct: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RemoteOrFallbackImage(
                url = item.imageUrl,
                contentDescription = item.name,
                fallbackRes = R.drawable.img_empty_offerings,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenProduct)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.variantLabel.isNotBlank()) {
                    Text(
                        text = item.variantLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatCurrency(item.lineTotal, currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onDecrement, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                    }
                    Text(item.quantity.toString(), style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = onIncrement, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Remove item",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onAction(EpjAction.NavigateBack) }

    val checkout = state.checkout
    val context = LocalContext.current
    val defaultAddr = state.auth.addresses.firstOrNull { it.type == "shipping" } ?: state.auth.addresses.firstOrNull()
    val defaultBilling = state.auth.addresses.firstOrNull { it.type == "billing" }
    val profile = state.auth.profile

    var firstName by remember(defaultAddr, profile) { mutableStateOf(defaultAddr?.firstName?.ifBlank { profile?.firstName.orEmpty() } ?: profile?.firstName.orEmpty()) }
    var lastName by remember(defaultAddr, profile) { mutableStateOf(defaultAddr?.lastName?.ifBlank { profile?.lastName.orEmpty() } ?: profile?.lastName.orEmpty()) }
    var email by remember(defaultAddr, profile) { mutableStateOf(defaultAddr?.email?.ifBlank { profile?.email.orEmpty() } ?: profile?.email.orEmpty()) }
    var phone by remember(defaultAddr, profile) { mutableStateOf(defaultAddr?.phone?.ifBlank { profile?.phone.orEmpty() } ?: profile?.phone.orEmpty()) }
    var line1 by remember(defaultAddr) { mutableStateOf(defaultAddr?.line1.orEmpty()) }
    var city by remember(defaultAddr) { mutableStateOf(defaultAddr?.city.orEmpty()) }
    var stateField by remember(defaultAddr) { mutableStateOf(defaultAddr?.state.orEmpty()) }
    var postcode by remember(defaultAddr) { mutableStateOf(defaultAddr?.postcode.orEmpty()) }
    var country by remember(defaultAddr, state.catalog.selectedMarket) {
        mutableStateOf(defaultAddr?.country?.ifBlank { state.catalog.selectedMarket } ?: state.catalog.selectedMarket)
    }

    var separateBilling by remember { mutableStateOf(false) }
    var billFirst by remember(defaultBilling, profile) { mutableStateOf(defaultBilling?.firstName ?: profile?.firstName.orEmpty()) }
    var billLast by remember(defaultBilling, profile) { mutableStateOf(defaultBilling?.lastName ?: profile?.lastName.orEmpty()) }
    var billLine1 by remember(defaultBilling) { mutableStateOf(defaultBilling?.line1.orEmpty()) }
    var billCity by remember(defaultBilling) { mutableStateOf(defaultBilling?.city.orEmpty()) }
    var billState by remember(defaultBilling) { mutableStateOf(defaultBilling?.state.orEmpty()) }
    var billPostcode by remember(defaultBilling) { mutableStateOf(defaultBilling?.postcode.orEmpty()) }
    var billCountry by remember(defaultBilling, state.catalog.selectedMarket) {
        mutableStateOf(defaultBilling?.country?.ifBlank { state.catalog.selectedMarket } ?: state.catalog.selectedMarket)
    }

    var customerNote by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("checkout_screen"),
        topBar = {
            TopAppBar(
                title = { Text("Sacred Checkout", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = { onAction(EpjAction.NavigateBack) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val confirmed = checkout.lastResult
        if (confirmed != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Order confirmed",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text("Order ${confirmed.orderNumber} Confirmed", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = confirmed.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (confirmed.total.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Total: ${confirmed.total} • Status: ${confirmed.status}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(24.dp))
                if (confirmed.paymentUrl.startsWith("https://", ignoreCase = true)) {
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(confirmed.paymentUrl))
                                context.startActivity(intent)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("complete_online_payment_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Complete Online Payment")
                    }
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedButton(
                    onClick = {
                        onAction(EpjAction.DismissCheckoutResult)
                        if (state.auth.isAuthenticated && confirmed.orderId > 0) {
                            onAction(EpjAction.OpenOrderDetail(confirmed.orderId))
                        } else {
                            onAction(EpjAction.SelectTab(MainTab.HOME))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("checkout_done_btn")
                ) {
                    Text(if (state.auth.isAuthenticated) "Verify Payment & View Order" else "Return Home")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Saved Addresses Quick Fill
                if (state.auth.addresses.isNotEmpty()) {
                    item(key = "saved_addrs") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Use Saved Address", style = MaterialTheme.typography.titleSmall)
                            state.auth.addresses.forEach { saved ->
                                Surface(
                                    onClick = {
                                        firstName = saved.firstName
                                        lastName = saved.lastName
                                        line1 = saved.line1
                                        city = saved.city
                                        stateField = saved.state
                                        postcode = saved.postcode
                                        country = saved.country
                                        if (saved.phone.isNotBlank()) phone = saved.phone
                                        if (saved.email.isNotBlank()) email = saved.email
                                        onAction(EpjAction.RefreshShippingMethods(saved.country, saved.state, saved.postcode))
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "${saved.type.uppercase()}: ${saved.formattedSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Shipping & Billing Address Form
                item(key = "address_form") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Delivery & Billing Details", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = firstName,
                                    onValueChange = { firstName = it },
                                    label = { Text("First Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = lastName,
                                    onValueChange = { lastName = it },
                                    label = { Text("Last Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = line1,
                                onValueChange = { line1 = it },
                                label = { Text("Street Address") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = city,
                                    onValueChange = { city = it },
                                    label = { Text("City") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = stateField,
                                    onValueChange = { stateField = it },
                                    label = { Text("State") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = postcode,
                                    onValueChange = { postcode = it },
                                    label = { Text("PIN / Postcode") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = country,
                                    onValueChange = { country = it.uppercase().take(2) },
                                    label = { Text("Country") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.7f)
                                )
                            }
                            OutlinedButton(
                                onClick = { onAction(EpjAction.RefreshShippingMethods(country, stateField, postcode)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Fetch Shipping Rates for Destination")
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Billing address differs from shipping",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = separateBilling,
                                    onCheckedChange = { separateBilling = it },
                                    modifier = Modifier.testTag("separate_billing_switch")
                                )
                            }

                            if (separateBilling) {
                                Text("Billing Address", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = billFirst,
                                        onValueChange = { billFirst = it },
                                        label = { Text("First Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = billLast,
                                        onValueChange = { billLast = it },
                                        label = { Text("Last Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = billLine1,
                                    onValueChange = { billLine1 = it },
                                    label = { Text("Billing Street Address") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = billCity,
                                        onValueChange = { billCity = it },
                                        label = { Text("City") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = billState,
                                        onValueChange = { billState = it },
                                        label = { Text("State") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = billPostcode,
                                        onValueChange = { billPostcode = it },
                                        label = { Text("PIN / Postcode") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = billCountry,
                                        onValueChange = { billCountry = it.uppercase().take(2) },
                                        label = { Text("Country") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.7f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Shipping Methods (GET /shipping/methods)
                item(key = "shipping_methods") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Shipping Method", style = MaterialTheme.typography.titleMedium)
                            }
                            if (checkout.isLoadingMethods) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            if (checkout.shippingMethods.isEmpty()) {
                                Text(
                                    "Enter your destination postcode and tap Fetch Shipping Rates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                checkout.shippingMethods.forEach { method ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { onAction(EpjAction.SelectShippingMethod(method.id)) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = checkout.selectedShippingId == method.id,
                                            onClick = { onAction(EpjAction.SelectShippingMethod(method.id)) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(method.title, style = MaterialTheme.typography.titleSmall)
                                            if (method.estimatedDays.isNotBlank() || method.description.isNotBlank()) {
                                                Text(
                                                    text = method.estimatedDays.ifBlank { method.description },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (method.cost <= 0) "Free" else formatCurrency(method.cost, state.currencySymbol),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Payment Methods (GET /payment-methods)
                item(key = "payment_methods") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text("Payment Method (${state.catalog.selectedMarket})", style = MaterialTheme.typography.titleMedium)
                            }
                            if (checkout.paymentMethods.isEmpty()) {
                                Text(
                                    "No active payment gateways returned for this market.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                checkout.paymentMethods.forEach { method ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { onAction(EpjAction.SelectPaymentMethod(method.id)) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = checkout.selectedPaymentId == method.id,
                                            onClick = { onAction(EpjAction.SelectPaymentMethod(method.id)) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(method.title, style = MaterialTheme.typography.titleSmall)
                                            if (method.description.isNotBlank()) {
                                                Text(
                                                    text = method.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Order Note
                item(key = "note") {
                    OutlinedTextField(
                        value = customerNote,
                        onValueChange = { customerNote = it },
                        label = { Text("Sankalp / Delivery Instructions (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                checkout.error?.let { err ->
                    item(key = "checkout_err") {
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Place Order Button (POST /checkout with Idempotency-Key)
                item(key = "place_order") {
                    val selectedShipCost = checkout.shippingMethods
                        .firstOrNull { it.id == checkout.selectedShippingId }?.cost ?: 0.0
                    val estimatedTotal = state.cart.cart.grandTotal + selectedShipCost

                    Button(
                        onClick = {
                            val shippingAddr = CustomerAddress(
                                id = "checkout_shipping",
                                type = "shipping",
                                firstName = firstName,
                                lastName = lastName,
                                line1 = line1,
                                city = city,
                                state = stateField,
                                postcode = postcode,
                                country = country,
                                phone = phone,
                                email = email
                            )
                            val billingAddr = if (separateBilling && billLine1.isNotBlank()) {
                                CustomerAddress(
                                    id = "checkout_billing",
                                    type = "billing",
                                    firstName = billFirst.ifBlank { firstName },
                                    lastName = billLast.ifBlank { lastName },
                                    line1 = billLine1,
                                    city = billCity.ifBlank { city },
                                    state = billState.ifBlank { stateField },
                                    postcode = billPostcode.ifBlank { postcode },
                                    country = billCountry.ifBlank { country },
                                    phone = phone,
                                    email = email
                                )
                            } else {
                                shippingAddr.copy(id = "checkout_billing", type = "billing")
                            }
                            onAction(
                                EpjAction.PlaceOrder(
                                    CheckoutRequest(
                                        billingAddress = billingAddr,
                                        shippingAddress = shippingAddr,
                                        paymentMethodId = checkout.selectedPaymentId.orEmpty(),
                                        shippingMethodId = checkout.selectedShippingId.orEmpty(),
                                        couponCode = state.cart.cart.appliedCoupon,
                                        customerNote = customerNote
                                    )
                                )
                            )
                        },
                        enabled = !checkout.isPlacingOrder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("place_order_btn")
                    ) {
                        if (checkout.isPlacingOrder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Processing Sacred Order…")
                        } else {
                            Text("${stringResource(R.string.place_order)} • ${formatCurrency(estimatedTotal, state.currencySymbol)}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
        )
    }
}
