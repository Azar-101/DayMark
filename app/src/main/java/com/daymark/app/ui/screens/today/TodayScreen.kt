package com.daymark.app.ui.screens.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daymark.app.data.local.entity.TaskStatus
import com.daymark.app.ui.screens.today.components.ExactAlarmPermissionBanner
import com.daymark.app.ui.screens.today.components.ProgressRingHeader
import com.daymark.app.ui.screens.today.components.SkippedTaskRow
import com.daymark.app.ui.screens.today.components.SwipeableTaskCard
import com.daymark.app.ui.screens.today.components.TaskEditorBottomSheet
import com.daymark.app.ui.theme.CharcoalBackground
import com.daymark.app.ui.theme.EmeraldPrimary
import com.daymark.app.ui.theme.HairlineBorder
import com.daymark.app.ui.theme.MutedSlate
import com.daymark.app.ui.theme.SlateSurface
import com.daymark.app.ui.theme.SlateSurfaceHigh
import com.daymark.app.ui.theme.TabularTextStyle
import com.daymark.app.ui.theme.TextPrimary
import com.daymark.app.ui.theme.TextSecondary

/**
 * Primary DayMark screen displaying:
 * - Date header & template switcher pill (`Weekday ▾`)
 * - Animated hero circular progress ring (`82%`)
 * - Checklist cards with large check-off touch targets and calm swipe-to-skip
 * - Collapsible `"Skipped Today (N)"` section so excused items stay out of the way
 * - Emerald FAB opening the "Just for Today" modal bottom sheet
 */
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    canScheduleExactAlarms: Boolean = true,
    onEnableExactAlarms: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val hasPendingAlarmToday = remember(uiState.activeTasks) {
        uiState.activeTasks.any {
            it.status == TaskStatus.PENDING && it.hasAlarm && !it.alarmTime.isNullOrBlank()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TodayEvent.TaskSkipped -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Skipped \"${event.title}\" for today",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreSkippedTask(event.taskId)
                    }
                }

                is TodayEvent.Message -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CharcoalBackground,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openAddSheet,
                containerColor = EmeraldPrimary,
                contentColor = CharcoalBackground,
                shape = RoundedCornerShape(18.dp),
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 4.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add task",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading && uiState.activeTasks.isEmpty() && uiState.skippedTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = EmeraldPrimary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CharcoalBackground)
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 16.dp,
                    bottom = 96.dp // Clearance above FAB & bottom bar
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Hero Progress Ring + Date & Template Switcher
                item(key = "header") {
                    ProgressRingHeader(
                        date = uiState.date,
                        activeTemplateId = uiState.activeTemplateId,
                        activeTemplateName = uiState.activeTemplateName,
                        availableTemplates = uiState.availableTemplates,
                        score = uiState.score,
                        onSelectTemplate = viewModel::swapTemplate,
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }

                // Contextual Exact Alarm Permission Banner (Android 12+)
                if (hasPendingAlarmToday && !canScheduleExactAlarms) {
                    item(key = "exact_alarm_banner") {
                        ExactAlarmPermissionBanner(
                            onEnableClick = onEnableExactAlarms,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                // Section label
                item(key = "checklist_label") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TODAY'S CHECKLIST",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "Swipe left to skip",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MutedSlate
                            )
                        )
                    }
                }

                // Active Tasks (PENDING + DONE)
                if (uiState.activeTasks.isEmpty()) {
                    item(key = "empty_state") {
                        Surface(
                            color = SlateSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (uiState.skippedTasks.isNotEmpty()) {
                                        "All remaining tasks excused"
                                    } else {
                                        "No tasks scheduled yet"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = TextPrimary
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap + to add a task just for today or to your template.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.activeTasks,
                        key = { it.id }
                    ) { task ->
                        SwipeableTaskCard(
                            task = task,
                            onToggleDone = { viewModel.toggleTaskDone(task) },
                            onSkipToday = { viewModel.skipTaskForToday(task) },
                            onClick = { viewModel.openEditSheet(task) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                // Collapsible "Skipped Today (N)" Section
                if (uiState.skippedTasks.isNotEmpty()) {
                    item(key = "skipped_header") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = SlateSurfaceHigh.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = viewModel::toggleSkippedSection)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Skipped Today (${uiState.skippedTasks.size})",
                                    style = TabularTextStyle.copy(
                                        color = MutedSlate,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = MaterialTheme.typography.labelLarge.fontSize
                                    )
                                )
                                Icon(
                                    imageVector = if (uiState.isSkippedSectionExpanded) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = if (uiState.isSkippedSectionExpanded) {
                                        "Collapse skipped tasks"
                                    } else {
                                        "Expand skipped tasks"
                                    },
                                    tint = MutedSlate,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    item(key = "skipped_items") {
                        AnimatedVisibility(
                            visible = uiState.isSkippedSectionExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                uiState.skippedTasks.forEach { skipped ->
                                    SkippedTaskRow(
                                        task = skipped,
                                        onRestore = { viewModel.restoreSkippedTask(skipped.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    TaskEditorBottomSheet(
        mode = uiState.editorMode,
        activeTemplateName = uiState.activeTemplateName,
        onDismiss = viewModel::dismissSheet,
        onSaveNew = viewModel::saveNewTask,
        onSaveEdit = viewModel::saveEditedTask,
        onDeleteTask = viewModel::deleteTask
    )
}
