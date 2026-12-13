package com.tazzifood.app.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.CategoryKey
import com.tazzifood.app.domain.model.CulinaryCategory
import com.tazzifood.app.domain.model.DeliveryAddress
import com.tazzifood.app.domain.model.PromotionShowcase
import com.tazzifood.app.domain.model.PromotionTarget
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.ui.components.AddressEditorDialog
import com.tazzifood.app.ui.components.CategoryChipRow
import com.tazzifood.app.ui.components.DeliveryAddressHeader
import com.tazzifood.app.ui.components.MarketplaceSearchField
import com.tazzifood.app.ui.components.OffersHeroBanner
import com.tazzifood.app.ui.components.PromotionShowcaseCard
import com.tazzifood.app.ui.components.RestaurantShowcaseCard
import com.tazzifood.app.ui.components.SponsoredCampaignSlotCard
import com.tazzifood.app.ui.components.TazziSectionHeader
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziTextMuted

@Composable
fun HomeScreen(
    deliveryAddress: DeliveryAddress,
    cartCount: Int,
    categories: List<CulinaryCategory>,
    selectedCategory: CategoryKey,
    promotions: List<PromotionShowcase>,
    restaurants: List<RestaurantShowcase>,
    favoriteIds: Set<String>,
    onSaveAddress: (street: String, complement: String) -> Unit,
    onClearAddress: () -> Unit,
    onSelectCategory: (CategoryKey) -> Unit,
    onSearchBarClick: () -> Unit,
    onCartClick: () -> Unit,
    onPromotionClick: (PromotionTarget) -> Unit,
    onRestaurantClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddressDialog by remember { mutableStateOf(false) }

    val filteredRestaurants = remember(restaurants, selectedCategory) {
        if (selectedCategory == CategoryKey.ALL) {
            restaurants
        } else {
            restaurants.filter { it.categoryKey == selectedCategory }
        }
    }

    val featuredRestaurants = remember(filteredRestaurants) {
        filteredRestaurants.filter { it.isFeatured }.ifEmpty { filteredRestaurants }
    }

    val nearbyRestaurants = remember(filteredRestaurants) {
        filteredRestaurants.filter { it.isNearby }.ifEmpty { filteredRestaurants }
    }

    if (showAddressDialog) {
        AddressEditorDialog(
            initialAddress = deliveryAddress,
            onDismiss = { showAddressDialog = false },
            onSave = onSaveAddress,
            onClear = onClearAddress,
        )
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
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 1. Endereço de entrega
            item(key = "address_header") {
                DeliveryAddressHeader(
                    address = deliveryAddress,
                    cartCount = cartCount,
                    onAddressClick = { showAddressDialog = true },
                    onCartClick = onCartClick,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // 2. Pesquisa
            item(key = "search_bar") {
                MarketplaceSearchField(
                    query = "",
                    onQueryChange = {},
                    readOnly = true,
                    onClick = onSearchBarClick,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // 3. Categorias
            item(key = "categories") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TazziSectionHeader(
                        title = stringResource(R.string.home_categories_title),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    CategoryChipRow(
                        categories = categories,
                        selectedCategory = selectedCategory,
                        onSelectCategory = onSelectCategory,
                    )
                }
            }

            // 4. Ofertas e promoções (Banner principal + Carrossel de promoções + Campanhas patrocinadas)
            item(key = "offers_and_promotions_section") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    TazziSectionHeader(
                        title = stringResource(R.string.home_offers_section_title),
                        subtitle = stringResource(R.string.home_offers_section_subtitle),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )

                    OffersHeroBanner(
                        onExploreClick = {
                            val primaryTarget = promotions.firstOrNull()?.target
                            if (primaryTarget != null) {
                                onPromotionClick(primaryTarget)
                            } else {
                                val fallback = featuredRestaurants.firstOrNull() ?: restaurants.firstOrNull()
                                if (fallback != null) onRestaurantClick(fallback.id)
                            }
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )

                    if (promotions.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(
                                items = promotions,
                                key = { it.id },
                            ) { promotion ->
                                PromotionShowcaseCard(
                                    promotion = promotion,
                                    onClick = { onPromotionClick(promotion.target) },
                                )
                            }
                        }
                    }

                    SponsoredCampaignSlotCard(
                        onActionClick = {
                            val sponsoredTarget = promotions.firstOrNull { it.isSponsored }?.target
                            if (sponsoredTarget != null) {
                                onPromotionClick(sponsoredTarget)
                            } else {
                                val fallback = featuredRestaurants.firstOrNull() ?: restaurants.firstOrNull()
                                if (fallback != null) onRestaurantClick(fallback.id)
                            }
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            // 5. Restaurantes em destaque
            if (featuredRestaurants.isNotEmpty()) {
                item(key = "featured_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TazziSectionHeader(
                            title = stringResource(R.string.home_featured_title),
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(
                                items = featuredRestaurants,
                                key = { "featured_${it.id}" },
                            ) { restaurant ->
                                RestaurantShowcaseCard(
                                    restaurant = restaurant,
                                    isFavorite = restaurant.id in favoriteIds,
                                    onRestaurantClick = { onRestaurantClick(restaurant.id) },
                                    onToggleFavorite = { onToggleFavorite(restaurant.id) },
                                    compactWidth = true,
                                )
                            }
                        }
                    }
                }
            }

            // 6. Próximos ao endereço
            item(key = "nearby_header") {
                TazziSectionHeader(
                    title = stringResource(R.string.home_nearby_title),
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            if (nearbyRestaurants.isEmpty()) {
                item(key = "empty_category") {
                    Text(
                        text = stringResource(R.string.search_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TazziTextMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            } else {
                items(
                    items = nearbyRestaurants,
                    key = { "nearby_${it.id}" },
                ) { restaurant ->
                    RestaurantShowcaseCard(
                        restaurant = restaurant,
                        isFavorite = restaurant.id in favoriteIds,
                        onRestaurantClick = { onRestaurantClick(restaurant.id) },
                        onToggleFavorite = { onToggleFavorite(restaurant.id) },
                        compactWidth = false,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            item(key = "showcase_notice") {
                Text(
                    text = stringResource(R.string.home_showcase_notice),
                    style = MaterialTheme.typography.labelMedium,
                    color = TazziTextMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
