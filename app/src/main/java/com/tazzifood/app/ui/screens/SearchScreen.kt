package com.tazzifood.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.CategoryKey
import com.tazzifood.app.domain.model.CulinaryCategory
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.ui.components.CategoryChipRow
import com.tazzifood.app.ui.components.MarketplaceSearchField
import com.tazzifood.app.ui.components.MenuProductRowCard
import com.tazzifood.app.ui.components.RestaurantShowcaseCard
import com.tazzifood.app.ui.components.TazziSectionHeader
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziBorderSubtle
import com.tazzifood.app.ui.theme.TazziSurfaceCard
import com.tazzifood.app.ui.theme.TazziTextSecondary
import com.tazzifood.app.ui.theme.TazziWhite

@Composable
fun SearchScreen(
    query: String,
    categories: List<CulinaryCategory>,
    selectedCategory: CategoryKey,
    restaurants: List<RestaurantShowcase>,
    favoriteIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (CategoryKey) -> Unit,
    onRestaurantClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val normalizedQuery = query.trim().lowercase()

    val matchingRestaurants = restaurants.filter { restaurant ->
        val matchesCategory = selectedCategory == CategoryKey.ALL ||
            restaurant.categoryKey == selectedCategory
        val matchesQuery = normalizedQuery.isEmpty() ||
            context.getString(restaurant.nameRes).lowercase().contains(normalizedQuery) ||
            context.getString(restaurant.subtitleRes).lowercase().contains(normalizedQuery)
        matchesCategory && matchesQuery
    }

    val matchingProducts = restaurants.flatMap { restaurant ->
        val matchesCategory = selectedCategory == CategoryKey.ALL ||
            restaurant.categoryKey == selectedCategory
        if (!matchesCategory) {
            emptyList()
        } else {
            restaurant.menuItems.filter { product ->
                normalizedQuery.isEmpty() ||
                    context.getString(product.nameRes).lowercase().contains(normalizedQuery) ||
                    context.getString(product.descriptionRes).lowercase().contains(normalizedQuery)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TazziBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.search_screen_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TazziWhite,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            item(key = "search_input") {
                MarketplaceSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            item(key = "category_chips") {
                CategoryChipRow(
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = onSelectCategory,
                )
            }

            if (matchingRestaurants.isEmpty() && matchingProducts.isEmpty()) {
                item(key = "empty_search") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = TazziSurfaceCard,
                        border = BorderStroke(1.dp, TazziBorderSubtle),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SearchOff,
                                contentDescription = null,
                                tint = TazziAccent,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = stringResource(R.string.search_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TazziWhite,
                            )
                            Text(
                                text = stringResource(R.string.search_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TazziTextSecondary,
                            )
                        }
                    }
                }
            } else {
                if (matchingRestaurants.isNotEmpty()) {
                    item(key = "restaurants_header") {
                        TazziSectionHeader(
                            title = stringResource(R.string.search_results_header),
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }

                    items(
                        items = matchingRestaurants,
                        key = { "search_rest_${it.id}" },
                    ) { restaurant ->
                        RestaurantShowcaseCard(
                            restaurant = restaurant,
                            isFavorite = restaurant.id in favoriteIds,
                            onRestaurantClick = { onRestaurantClick(restaurant.id) },
                            onToggleFavorite = { onToggleFavorite(restaurant.id) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }

                if (matchingProducts.isNotEmpty()) {
                    item(key = "products_header") {
                        TazziSectionHeader(
                            title = stringResource(R.string.menu_section_signatures),
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .padding(top = 6.dp),
                        )
                    }

                    items(
                        items = matchingProducts,
                        key = { "search_prod_${it.id}" },
                    ) { product ->
                        MenuProductRowCard(
                            product = product,
                            onProductClick = { onProductClick(product.id) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
