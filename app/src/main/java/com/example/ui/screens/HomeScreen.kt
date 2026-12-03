package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HomeBanner
import com.example.data.model.ProductItem
import com.example.ui.components.CategoryCard
import com.example.ui.components.MarketPickerDialog
import com.example.ui.components.MetricTile
import com.example.ui.components.ProductCard
import com.example.ui.components.RemoteOrFallbackImage
import com.example.ui.components.SectionHeader
import com.example.ui.state.EpjAction
import com.example.ui.state.EpjRootState
import com.example.ui.state.MainTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMarketDialog by remember { mutableStateOf(false) }

    if (showMarketDialog) {
        MarketPickerDialog(
            markets = state.catalog.config.supportedMarkets,
            selectedMarket = state.catalog.selectedMarket,
            onSelect = { onAction(EpjAction.SwitchMarket(it)) },
            onDismiss = { showMarketDialog = false }
        )
    }

    PullToRefreshBox(
        isRefreshing = state.catalog.isLoadingHome,
        onRefresh = { onAction(EpjAction.RefreshAll) },
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Editorial Top Header & Market Switcher
        item(key = "home_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = R.drawable.ic_epooja_emblem),
                            contentDescription = "E-Pooja brand emblem",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column {
                            Text(
                                text = state.catalog.config.storeName.ifBlank { "E-Pooja" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val syncText = state.catalog.lastSyncedAt?.let { ts ->
                                val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                                "Synced ${fmt.format(Date(ts))} • Live API"
                            } ?: "india.policyaihub.com"
                            Text(
                                text = syncText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssistChip(
                            onClick = { showMarketDialog = true },
                            label = {
                                Text(
                                    "${state.catalog.selectedMarket} (${state.currencySymbol})",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Public,
                                    contentDescription = "Switch market",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("market_switcher_chip")
                        )
                        IconButton(
                            onClick = { onAction(EpjAction.RefreshAll) },
                            modifier = Modifier.testTag("home_refresh_btn")
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.sync_now),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Interactive Search Bar Pill
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("home_search_trigger")
                        .clickable { onAction(EpjAction.SelectTab(MainTab.CATALOG)) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search offerings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (state.catalog.isLoadingHome) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }
        }

        // Personalized Devotee Dashboard Metrics Strip
        item(key = "devotee_metrics") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val greeting = if (state.auth.isAuthenticated) {
                    "Namaste, ${state.auth.profile?.fullName ?: "Devotee"}"
                } else {
                    "Sacred Storefront Overview"
                }
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Orders",
                        value = if (state.auth.isAuthenticated) state.orders.orders.size.toString() else "Sign in",
                        icon = Icons.Filled.LocalShipping,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(EpjAction.SelectTab(MainTab.ACCOUNT)) }
                    )
                    MetricTile(
                        label = "Saved",
                        value = state.wishlist.items.size.toString(),
                        icon = Icons.Filled.Favorite,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(EpjAction.SelectTab(MainTab.WISHLIST)) }
                    )
                    MetricTile(
                        label = "In Cart",
                        value = state.cart.cart.itemCount.toString(),
                        icon = Icons.Filled.ShoppingBag,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(EpjAction.SelectTab(MainTab.CART)) }
                    )
                }
            }
        }

        // Editorial Hero Carousel from GET /home banners
        item(key = "hero_carousel") {
            val banners = state.catalog.banners.ifEmpty {
                listOf(
                    HomeBanner(
                        id = "default_hero",
                        title = "Authentic Sacred Essentials",
                        subtitle = "Handcrafted brass diyas, pooja kits, rudraksha & temple offerings synced live.",
                        imageUrl = "",
                        badge = "Curated Collection",
                        ctaLabel = "Browse Catalog"
                    )
                )
            }
            val pagerState = rememberPagerState(pageCount = { banners.size })

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp
                ) { page ->
                    val banner = banners[page]
                    HeroBannerCard(
                        banner = banner,
                        onCtaClick = {
                            when {
                                banner.targetProductId != null -> onAction(EpjAction.OpenProduct(banner.targetProductId))
                                banner.targetCategoryId != null -> {
                                    val match = state.catalog.categories.firstOrNull { it.id == banner.targetCategoryId }
                                    onAction(EpjAction.SelectCategory(match))
                                }
                                else -> onAction(EpjAction.SelectTab(MainTab.CATALOG))
                            }
                        }
                    )
                }

                if (banners.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        repeat(banners.size) { idx ->
                            val selected = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(6.dp)
                                    .width(if (selected) 20.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Error Banner (only if live fetch failed and cache is empty)
        state.catalog.error?.let { errMsg ->
            item(key = "home_error") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onAction(EpjAction.RefreshAll) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        // Sacred Categories (preserves top labels from /categories & /home)
        if (state.catalog.categories.isNotEmpty()) {
            val topCats = state.catalog.categories.filter { it.parentId == 0 }.ifEmpty { state.catalog.categories }
            item(key = "categories_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Sacred Categories",
                        subtitle = "${topCats.size} curated traditions",
                        actionLabel = "All",
                        onActionClick = { onAction(EpjAction.SelectCategory(null)) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(topCats.take(12), key = { it.id }) { cat ->
                            CategoryCard(
                                category = cat,
                                onClick = { onAction(EpjAction.SelectCategory(cat)) }
                            )
                        }
                    }
                }
            }
        }

        // Featured Products shelf
        if (state.catalog.featured.isNotEmpty()) {
            item(key = "featured_shelf") {
                ProductShelf(
                    title = "Featured Offerings",
                    subtitle = "Handpicked auspicious essentials",
                    products = state.catalog.featured,
                    wishlistIds = state.wishlist.productIds,
                    onSeeAll = { onAction(EpjAction.SelectTab(MainTab.CATALOG)) },
                    onAction = onAction
                )
            }
        }

        // Poojas & Rituals shelf
        if (state.catalog.poojas.isNotEmpty()) {
            item(key = "poojas_shelf") {
                ProductShelf(
                    title = "Poojas & Ritual Kits",
                    subtitle = "Complete Vedic samagri sets",
                    products = state.catalog.poojas,
                    wishlistIds = state.wishlist.productIds,
                    onSeeAll = { onAction(EpjAction.SelectTab(MainTab.CATALOG)) },
                    onAction = onAction
                )
            }
        }

        // New Arrivals shelf
        if (state.catalog.newArrivals.isNotEmpty()) {
            item(key = "new_arrivals_shelf") {
                ProductShelf(
                    title = "New Arrivals",
                    subtitle = "Recently consecrated additions",
                    products = state.catalog.newArrivals,
                    wishlistIds = state.wishlist.productIds,
                    onSeeAll = { onAction(EpjAction.SelectTab(MainTab.CATALOG)) },
                    onAction = onAction
                )
            }
        }

        // Bestsellers shelf
        if (state.catalog.bestsellers.isNotEmpty()) {
            item(key = "bestsellers_shelf") {
                ProductShelf(
                    title = "Devotee Bestsellers",
                    subtitle = "Most loved across households",
                    products = state.catalog.bestsellers,
                    wishlistIds = state.wishlist.productIds,
                    onSeeAll = { onAction(EpjAction.SelectTab(MainTab.CATALOG)) },
                    onAction = onAction
                )
            }
        }

        // Active Payment Methods & Verified Market Strip (from GET /payment-methods)
        item(key = "payment_methods_strip") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Active payment gateways",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Supported Payment Methods (${state.catalog.selectedMarket})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (state.checkout.paymentMethods.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.checkout.paymentMethods, key = { it.id }) { method ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = method.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Real-time market payment methods load automatically from /payment-methods and sync to checkout.",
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

@Composable
private fun HeroBannerCard(
    banner: HomeBanner,
    onCtaClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clickable(onClick = onCtaClick),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            RemoteOrFallbackImage(
                url = banner.imageUrl,
                contentDescription = banner.title,
                fallbackRes = R.drawable.img_sacred_hero_banner,
                modifier = Modifier.fillMaxSize()
            )
            // Warm sunlit maroon gradient scrim for legible hero copy without dark/moody feel
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (banner.badge.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = banner.badge.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = banner.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (banner.subtitle.isNotBlank()) {
                        Text(
                            text = banner.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable(onClick = onCtaClick)
                    ) {
                        Text(
                            text = banner.ctaLabel.ifBlank { "Explore" },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductShelf(
    title: String,
    subtitle: String,
    products: List<ProductItem>,
    wishlistIds: Set<Int>,
    onSeeAll: () -> Unit,
    onAction: (EpjAction) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = title,
            subtitle = subtitle,
            actionLabel = "See All",
            onActionClick = onSeeAll,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products, key = { "${title}_${it.id}" }) { product ->
                ProductCard(
                    product = product,
                    isWishlisted = product.id in wishlistIds,
                    onClick = { onAction(EpjAction.OpenProduct(product.id)) },
                    onToggleWishlist = { onAction(EpjAction.ToggleWishlist(product)) },
                    onAddToCart = { onAction(EpjAction.AddToCart(product)) },
                    modifier = Modifier.width(172.dp)
                )
            }
        }
    }
}
