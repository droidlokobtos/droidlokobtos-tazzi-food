package com.tazzifood.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.TrackingStage
import com.tazzifood.app.ui.components.TazziSectionHeader
import com.tazzifood.app.ui.components.TazziStatusPill
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziBorderHighlight
import com.tazzifood.app.ui.theme.TazziBorderSubtle
import com.tazzifood.app.ui.theme.TazziNavy
import com.tazzifood.app.ui.theme.TazziSurfaceCard
import com.tazzifood.app.ui.theme.TazziSurfaceElevated
import com.tazzifood.app.ui.theme.TazziTextSecondary
import com.tazzifood.app.ui.theme.TazziWhite

@Composable
fun OrdersTrackingScreen(
    trackingStages: List<TrackingStage>,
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
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.orders_screen_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TazziWhite,
                )
            }

            item(key = "live_status_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = TazziSurfaceElevated,
                    border = BorderStroke(1.dp, TazziBorderHighlight),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TazziNavy),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = TazziAccent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            TazziStatusPill(text = stringResource(R.string.module_status_next_phase), highlighted = false)
                        }

                        Text(
                            text = stringResource(R.string.orders_live_status_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TazziWhite,
                        )
                        Text(
                            text = stringResource(R.string.orders_live_status_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TazziTextSecondary,
                        )
                    }
                }
            }

            item(key = "preview_header") {
                Spacer(modifier = Modifier.height(4.dp))
                TazziSectionHeader(
                    title = stringResource(R.string.orders_tracking_preview_title),
                    subtitle = stringResource(R.string.orders_tracking_preview_subtitle),
                )
            }

            items(
                items = trackingStages,
                key = { it.stepNumber },
            ) { stage ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = TazziSurfaceCard,
                    border = BorderStroke(1.dp, TazziBorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TazziNavy),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "0${stage.stepNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TazziAccent,
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(stage.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = TazziWhite,
                            )
                            Text(
                                text = stringResource(stage.descriptionRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TazziTextSecondary,
                            )
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
