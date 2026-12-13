package com.tazzifood.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.tazzifood.app.domain.model.MenuProductShowcase
import com.tazzifood.app.domain.model.RestaurantShowcase
import com.tazzifood.app.ui.components.TazziStatusPill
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
fun ProductDetailScreen(
    restaurant: RestaurantShowcase,
    product: MenuProductShowcase,
    onBackClick: () -> Unit,
    onAddToCart: (quantity: Int, notes: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var quantity by remember { mutableIntStateOf(1) }
    var notes by remember { mutableStateOf("") }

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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                ) {
                    Image(
                        painter = painterResource(id = product.imageRes),
                        contentDescription = stringResource(product.nameRes),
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

                    Surface(
                        onClick = onBackClick,
                        shape = CircleShape,
                        color = TazziBackground.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, TazziBorderHighlight),
                        modifier = Modifier
                            .padding(16.dp)
                            .size(48.dp)
                            .testTag("product_back_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back_button),
                                tint = TazziWhite,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(restaurant.nameRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = TazziAccent,
                    )

                    Text(
                        text = stringResource(product.nameRes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TazziWhite,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TazziStatusPill(text = stringResource(product.priceLabelRes))
                        TazziStatusPill(
                            text = stringResource(product.prepTimeLabelRes),
                            highlighted = false,
                        )
                    }

                    Text(
                        text = stringResource(product.descriptionRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TazziTextSecondary,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("product_notes_input"),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text(stringResource(R.string.product_notes_label)) },
                        placeholder = { Text(stringResource(R.string.product_notes_hint)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = TazziSurfaceCard,
                            unfocusedContainerColor = TazziSurfaceCard,
                            focusedBorderColor = TazziAccent,
                            unfocusedBorderColor = TazziBorderSubtle,
                            focusedTextColor = TazziWhite,
                            unfocusedTextColor = TazziWhite,
                            focusedLabelColor = TazziAccent,
                            unfocusedLabelColor = TazziTextSecondary,
                            focusedPlaceholderColor = TazziTextMuted,
                            unfocusedPlaceholderColor = TazziTextMuted,
                        ),
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = TazziSurfaceCard,
                        border = BorderStroke(1.dp, TazziBorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.product_quantity_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = TazziWhite,
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                IconButton(
                                    onClick = { if (quantity > 1) quantity-- },
                                    enabled = quantity > 1,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("product_qty_decrease"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Remove,
                                        contentDescription = null,
                                        tint = if (quantity > 1) TazziWhite else TazziTextMuted,
                                    )
                                }

                                Text(
                                    text = quantity.toString(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TazziWhite,
                                )

                                IconButton(
                                    onClick = { quantity++ },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("product_qty_increase"),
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

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Surface(
                color = TazziSurfaceElevated,
                border = BorderStroke(1.dp, TazziBorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = { onAddToCart(quantity, notes) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TazziAccent,
                        contentColor = TazziWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .height(52.dp)
                        .testTag("product_add_to_cart_button"),
                ) {
                    Text(
                        text = stringResource(R.string.product_add_to_cart),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
