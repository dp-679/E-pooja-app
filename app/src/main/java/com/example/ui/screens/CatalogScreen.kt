package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductCard
import com.example.ui.state.EpjAction
import com.example.ui.state.EpjRootState
import com.example.ui.state.ProductSortOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    state: EpjRootState,
    onAction: (EpjAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val catalog = state.catalog
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val isShowingSearch = catalog.searchQuery.isNotBlank()
    val displayedProducts = if (isShowingSearch) catalog.searchResults else catalog.catalogProducts
    val topCategories = remember(catalog.categories) {
        catalog.categories.filter { it.parentId == 0 }.ifEmpty { catalog.categories }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("catalog_screen")
    ) {
        // Search Input & Filters Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = catalog.selectedCategory?.name ?: "Sacred Catalog",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            OutlinedTextField(
                value = catalog.searchQuery,
                onValueChange = { onAction(EpjAction.UpdateSearchQuery(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input"),
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                leadingIcon = {
                    IconButton(onClick = { onAction(EpjAction.ExecuteSearch(catalog.searchQuery)) }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    }
                },
                trailingIcon = {
                    if (catalog.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onAction(EpjAction.ExecuteSearch("")) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { onAction(EpjAction.ExecuteSearch(catalog.searchQuery)) }
                )
            )

            // Search Suggestions from GET /search
            if (catalog.searchSuggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(catalog.searchSuggestions) { suggestion ->
                        AssistChip(
                            onClick = { onAction(EpjAction.ExecuteSearch(suggestion)) },
                            label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            // Category Filter Chips (GET /categories)
            if (topCategories.isNotEmpty() && !isShowingSearch) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "cat_all") {
                        FilterChip(
                            selected = catalog.selectedCategory == null,
                            onClick = { onAction(EpjAction.SelectCategory(null)) },
                            label = { Text("All") }
                        )
                    }
                    items(topCategories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = catalog.selectedCategory?.id == cat.id,
                            onClick = { onAction(EpjAction.SelectCategory(cat)) },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            // Subcategories Row (GET /categories/{id})
            if (catalog.subcategories.isNotEmpty() && !isShowingSearch) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(catalog.subcategories, key = { "sub_${it.id}" }) { sub ->
                        AssistChip(
                            onClick = { onAction(EpjAction.SelectCategory(sub)) },
                            label = { Text(sub.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Sort & Stock Controls
            if (!isShowingSearch) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        AssistChip(
                            onClick = { sortMenuExpanded = true },
                            label = { Text("Sort: ${catalog.sortOption.label}") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.FilterList,
                                    contentDescription = "Sort products",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("catalog_sort_chip")
                        )
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            ProductSortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.label) },
                                    onClick = {
                                        sortMenuExpanded = false
                                        onAction(EpjAction.ChangeSort(opt))
                                    }
                                )
                            }
                        }
                    }

                    FilterChip(
                        selected = catalog.inStockOnly,
                        onClick = { onAction(EpjAction.ToggleInStock(!catalog.inStockOnly)) },
                        label = { Text("In Stock") },
                        modifier = Modifier.testTag("catalog_instock_chip")
                    )
                }
            }

            if (catalog.isLoadingCatalog || catalog.isSearching) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        // Products Grid
        if (displayedProducts.isEmpty() && !catalog.isLoadingCatalog && !catalog.isSearching) {
            EmptyStateView(
                title = if (isShowingSearch) "No matching offerings" else "No offerings loaded yet",
                subtitle = if (isShowingSearch) {
                    "Try a different keyword or browse our sacred categories."
                } else {
                    catalog.error ?: "Tap refresh to sync live offerings from india.policyaihub.com."
                },
                ctaLabel = if (isShowingSearch) "Clear Search" else "Refresh Catalog",
                onCtaClick = {
                    if (isShowingSearch) onAction(EpjAction.ExecuteSearch(""))
                    else onAction(EpjAction.RefreshAll)
                }
            )
        } else {
            PullToRefreshBox(
                isRefreshing = catalog.isLoadingCatalog,
                onRefresh = {
                    if (isShowingSearch) onAction(EpjAction.ExecuteSearch(catalog.searchQuery))
                    else onAction(EpjAction.SelectCategory(catalog.selectedCategory))
                },
                modifier = Modifier.weight(1f)
            ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedProducts, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        isWishlisted = product.id in state.wishlist.productIds,
                        onClick = { onAction(EpjAction.OpenProduct(product.id)) },
                        onToggleWishlist = { onAction(EpjAction.ToggleWishlist(product)) },
                        onAddToCart = { onAction(EpjAction.AddToCart(product)) }
                    )
                }

                if (!isShowingSearch && catalog.catalogPage < catalog.catalogTotalPages) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (catalog.isLoadingCatalog) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            } else {
                                OutlinedButton(
                                    onClick = { onAction(EpjAction.LoadMoreProducts) },
                                    modifier = Modifier.testTag("catalog_load_more_btn")
                                ) {
                                    Text("Load More Offerings (${catalog.catalogPage}/${catalog.catalogTotalPages})")
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
