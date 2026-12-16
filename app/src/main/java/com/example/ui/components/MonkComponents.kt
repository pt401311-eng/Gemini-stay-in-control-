package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.MonkScoreBreakdown

/**
 * Hairline-bordered monastic surface container with generous whitespace and zero noisy shadow.
 */
@Composable
fun MonkPanel(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    contentPadding: Dp = 18.dp,
    minHeight: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun MonkSectionLabel(
    text: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.4.sp
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MonkCheckBox(
    checked: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) MaterialTheme.colorScheme.primary else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun MonkScoreRing(
    score: MonkScoreBreakdown,
    size: Dp = 88.dp,
    strokeWidth: Dp = 5.dp,
    modifier: Modifier = Modifier
) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val active = MaterialTheme.colorScheme.primary
    val ratio = (score.total / 100f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .size(size)
            .testTag("monk_score_ring"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val s = strokeWidth.toPx()
            val inset = s / 2f
            val arcSize = Size(this.size.width - s, this.size.height - s)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = s, cap = StrokeCap.Butt)
            )
            if (ratio > 0f) {
                drawArc(
                    color = active,
                    startAngle = -90f,
                    sweepAngle = 360f * ratio,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = s, cap = StrokeCap.Butt)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.total.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "/100",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MonkScoreBreakdownRow(score: MonkScoreBreakdown) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ScorePart("Tasks", score.tasksPoints, score.tasksMax, Modifier.weight(1f))
        ScorePart("Discipline", score.disciplinePoints, score.disciplineMax, Modifier.weight(1f))
        ScorePart("Body", score.bodyPoints, score.bodyMax, Modifier.weight(1f))
        ScorePart("Mind", score.mindPoints, score.mindMax, Modifier.weight(1f))
    }
}

@Composable
private fun ScorePart(label: String, value: Int, max: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "$value/$max",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ThinProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val fill = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(track)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .background(fill)
        )
    }
}

/**
 * Resolves the drawable resource for a calm scenic theme.
 */
fun scenicThemeDrawableRes(theme: com.example.data.MonkScenicTheme): Int = when (theme) {
    com.example.data.MonkScenicTheme.SADHNA_HILL -> R.drawable.img_sadhna_hill
    com.example.data.MonkScenicTheme.SNOW_MOUNTAIN -> R.drawable.img_snow_mountain
    com.example.data.MonkScenicTheme.SEA_VIEW -> R.drawable.img_sea_view
    com.example.data.MonkScenicTheme.KOREAN_BLOSSOM -> R.drawable.img_korean_blossom
}

/**
 * Serene scenic artwork framed as a calm misty backdrop header that adapts
 * smoothly to the active scenic theme and Dark/Light surface mode.
 */
@Composable
fun SadhnaHillBanner(
    isMonkView: Boolean = false,
    quote: String? = null,
    modifier: Modifier = Modifier,
    height: Dp = 156.dp,
    overline: String? = null,
    showOverline: Boolean = true,
    showQuote: Boolean = true
) {
    val theme = com.example.ui.theme.LocalMonkScenicTheme.current
    val surface = MaterialTheme.colorScheme.surfaceContainerLowest
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val softMatrix = remember(isDark) {
        ColorMatrix().apply { setToSaturation(if (isDark) 0.58f else 0.88f) }
    }

    val drawableRes = scenicThemeDrawableRes(theme)
    val contentDescRes = when (theme) {
        com.example.data.MonkScenicTheme.SADHNA_HILL -> R.string.cd_sadhna_hill
        com.example.data.MonkScenicTheme.SNOW_MOUNTAIN -> R.string.cd_snow_mountain
        com.example.data.MonkScenicTheme.SEA_VIEW -> R.string.cd_sea_view
        com.example.data.MonkScenicTheme.KOREAN_BLOSSOM -> R.string.cd_korean_blossom
    }
    val resolvedOverline = overline ?: when (theme) {
        com.example.data.MonkScenicTheme.SADHNA_HILL -> stringResource(R.string.sadhna_overline)
        com.example.data.MonkScenicTheme.SNOW_MOUNTAIN -> stringResource(R.string.snow_overline)
        com.example.data.MonkScenicTheme.SEA_VIEW -> stringResource(R.string.sea_overline)
        com.example.data.MonkScenicTheme.KOREAN_BLOSSOM -> stringResource(R.string.blossom_overline)
    }
    val resolvedQuote = quote ?: when (theme) {
        com.example.data.MonkScenicTheme.SADHNA_HILL ->
            stringResource(if (isMonkView) R.string.sadhna_monk_quote else R.string.sadhna_sanctuary_quote)
        com.example.data.MonkScenicTheme.SNOW_MOUNTAIN ->
            stringResource(if (isMonkView) R.string.snow_monk_quote else R.string.snow_sanctuary_quote)
        com.example.data.MonkScenicTheme.SEA_VIEW ->
            stringResource(if (isMonkView) R.string.sea_monk_quote else R.string.sea_sanctuary_quote)
        com.example.data.MonkScenicTheme.KOREAN_BLOSSOM ->
            stringResource(if (isMonkView) R.string.blossom_monk_quote else R.string.blossom_sanctuary_quote)
    }
    val alignment = when (theme) {
        com.example.data.MonkScenicTheme.SADHNA_HILL -> BiasAlignment(-0.2f, 0.38f)
        com.example.data.MonkScenicTheme.SNOW_MOUNTAIN -> BiasAlignment(-0.25f, 0.45f)
        com.example.data.MonkScenicTheme.SEA_VIEW -> BiasAlignment(0f, 0.32f)
        com.example.data.MonkScenicTheme.KOREAN_BLOSSOM -> BiasAlignment(-0.1f, 0.55f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(14.dp)
            )
            .background(surface)
            .testTag("sadhna_hill_banner")
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = stringResource(contentDescRes),
            contentScale = ContentScale.Crop,
            alignment = alignment,
            alpha = if (isDark) 0.62f else 0.90f,
            colorFilter = ColorFilter.colorMatrix(softMatrix),
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to if (isDark) surface.copy(alpha = 0.52f) else Color.Transparent,
                        0.45f to if (isDark) surface.copy(alpha = 0.22f) else surface.copy(alpha = 0.08f),
                        1.0f to surface.copy(alpha = if (isDark) 0.92f else 0.88f)
                    )
                )
        )
        if (showOverline || showQuote) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (showOverline) {
                    Text(
                        text = resolvedOverline.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.4.sp
                    )
                }
                if (showQuote) {
                    Text(
                        text = resolvedQuote,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

