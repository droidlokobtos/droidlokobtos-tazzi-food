package com.tazzifood.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tazzifood.app.R
import com.tazzifood.app.ui.theme.PlusJakartaSansFontFamily
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBorderHighlight
import com.tazzifood.app.ui.theme.TazziNavy
import com.tazzifood.app.ui.theme.TazziSurfaceCard
import com.tazzifood.app.ui.theme.TazziTextSecondary
import com.tazzifood.app.ui.theme.TazziWhite

/**
 * Emblema geométrico autoral TAZZI FOOD desenhado em Canvas.
 * Combina arco de cloche gastronômica e linhas de velocidade em precisão vetorial.
 */
@Composable
fun TazziMonogramMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    showContainer: Boolean = true,
) {
    val logoDescription = stringResource(R.string.cd_brand_logo)

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = logoDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height

            if (showContainer) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(TazziNavy, Color(0xFF102547)),
                        start = Offset.Zero,
                        end = Offset(w, h),
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.28f, h * 0.28f),
                )
                drawRoundRect(
                    color = TazziBorderHighlight.copy(alpha = 0.7f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.28f, h * 0.28f),
                    style = Stroke(width = w * 0.03f),
                )
            }

            // Geometric T-bar & aerodynamic cloche dome
            val strokeThin = w * 0.055f
            val strokeBold = w * 0.07f

            // Top precision wing / T-crest
            val topY = h * 0.27f
            drawLine(
                color = TazziWhite,
                start = Offset(w * 0.26f, topY),
                end = Offset(w * 0.74f, topY),
                strokeWidth = strokeBold,
                cap = StrokeCap.Round,
            )

            // Center stem
            drawLine(
                color = TazziWhite,
                start = Offset(w * 0.50f, topY),
                end = Offset(w * 0.50f, h * 0.43f),
                strokeWidth = strokeBold,
                cap = StrokeCap.Round,
            )

            // Cloche dome arc in crisp white
            val arcMarginX = w * 0.23f
            val arcTop = h * 0.39f
            val arcWidth = w - (arcMarginX * 2)
            val arcHeight = h * 0.56f
            drawArc(
                color = TazziWhite,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(arcMarginX, arcTop),
                size = Size(arcWidth, arcHeight),
                style = Stroke(width = strokeThin, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Inner accent arc in #4C91E8
            val innerInset = w * 0.085f
            drawArc(
                color = TazziAccent,
                startAngle = 198f,
                sweepAngle = 144f,
                useCenter = false,
                topLeft = Offset(arcMarginX + innerInset, arcTop + innerInset),
                size = Size(arcWidth - (innerInset * 2), arcHeight - (innerInset * 1.4f)),
                style = Stroke(width = strokeThin * 0.78f, cap = StrokeCap.Round),
            )

            // Base tray line
            val trayPath = Path().apply {
                moveTo(w * 0.19f, h * 0.71f)
                lineTo(w * 0.81f, h * 0.71f)
            }
            drawPath(
                path = trayPath,
                color = TazziAccent,
                style = Stroke(width = strokeBold * 0.9f, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun TazziWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val primarySize = if (compact) 17.sp else 26.sp
    val secondarySize = if (compact) 17.sp else 26.sp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.brand_name_primary),
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = primarySize,
            letterSpacing = if (compact) 1.6.sp else 3.2.sp,
            color = TazziWhite,
        )
        Spacer(modifier = Modifier.width(if (compact) 6.dp else 9.dp))
        Text(
            text = stringResource(R.string.brand_name_secondary),
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = secondarySize,
            letterSpacing = if (compact) 1.6.sp else 3.2.sp,
            color = TazziAccent,
        )
    }
}

@Composable
fun TazziStatusPill(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = true,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (highlighted) TazziNavy.copy(alpha = 0.75f) else TazziSurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) TazziAccent.copy(alpha = 0.55f) else TazziBorderHighlight.copy(alpha = 0.45f),
        ),
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) TazziWhite else TazziTextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
fun TazziSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TazziTextSecondary,
            )
        }
    }
}
