package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomerAddress
import com.example.data.model.OrderSummary
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatCurrency
import com.example.ui.state.EpjAction
import com.example.ui.state.EpjRootState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.auth.isAuthenticated) {
        AuthGateView(state = state, onAction = onAction, modifier = modifier)
    } else {
        DevoteeDashboardView(state = state, onAction = onAction, modifier = modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthGateView(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Register
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("auth_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "sanctuary_art") {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_devotee_sanctuary),
                    contentDescription = "Devotee Sanctuary",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        item(key = "auth_heading") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Devotee Sanctuary", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Sign in with Bearer token authentication to sync orders, tracking, wishlist, and saved addresses.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "mode_toggle") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.sign_in))
                }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(stringResource(R.string.create_account))
                }
            }
        }

        item(key = "auth_form") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (mode == 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it },
                                label = { Text("First Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_first_name")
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
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input")
                    )

                    state.auth.authError?.let { err ->
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            if (mode == 0) {
                                onAction(EpjAction.Login(email, password))
                            } else {
                                onAction(EpjAction.Register(firstName, lastName, email, password, phone))
                            }
                        },
                        enabled = !state.auth.isAuthBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_submit_btn")
                    ) {
                        if (state.auth.isAuthBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (mode == 0) stringResource(R.string.sign_in) else stringResource(R.string.create_account))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DevoteeDashboardView(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.auth.profile
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Orders, 1 = Addresses, 2 = Profile
    var showAddressDialog by remember { mutableStateOf(false) }
    var editingAddress by remember { mutableStateOf<CustomerAddress?>(null) }

    if (showAddressDialog) {
        AddAddressDialog(
            initialAddress = editingAddress,
            defaultCountry = state.catalog.selectedMarket,
            defaultEmail = profile?.email.orEmpty(),
            onSave = { addr ->
                onAction(EpjAction.SaveAddress(addr))
                showAddressDialog = false
                editingAddress = null
            },
            onDismiss = {
                showAddressDialog = false
                editingAddress = null
            }
        )
    }

    PullToRefreshBox(
        isRefreshing = state.orders.isLoadingOrders,
        onRefresh = { onAction(EpjAction.RefreshOrders) },
        modifier = modifier
            .fillMaxSize()
            .testTag("devotee_dashboard_screen")
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Personalized Devotee Banner & Metrics
        item(key = "profile_banner") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Namaste, ${profile?.fullName ?: "Devotee"}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = profile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        IconButton(
                            onClick = { onAction(EpjAction.Logout) },
                            modifier = Modifier.testTag("logout_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign Out",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Orders",
                            value = maxOf(state.orders.orders.size, profile?.ordersCount ?: 0).toString(),
                            icon = Icons.Filled.LocalShipping,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Wishlist",
                            value = state.wishlist.items.size.toString(),
                            icon = Icons.Filled.Favorite,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Addresses",
                            value = state.auth.addresses.size.toString(),
                            icon = Icons.Filled.LocationOn,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Section Selector
        item(key = "section_tabs") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Orders", "Addresses", "Profile").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                    ) {
                        Text(label)
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                // Orders History (GET /customer/orders)
                item(key = "orders_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Order History (HPOS)", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onAction(EpjAction.RefreshOrders) }) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync")
                        }
                    }
                }
                if (state.orders.isLoadingOrders) {
                    item(key = "orders_loading") { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                }
                if (state.orders.orders.isEmpty()) {
                    item(key = "orders_empty") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No orders placed yet. Your future sacred orders and live tracking updates will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(state.orders.orders, key = { it.id }) { order ->
                        OrderSummaryCard(
                            order = order,
                            onClick = { onAction(EpjAction.OpenOrderDetail(order.id)) }
                        )
                    }
                    if (state.orders.ordersHasMore) {
                        item(key = "orders_load_more") {
                            OutlinedButton(
                                onClick = { onAction(EpjAction.LoadMoreOrders) },
                                enabled = !state.orders.isLoadingOrders,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("orders_load_more_btn")
                            ) {
                                Text("Load More Orders")
                            }
                        }
                    }
                }
            }

            1 -> {
                // Saved Addresses (GET / POST / DELETE /customer/addresses)
                item(key = "addresses_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Billing & Shipping Addresses", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = {
                                editingAddress = null
                                showAddressDialog = true
                            },
                            modifier = Modifier.testTag("add_address_btn")
                        ) {
                            Icon(Icons.Filled.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add New")
                        }
                    }
                }
                if (state.auth.addresses.isEmpty()) {
                    item(key = "addresses_empty") {
                        Text(
                            text = "No saved addresses yet. Add a billing or shipping address for faster checkout.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(state.auth.addresses, key = { it.id }) { addr ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${addr.type.uppercase()} • ${addr.firstName} ${addr.lastName}".trim(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = addr.formattedSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (addr.phone.isNotBlank()) {
                                        Text(addr.phone, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingAddress = addr
                                        showAddressDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_address_${addr.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit address",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onAction(EpjAction.DeleteAddress(addr.id)) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete address",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Profile Editor (PUT /customer/profile)
                item(key = "profile_editor") {
                    ProfileEditorCard(
                        initialFirst = profile?.firstName.orEmpty(),
                        initialLast = profile?.lastName.orEmpty(),
                        initialPhone = profile?.phone.orEmpty(),
                        initialMarket = profile?.preferredMarket ?: state.catalog.selectedMarket,
                        isUpdating = state.auth.isProfileUpdating,
                        onSave = { f, l, p, m -> onAction(EpjAction.UpdateProfile(f, l, p, m)) },
                        onLogout = { onAction(EpjAction.Logout) }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun OrderSummaryCard(order: OrderSummary, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Order ${order.orderNumber}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                StatusBadge(status = order.status)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${order.dateCreated} • ${order.itemCount} item(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatCurrency(order.total, order.currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ProfileEditorCard(
    initialFirst: String,
    initialLast: String,
    initialPhone: String,
    initialMarket: String,
    isUpdating: Boolean,
    onSave: (String, String, String, String) -> Unit,
    onLogout: () -> Unit
) {
    var first by remember(initialFirst) { mutableStateOf(initialFirst) }
    var last by remember(initialLast) { mutableStateOf(initialLast) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var market by remember(initialMarket) { mutableStateOf(initialMarket) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Devotee Profile & Preferences", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = first,
                onValueChange = { first = it },
                label = { Text("First Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = last,
                onValueChange = { last = it },
                label = { Text("Last Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = market,
                onValueChange = { market = it.uppercase().take(4) },
                label = { Text("Preferred Market Code (e.g., IN, US, UK)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSave(first, last, phone, market) },
                enabled = !isUpdating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_profile_btn")
            ) {
                Text(if (isUpdating) "Saving…" else "Save Profile Changes")
            }
            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sign Out")
            }
        }
    }
}

@Composable
private fun AddAddressDialog(
    initialAddress: CustomerAddress? = null,
    defaultCountry: String,
    defaultEmail: String,
    onSave: (CustomerAddress) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember(initialAddress) { mutableStateOf(initialAddress?.type ?: "shipping") }
    var firstName by remember(initialAddress) { mutableStateOf(initialAddress?.firstName.orEmpty()) }
    var lastName by remember(initialAddress) { mutableStateOf(initialAddress?.lastName.orEmpty()) }
    var line1 by remember(initialAddress) { mutableStateOf(initialAddress?.line1.orEmpty()) }
    var city by remember(initialAddress) { mutableStateOf(initialAddress?.city.orEmpty()) }
    var state by remember(initialAddress) { mutableStateOf(initialAddress?.state.orEmpty()) }
    var postcode by remember(initialAddress) { mutableStateOf(initialAddress?.postcode.orEmpty()) }
    var phone by remember(initialAddress) { mutableStateOf(initialAddress?.phone.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialAddress != null) "Edit Address" else "Add Address") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { type = "shipping" },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (type == "shipping") "✓ Shipping" else "Shipping") }
                    OutlinedButton(
                        onClick = { type = "billing" },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (type == "billing") "✓ Billing" else "Billing") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("First") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Last") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = line1, onValueChange = { line1 = it }, label = { Text("Street Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = postcode, onValueChange = { postcode = it }, label = { Text("PIN/Zip") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CustomerAddress(
                            id = initialAddress?.id.orEmpty(),
                            type = type,
                            firstName = firstName,
                            lastName = lastName,
                            line1 = line1,
                            city = city,
                            state = state,
                            postcode = postcode,
                            country = initialAddress?.country?.ifBlank { defaultCountry } ?: defaultCountry,
                            phone = phone,
                            email = initialAddress?.email?.ifBlank { defaultEmail } ?: defaultEmail
                        )
                    )
                },
                enabled = line1.isNotBlank() && city.isNotBlank() && postcode.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onAction(EpjAction.NavigateBack) }

    val slice = state.orders
    val detail = slice.selectedOrderDetail
    val tracking = slice.tracking
    var confirmCancel by remember { mutableStateOf(false) }

    if (confirmCancel && detail != null) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("Cancel Order ${detail.summary.orderNumber}?") },
            text = { Text("This will send a cancellation request to the store for your pending order.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmCancel = false
                        onAction(EpjAction.CancelOrder(detail.summary.id))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Cancel Order") }
            },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Keep Order") } }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("order_detail_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = detail?.let { "Order ${it.summary.orderNumber}" } ?: "Order Details",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(EpjAction.NavigateBack) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (slice.isLoadingDetail && detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(slice.error ?: "Order details unavailable.")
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
                item(key = "summary_header") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Status", style = MaterialTheme.typography.titleSmall)
                                StatusBadge(status = detail.summary.status)
                            }
                            Text(
                                text = "Placed on ${detail.summary.dateCreated}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (detail.summary.paymentMethodTitle.isNotBlank()) {
                                Text(
                                    text = "Payment: ${detail.summary.paymentMethodTitle}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Paid", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = formatCurrency(detail.summary.total, detail.summary.currencySymbol),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Shipment Tracking Timeline (GET /customer/orders/{id}/tracking)
                item(key = "tracking_card") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Text("Shipment Tracking", style = MaterialTheme.typography.titleMedium)
                                }
                                IconButton(onClick = { onAction(EpjAction.RefreshOrderTracking(detail.summary.id)) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh tracking")
                                }
                            }
                            if (tracking != null) {
                                if (tracking.carrier.isNotBlank() || tracking.trackingNumber.isNotBlank()) {
                                    Text(
                                        text = "${tracking.carrier} ${tracking.trackingNumber.takeIf { it.isNotBlank() }?.let { "• $it" }.orEmpty()}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = tracking.currentStatus.ifBlank { "Awaiting dispatch" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (tracking.estimatedDelivery.isNotBlank()) {
                                    Text(
                                        text = "Est. Delivery: ${tracking.estimatedDelivery}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (tracking.trackingUrl.startsWith("https://", ignoreCase = true)) {
                                    val context = LocalContext.current
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tracking.trackingUrl))
                                                context.startActivity(intent)
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_carrier_tracking_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Carrier Tracking")
                                    }
                                }
                                tracking.events.forEach { ev ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(ev.status, style = MaterialTheme.typography.labelLarge)
                                            if (ev.description.isNotBlank()) {
                                                Text(ev.description, style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text(
                                                text = listOf(ev.location, ev.timestamp).filter { it.isNotBlank() }.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Tracking details will appear once your sacred parcel is handed to the courier.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Line Items
                if (detail.items.isNotEmpty()) {
                    item(key = "line_items") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Items (${detail.items.size})", style = MaterialTheme.typography.titleMedium)
                                detail.items.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${item.quantity}× ${item.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = formatCurrency(item.total, detail.summary.currencySymbol),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (detail.shippingAddress.isNotBlank()) {
                    item(key = "ship_addr") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Shipping Address", style = MaterialTheme.typography.titleSmall)
                                Text(detail.shippingAddress, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Cancel Pending Order (POST /customer/orders/{id}/cancel)
                if (detail.summary.canCancel) {
                    item(key = "cancel_order") {
                        OutlinedButton(
                            onClick = { confirmCancel = true },
                            enabled = !slice.isCancelling,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cancel_order_btn")
                        ) {
                            Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (slice.isCancelling) "Cancelling…" else "Cancel Pending Order")
                        }
                    }
                }
            }
        }
    }
}
