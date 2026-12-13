package com.tazzifood.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.ui.components.MenuProductRowCard
import com.tazzifood.app.ui.components.MetricBadge
import com.tazzifood.app.ui.components.TazziSectionHeader
import com.tazzifood.app.ui.components.TazziStatusPill
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziBorderHighlight
import com.tazzifood.app.ui.theme.TazziBorderSubtle
import com.tazzifood.app.ui.theme.TazziSurfaceCard
import com.tazzifood.app.ui.theme.TazziSurfaceElevated
import com.tazzifood.app.ui.theme.TazziTextSecondary
import com.tazzifood.app.ui.theme.TazziWhite

@Composable
fun RestaurantDetailScreen(
    restaurant: RestaurantShowcase,
    isFavorite: Boolean,
    onBackClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMenu: () -> Unit,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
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
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "hero_cover") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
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
                                        TazziBackground.copy(alpha = 0.55f),
                                        Color.Transparent,
                                        TazziBackground,
                                    ),
                                ),
                            ),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onBackClick,
                            shape = CircleShape,
                            color = TazziBackground.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, TazziBorderHighlight),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("restaurant_back_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back_button),
                                    tint = TazziWhite,
                                )
                            }
                        }

                        Surface(
                            onClick = onToggleFavorite,
                            shape = CircleShape,
                            color = TazziBackground.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, TazziBorderHighlight),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("restaurant_detail_favorite_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = stringResource(R.string.cd_favorite_toggle),
                                    tint = if (isFavorite) TazziAccent else TazziWhite,
                                )
                            }
                        }
                    }

                    TazziStatusPill(
                        text = stringResource(R.string.showcase_tag_model),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }

            item(key = "title_and_metrics") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(restaurant.nameRes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TazziWhite,
                    )
                    Text(
                        text = stringResource(restaurant.subtitleRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TazziTextSecondary,
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = TazziSurfaceElevated,
                        border = BorderStroke(1.dp, TazziBorderSubtle),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.restaurant_delivery_info_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TazziWhite,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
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

            item(key = "about_section") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = TazziSurfaceCard,
                    border = BorderStroke(1.dp, TazziBorderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.restaurant_about_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TazziWhite,
                        )
                        Text(
                            text = stringResource(restaurant.aboutRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TazziTextSecondary,
                        )
                    }
                }
            }

            item(key = "open_menu_cta") {
                Button(
                    onClick = onOpenMenu,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TazziAccent,
                        contentColor = TazziWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(52.dp)
                        .testTag("restaurant_open_menu_button"),
                ) {
                    Text(
                        text = stringResource(R.string.restaurant_open_menu_cta),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            item(key = "menu_preview_header") {
                TazziSectionHeader(
                    title = stringResource(R.string.menu_section_signatures),
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            items(
                items = restaurant.menuItems,
                key = { "rest_prod_${it.id}" },
            ) { product ->
                MenuProductRowCard(
                    product = product,
                    onProductClick = { onProductClick(product.id) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}
