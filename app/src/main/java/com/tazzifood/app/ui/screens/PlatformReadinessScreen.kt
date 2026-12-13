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
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.CreditCardOff
import androidx.compose.material.icons.outlined.DesignServices
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.ModuleKind
import com.tazzifood.app.domain.model.ModulePhaseStatus
import com.tazzifood.app.domain.model.PlatformModule
import com.tazzifood.app.domain.model.UserSessionState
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
fun PlatformReadinessScreen(
    sessionState: UserSessionState,
    isFirebaseIntegrationActive: Boolean,
    modules: List<PlatformModule>,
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
                            .testTag("platform_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_button),
                            tint = TazziWhite,
                        )
                    }
                    Text(
                        text = stringResource(R.string.platform_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TazziWhite,
                    )
                }
            }

            item(key = "auth_session_card") {
                SessionReadinessCard(
                    sessionState = sessionState,
                    isFirebaseIntegrationActive = isFirebaseIntegrationActive,
                )
            }

            item(key = "modules_header") {
                Spacer(modifier = Modifier.height(4.dp))
                TazziSectionHeader(
                    title = stringResource(R.string.platform_modules_title),
                    subtitle = stringResource(R.string.platform_modules_subtitle),
                )
            }

            items(
                items = modules,
                key = { it.id },
            ) { module ->
                PlatformModuleCard(module = module)
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SessionReadinessCard(
    sessionState: UserSessionState,
    isFirebaseIntegrationActive: Boolean,
) {
    val badgeText = when (sessionState) {
        is UserSessionState.Unauthenticated -> if (isFirebaseIntegrationActive) {
            stringResource(R.string.profile_firebase_ready_notice)
        } else {
            stringResource(R.string.platform_session_standby)
        }
        is UserSessionState.Authenticated -> sessionState.email
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TazziSurfaceElevated,
        border = BorderStroke(1.dp, TazziBorderHighlight),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.platform_session_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TazziWhite,
                )
                TazziStatusPill(
                    text = badgeText,
                    highlighted = isFirebaseIntegrationActive,
                )
            }

            Text(
                text = if (isFirebaseIntegrationActive) {
                    stringResource(R.string.profile_firebase_ready_notice)
                } else {
                    stringResource(R.string.profile_firebase_pending_notice)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TazziTextSecondary,
            )
        }
    }
}

@Composable
private fun PlatformModuleCard(
    module: PlatformModule,
) {
    val icon: ImageVector = when (module.kind) {
        ModuleKind.DESIGN_SYSTEM -> Icons.Outlined.DesignServices
        ModuleKind.FIREBASE_AUTH -> Icons.Outlined.Shield
        ModuleKind.CLOUD_FIRESTORE -> Icons.Outlined.CloudQueue
        ModuleKind.PAYMENTS_DEFERRED -> Icons.Outlined.CreditCardOff
    }

    val isReady = module.status == ModulePhaseStatus.FOUNDATION_READY
    val statusText = if (isReady) {
        stringResource(R.string.module_status_ready)
    } else {
        stringResource(R.string.module_status_next_phase)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = TazziSurfaceCard,
        border = BorderStroke(1.dp, TazziBorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TazziNavy.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = TazziAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Text(
                        text = stringResource(module.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = TazziWhite,
                    )
                }

                TazziStatusPill(
                    text = statusText,
                    highlighted = isReady,
                )
            }

            Text(
                text = stringResource(module.descriptionRes),
                style = MaterialTheme.typography.bodyMedium,
                color = TazziTextSecondary,
            )
        }
    }
}
