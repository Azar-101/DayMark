package com.daymark.app.ui.screens.today.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.local.entity.TemplateEntity
import com.daymark.app.data.repository.DailyScoreResult
import com.daymark.app.ui.theme.EmeraldContainer
import com.daymark.app.ui.theme.EmeraldPrimary
import com.daymark.app.ui.theme.HairlineBorder
import com.daymark.app.ui.theme.MutedSlate
import com.daymark.app.ui.theme.SlateSurface
import com.daymark.app.ui.theme.SlateSurfaceHigh
import com.daymark.app.ui.theme.TabularTextStyle
import com.daymark.app.ui.theme.TextPrimary
import com.daymark.app.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Hero header for the Today tab combining:
 * - Date heading + Template Switcher Pill (`Weekday ▾`)
 * - Animated circular completion ring with bold tabular center score (`82%`)
 */
@Composable
fun ProgressRingHeader(
    date: LocalDate,
    activeTemplateId: Long?,
    activeTemplateName: String,
    availableTemplates: List<TemplateEntity>,
    score: DailyScoreResult,
    onSelectTemplate: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTemplateMenu by remember { mutableStateOf(false) }

    val dayOfWeekLabel = remember(date) {
        date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
    }
    val dateSubtitle = remember(date) {
        date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    }

    val animatedProgress by animateFloatAsState(
        targetValue = score.ringProgress,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "progress_ring"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Date Header + Template Switcher Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = dayOfWeekLabel,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = dateSubtitle,
                    style = TabularTextStyle.copy(
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box {
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.clickable { showTemplateMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeTemplateName,
                                style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "Switch today's template",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showTemplateMenu,
                        onDismissRequest = { showTemplateMenu = false },
                        modifier = Modifier.background(SlateSurfaceHigh)
                    ) {
                        availableTemplates.forEach { template ->
                            val isSelected = template.id == activeTemplateId
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = template.name,
                                        color = if (isSelected) EmeraldPrimary else TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    showTemplateMenu = false
                                    if (!isSelected) {
                                        onSelectTemplate(template.id)
                                    }
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Hero Circular Progress Ring
        Box(
            modifier = Modifier.size(176.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(176.dp)) {
                val strokeWidth = 14.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                // Hairline track
                drawArc(
                    color = HairlineBorder,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Subtle emerald glow under active progress arc
                if (animatedProgress > 0.005f) {
                    drawArc(
                        color = EmeraldPrimary.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = EmeraldPrimary,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = score.displayPercent?.let { "$it%" } ?: "—",
                    style = TabularTextStyle.copy(
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (score.isPerfectDay) EmeraldPrimary else TextPrimary,
                        letterSpacing = (-1).sp
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                val totalActive = score.doneCount + score.pendingCount
                Text(
                    text = if (score.hasScorableTasks) {
                        "${score.doneCount} / $totalActive done"
                    } else {
                        "No tasks scored"
                    },
                    style = TabularTextStyle.copy(
                        fontSize = 13.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }

        // Compact Bonus / Excused Summary Chips
        if (score.bonusWeightEarned > 0 || score.skippedCount > 0) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (score.bonusWeightEarned > 0) {
                    CompactStatusChip(
                        text = "+${score.bonusWeightEarned} bonus",
                        background = EmeraldContainer,
                        contentColor = EmeraldPrimary,
                        borderColor = EmeraldPrimary.copy(alpha = 0.28f)
                    )
                }
                if (score.skippedCount > 0) {
                    CompactStatusChip(
                        text = "${score.skippedCount} excused",
                        background = SlateSurface,
                        contentColor = MutedSlate,
                        borderColor = HairlineBorder
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStatusChip(
    text: String,
    background: Color,
    contentColor: Color,
    borderColor: Color
) {
    Surface(
        color = background,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            style = TabularTextStyle.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
