package com.daymark.app.ui.screens.templates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.daymark.app.data.local.entity.TemplateEntity
import com.daymark.app.data.local.entity.YearlyResolutionEntity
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

private val DAY_LABELS = listOf(
    1 to "M",
    2 to "T",
    3 to "W",
    4 to "T",
    5 to "F",
    6 to "S",
    7 to "S"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateBlueprintSheet(
    mode: TemplateSheetMode,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (existing: TemplateEntity?, name: String, assignedDays: Set<Int>, isDefault: Boolean) -> Unit,
    onDelete: (TemplateEntity) -> Unit
) {
    if (mode is TemplateSheetMode.Hidden) return

    val existing = (mode as? TemplateSheetMode.Edit)?.template
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(mode) { mutableStateOf(existing?.name ?: "") }
    var assignedDays by remember(mode) { mutableStateOf(existing?.assignedDaysOfWeek ?: emptySet()) }
    var isDefault by remember(mode) { mutableStateOf(existing?.isDefault ?: false) }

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
            Text(
                text = if (existing == null) "New Template" else "Edit Template",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Template name") },
                placeholder = { Text("e.g., Travel Day, Exam Week") },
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Auto-apply on days",
                    style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DAY_LABELS.forEach { (isoDay, label) ->
                        val selected = isoDay in assignedDays
                        Surface(
                            color = if (selected) EmeraldContainer else SlateSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) EmeraldPrimary.copy(alpha = 0.65f) else HairlineBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clickable {
                                    assignedDays = assignedDays.toMutableSet().apply {
                                        if (!add(isoDay)) remove(isoDay)
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) EmeraldPrimary else TextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = SlateSurfaceHigh,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Default fallback template",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "Used when no template matches the weekday",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                        )
                    }
                    Switch(
                        checked = isDefault,
                        onCheckedChange = { isDefault = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CharcoalBackground,
                            checkedTrackColor = EmeraldPrimary,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = SlateSurface
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing != null && canDelete) {
                    OutlinedButton(
                        onClick = { onDelete(existing) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete template",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Button(
                    onClick = { onSave(existing, name, assignedDays, isDefault) },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = CharcoalBackground
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = if (existing == null) "Create Template" else "Save Template",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateTaskEditorSheet(
    mode: TemplateTaskSheetMode,
    habitResolutions: List<YearlyResolutionEntity>,
    onDismiss: () -> Unit,
    onSave: (
        mode: TemplateTaskSheetMode,
        title: String,
        weight: Int,
        resolutionId: Long?,
        hasAlarm: Boolean,
        alarmTime: String?
    ) -> Unit,
    onRetire: (Long) -> Unit
) {
    if (mode is TemplateTaskSheetMode.Hidden) return

    val editingTask = (mode as? TemplateTaskSheetMode.Edit)?.task
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(mode) { mutableStateOf(editingTask?.title ?: "") }
    var weight by remember(mode) { mutableIntStateOf(editingTask?.weight ?: 1) }
    var resolutionId by remember(mode) { mutableStateOf(editingTask?.resolutionId) }
    var hasAlarm by remember(mode) { mutableStateOf(editingTask?.hasAlarm ?: false) }
    var alarmTime24h by remember(mode) { mutableStateOf(editingTask?.alarmTime ?: "06:30") }
    var showTimePicker by remember { mutableStateOf(false) }
    var showGoalMenu by remember { mutableStateOf(false) }

    val selectedGoalLabel = habitResolutions.firstOrNull { it.id == resolutionId }?.title ?: "None"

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
            Column {
                Text(
                    text = if (editingTask == null) "Add Blueprint Task" else "Edit Blueprint Task",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Applies to future days only — past history stays locked.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(1 to "1x Normal", 2 to "2x Important").forEach { (value, label) ->
                    val selected = weight == value
                    Surface(
                        color = if (selected) EmeraldContainer else SlateSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) EmeraldPrimary.copy(alpha = 0.6f) else HairlineBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clickable { weight = value }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = TabularTextStyle.copy(
                                    color = if (selected) EmeraldPrimary else TextSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            )
                        }
                    }
                }
            }

            // Link to Yearly Resolution (LINKED_HABIT)
            if (habitResolutions.isNotEmpty()) {
                Box {
                    Surface(
                        color = SlateSurfaceHigh,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showGoalMenu = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = if (resolutionId != null) EmeraldPrimary else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Link to yearly goal",
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                    )
                                    Text(
                                        text = selectedGoalLabel,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            color = if (resolutionId != null) EmeraldPrimary else TextPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelLarge.copy(color = EmeraldPrimary)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showGoalMenu,
                        onDismissRequest = { showGoalMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None") },
                            onClick = {
                                resolutionId = null
                                showGoalMenu = false
                            }
                        )
                        habitResolutions.forEach { res ->
                            DropdownMenuItem(
                                text = { Text("${res.title} (${res.year})") },
                                onClick = {
                                    resolutionId = res.id
                                    showGoalMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Optional Exact Alarm Toggle
            Surface(
                color = SlateSurfaceHigh,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (hasAlarm) AmberAccent.copy(alpha = 0.35f) else HairlineBorder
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = if (hasAlarm) AmberAccent else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Alarm Mode",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingTask != null) {
                    OutlinedButton(
                        onClick = { onRetire(editingTask.id) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove task from template",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            mode,
                            title,
                            weight,
                            resolutionId,
                            hasAlarm,
                            if (hasAlarm) alarmTime24h else null
                        )
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = CharcoalBackground
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = if (editingTask == null) "Add to Template" else "Save Changes",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val parts = alarmTime24h.split(":")
        val timePickerState = rememberTimePickerState(
            initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 6,
            initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 30,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = SlateSurface,
            title = { Text("Alarm Time", color = TextPrimary, fontWeight = FontWeight.SemiBold) },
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
