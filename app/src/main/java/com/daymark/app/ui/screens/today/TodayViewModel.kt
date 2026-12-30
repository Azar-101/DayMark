package com.daymark.app.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.daymark.app.alarm.AlarmScheduler
import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.TaskStatus
import com.daymark.app.data.repository.DayMarkRepository
import com.daymark.app.data.repository.ScoreCalculator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * One-shot UI events (snackbars, undo prompts, exact alarm permission hints).
 */
sealed interface TodayEvent {
    data class TaskSkipped(val taskId: Long, val title: String) : TodayEvent
    data class Message(val text: String) : TodayEvent
}

class TodayViewModel(
    private val repository: DayMarkRepository
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val isSkippedExpanded = MutableStateFlow(false)
    private val editorMode = MutableStateFlow<TaskEditorMode>(TaskEditorMode.Hidden)
    private val isSeeding = MutableStateFlow(true)

    private val _events = MutableSharedFlow<TodayEvent>()
    val events: SharedFlow<TodayEvent> = _events.asSharedFlow()

    val uiState: StateFlow<TodayUiState> = combine(
        repository.observeDailyLog(today),
        repository.observeTasksForDate(today),
        repository.observeTemplates(),
        isSkippedExpanded,
        editorMode,
        isSeeding
    ) { values ->
        val log = values[0] as? com.daymark.app.data.local.entity.DailyLogEntity
        @Suppress("UNCHECKED_CAST")
        val tasks = values[1] as List<DailyTaskEntity>
        @Suppress("UNCHECKED_CAST")
        val templates = values[2] as List<com.daymark.app.data.local.entity.TemplateEntity>
        val skippedExpanded = values[3] as Boolean
        val editor = values[4] as TaskEditorMode
        val loading = values[5] as Boolean

        val active = tasks.filter { it.status != TaskStatus.SKIPPED_EXCUSED }
        val skipped = tasks.filter { it.status == TaskStatus.SKIPPED_EXCUSED }

        TodayUiState(
            date = today,
            activeTemplateId = log?.templateId,
            activeTemplateName = log?.templateNameSnapshot ?: "Weekday",
            availableTemplates = templates,
            activeTasks = active,
            skippedTasks = skipped,
            score = ScoreCalculator.calculateDailyScore(tasks),
            isSkippedSectionExpanded = skippedExpanded,
            editorMode = editor,
            isLoading = loading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(date = today)
    )

    init {
        refreshDay()
    }

    fun refreshDay() {
        viewModelScope.launch {
            isSeeding.value = true
            repository.ensureTodayTasksExist(today)
            isSeeding.value = false
        }
    }

    fun toggleTaskDone(task: DailyTaskEntity) {
        viewModelScope.launch {
            val nextStatus = if (task.status == TaskStatus.DONE) {
                TaskStatus.PENDING
            } else {
                TaskStatus.DONE
            }
            repository.updateTaskStatus(task.id, nextStatus)
        }
    }

    fun skipTaskForToday(task: DailyTaskEntity) {
        viewModelScope.launch {
            repository.updateTaskStatus(task.id, TaskStatus.SKIPPED_EXCUSED)
            _events.emit(TodayEvent.TaskSkipped(task.id, task.title))
        }
    }

    fun restoreSkippedTask(taskId: Long) {
        viewModelScope.launch {
            repository.updateTaskStatus(taskId, TaskStatus.PENDING)
        }
    }

    fun toggleSkippedSection() {
        isSkippedExpanded.value = !isSkippedExpanded.value
    }

    fun swapTemplate(templateId: Long) {
        viewModelScope.launch {
            repository.swapTodayTemplate(templateId, today)
            _events.emit(TodayEvent.Message("Swapped today's template"))
        }
    }

    fun openAddSheet() {
        editorMode.value = TaskEditorMode.AddNew
    }

    fun openEditSheet(task: DailyTaskEntity) {
        editorMode.value = TaskEditorMode.EditForToday(task)
    }

    fun dismissSheet() {
        editorMode.value = TaskEditorMode.Hidden
    }

    fun saveNewTask(
        title: String,
        weight: Int,
        hasAlarm: Boolean,
        alarmTime: String?,
        isBonus: Boolean,
        alsoAddToMasterTemplate: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.addTaskFromToday(
                title = title,
                weight = weight,
                hasAlarm = hasAlarm,
                alarmTime = alarmTime,
                isBonus = isBonus,
                alsoAddToMasterTemplate = alsoAddToMasterTemplate,
                date = today
            )
            editorMode.value = TaskEditorMode.Hidden
            handleAlarmResult(result)
        }
    }

    fun saveEditedTask(
        taskId: Long,
        title: String,
        weight: Int,
        hasAlarm: Boolean,
        alarmTime: String?,
        isBonus: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.editTaskForTodayOnly(
                taskId = taskId,
                title = title,
                weight = weight,
                hasAlarm = hasAlarm,
                alarmTime = alarmTime,
                isBonus = isBonus
            )
            editorMode.value = TaskEditorMode.Hidden
            handleAlarmResult(result)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteDailyTask(taskId)
            editorMode.value = TaskEditorMode.Hidden
            _events.emit(TodayEvent.Message("Removed for today"))
        }
    }

    private suspend fun handleAlarmResult(result: AlarmScheduler.ScheduleResult) {
        if (result is AlarmScheduler.ScheduleResult.ScheduledInexactFallback) {
            _events.emit(TodayEvent.Message("Grant Exact Alarm access in Settings for precise wake-ups"))
        }
    }

    companion object {
        fun factory(repository: DayMarkRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TodayViewModel(repository) as T
                }
            }
    }
}
