package com.daymark.app.ui.screens.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.daymark.app.data.local.dao.TemplateWithTasks
import com.daymark.app.data.local.entity.TemplateEntity
import com.daymark.app.data.local.entity.TemplateTaskEntity
import com.daymark.app.data.local.entity.YearlyResolutionEntity
import com.daymark.app.data.repository.DayMarkRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TemplateSheetMode {
    data object Hidden : TemplateSheetMode
    data object Create : TemplateSheetMode
    data class Edit(val template: TemplateEntity) : TemplateSheetMode
}

sealed interface TemplateTaskSheetMode {
    data object Hidden : TemplateTaskSheetMode
    data class Add(val templateId: Long) : TemplateTaskSheetMode
    data class Edit(val task: TemplateTaskEntity) : TemplateTaskSheetMode
}

data class TemplatesUiState(
    val templates: List<TemplateWithTasks> = emptyList(),
    val selectedTemplateId: Long? = null,
    val habitResolutions: List<YearlyResolutionEntity> = emptyList(),
    val templateSheetMode: TemplateSheetMode = TemplateSheetMode.Hidden,
    val taskSheetMode: TemplateTaskSheetMode = TemplateTaskSheetMode.Hidden
) {
    val selectedBundle: TemplateWithTasks?
        get() = templates.firstOrNull { it.template.id == selectedTemplateId }
            ?: templates.firstOrNull()

    val selectedActiveTasks: List<TemplateTaskEntity>
        get() = selectedBundle?.tasks
            ?.filter { it.isActive }
            ?.sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .orEmpty()
}

class TemplatesViewModel(
    private val repository: DayMarkRepository
) : ViewModel() {

    private val selectedId = MutableStateFlow<Long?>(null)
    private val templateSheetMode = MutableStateFlow<TemplateSheetMode>(TemplateSheetMode.Hidden)
    private val taskSheetMode = MutableStateFlow<TemplateTaskSheetMode>(TemplateTaskSheetMode.Hidden)

    val uiState: StateFlow<TemplatesUiState> = combine(
        repository.observeTemplatesWithTasks(),
        repository.observeActiveHabitResolutions(),
        selectedId,
        templateSheetMode,
        taskSheetMode
    ) { templates, habits, currentSelectedId, tSheet, taskSheet ->
        val resolvedSelected = templates.firstOrNull { it.template.id == currentSelectedId }?.template?.id
            ?: templates.firstOrNull()?.template?.id

        TemplatesUiState(
            templates = templates,
            selectedTemplateId = resolvedSelected,
            habitResolutions = habits,
            templateSheetMode = tSheet,
            taskSheetMode = taskSheet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TemplatesUiState()
    )

    fun selectTemplate(templateId: Long) {
        selectedId.value = templateId
    }

    fun openCreateTemplate() {
        templateSheetMode.value = TemplateSheetMode.Create
    }

    fun openEditTemplate(template: TemplateEntity) {
        templateSheetMode.value = TemplateSheetMode.Edit(template)
    }

    fun dismissTemplateSheet() {
        templateSheetMode.value = TemplateSheetMode.Hidden
    }

    fun saveTemplate(
        existing: TemplateEntity?,
        name: String,
        assignedDays: Set<Int>,
        isDefault: Boolean
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            if (existing == null) {
                val newId = repository.saveTemplate(
                    TemplateEntity(
                        name = cleanName,
                        assignedDaysOfWeek = assignedDays,
                        isDefault = isDefault,
                        sortOrder = uiState.value.templates.size
                    )
                )
                selectedId.value = newId
            } else {
                repository.updateTemplate(
                    existing.copy(
                        name = cleanName,
                        assignedDaysOfWeek = assignedDays,
                        isDefault = isDefault
                    )
                )
            }
            templateSheetMode.value = TemplateSheetMode.Hidden
        }
    }

    fun deleteTemplate(template: TemplateEntity) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
            if (selectedId.value == template.id) {
                selectedId.value = null
            }
            templateSheetMode.value = TemplateSheetMode.Hidden
        }
    }

    fun toggleDayAssignment(template: TemplateEntity, isoDay: Int) {
        viewModelScope.launch {
            val nextDays = template.assignedDaysOfWeek.toMutableSet().apply {
                if (!add(isoDay)) remove(isoDay)
            }
            repository.updateTemplate(template.copy(assignedDaysOfWeek = nextDays))
        }
    }

    fun openAddTask() {
        val templateId = uiState.value.selectedBundle?.template?.id ?: return
        taskSheetMode.value = TemplateTaskSheetMode.Add(templateId)
    }

    fun openEditTask(task: TemplateTaskEntity) {
        taskSheetMode.value = TemplateTaskSheetMode.Edit(task)
    }

    fun dismissTaskSheet() {
        taskSheetMode.value = TemplateTaskSheetMode.Hidden
    }

    fun saveTask(
        mode: TemplateTaskSheetMode,
        title: String,
        weight: Int,
        resolutionId: Long?,
        hasAlarm: Boolean,
        alarmTime: String?
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            when (mode) {
                is TemplateTaskSheetMode.Add -> {
                    repository.addTemplateTask(
                        templateId = mode.templateId,
                        title = cleanTitle,
                        weight = weight,
                        resolutionId = resolutionId,
                        hasAlarm = hasAlarm,
                        alarmTime = alarmTime
                    )
                }

                is TemplateTaskSheetMode.Edit -> {
                    val normalizedTime = if (hasAlarm && !alarmTime.isNullOrBlank()) alarmTime.trim() else null
                    repository.saveTemplateTask(
                        mode.task.copy(
                            title = cleanTitle,
                            weight = weight.coerceIn(1, 2),
                            resolutionId = resolutionId,
                            hasAlarm = hasAlarm && normalizedTime != null,
                            alarmTime = normalizedTime
                        )
                    )
                }

                TemplateTaskSheetMode.Hidden -> Unit
            }
            taskSheetMode.value = TemplateTaskSheetMode.Hidden
        }
    }

    fun retireTask(taskId: Long) {
        viewModelScope.launch {
            repository.retireTemplateTask(taskId)
            taskSheetMode.value = TemplateTaskSheetMode.Hidden
        }
    }

    companion object {
        fun factory(repository: DayMarkRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TemplatesViewModel(repository) as T
                }
            }
    }
}
