package com.daymark.app.ui.screens.today

import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.TemplateEntity
import com.daymark.app.data.repository.DailyScoreResult
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * State driving the Add / Quick-Edit ModalBottomSheet on the Today screen.
 */
sealed interface TaskEditorMode {
    data object Hidden : TaskEditorMode
    data object AddNew : TaskEditorMode
    data class EditForToday(val task: DailyTaskEntity) : TaskEditorMode
}

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val activeTemplateId: Long? = null,
    val activeTemplateName: String = "Weekday",
    val availableTemplates: List<TemplateEntity> = emptyList(),
    val activeTasks: List<DailyTaskEntity> = emptyList(),
    val skippedTasks: List<DailyTaskEntity> = emptyList(),
    val score: DailyScoreResult = DailyScoreResult(
        completedBaseWeight = 0,
        bonusWeightEarned = 0,
        denominatorWeight = 0,
        doneCount = 0,
        pendingCount = 0,
        skippedCount = 0,
        rawPercent = null,
        displayPercent = null,
        ringProgress = 0f
    ),
    val isSkippedSectionExpanded: Boolean = false,
    val editorMode: TaskEditorMode = TaskEditorMode.Hidden,
    val isLoading: Boolean = true
)

/**
 * Formats a stored 24-hour alarm string (e.g., "18:30") into a compact UI label (e.g., "6:30 PM").
 */
fun formatAlarmTimeForDisplay(alarmTime24h: String?): String {
    if (alarmTime24h.isNullOrBlank()) return ""
    return runCatching {
        val parsed = LocalTime.parse(alarmTime24h.trim(), DateTimeFormatter.ofPattern("HH:mm"))
        parsed.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    }.getOrDefault(alarmTime24h)
}
