package com.daymark.app.ui.screens.marks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.daymark.app.data.local.entity.DailyLogEntity
import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.repository.DailyScoreResult
import com.daymark.app.data.repository.DayMarkRepository
import com.daymark.app.data.repository.MonthlyMarkSummary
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PastDaySnapshot(
    val date: LocalDate,
    val log: DailyLogEntity?,
    val tasks: List<DailyTaskEntity>,
    val score: DailyScoreResult
)

data class MarksUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val summary: MonthlyMarkSummary = MonthlyMarkSummary(
        month = YearMonth.now(),
        averageScore = 0,
        grade = "D",
        loggedDays = 0,
        perfectDays = 0,
        bestStreak = 0,
        strongestHabitTitle = null,
        strongestHabitCount = 0,
        mostSkippedTitle = null,
        mostSkippedCount = 0,
        dailyScoresByDate = emptyMap()
    ),
    val selectedPastDay: PastDaySnapshot? = null
) {
    fun buildShareableReport(): String {
        val label = selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        return buildString {
            appendLine("DayMark Monthly Report — $label")
            appendLine("Grade: ${summary.grade} (${summary.averageScore}/100)")
            appendLine("Logged days: ${summary.loggedDays}")
            appendLine("100% days: ${summary.perfectDays}")
            appendLine("Best streak: ${summary.bestStreak} ${if (summary.bestStreak == 1) "day" else "days"}")
            summary.strongestHabitTitle?.let {
                appendLine("Strongest habit: $it (${summary.strongestHabitCount}x)")
            }
        }.trim()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MarksViewModel(
    private val repository: DayMarkRepository
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedPastDay = MutableStateFlow<PastDaySnapshot?>(null)

    val uiState: StateFlow<MarksUiState> = combine(
        selectedMonth.flatMapLatest { month ->
            repository.observeMonthlySummary(month)
        },
        selectedPastDay
    ) { summary, pastDay ->
        MarksUiState(
            selectedMonth = summary.month,
            summary = summary,
            selectedPastDay = pastDay
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MarksUiState()
    )

    fun changeMonth(delta: Long) {
        selectedMonth.value = selectedMonth.value.plusMonths(delta)
    }

    fun openPastDay(date: LocalDate) {
        viewModelScope.launch {
            val (log, tasks) = repository.getPastDaySnapshot(date)
            if (log == null && tasks.isEmpty()) return@launch
            selectedPastDay.value = PastDaySnapshot(
                date = date,
                log = log,
                tasks = tasks,
                score = ScoreCalculator.calculateDailyScore(tasks)
            )
        }
    }

    fun dismissPastDay() {
        selectedPastDay.value = null
    }

    companion object {
        fun factory(repository: DayMarkRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MarksViewModel(repository) as T
                }
            }
    }
}
