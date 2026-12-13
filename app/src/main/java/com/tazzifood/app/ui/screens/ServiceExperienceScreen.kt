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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.ServiceStep
import com.tazzifood.app.ui.components.TazziSectionHeader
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
fun ServiceExperienceScreen(
    steps: List<ServiceStep>,
    onBackClick: () -> Unit,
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
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("experience_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_button),
                            tint = TazziWhite,
                        )
                    }
                    Text(
                        text = stringResource(R.string.experience_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TazziWhite,
                    )
                }
            }

            item(key = "intro") {
                TazziSectionHeader(
                    title = stringResource(R.string.experience_intro_title),
                    subtitle = stringResource(R.string.experience_intro_body),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(
                items = steps,
                key = { it.numberRes },
            ) { step ->
                ServiceWorkflowStepCard(step = step)
            }

            item(key = "scope_notice") {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = TazziSurfaceElevated,
                    border = BorderStroke(1.dp, TazziBorderHighlight.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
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
                                text = stringResource(R.string.experience_scope_notice_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TazziWhite,
                            )
                            Text(
                                text = stringResource(R.string.experience_scope_notice_body),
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

@Composable
private fun ServiceWorkflowStepCard(
    step: ServiceStep,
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
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TazziNavy),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(step.numberRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = TazziAccent,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(step.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = TazziWhite,
                )
                Text(
                    text = stringResource(step.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TazziTextSecondary,
                )
            }
        }
    }
}
