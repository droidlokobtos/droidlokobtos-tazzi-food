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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.ui.components.MenuProductRowCard
import com.tazzifood.app.ui.components.TazziSectionHeader
import com.tazzifood.app.ui.components.TazziTopBar
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziBorderSubtle
import com.tazzifood.app.ui.theme.TazziSurfaceElevated
import com.tazzifood.app.ui.theme.TazziTextSecondary
import com.tazzifood.app.ui.theme.TazziWhite

@Composable
fun MenuScreen(
    restaurant: RestaurantShowcase,
    cartCount: Int,
    onBackClick: () -> Unit,
    onProductClick: (String) -> Unit,
    onOpenCart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupedSections = restaurant.menuItems.groupBy { it.sectionRes }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TazziBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            TazziTopBar(
                title = stringResource(R.string.menu_screen_title),
                onBackClick = onBackClick,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                trailingAction = {
                    Surface(
                        onClick = onOpenCart,
                        shape = RoundedCornerShape(12.dp),
                        color = TazziSurfaceElevated,
                        border = BorderStroke(1.dp, TazziBorderSubtle),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("menu_cart_icon_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge(
                                            containerColor = TazziAccent,
                                            contentColor = TazziWhite,
                                        ) {
                                            Text(cartCount.toString())
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingBag,
                                    contentDescription = stringResource(R.string.cd_cart_button),
                                    tint = TazziWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                },
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "restaurant_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(restaurant.nameRes),
                            style = MaterialTheme.typography.headlineSmall,
                            color = TazziWhite,
                        )
                        Text(
                            text = stringResource(restaurant.subtitleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TazziTextSecondary,
                        )
                    }
                }

                groupedSections.forEach { (sectionRes, itemsInSection) ->
                    item(key = "section_$sectionRes") {
                        Spacer(modifier = Modifier.height(4.dp))
                        TazziSectionHeader(title = stringResource(sectionRes))
                    }

                    items(
                        items = itemsInSection,
                        key = { "menu_${it.id}" },
                    ) { product ->
                        MenuProductRowCard(
                            product = product,
                            onProductClick = { onProductClick(product.id) },
                        )
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            if (cartCount > 0) {
                Surface(
                    color = TazziSurfaceElevated,
                    border = BorderStroke(1.dp, TazziBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = onOpenCart,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TazziAccent,
                            contentColor = TazziWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .height(52.dp)
                            .testTag("menu_view_cart_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.menu_view_cart_cta)} ($cartCount)",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
