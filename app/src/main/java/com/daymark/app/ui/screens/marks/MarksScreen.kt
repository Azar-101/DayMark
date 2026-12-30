package com.daymark.app.ui.screens.marks

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daymark.app.data.local.entity.TaskStatus
import com.daymark.app.data.repository.DailyScoreResult
import com.daymark.app.ui.theme.AmberAccent
import com.daymark.app.ui.theme.AmberContainer
import com.daymark.app.ui.theme.CharcoalBackground
import com.daymark.app.ui.theme.EmeraldContainer
import com.daymark.app.ui.theme.EmeraldDim
import com.daymark.app.ui.theme.EmeraldPrimary
import com.daymark.app.ui.theme.HairlineBorder
import com.daymark.app.ui.theme.MutedSlate
import com.daymark.app.ui.theme.SlateSurface
import com.daymark.app.ui.theme.SlateSurfaceHigh
import com.daymark.app.ui.theme.TabularTextStyle
import com.daymark.app.ui.theme.TextPrimary
import com.daymark.app.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HEATMAP_HEADERS = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun MarksScreen(
    viewModel: MarksViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val summary = uiState.summary

    val monthLabel = remember(uiState.selectedMonth) {
        uiState.selectedMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()))
    }

    val (gradeColor, gradeBg) = when (summary.grade) {
        "A+", "A" -> EmeraldPrimary to EmeraldContainer
        "B" -> AmberAccent to AmberContainer
        else -> MutedSlate to SlateSurfaceHigh
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalBackground),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Month Switcher
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Marks",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Monthly report card",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                }

                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.changeMonth(-1) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = TextSecondary)
                        }
                        Text(
                            text = monthLabel,
                            style = TabularTextStyle.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            ),
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        IconButton(
                            onClick = { viewModel.changeMonth(1) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = TextSecondary)
                        }
                    }
                }
            }
        }

        // Shareable Report Card
        item(key = "report_card") {
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(gradeBg)
                                .border(1.5.dp, gradeColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (summary.loggedDays > 0) summary.grade else "—",
                                style = TabularTextStyle.copy(
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = gradeColor
                                )
                            )
                        }

                        Column {
                            Text(
                                text = if (summary.loggedDays > 0) "${summary.averageScore}/100" else "No logs",
                                style = TabularTextStyle.copy(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            )
                            Text(
                                text = "${summary.loggedDays} ${if (summary.loggedDays == 1) "day" else "days"} logged",
                                style = TabularTextStyle.copy(
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            )
                            Text(
                                text = "A+ 90+  •  A 80+  •  B 70+  •  C 60+",
                                style = TabularTextStyle.copy(
                                    color = MutedSlate,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, uiState.buildShareableReport())
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Monthly Mark"))
                        },
                        enabled = summary.loggedDays > 0
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share monthly report",
                            tint = if (summary.loggedDays > 0) EmeraldPrimary else MutedSlate
                        )
                    }
                }
            }
        }

        // GitHub-style Rounded-Square Calendar Heatmap
        item(key = "heatmap") {
            MonthlyHeatmapCard(
                month = uiState.selectedMonth,
                dailyScores = summary.dailyScoresByDate,
                onSelectDate = viewModel::openPastDay
            )
        }

        // 2x2 Insights Grid
        item(key = "insights_title") {
            Text(
                text = "INSIGHTS",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        item(key = "insights_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InsightCard(
                    label = "100% DAYS",
                    value = summary.perfectDays.toString(),
                    accent = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
                InsightCard(
                    label = "BEST STREAK",
                    value = "${summary.bestStreak}d",
                    accent = AmberAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "insights_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InsightCard(
                    label = "STRONGEST HABIT",
                    value = summary.strongestHabitTitle ?: "—",
                    subtext = summary.strongestHabitTitle?.let { "${summary.strongestHabitCount} done" },
                    accent = EmeraldPrimary,
                    isTextValue = true,
                    modifier = Modifier.weight(1f)
                )
                InsightCard(
                    label = "MOST SKIPPED",
                    value = summary.mostSkippedTitle ?: "—",
                    subtext = summary.mostSkippedTitle?.let { "${summary.mostSkippedCount} excused" },
                    accent = MutedSlate,
                    isTextValue = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    uiState.selectedPastDay?.let { snapshot ->
        PastDaySnapshotSheet(
            snapshot = snapshot,
            onDismiss = viewModel::dismissPastDay
        )
    }
}

@Composable
private fun MonthlyHeatmapCard(
    month: YearMonth,
    dailyScores: Map<LocalDate, DailyScoreResult>,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstDayOffset = month.atDay(1).dayOfWeek.value - 1 // Monday = 0 .. Sunday = 6
    val daysInMonth = month.lengthOfMonth()
    val totalCells = firstDayOffset + daysInMonth
    val rows = (totalCells + 6) / 7
    val today = LocalDate.now()

    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTIVITY HEATMAP",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = "Tap a day to view snapshot",
                    style = MaterialTheme.typography.labelSmall.copy(color = MutedSlate)
                )
            }

            // Weekday Headers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HEATMAP_HEADERS.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MutedSlate,
                            fontWeight = FontWeight.SemiBold
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Rounded-square Grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - firstDayOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val date = month.atDay(dayNum)
                                val score = dailyScores[date]
                                val cellColor = heatmapColorForScore(score?.rawPercent)
                                val isToday = date == today

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cellColor)
                                        .border(
                                            width = if (isToday) 1.5.dp else 1.dp,
                                            color = if (isToday) TextPrimary.copy(alpha = 0.7f) else HairlineBorder.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable(enabled = score != null) {
                                            onSelectDate(date)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = TabularTextStyle.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (score != null) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                (score?.rawPercent ?: 0.0) >= 80.0 -> CharcoalBackground
                                                score != null -> TextPrimary
                                                else -> MutedSlate
                                            }
                                        )
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Compact Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Less", style = MaterialTheme.typography.labelSmall.copy(color = MutedSlate))
                Spacer(modifier = Modifier.width(6.dp))
                listOf(
                    SlateSurfaceHigh,
                    EmeraldPrimary.copy(alpha = 0.25f),
                    EmeraldDim.copy(alpha = 0.55f),
                    EmeraldPrimary.copy(alpha = 0.85f),
                    EmeraldPrimary
                ).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(swatch)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text("More", style = MaterialTheme.typography.labelSmall.copy(color = MutedSlate))
            }
        }
    }
}

private fun heatmapColorForScore(percent: Double?): Color = when {
    percent == null -> SlateSurfaceHigh
    percent >= 95.0 -> EmeraldPrimary
    percent >= 80.0 -> EmeraldPrimary.copy(alpha = 0.78f)
    percent >= 60.0 -> EmeraldDim.copy(alpha = 0.45f)
    percent > 0.0 -> EmeraldPrimary.copy(alpha = 0.22f)
    else -> SlateSurfaceHigh
}

@Composable
private fun InsightCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    subtext: String? = null,
    isTextValue: Boolean = false
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = if (isTextValue) {
                    MaterialTheme.typography.titleMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    TabularTextStyle.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtext != null) {
                Text(
                    text = subtext,
                    style = TabularTextStyle.copy(
                        fontSize = 11.sp,
                        color = accent
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PastDaySnapshotSheet(
    snapshot: PastDaySnapshot,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateLabel = snapshot.date.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateSurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = snapshot.log?.templateNameSnapshot ?: "Daily Log",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                        )
                        if (snapshot.log?.isLocked == true) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked snapshot",
                                tint = MutedSlate,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = snapshot.score.displayPercent?.let { "$it%" } ?: "—",
                        style = TabularTextStyle.copy(
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                snapshot.tasks.forEach { task ->
                    val (icon, tint, strikethrough) = when (task.status) {
                        TaskStatus.DONE -> Triple(Icons.Rounded.CheckCircle, EmeraldPrimary, true)
                        TaskStatus.SKIPPED_EXCUSED -> Triple(Icons.Rounded.FastForward, MutedSlate, true)
                        TaskStatus.PENDING -> Triple(Icons.Rounded.RadioButtonUnchecked, TextSecondary, false)
                    }

                    Surface(
                        color = SlateSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (task.status == TaskStatus.SKIPPED_EXCUSED) MutedSlate else TextPrimary,
                                    textDecoration = if (strikethrough) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (task.weight > 1) {
                                Text(
                                    text = "${task.weight}x",
                                    style = TabularTextStyle.copy(
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
