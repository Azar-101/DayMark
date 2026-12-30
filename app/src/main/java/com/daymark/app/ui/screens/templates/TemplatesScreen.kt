package com.daymark.app.ui.screens.templates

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daymark.app.data.local.entity.TemplateTaskEntity
import com.daymark.app.ui.screens.today.formatAlarmTimeForDisplay
import com.daymark.app.ui.theme.AmberAccent
import com.daymark.app.ui.theme.AmberContainer
import com.daymark.app.ui.theme.CharcoalBackground
import com.daymark.app.ui.theme.EmeraldContainer
import com.daymark.app.ui.theme.EmeraldPrimary
import com.daymark.app.ui.theme.HairlineBorder
import com.daymark.app.ui.theme.MutedSlate
import com.daymark.app.ui.theme.SlateSurface
import com.daymark.app.ui.theme.SlateSurfaceHigh
import com.daymark.app.ui.theme.TabularTextStyle
import com.daymark.app.ui.theme.TextPrimary
import com.daymark.app.ui.theme.TextSecondary

private val WEEK_CHIPS = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")

@Composable
fun TemplatesScreen(
    viewModel: TemplatesViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTemplate = uiState.selectedBundle?.template
    val goalTitles = uiState.habitResolutions.associate { it.id to it.title }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CharcoalBackground,
        floatingActionButton = {
            if (selectedTemplate != null) {
                FloatingActionButton(
                    onClick = viewModel::openAddTask,
                    containerColor = EmeraldPrimary,
                    contentColor = CharcoalBackground,
                    shape = RoundedCornerShape(18.dp),
                    elevation = FloatingActionButtonDefaults.elevation(2.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add blueprint task")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CharcoalBackground)
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "title") {
                Column {
                    Text(
                        text = "Templates",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Reusable blueprints for your daily checklist",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                }
            }

            // Horizontal Template Selector Pills
            item(key = "template_pills") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(uiState.templates, key = { it.template.id }) { bundle ->
                        val selected = bundle.template.id == selectedTemplate?.id
                        Surface(
                            color = if (selected) EmeraldContainer else SlateSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) EmeraldPrimary.copy(alpha = 0.6f) else HairlineBorder
                            ),
                            modifier = Modifier.clickable { viewModel.selectTemplate(bundle.template.id) }
                        ) {
                            Text(
                                text = bundle.template.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) EmeraldPrimary else TextPrimary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }

                    item(key = "add_template_pill") {
                        Surface(
                            color = SlateSurfaceHigh,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.clickable(onClick = viewModel::openCreateTemplate)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "New",
                                    style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
                                )
                            }
                        }
                    }
                }
            }

            // Selected Template Config Card (Days of Week + Future-only Banner)
            if (selectedTemplate != null) {
                item(key = "template_config") {
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = selectedTemplate.name,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    if (selectedTemplate.isDefault) {
                                        Surface(
                                            color = EmeraldContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "Default",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = EmeraldPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.openEditTemplate(selectedTemplate) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit template",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WEEK_CHIPS.forEach { (isoDay, label) ->
                                    val active = isoDay in selectedTemplate.assignedDaysOfWeek
                                    Surface(
                                        color = if (active) EmeraldContainer else SlateSurfaceHigh,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) EmeraldPrimary.copy(alpha = 0.55f) else HairlineBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clickable {
                                                viewModel.toggleDayAssignment(selectedTemplate, isoDay)
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = if (active) EmeraldPrimary else MutedSlate,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockClock,
                                    contentDescription = null,
                                    tint = MutedSlate,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Edits affect future days only — past logs stay locked.",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MutedSlate)
                                )
                            }
                        }
                    }
                }

                item(key = "tasks_label") {
                    Text(
                        text = "BLUEPRINT TASKS (${uiState.selectedActiveTasks.size})",
                        style = TabularTextStyle.copy(
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                    )
                }

                if (uiState.selectedActiveTasks.isEmpty()) {
                    item(key = "empty_tasks") {
                        Surface(
                            color = SlateSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No tasks in this blueprint",
                                    style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap + to add tasks to ${selectedTemplate.name}.",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                                )
                            }
                        }
                    }
                } else {
                    items(uiState.selectedActiveTasks, key = { it.id }) { task ->
                        TemplateTaskRow(
                            task = task,
                            linkedGoalTitle = task.resolutionId?.let { goalTitles[it] },
                            onClick = { viewModel.openEditTask(task) }
                        )
                    }
                }
            }
        }
    }

    TemplateBlueprintSheet(
        mode = uiState.templateSheetMode,
        canDelete = uiState.templates.size > 1,
        onDismiss = viewModel::dismissTemplateSheet,
        onSave = viewModel::saveTemplate,
        onDelete = viewModel::deleteTemplate
    )

    TemplateTaskEditorSheet(
        mode = uiState.taskSheetMode,
        habitResolutions = uiState.habitResolutions,
        onDismiss = viewModel::dismissTaskSheet,
        onSave = viewModel::saveTask,
        onRetire = viewModel::retireTask
    )
}

@Composable
private fun TemplateTaskRow(
    task: TemplateTaskEntity,
    linkedGoalTitle: String?,
    onClick: () -> Unit
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                                color = if (task.weight > 1) TextPrimary else TextSecondary
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    if (task.hasAlarm && !task.alarmTime.isNullOrBlank()) {
                        Surface(
                            color = AmberContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.28f))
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

                    if (!linkedGoalTitle.isNullOrBlank()) {
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = linkedGoalTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit task",
                tint = MutedSlate,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
