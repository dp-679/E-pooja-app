package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.state.EpjAction
import com.example.ui.state.EpjViewModel
import com.example.ui.state.MainTab
import com.example.ui.state.OverlayScreen
import com.example.ui.theme.EpjTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            EpjTheme {
                EpjAppShell()
            }
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val mainDestinations = listOf(
    NavDestination(MainTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(MainTab.CATALOG, R.string.nav_explore, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_catalog"),
    NavDestination(MainTab.WISHLIST, R.string.nav_wishlist, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_wishlist"),
    NavDestination(MainTab.CART, R.string.nav_cart, Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag, "nav_cart"),
    NavDestination(MainTab.ACCOUNT, R.string.nav_account, Icons.Filled.Person, Icons.Outlined.Person, "nav_account")
)

@Composable
fun EpjAppShell(viewModel: EpjViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dispatch(EpjAction.ClearSnackbar)
        }
    }

    val overlay = state.activeOverlay

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (overlay != null) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { _ ->
                when (overlay) {
                    is OverlayScreen.ProductDetailRoute -> ProductDetailScreen(
                        state = state,
                        onAction = viewModel::dispatch
                    )
                    OverlayScreen.CheckoutRoute -> CheckoutScreen(
                        state = state,
                        onAction = viewModel::dispatch
                    )
                    is OverlayScreen.OrderDetailRoute -> OrderDetailScreen(
                        state = state,
                        onAction = viewModel::dispatch
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                if (useNavRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            mainDestinations.forEach { dest ->
                                val selected = state.activeTab == dest.tab
                                val label = stringResource(dest.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.dispatch(EpjAction.SelectTab(dest.tab)) },
                                    icon = {
                                        NavTabIcon(
                                            dest = dest,
                                            selected = selected,
                                            cartCount = state.cart.cart.itemCount
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(dest.tag)
                                )
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                MainTabContent(
                                    activeTab = state.activeTab,
                                    state = state,
                                    onAction = viewModel::dispatch,
                                    modifier = Modifier.widthIn(max = 960.dp)
                                )
                            }
                        }
                    }
                } else {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                mainDestinations.forEach { dest ->
                                    val selected = state.activeTab == dest.tab
                                    val label = stringResource(dest.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.dispatch(EpjAction.SelectTab(dest.tab)) },
                                        icon = {
                                            NavTabIcon(
                                                dest = dest,
                                                selected = selected,
                                                cartCount = state.cart.cart.itemCount
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag(dest.tag)
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        MainTabContent(
                            activeTab = state.activeTab,
                            state = state,
                            onAction = viewModel::dispatch,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(dest: NavDestination, selected: Boolean, cartCount: Int) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    val desc = stringResource(dest.labelRes)
    if (dest.tab == MainTab.CART && cartCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                    Text(if (cartCount > 99) "99+" else cartCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = desc)
        }
    } else {
        Icon(imageVector = icon, contentDescription = desc)
    }
}

@Composable
private fun MainTabContent(
    activeTab: MainTab,
    state: com.example.ui.state.EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(visible = !state.isOnline) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offline_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = "Offline mode",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Offline • Showing saved offerings from local database",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
        Crossfade(
            targetState = activeTab,
            label = "main_tab_crossfade",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                MainTab.HOME -> HomeScreen(state = state, onAction = onAction)
                MainTab.CATALOG -> CatalogScreen(state = state, onAction = onAction)
                MainTab.WISHLIST -> WishlistScreen(state = state, onAction = onAction)
                MainTab.CART -> CartScreen(state = state, onAction = onAction)
                MainTab.ACCOUNT -> AccountScreen(state = state, onAction = onAction)
            }
        }
    }
}
