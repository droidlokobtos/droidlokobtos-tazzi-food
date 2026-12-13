package com.tazzifood.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tazzifood.app.R
import com.tazzifood.app.ui.components.TazziMonogramMark
import com.tazzifood.app.ui.components.TazziWordmark
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziNavy
import com.tazzifood.app.ui.theme.TazziTextMuted
import com.tazzifood.app.ui.theme.TazziTextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var contentVisible by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = if (contentVisible) 1f else 0.86f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "splash_logo_scale",
    )

    val logoAlpha by animateFloatAsState(
        targetValue = if (contentVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "splash_logo_alpha",
    )

    LaunchedEffect(Unit) {
        contentVisible = true
        delay(1800L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TazziBackground)
            .drawBehind {
                // Architectural ambient glow centered behind emblem
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            TazziNavy.copy(alpha = 0.55f),
                            TazziNavy.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = size.minDimension * 0.65f,
                    ),
                )
            }
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            TazziMonogramMark(
                size = 96.dp,
                modifier = Modifier
                    .scale(logoScale)
                    .alpha(logoAlpha),
            )

            Spacer(modifier = Modifier.height(28.dp))

            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(animationSpec = tween(600, delayMillis = 120)) +
                    slideInVertically(
                        animationSpec = tween(550, delayMillis = 120),
                        initialOffsetY = { it / 4 },
                    ),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TazziWordmark(compact = false)

                    Text(
                        text = stringResource(R.string.splash_tagline),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.0.sp),
                        color = TazziTextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LinearProgressIndicator(
                modifier = Modifier
                    .width(120.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50)),
                color = TazziAccent,
                trackColor = TazziNavy.copy(alpha = 0.6f),
                strokeCap = StrokeCap.Round,
            )

            TextButton(
                onClick = onFinished,
                modifier = Modifier.testTag("splash_continue_button"),
            ) {
                Text(
                    text = stringResource(R.string.splash_continue_action),
                    style = MaterialTheme.typography.labelMedium,
                    color = TazziTextMuted,
                )
            }
        }
    }
}
