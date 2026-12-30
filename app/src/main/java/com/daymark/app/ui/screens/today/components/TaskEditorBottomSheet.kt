package com.daymark.app.ui.screens.today.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daymark.app.ui.screens.today.TaskEditorMode
import com.daymark.app.ui.screens.today.formatAlarmTimeForDisplay
import com.daymark.app.ui.theme.AmberAccent
import com.daymark.app.ui.theme.AmberContainer
import com.daymark.app.ui.theme.CharcoalBackground
import com.daymark.app.ui.theme.EmeraldContainer
import com.daymark.app.ui.theme.EmeraldPrimary
import com.daymark.app.ui.theme.HairlineBorder
import com.daymark.app.ui.theme.SlateSurface
import com.daymark.app.ui.theme.SlateSurfaceHigh
import com.daymark.app.ui.theme.TabularTextStyle
import com.daymark.app.ui.theme.TextPrimary
import com.daymark.app.ui.theme.TextSecondary
import java.util.Locale

/**
 * "Just for Today" modal bottom sheet handling both:
 * - Adding a new task (default: "Just for Today" with optional Bonus, or toggle to add to Master Template)
 * - Quick-editing an existing task's title, weight, or alarm time for today only
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorBottomSheet(
    mode: TaskEditorMode,
    activeTemplateName: String,
    onDismiss: () -> Unit,
    onSaveNew: (
        title: String,
        weight: Int,
        hasAlarm: Boolean,
        alarmTime: String?,
        isBonus: Boolean,
        alsoAddToMasterTemplate: Boolean
    ) -> Unit,
    onSaveEdit: (
        taskId: Long,
        title: String,
        weight: Int,
        hasAlarm: Boolean,
        alarmTime: String?,
        isBonus: Boolean
    ) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    if (mode is TaskEditorMode.Hidden) return

    val editingTask = (mode as? TaskEditorMode.EditForToday)?.task
    val isEditing = editingTask != null

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(mode) { mutableStateOf(editingTask?.title ?: "") }
    var weight by remember(mode) { mutableIntStateOf(editingTask?.weight ?: 1) }
    var hasAlarm by remember(mode) { mutableStateOf(editingTask?.hasAlarm ?: false) }
    var alarmTime24h by remember(mode) { mutableStateOf(editingTask?.alarmTime ?: "06:30") }
    var isBonus by remember(mode) { mutableStateOf(editingTask?.isBonus ?: false) }
    var alsoAddToTemplate by remember(mode) { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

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
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Title & Subtitle
            Column {
                Text(
                    text = if (isEditing) "Edit for Today Only" else "Add Task",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isEditing) {
                        "Your $activeTemplateName master template won't be changed."
                    } else {
                        "Choose whether this stays just for today or updates $activeTemplateName."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
            }

            // Task Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                placeholder = { Text("e.g., Evening mobility session") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = HairlineBorder,
                    focusedLabelColor = EmeraldPrimary,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = EmeraldPrimary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Priority Weight Selector (1x / 2x)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Priority weight",
                    style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WeightChoicePill(
                        label = "1x Normal",
                        selected = weight == 1,
                        onClick = { weight = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    WeightChoicePill(
                        label = "2x Important",
                        selected = weight == 2,
                        onClick = { weight = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Scope Toggle (Add Mode Only)
            if (!isEditing) {
                Surface(
                    color = SlateSurfaceHigh,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (alsoAddToTemplate) {
                                        "Also add to $activeTemplateName"
                                    } else {
                                        "Just for Today"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    )
                                )
                                Text(
                                    text = if (alsoAddToTemplate) {
                                        "Appears on future $activeTemplateName days too"
                                    } else {
                                        "One-off task • template stays untouched"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                            Switch(
                                checked = alsoAddToTemplate,
                                onCheckedChange = {
                                    alsoAddToTemplate = it
                                    if (it) isBonus = false
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CharcoalBackground,
                                    checkedTrackColor = EmeraldPrimary,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = SlateSurface
                                )
                            )
                        }

                        AnimatedVisibility(visible = !alsoAddToTemplate) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isBonus = !isBonus }
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mark as Bonus (+)",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = if (isBonus) EmeraldPrimary else TextPrimary
                                        )
                                    )
                                    Text(
                                        text = "Extra credit only — never lowers today's score",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = TextSecondary
                                        )
                                    )
                                }
                                Switch(
                                    checked = isBonus,
                                    onCheckedChange = { isBonus = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = CharcoalBackground,
                                        checkedTrackColor = EmeraldPrimary,
                                        uncheckedThumbColor = TextSecondary,
                                        uncheckedTrackColor = SlateSurface
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Optional Exact Alarm Mode
            Surface(
                color = SlateSurfaceHigh,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hasAlarm) AmberAccent.copy(alpha = 0.35f) else HairlineBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = if (hasAlarm) AmberAccent else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Alarm Mode",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            )
                            Text(
                                text = if (hasAlarm) "Full-screen wake-up alert" else "Silent checklist item",
                                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (hasAlarm) {
                            Surface(
                                color = AmberContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable { showTimePicker = true }
                            ) {
                                Text(
                                    text = formatAlarmTimeForDisplay(alarmTime24h),
                                    style = TabularTextStyle.copy(
                                        color = AmberAccent,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Switch(
                            checked = hasAlarm,
                            onCheckedChange = { hasAlarm = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CharcoalBackground,
                                checkedTrackColor = AmberAccent,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = SlateSurface
                            )
                        )
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingTask != null) {
                    OutlinedButton(
                        onClick = { onDeleteTask(editingTask.id) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove for today",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val cleaned = title.trim()
                        if (cleaned.isEmpty()) return@Button
                        if (editingTask != null) {
                            onSaveEdit(
                                editingTask.id,
                                cleaned,
                                weight,
                                hasAlarm,
                                if (hasAlarm) alarmTime24h else null,
                                isBonus
                            )
                        } else {
                            onSaveNew(
                                cleaned,
                                weight,
                                hasAlarm,
                                if (hasAlarm) alarmTime24h else null,
                                isBonus,
                                alsoAddToTemplate
                            )
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = CharcoalBackground,
                        disabledContainerColor = SlateSurfaceHigh,
                        disabledContentColor = TextSecondary
                    )
                ) {
                    Text(
                        text = if (isEditing) "Save for Today" else "Add Task",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val parts = alarmTime24h.split(":")
        val initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 6
        val initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 30
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = SlateSurface,
            title = {
                Text("Alarm Time", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            },
            text = {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = SlateSurfaceHigh,
                        selectorColor = AmberAccent,
                        periodSelectorSelectedContainerColor = AmberContainer,
                        periodSelectorSelectedContentColor = AmberAccent,
                        timeSelectorSelectedContainerColor = AmberContainer,
                        timeSelectorSelectedContentColor = AmberAccent,
                        timeSelectorUnselectedContainerColor = SlateSurfaceHigh,
                        timeSelectorUnselectedContentColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        alarmTime24h = String.format(
                            Locale.US,
                            "%02d:%02d",
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        showTimePicker = false
                    }
                ) {
                    Text("Set", color = AmberAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun WeightChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) EmeraldContainer else SlateSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) EmeraldPrimary.copy(alpha = 0.6f) else HairlineBorder
        ),
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = TabularTextStyle.copy(
                    color = if (selected) EmeraldPrimary else TextSecondary,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 13.sp
                )
            )
        }
    }
}
