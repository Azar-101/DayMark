package com.daymark.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.daymark.app.data.local.entity.ResolutionMilestoneEntity
import com.daymark.app.data.local.entity.ResolutionType
import com.daymark.app.data.local.entity.YearlyResolutionEntity
import com.daymark.app.data.repository.DayMarkRepository
import com.daymark.app.data.repository.PacingStatus
import com.daymark.app.data.repository.ScoreCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * UI-ready resolution item pairing the entity with live SQL progress, milestones, and pacing.
 */
data class ResolutionCardItem(
    val entity: YearlyResolutionEntity,
    val currentProgress: Int,
    val effectiveTarget: Int,
    val milestones: List<ResolutionMilestoneEntity>,
    val pacing: PacingStatus
) {
    val progressFraction: Float
        get() = if (effectiveTarget > 0) {
            (currentProgress.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).roundToInt()
}

sealed interface ResolutionSheetMode {
    data object Hidden : ResolutionSheetMode
    data object Create : ResolutionSheetMode
    data class Edit(val resolution: YearlyResolutionEntity) : ResolutionSheetMode
}

data class GoalsUiState(
    val selectedYear: Int = LocalDate.now().year,
    val items: List<ResolutionCardItem> = emptyList(),
    val yearEndScore: Int = 0,
    val currentQuarter: Int = ((LocalDate.now().monthValue - 1) / 3) + 1,
    val isYearArchived: Boolean = false,
    val sheetMode: ResolutionSheetMode = ResolutionSheetMode.Hidden
)

@OptIn(ExperimentalCoroutinesApi::class)
class GoalsViewModel(
    private val repository: DayMarkRepository
) : ViewModel() {

    private val selectedYear = MutableStateFlow(LocalDate.now().year)
    private val sheetMode = MutableStateFlow<ResolutionSheetMode>(ResolutionSheetMode.Hidden)

    val uiState: StateFlow<GoalsUiState> = combine(
        selectedYear.flatMapLatest { year ->
            combine(
                repository.observeResolutionsForYear(year),
                repository.observeLinkedHabitCountsForYear(year),
                repository.observeMilestonesForYear(year)
            ) { resolutions, habitCounts, milestoneMap ->
                Triple(year, resolutions, habitCounts to milestoneMap)
            }
        },
        sheetMode
    ) { (year, resolutions, maps), modalMode ->
        val (habitCounts, milestoneMap) = maps
        val items = resolutions.map { res ->
            val milestones = milestoneMap[res.id].orEmpty()
            val (current, target) = when (res.type) {
                ResolutionType.LINKED_HABIT -> (habitCounts[res.id] ?: 0) to res.targetCount
                ResolutionType.COUNT -> res.currentCount to res.targetCount
                ResolutionType.MILESTONE -> milestones.count { it.isCompleted } to milestones.size.coerceAtLeast(1)
            }
            ResolutionCardItem(
                entity = res,
                currentProgress = current,
                effectiveTarget = target,
                milestones = milestones,
                pacing = ScoreCalculator.resolutionPacing(
                    currentProgress = current,
                    targetCount = target,
                    resolutionYear = year
                )
            )
        }

        val yearEndScore = if (items.isNotEmpty()) {
            items.map { it.progressPercent }.average().roundToInt()
        } else {
            0
        }

        val archived = resolutions.isNotEmpty() && resolutions.all { it.isArchived }
        val quarter = when {
            year < LocalDate.now().year -> 4
            year > LocalDate.now().year -> 1
            else -> ((LocalDate.now().monthValue - 1) / 3) + 1
        }

        GoalsUiState(
            selectedYear = year,
            items = items,
            yearEndScore = yearEndScore,
            currentQuarter = quarter,
            isYearArchived = archived,
            sheetMode = modalMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoalsUiState()
    )

    fun changeYear(delta: Int) {
        selectedYear.value = (selectedYear.value + delta).coerceIn(2020, 2100)
    }

    fun openCreateSheet() {
        sheetMode.value = ResolutionSheetMode.Create
    }

    fun openEditSheet(resolution: YearlyResolutionEntity) {
        if (resolution.isArchived) return
        sheetMode.value = ResolutionSheetMode.Edit(resolution)
    }

    fun dismissSheet() {
        sheetMode.value = ResolutionSheetMode.Hidden
    }

    fun saveResolution(
        existing: YearlyResolutionEntity?,
        title: String,
        description: String,
        type: ResolutionType,
        targetCount: Int
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val year = selectedYear.value
        viewModelScope.launch {
            if (existing == null) {
                repository.saveResolution(
                    YearlyResolutionEntity(
                        year = year,
                        title = cleanTitle,
                        description = description.trim(),
                        type = type,
                        targetCount = targetCount.coerceAtLeast(1),
                        currentCount = 0
                    )
                )
            } else {
                repository.saveResolution(
                    existing.copy(
                        title = cleanTitle,
                        description = description.trim(),
                        type = type,
                        targetCount = targetCount.coerceAtLeast(1)
                    )
                )
            }
            sheetMode.value = ResolutionSheetMode.Hidden
        }
    }

    fun deleteResolution(resolution: YearlyResolutionEntity) {
        viewModelScope.launch {
            repository.deleteResolution(resolution)
            sheetMode.value = ResolutionSheetMode.Hidden
        }
    }

    fun adjustCount(resolutionId: Long, delta: Int) {
        viewModelScope.launch {
            repository.incrementCountResolution(resolutionId, delta)
        }
    }

    fun addMilestone(resolutionId: Long, title: String) {
        viewModelScope.launch {
            repository.addMilestone(resolutionId, title)
        }
    }

    fun toggleMilestone(milestone: ResolutionMilestoneEntity) {
        viewModelScope.launch {
            repository.toggleMilestone(milestone)
        }
    }

    fun deleteMilestone(milestone: ResolutionMilestoneEntity) {
        viewModelScope.launch {
            repository.deleteMilestone(milestone)
        }
    }

    fun archiveSelectedYear() {
        viewModelScope.launch {
            repository.archiveYear(selectedYear.value)
        }
    }

    companion object {
        fun factory(repository: DayMarkRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GoalsViewModel(repository) as T
                }
            }
    }
}
