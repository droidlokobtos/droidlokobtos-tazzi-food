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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.CartLineItem
import com.tazzifood.app.domain.model.DeliveryAddress
import com.tazzifood.app.ui.components.TazziTopBar
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziBorderHighlight
import com.tazzifood.app.ui.theme.TazziBorderSubtle
import com.tazzifood.app.ui.theme.TazziSurfaceCard
import com.tazzifood.app.ui.theme.TazziSurfaceElevated
import com.tazzifood.app.ui.theme.TazziTextMuted
import com.tazzifood.app.ui.theme.TazziTextSecondary
import com.tazzifood.app.ui.theme.TazziWhite

@Composable
fun CartScreen(
    cartItems: List<CartLineItem>,
    deliveryAddress: DeliveryAddress,
    onBackClick: () -> Unit,
    onUpdateQuantity: (index: Int, delta: Int) -> Unit,
    onClearCart: () -> Unit,
    onExploreRestaurants: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                title = stringResource(R.string.cart_screen_title),
                onBackClick = onBackClick,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                trailingAction = {
                    if (cartItems.isNotEmpty()) {
                        TextButton(
                            onClick = onClearCart,
                            modifier = Modifier.testTag("cart_clear_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.cart_clear_action),
                                color = TazziAccent,
                            )
                        }
                    }
                },
            )

            if (cartItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = TazziSurfaceCard,
                        border = BorderStroke(1.dp, TazziBorderSubtle),
                    ) {
                        Column(
                            modifier = Modifier.padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBag,
                                contentDescription = null,
                                tint = TazziAccent,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = stringResource(R.string.cart_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TazziWhite,
                            )
                            Text(
                                text = stringResource(R.string.cart_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TazziTextSecondary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onExploreRestaurants,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TazziAccent,
                                    contentColor = TazziWhite,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("cart_explore_button"),
                            ) {
                                Text(stringResource(R.string.cart_explore_cta))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(
                        items = cartItems,
                        key = { index, item -> "${item.product.id}_${item.notes}_$index" },
                    ) { index, item ->
                        CartItemCard(
                            item = item,
                            onDecrease = { onUpdateQuantity(index, -1) },
                            onIncrease = { onUpdateQuantity(index, 1) },
                        )
                    }

                    item(key = "cart_summary") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = TazziSurfaceElevated,
                            border = BorderStroke(1.dp, TazziBorderSubtle),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.cart_summary_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TazziWhite,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.profile_address_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TazziTextSecondary,
                                    )
                                    Text(
                                        text = if (deliveryAddress.isConfigured) {
                                            deliveryAddress.formatted()
                                        } else {
                                            stringResource(R.string.address_placeholder)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TazziWhite,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.cart_items_count),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TazziTextSecondary,
                                    )
                                    Text(
                                        text = cartItems.sumOf { it.quantity }.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TazziAccent,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.cart_subtotal_label),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TazziTextSecondary,
                                    )
                                    Text(
                                        text = stringResource(R.string.cart_subtotal_value),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TazziTextMuted,
                                    )
                                }
                            }
                        }
                    }

                    item(key = "payment_notice") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = TazziSurfaceCard,
                            border = BorderStroke(1.dp, TazziBorderHighlight.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = TazziAccent,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(R.string.cart_payment_notice_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TazziWhite,
                                    )
                                    Text(
                                        text = stringResource(R.string.cart_payment_notice_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TazziTextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartLineItem,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = TazziSurfaceCard,
        border = BorderStroke(1.dp, TazziBorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = item.product.imageRes),
                contentDescription = stringResource(item.product.nameRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(item.product.nameRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = TazziWhite,
                )
                Text(
                    text = stringResource(item.restaurantNameRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = TazziAccent,
                )
                if (item.notes.isNotBlank()) {
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TazziTextSecondary,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrease,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = null,
                        tint = TazziTextSecondary,
                    )
                }
                Text(
                    text = item.quantity.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = TazziWhite,
                )
                IconButton(
                    onClick = onIncrease,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = TazziAccent,
                    )
                }
            }
        }
    }
}
