package com.tazzifood.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocalPizza
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.OutdoorGrill
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.RamenDining
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.CategoryKey
import com.tazzifood.app.domain.model.CulinaryCategory
import com.tazzifood.app.domain.model.DeliveryAddress
import com.tazzifood.app.domain.model.MenuProductShowcase
import com.tazzifood.app.domain.model.PromotionShowcase
import com.tazzifood.app.domain.model.PromotionType
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziBorderHighlight
import com.tazzifood.app.ui.theme.TazziBorderSubtle
import com.tazzifood.app.ui.theme.TazziNavy
import com.tazzifood.app.ui.theme.TazziSurfaceCard
import com.tazzifood.app.ui.theme.TazziSurfaceElevated
import com.tazzifood.app.ui.theme.TazziSurfaceInteractive
import com.tazzifood.app.ui.theme.TazziTextMuted
import com.tazzifood.app.ui.theme.TazziTextSecondary
import com.tazzifood.app.ui.theme.TazziWhite

@Composable
fun DeliveryAddressHeader(
    address: DeliveryAddress,
    cartCount: Int,
    onAddressClick: () -> Unit,
    onCartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onAddressClick,
            shape = RoundedCornerShape(14.dp),
            color = TazziSurfaceElevated,
            border = BorderStroke(1.dp, TazziBorderSubtle),
            modifier = Modifier
                .weight(1f)
                .testTag("home_address_selector"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(TazziNavy),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = stringResource(R.string.cd_address_selector),
                        tint = TazziAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.address_eyebrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = TazziAccent,
                    )
                    Text(
                        text = if (address.isConfigured) {
                            address.formatted()
                        } else {
                            stringResource(R.string.address_placeholder)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TazziWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TazziTextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Surface(
            onClick = onCartClick,
            shape = RoundedCornerShape(14.dp),
            color = TazziSurfaceElevated,
            border = BorderStroke(1.dp, TazziBorderSubtle),
            modifier = Modifier
                .size(54.dp)
                .testTag("header_cart_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                BadgedBox(
                    badge = {
                        if (cartCount > 0) {
                            Badge(
                                containerColor = TazziAccent,
                                contentColor = TazziWhite,
                            ) {
                                Text(text = cartCount.toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingBag,
                        contentDescription = stringResource(R.string.cd_cart_button),
                        tint = TazziWhite,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun MarketplaceSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val fieldModifier = if (readOnly && onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }

    if (readOnly && onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = TazziSurfaceCard,
            border = BorderStroke(1.dp, TazziBorderSubtle),
            modifier = modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("home_search_trigger"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = TazziAccent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (query.isBlank()) {
                        stringResource(R.string.home_search_placeholder)
                    } else {
                        query
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (query.isBlank()) TazziTextMuted else TazziWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = fieldModifier.testTag("marketplace_search_input"),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(
                    text = stringResource(R.string.home_search_placeholder),
                    color = TazziTextMuted,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = TazziAccent,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = stringResource(R.string.address_clear_action),
                            tint = TazziTextSecondary,
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TazziSurfaceCard,
                unfocusedContainerColor = TazziSurfaceCard,
                focusedBorderColor = TazziAccent,
                unfocusedBorderColor = TazziBorderSubtle,
                focusedTextColor = TazziWhite,
                unfocusedTextColor = TazziWhite,
                cursorColor = TazziAccent,
            ),
        )
    }
}

@Composable
fun CategoryChipRow(
    categories: List<CulinaryCategory>,
    selectedCategory: CategoryKey,
    onSelectCategory: (CategoryKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            items = categories,
            key = { it.key.name },
        ) { category ->
            val selected = category.key == selectedCategory
            Surface(
                onClick = { onSelectCategory(category.key) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) TazziNavy else TazziSurfaceCard,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) TazziAccent else TazziBorderSubtle,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("category_chip_${category.key.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = categoryIcon(category.key),
                        contentDescription = null,
                        tint = if (selected) TazziAccent else TazziTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(category.nameRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) TazziWhite else TazziTextSecondary,
                    )
                }
            }
        }
    }
}

private fun categoryIcon(key: CategoryKey): ImageVector = when (key) {
    CategoryKey.ALL -> Icons.Outlined.RestaurantMenu
    CategoryKey.CONTEMPORARY -> Icons.Outlined.Restaurant
    CategoryKey.ITALIAN -> Icons.Outlined.LocalPizza
    CategoryKey.GRILL -> Icons.Outlined.OutdoorGrill
    CategoryKey.JAPANESE -> Icons.Outlined.RamenDining
    CategoryKey.HEALTHY -> Icons.Outlined.Eco
    CategoryKey.BAKERY -> Icons.Outlined.BakeryDining
}

@Composable
fun OffersHeroBanner(
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = TazziSurfaceElevated,
        border = BorderStroke(1.dp, TazziBorderHighlight),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_tazzi_offer_banner),
                contentDescription = stringResource(R.string.cd_hero_image),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                TazziBackground.copy(alpha = 0.94f),
                                TazziBackground.copy(alpha = 0.78f),
                                TazziBackground.copy(alpha = 0.28f),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                TazziStatusPill(text = stringResource(R.string.offers_badge))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.offers_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TazziWhite,
                    )
                    Text(
                        text = stringResource(R.string.offers_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TazziTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onExploreClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TazziAccent,
                        contentColor = TazziWhite,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("offers_explore_button"),
                ) {
                    Text(
                        text = stringResource(R.string.offers_cta),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun PromotionShowcaseCard(
    promotion: PromotionShowcase,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typeIcon = when (promotion.type) {
        PromotionType.PERCENTAGE_DISCOUNT -> Icons.Outlined.Percent
        PromotionType.COMBO -> Icons.Outlined.RestaurantMenu
        PromotionType.SPECIAL_OFFER -> Icons.Outlined.LocalOffer
    }

    val highlightText = if (promotion.discountPercentage != null) {
        "-${promotion.discountPercentage}%"
    } else {
        stringResource(promotion.badgeLabelRes)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = TazziSurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (promotion.isSponsored) TazziBorderHighlight else TazziBorderSubtle,
        ),
        modifier = modifier
            .width(264.dp)
            .testTag("promotion_card_${promotion.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
            ) {
                Image(
                    painter = painterResource(id = promotion.imageRes),
                    contentDescription = stringResource(promotion.titleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    TazziBackground.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    TazziSurfaceCard.copy(alpha = 0.88f),
                                ),
                            ),
                        ),
                )

                // Promotion type / percentage badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TazziNavy.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, TazziAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = null,
                            tint = TazziAccent,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = highlightText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TazziWhite,
                        )
                    }
                }

                // Discrete sponsored label when applicable
                if (promotion.isSponsored) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TazziBackground.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, TazziBorderSubtle),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.promo_sponsored_tag),
                            style = MaterialTheme.typography.labelSmall,
                            color = TazziTextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(promotion.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = TazziWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = stringResource(promotion.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TazziTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Renders price strictly when registered
                if (!promotion.registeredPriceLabel.isNullOrBlank()) {
                    Text(
                        text = promotion.registeredPriceLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = TazziAccent,
                    )
                }
            }
        }
    }
}

@Composable
fun SponsoredCampaignSlotCard(
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, TazziBorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            TazziNavy.copy(alpha = 0.55f),
                            TazziSurfaceCard,
                        ),
                    ),
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.sponsored_slot_eyebrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = TazziAccent,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TazziBackground.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, TazziBorderSubtle),
                ) {
                    Text(
                        text = stringResource(R.string.promo_sponsored_tag),
                        style = MaterialTheme.typography.labelSmall,
                        color = TazziTextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.sponsored_slot_title),
                style = MaterialTheme.typography.titleMedium,
                color = TazziWhite,
            )

            Text(
                text = stringResource(R.string.sponsored_slot_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = TazziTextSecondary,
            )

            OutlinedButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TazziBorderHighlight),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TazziWhite),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("sponsored_slot_cta_button"),
            ) {
                Text(
                    text = stringResource(R.string.sponsored_slot_cta),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun RestaurantShowcaseCard(
    restaurant: RestaurantShowcase,
    isFavorite: Boolean,
    onRestaurantClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    compactWidth: Boolean = false,
) {
    Surface(
        onClick = onRestaurantClick,
        shape = RoundedCornerShape(20.dp),
        color = TazziSurfaceCard,
        border = BorderStroke(1.dp, TazziBorderSubtle),
        modifier = modifier
            .then(if (compactWidth) Modifier.width(292.dp) else Modifier.fillMaxWidth())
            .testTag("restaurant_card_${restaurant.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactWidth) 144.dp else 164.dp),
            ) {
                Image(
                    painter = painterResource(id = restaurant.imageRes),
                    contentDescription = stringResource(restaurant.nameRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    TazziBackground.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    TazziSurfaceCard.copy(alpha = 0.85f),
                                ),
                            ),
                        ),
                )

                TazziStatusPill(
                    text = stringResource(R.string.showcase_tag_model),
                    highlighted = false,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                )

                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = TazziBackground.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, TazziBorderHighlight.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(48.dp)
                        .testTag("favorite_toggle_${restaurant.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite_toggle),
                            tint = if (isFavorite) TazziAccent else TazziWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(restaurant.nameRes),
                    style = MaterialTheme.typography.titleLarge,
                    color = TazziWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = stringResource(restaurant.subtitleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TazziTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetricBadge(
                        icon = Icons.Outlined.StarOutline,
                        text = stringResource(restaurant.ratingLabelRes),
                    )
                    MetricBadge(
                        icon = Icons.Outlined.Schedule,
                        text = stringResource(restaurant.etaLabelRes),
                    )
                }

                MetricBadge(
                    icon = Icons.Outlined.DeliveryDining,
                    text = stringResource(restaurant.deliveryFeeLabelRes),
                )
            }
        }
    }
}

@Composable
fun MetricBadge(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TazziAccent,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = TazziTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MenuProductRowCard(
    product: MenuProductShowcase,
    onProductClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onProductClick,
        shape = RoundedCornerShape(18.dp),
        color = TazziSurfaceCard,
        border = BorderStroke(1.dp, TazziBorderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = product.imageRes),
                contentDescription = stringResource(product.nameRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(product.nameRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = TazziWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(product.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TazziTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(product.priceLabelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = TazziAccent,
                    )
                    Text(
                        text = stringResource(product.prepTimeLabelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = TazziTextMuted,
                    )
                }
            }
        }
    }
}

@Composable
fun TazziTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("topbar_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_button),
                    tint = TazziWhite,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TazziWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailingAction?.invoke()
    }
}

@Composable
fun AddressEditorDialog(
    initialAddress: DeliveryAddress,
    onDismiss: () -> Unit,
    onSave: (street: String, complement: String) -> Unit,
    onClear: () -> Unit,
) {
    var street by remember(initialAddress) { mutableStateOf(initialAddress.street) }
    var complement by remember(initialAddress) { mutableStateOf(initialAddress.complement) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TazziSurfaceElevated,
        titleContentColor = TazziWhite,
        textContentColor = TazziTextSecondary,
        title = {
            Text(
                text = stringResource(R.string.address_sheet_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.address_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TazziTextSecondary,
                )

                OutlinedTextField(
                    value = street,
                    onValueChange = { street = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.address_field_label)) },
                    placeholder = { Text(stringResource(R.string.address_field_hint)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TazziSurfaceInteractive,
                        unfocusedContainerColor = TazziSurfaceCard,
                        focusedBorderColor = TazziAccent,
                        unfocusedBorderColor = TazziBorderSubtle,
                        focusedTextColor = TazziWhite,
                        unfocusedTextColor = TazziWhite,
                        focusedLabelColor = TazziAccent,
                        unfocusedLabelColor = TazziTextSecondary,
                    ),
                )

                OutlinedTextField(
                    value = complement,
                    onValueChange = { complement = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.address_complement_label)) },
                    placeholder = { Text(stringResource(R.string.address_complement_hint)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TazziSurfaceInteractive,
                        unfocusedContainerColor = TazziSurfaceCard,
                        focusedBorderColor = TazziAccent,
                        unfocusedBorderColor = TazziBorderSubtle,
                        focusedTextColor = TazziWhite,
                        unfocusedTextColor = TazziWhite,
                        focusedLabelColor = TazziAccent,
                        unfocusedLabelColor = TazziTextSecondary,
                    ),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (street.isNotBlank()) {
                        onSave(street, complement)
                    } else {
                        onClear()
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TazziAccent,
                    contentColor = TazziWhite,
                ),
                modifier = Modifier.testTag("address_save_button"),
            ) {
                Text(stringResource(R.string.address_save_action))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onClear()
                    onDismiss()
                },
            ) {
                Text(
                    text = stringResource(R.string.address_clear_action),
                    color = TazziTextSecondary,
                )
            }
        },
    )
}
