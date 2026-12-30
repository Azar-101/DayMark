package com.daymark.app.ui.screens.today.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.TaskStatus
import com.daymark.app.ui.screens.today.formatAlarmTimeForDisplay
import com.daymark.app.ui.theme.AmberAccent
import com.daymark.app.ui.theme.AmberContainer
import com.daymark.app.ui.theme.CharcoalBackground
import com.daymark.app.ui.theme.EmeraldContainer
import com.daymark.app.ui.theme.EmeraldPrimary
import com.daymark.app.ui.theme.HairlineBorder
import com.daymark.app.ui.theme.MutedSlate
import com.daymark.app.ui.theme.MutedSlateSurface
import com.daymark.app.ui.theme.SlateSurface
import com.daymark.app.ui.theme.SlateSurfaceHigh
import com.daymark.app.ui.theme.TabularTextStyle
import com.daymark.app.ui.theme.TextPrimary
import com.daymark.app.ui.theme.TextSecondary

/**
 * Interactive task row supporting:
 * - Large `48.dp` check-off touch target with emerald fill and haptic click
 * - Smooth fade + strike-through animation when marked DONE
 * - Left swipe-to-skip revealing a calm slate background (never harsh red)
 * - Compact amber pill (`⏰ 6:30 PM`) for timed alarms
 * - Tap card body to open "Quick Edit for Today" bottom sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTaskCard(
    task: DailyTaskEntity,
    onToggleDone: () -> Unit,
    onSkipToday: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSkipToday()
                true
            } else {
                false
            }
        }
    )

    // Ensure recycled/restored rows reset cleanly
    LaunchedEffect(task.id, task.status) {
        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val isRevealed = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bgColor by animateColorAsState(
                targetValue = if (isRevealed) MutedSlateSurface else CharcoalBackground,
                animationSpec = tween(180),
                label = "skip_bg"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .border(1.dp, if (isRevealed) MutedSlate.copy(alpha = 0.35f) else Color.Transparent, RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Skip Today",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MutedSlate,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = "Skip Today",
                        tint = MutedSlate,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    ) {
        TaskCardBody(
            task = task,
            onToggleDone = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleDone()
            },
            onClick = onClick
        )
    }
}

@Composable
private fun TaskCardBody(
    task: DailyTaskEntity,
    onToggleDone: () -> Unit,
    onClick: () -> Unit
) {
    val isDone = task.status == TaskStatus.DONE
    val contentAlpha by animateFloatAsState(
        targetValue = if (isDone) 0.52f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "task_alpha"
    )
    val circleFill by animateColorAsState(
        targetValue = if (isDone) EmeraldPrimary else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "check_fill"
    )
    val circleBorder by animateColorAsState(
        targetValue = if (isDone) EmeraldPrimary else TextSecondary.copy(alpha = 0.5f),
        animationSpec = tween(durationMillis = 200),
        label = "check_border"
    )

    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDone) HairlineBorder.copy(alpha = 0.7f) else HairlineBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Large 48.dp touch target for effortless one-handed check-off
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleDone),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(circleFill)
                        .border(1.75.dp, circleBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = CharcoalBackground,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Title & Badges
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(contentAlpha)
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = if (isDone) TextSecondary else TextPrimary,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val showMetaRow = task.weight > 1 || task.isBonus || task.isOneOff || (task.hasAlarm && !task.alarmTime.isNullOrBlank())
                if (showMetaRow) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (task.hasAlarm && !task.alarmTime.isNullOrBlank()) {
                            Surface(
                                color = AmberContainer,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = AmberAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = formatAlarmTimeForDisplay(task.alarmTime),
                                        style = TabularTextStyle.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AmberAccent
                                        )
                                    )
                                }
                            }
                        }

                        if (task.weight > 1) {
                            Surface(
                                color = SlateSurfaceHigh,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = "${task.weight}x",
                                    style = TabularTextStyle.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    ),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (task.isBonus) {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Bonus",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else if (task.isOneOff) {
                            Surface(
                                color = SlateSurfaceHigh,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Today only",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = TextSecondary
                                    ),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact row displayed inside the collapsible "Skipped Today (N)" footer section.
 */
@Composable
fun SkippedTaskRow(
    task: DailyTaskEntity,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurface.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HairlineBorder.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MutedSlate,
                        textDecoration = TextDecoration.LineThrough
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Excused • excluded from score",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MutedSlate.copy(alpha = 0.8f)
                    )
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "Restore",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onRestore)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}
