package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingFlat
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.example.data.BoxConfig
import com.example.data.BoxSize
import com.example.domain.LifeStanding
import com.example.domain.LifeSummaryReport
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeSummaryCard(
    report: LifeSummaryReport,
    box: BoxConfig,
    title: String,
    paddingDp: Dp,
    minHeightDp: Dp,
    modifier: Modifier = Modifier
) {
    var previewOverride by remember { mutableStateOf<LifeStanding?>(null) }
    val activeStanding = previewOverride ?: report.standing
    val isPreview = previewOverride != null && previewOverride != report.standing

    val artHeight = when (box.size) {
        BoxSize.SMALL -> 160.dp
        BoxSize.MEDIUM -> 220.dp
        BoxSize.LARGE -> 286.dp
    }

    MonkPanel(
        contentPadding = paddingDp,
        minHeight = minHeightDp,
        highlighted = activeStanding == LifeStanding.PEACE,
        modifier = modifier.testTag("life_summary_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonkSectionLabel(
                text = title,
                trailing = if (isPreview) "PREVIEW" else "7-DAY INSIGHT",
                modifier = Modifier.weight(1f)
            )
        }

        if (box.shows("lake_art")) {
            SlowLakeArtworkBanner(
                standing = activeStanding,
                overallScore = report.overallScore,
                trendDelta = report.trendDelta,
                isPreview = isPreview,
                height = artHeight
            )
        }

        if (box.shows("preview_tabs")) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ScenePreviewChip(
                        label = "Live",
                        selected = previewOverride == null,
                        onClick = { previewOverride = null },
                        testTag = "summary_preview_live"
                    )
                    LifeStanding.entries.forEach { standing ->
                        ScenePreviewChip(
                            label = standing.shortTag,
                            selected = previewOverride == standing,
                            onClick = { previewOverride = standing },
                            testTag = "summary_preview_${standing.name.lowercase()}"
                        )
                    }
                }
                if (isPreview) {
                    Text(
                        text = "Previewing \"${activeStanding.label}\" artwork · insights below reflect your real 7-day data.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (box.shows("pillars")) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonkSectionLabel(
                    text = "Four-Pillar Balance",
                    trailing = "${report.overallScore}/100"
                )
                report.pillars.forEach { pillar ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = pillar.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "· ${pillar.detail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${pillar.score}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (pillar.score >= 70) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        ThinProgressBar(
                            progress = pillar.score / 100f,
                            height = 5.dp
                        )
                    }
                }
            }
        }

        if (box.shows("strengths")) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            InsightBulletSection(
                label = "Strong Points",
                items = report.strongPoints,
                dotColor = MaterialTheme.colorScheme.primary
            )
        }

        if (box.shows("weaknesses")) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            InsightBulletSection(
                label = "Where Energy Leaks",
                items = report.weakPoints,
                dotColor = MaterialTheme.colorScheme.secondary
            )
        }

        if (box.shows("trajectory")) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "WHERE LIFE IS LEADING",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.2.sp
                        )
                    }
                    Text(
                        text = report.trajectoryTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = report.trajectoryDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (box.shows("next_step")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "ONE CALM NEXT STEP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = report.oneNextStep,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SlowLakeArtworkBanner(
    standing: LifeStanding,
    overallScore: Int,
    trendDelta: Int,
    isPreview: Boolean,
    height: Dp
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerLowest
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val softMatrix = remember(isDark) {
        ColorMatrix().apply { setToSaturation(if (isDark) 0.72f else 0.96f) }
    }
    val rippleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.24f)
    val accentRipple = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.18f)

    val infiniteTransition = rememberInfiniteTransition(label = "lake_ripples")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (standing) {
                    LifeStanding.PEACE -> 12000
                    LifeStanding.STRUGGLING -> 8200
                    LifeStanding.SUNK -> 10500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "lake_ripple_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                shape = RoundedCornerShape(12.dp)
            )
            .background(surface)
    ) {
        Crossfade(
            targetState = standing,
            animationSpec = tween(600),
            label = "summary_scene_crossfade"
        ) { target ->
            val drawableRes = when (target) {
                LifeStanding.PEACE -> R.drawable.img_summary_peace
                LifeStanding.STRUGGLING -> R.drawable.img_summary_demons
                LifeStanding.SUNK -> R.drawable.img_summary_river
            }
            val descRes = when (target) {
                LifeStanding.PEACE -> R.string.cd_summary_peace
                LifeStanding.STRUGGLING -> R.string.cd_summary_demons
                LifeStanding.SUNK -> R.string.cd_summary_river
            }
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = stringResource(descRes),
                contentScale = ContentScale.Crop,
                alpha = if (isDark) 0.78f else 0.96f,
                colorFilter = ColorFilter.colorMatrix(softMatrix),
                modifier = Modifier.fillMaxSize()
            )
        }

        // Animated serene water ripples over the lower water region
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerX = when (standing) {
                LifeStanding.PEACE -> w * 0.50f
                LifeStanding.STRUGGLING -> w * 0.52f
                LifeStanding.SUNK -> w * 0.50f
            }
            val waterOriginY = when (standing) {
                LifeStanding.PEACE -> h * 0.62f
                LifeStanding.STRUGGLING -> h * 0.66f
                LifeStanding.SUNK -> h * 0.56f
            }

            // Concentric slow rings
            val ringCount = if (standing == LifeStanding.SUNK) 4 else 3
            for (i in 0 until ringCount) {
                val p = (phase + i.toFloat() / ringCount) % 1f
                val rx = w * (0.08f + p * 0.38f)
                val ry = h * (0.015f + p * 0.085f)
                val fade = (1f - p) * sin(p * PI.toFloat()).coerceIn(0f, 1f)
                val color = (if (i % 2 == 0) rippleColor else accentRipple).copy(alpha = (if (i % 2 == 0) 0.22f else 0.16f) * fade)
                drawOval(
                    color = color,
                    topLeft = Offset(centerX - rx, waterOriginY + p * h * 0.08f - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = (1.6f - p * 0.8f).coerceAtLeast(0.8f).dp.toPx())
                )
            }

            // Gentle horizontal shimmer reflections
            for (j in 0..2) {
                val p = (phase + j * 0.33f) % 1f
                val drift = sin(p * 2f * PI.toFloat()) * w * 0.06f
                val y = waterOriginY + (j + 0.6f) * (h * 0.06f)
                val lineAlpha = (0.14f * (0.5f + 0.5f * sin(p * 2f * PI.toFloat()))).coerceIn(0.02f, 0.18f)
                val halfLen = w * (0.10f + j * 0.05f)
                drawLine(
                    color = Color.White.copy(alpha = lineAlpha),
                    start = Offset(centerX - halfLen + drift, y),
                    end = Offset(centerX + halfLen + drift, y),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Calm adaptive gradient fading into the card surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to if (isDark) surface.copy(alpha = 0.24f) else Color.Transparent,
                        0.48f to if (isDark) surface.copy(alpha = 0.16f) else Color.Transparent,
                        0.76f to surface.copy(alpha = if (isDark) 0.72f else 0.66f),
                        1.0f to surface.copy(alpha = if (isDark) 0.96f else 0.94f)
                    )
                )
        )

        // Subtle top-right trend badge
        val trendIcon = when {
            reportDeltaPositive(trendDelta) -> Icons.AutoMirrored.Outlined.TrendingUp
            trendDelta < 0 -> Icons.AutoMirrored.Outlined.TrendingDown
            else -> Icons.AutoMirrored.Outlined.TrendingFlat
        }
        val trendText = when {
            trendDelta > 0 -> "+$trendDelta pts"
            trendDelta < 0 -> "$trendDelta pts"
            else -> "steady"
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(surface.copy(alpha = 0.80f))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = trendIcon,
                contentDescription = null,
                tint = if (trendDelta >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isPreview) "Scene preview" else trendText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Bottom caption and live score
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = when (standing) {
                            LifeStanding.PEACE -> Icons.Outlined.Spa
                            LifeStanding.STRUGGLING -> Icons.Outlined.Explore
                            LifeStanding.SUNK -> Icons.Outlined.Water
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = standing.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.2.sp
                    )
                }
                Text(
                    text = standing.headline,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isPreview) "—" else overallScore.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isPreview) "preview" else "/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun reportDeltaPositive(delta: Int): Boolean = delta > 0

@Composable
private fun ScenePreviewChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InsightBulletSection(
    label: String,
    items: List<String>,
    dotColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MonkSectionLabel(text = label)
        items.forEach { text ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
