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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingFlat
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoxConfig
import com.example.domain.LifeStanding
import com.example.domain.LifeSummaryReport
import com.example.domain.PillarScore
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SummaryAverageAccentDark
import com.example.ui.theme.SummaryAverageAccentLight
import com.example.ui.theme.SummaryAverageContainerDark
import com.example.ui.theme.SummaryAverageContainerLight
import com.example.ui.theme.SummaryPeaceAccentDark
import com.example.ui.theme.SummaryPeaceAccentLight
import com.example.ui.theme.SummaryPeaceContainerDark
import com.example.ui.theme.SummaryPeaceContainerLight
import com.example.ui.theme.SummaryRiverAccentDark
import com.example.ui.theme.SummaryRiverAccentLight
import com.example.ui.theme.SummaryRiverContainerDark
import com.example.ui.theme.SummaryRiverContainerLight
import kotlin.math.PI
import kotlin.math.sin

private data class StandingPalette(
    val accent: Color,
    val container: Color
)

@Composable
private fun standingPalette(standing: LifeStanding): StandingPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (standing) {
        LifeStanding.PEACE -> StandingPalette(
            accent = if (isDark) SummaryPeaceAccentDark else SummaryPeaceAccentLight,
            container = if (isDark) SummaryPeaceContainerDark else SummaryPeaceContainerLight
        )
        LifeStanding.STRUGGLING -> StandingPalette(
            accent = if (isDark) SummaryAverageAccentDark else SummaryAverageAccentLight,
            container = if (isDark) SummaryAverageContainerDark else SummaryAverageContainerLight
        )
        LifeStanding.SUNK -> StandingPalette(
            accent = if (isDark) SummaryRiverAccentDark else SummaryRiverAccentLight,
            container = if (isDark) SummaryRiverContainerDark else SummaryRiverContainerLight
        )
    }
}

private val SummaryHeadingStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 17.sp,
    lineHeight = 23.sp,
    letterSpacing = (-0.1).sp
)

private val SummaryBodyStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.5.sp,
    lineHeight = 23.sp
)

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
    val activePalette = standingPalette(activeStanding)
    val reportPalette = standingPalette(report.standing)
    val cardPad = paddingDp.coerceAtLeast(14.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (minHeightDp > 0.dp) Modifier.heightIn(min = minHeightDp) else Modifier)
            .testTag("life_summary_card"),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // ── VISUAL HERO CARD (16:9 image + clean header bar BELOW image) ──
        SummarySurfaceCard(
            padding = cardPad,
            borderColor = activePalette.accent.copy(alpha = 0.42f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.3.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPreview) "PREVIEW" else "7-DAY DATA",
                    style = MaterialTheme.typography.labelSmall,
                    color = activePalette.accent
                )
            }

            if (box.shows("lake_art")) {
                SlowLakeHeroImage(
                    standing = activeStanding,
                    accent = activePalette.accent
                )
            }

            // Dedicated Header Bar BELOW the artwork — zero text overlapping busy image details
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Status Badge
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(activePalette.container)
                            .border(
                                1.dp,
                                activePalette.accent.copy(alpha = 0.35f),
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = when (activeStanding) {
                                LifeStanding.PEACE -> Icons.Outlined.Spa
                                LifeStanding.STRUGGLING -> Icons.Outlined.Explore
                                LifeStanding.SUNK -> Icons.Outlined.Water
                            },
                            contentDescription = null,
                            tint = activePalette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = activeStanding.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = activePalette.accent
                        )
                    }

                    // Trend Chip
                    val trendText = when {
                        isPreview -> "Scene preview"
                        !report.hasEnoughData -> "Awaiting logs"
                        report.trendDelta > 0 -> "+${report.trendDelta} pts vs earlier"
                        report.trendDelta < 0 -> "${report.trendDelta} pts vs earlier"
                        else -> "Steady pace"
                    }
                    val trendIcon = when {
                        isPreview -> Icons.Outlined.Waves
                        report.trendDelta > 0 -> Icons.AutoMirrored.Outlined.TrendingUp
                        report.trendDelta < 0 -> Icons.AutoMirrored.Outlined.TrendingDown
                        else -> Icons.AutoMirrored.Outlined.TrendingFlat
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = trendIcon,
                            contentDescription = null,
                            tint = if (!isPreview && report.trendDelta >= 0 && report.hasEnoughData) {
                                activePalette.accent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = trendText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // State Title + Score Readout side-by-side cleanly
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeStanding.label,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 21.sp,
                                lineHeight = 27.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activeStanding.headline,
                            style = SummaryBodyStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.widthIn(max = 560.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(activePalette.container.copy(alpha = 0.65f))
                            .border(
                                1.dp,
                                activePalette.accent.copy(alpha = 0.28f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = when {
                                isPreview -> "—"
                                !report.hasEnoughData -> "0"
                                else -> report.overallScore.toString()
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = activePalette.accent
                        )
                        Text(
                            text = if (isPreview) "preview" else "/ 100",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (box.shows("preview_tabs")) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ScenePreviewChip(
                            label = "Live",
                            selected = previewOverride == null,
                            accent = reportPalette.accent,
                            container = reportPalette.container,
                            onClick = { previewOverride = null },
                            testTag = "summary_preview_live"
                        )
                        LifeStanding.entries.forEach { standing ->
                            val sp = standingPalette(standing)
                            ScenePreviewChip(
                                label = standing.shortTag,
                                selected = previewOverride == standing,
                                accent = sp.accent,
                                container = sp.container,
                                onClick = { previewOverride = standing },
                                testTag = "summary_preview_${standing.name.lowercase()}"
                            )
                        }
                    }
                    if (isPreview) {
                        Text(
                            text = "Previewing \"${activeStanding.label}\" artwork and tone. Cards below always reflect your real 7-day data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // ── CARD 1 — INSIGHTS FROM DATA ──
        if (box.shows("insights") || box.shows("pillars")) {
            SummarySurfaceCard(padding = cardPad) {
                SummaryCardHeader(
                    number = "01",
                    heading = "Insights from Data",
                    accent = reportPalette.accent
                )

                if (box.shows("insights")) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        report.dataInsights.forEach { insight ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(reportPalette.accent)
                                )
                                Text(
                                    text = insight,
                                    style = SummaryBodyStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(max = 580.dp)
                                )
                            }
                        }
                    }
                }

                if (box.shows("pillars")) {
                    if (box.shows("insights")) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonkSectionLabel(
                            text = "Four-Pillar Balance",
                            trailing = if (report.hasEnoughData) "${report.overallScore}/100" else "0/100"
                        )
                        ResponsiveTwoColumnGrid(items = report.pillars) { pillar ->
                            PillarBalanceRow(pillar = pillar, accent = reportPalette.accent)
                        }
                    }
                }
            }
        }

        // ── CARD 2 — STRONG & WEAK POINTS ──
        if (box.shows("strengths") || box.shows("weaknesses")) {
            val averagePalette = standingPalette(LifeStanding.STRUGGLING)
            val peacePalette = standingPalette(LifeStanding.PEACE)
            SummarySurfaceCard(padding = cardPad) {
                SummaryCardHeader(
                    number = "02",
                    heading = "Strong & Weak Points",
                    accent = reportPalette.accent
                )
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoCols = maxWidth >= 560.dp && box.shows("strengths") && box.shows("weaknesses")
                    if (useTwoCols) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            ComparisonSubCard(
                                label = "Strong Points",
                                items = report.strongPoints,
                                accent = peacePalette.accent,
                                container = peacePalette.container.copy(alpha = 0.36f),
                                modifier = Modifier.weight(1f)
                            )
                            ComparisonSubCard(
                                label = "Weak Points",
                                items = report.weakPoints,
                                accent = averagePalette.accent,
                                container = averagePalette.container.copy(alpha = 0.36f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (box.shows("strengths")) {
                                ComparisonSubCard(
                                    label = "Strong Points",
                                    items = report.strongPoints,
                                    accent = peacePalette.accent,
                                    container = peacePalette.container.copy(alpha = 0.36f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (box.shows("weaknesses")) {
                                ComparisonSubCard(
                                    label = "Weak Points",
                                    items = report.weakPoints,
                                    accent = averagePalette.accent,
                                    container = averagePalette.container.copy(alpha = 0.36f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── CARD 3 — WHERE LIFE IS LEADING ──
        if (box.shows("trajectory")) {
            SummarySurfaceCard(padding = cardPad) {
                SummaryCardHeader(
                    number = "03",
                    heading = "Where Life Is Leading",
                    accent = reportPalette.accent
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = report.trajectoryTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = report.trajectoryDetail,
                        style = SummaryBodyStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = 580.dp)
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoCols = maxWidth >= 560.dp
                    if (useTwoCols) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            TrajectoryBranchBox(
                                label = "If Unchanged",
                                body = report.ifUnchanged,
                                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TrajectoryBranchBox(
                                label = "If Adjusted",
                                body = report.ifAdjusted,
                                accent = reportPalette.accent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TrajectoryBranchBox(
                                label = "If Unchanged",
                                body = report.ifUnchanged,
                                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TrajectoryBranchBox(
                                label = "If Adjusted",
                                body = report.ifAdjusted,
                                accent = reportPalette.accent,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // ── CARD 4 — MOTIVATION & NEXT CORRECTION ──
        if (box.shows("next_step")) {
            SummarySurfaceCard(
                padding = cardPad,
                borderColor = reportPalette.accent.copy(alpha = 0.50f)
            ) {
                SummaryCardHeader(
                    number = "04",
                    heading = "Motivation & Next Correction",
                    accent = reportPalette.accent
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = report.motivationTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = report.motivationMessage,
                        style = SummaryBodyStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = 580.dp)
                    )
                }

                // ONE concrete actionable correction
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(reportPalette.container.copy(alpha = 0.55f))
                        .border(
                            1.dp,
                            reportPalette.accent.copy(alpha = 0.35f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = reportPalette.accent,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = report.nextStepLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.1.sp
                            ),
                            color = reportPalette.accent
                        )
                        Text(
                            text = report.oneNextStep,
                            style = SummaryBodyStyle.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummarySurfaceCard(
    padding: Dp,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
private fun SummaryCardHeader(
    number: String,
    heading: String,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(accent.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent
            )
        }
        Text(
            text = heading,
            style = SummaryHeadingStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SlowLakeHeroImage(
    standing: LifeStanding,
    accent: Color
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val softMatrix = remember(isDark) {
        ColorMatrix().apply { setToSaturation(if (isDark) 0.80f else 0.98f) }
    }
    val rippleLight = Color.White.copy(alpha = if (isDark) 0.16f else 0.24f)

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

    // Shimmer brush visible as calm loading skeleton behind Crossfade / image fallback
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            surface,
            surface.copy(alpha = 0.55f),
            surface
        ),
        start = Offset(phase * 400f, 0f),
        end = Offset(phase * 400f + 220f, 180f)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                shape = RoundedCornerShape(14.dp)
            )
            .background(shimmerBrush)
    ) {
        // Serene fallback icon if drawable could ever fail to render
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Waves,
                contentDescription = null,
                tint = accent.copy(alpha = 0.5f),
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = standing.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Crossfade(
            targetState = standing,
            animationSpec = tween(550),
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
                alpha = if (isDark) 0.88f else 1f,
                colorFilter = ColorFilter.colorMatrix(softMatrix),
                modifier = Modifier.fillMaxSize()
            )
        }

        // Purely atmospheric animated slow-lake ripples (no text overlaid on artwork)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerX = w * 0.50f
            val waterOriginY = when (standing) {
                LifeStanding.PEACE -> h * 0.68f
                LifeStanding.STRUGGLING -> h * 0.72f
                LifeStanding.SUNK -> h * 0.60f
            }

            val ringCount = if (standing == LifeStanding.SUNK) 4 else 3
            for (i in 0 until ringCount) {
                val p = (phase + i.toFloat() / ringCount) % 1f
                val rx = w * (0.07f + p * 0.36f)
                val ry = h * (0.015f + p * 0.08f)
                val fade = (1f - p) * sin(p * PI.toFloat()).coerceIn(0f, 1f)
                val strokeColor = (if (i % 2 == 0) rippleLight else accent)
                    .copy(alpha = (if (i % 2 == 0) 0.24f else 0.16f) * fade)
                drawOval(
                    color = strokeColor,
                    topLeft = Offset(centerX - rx, waterOriginY + p * h * 0.08f - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = (1.5f - p * 0.7f).coerceAtLeast(0.75f).dp.toPx())
                )
            }

            for (j in 0..2) {
                val p = (phase + j * 0.33f) % 1f
                val drift = sin(p * 2f * PI.toFloat()) * w * 0.05f
                val y = waterOriginY + (j + 0.5f) * (h * 0.06f)
                val lineAlpha = (0.14f * (0.5f + 0.5f * sin(p * 2f * PI.toFloat()))).coerceIn(0.02f, 0.18f)
                val halfLen = w * (0.09f + j * 0.045f)
                drawLine(
                    color = rippleLight.copy(alpha = lineAlpha),
                    start = Offset(centerX - halfLen + drift, y),
                    end = Offset(centerX + halfLen + drift, y),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun ResponsiveTwoColumnGrid(
    items: List<PillarScore>,
    content: @Composable (PillarScore) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val useTwoCols = maxWidth >= 560.dp
        if (useTwoCols) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        pair.forEach { item ->
                            Box(modifier = Modifier.weight(1f)) {
                                content(item)
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEach { content(it) }
            }
        }
    }
}

@Composable
private fun PillarBalanceRow(
    pillar: PillarScore,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "· ${pillar.detail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${pillar.score}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (pillar.score >= 70) accent else MaterialTheme.colorScheme.onSurface
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((pillar.score / 100f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(if (pillar.score >= 70) accent else MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun ComparisonSubCard(
    label: String,
    items: List<String>,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (label.startsWith("Strong")) Icons.Outlined.CheckCircle else Icons.Outlined.Explore,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.0.sp
                ),
                color = accent
            )
        }
        items.forEach { text ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = text,
                    style = SummaryBodyStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TrajectoryBranchBox(
    label: String,
    body: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.0.sp
            ),
            color = accent
        )
        Text(
            text = body,
            style = SummaryBodyStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ScenePreviewChip(
    label: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) container
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                width = 1.dp,
                color = if (selected) accent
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
            color = if (selected) accent
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
