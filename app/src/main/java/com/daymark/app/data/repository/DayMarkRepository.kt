package com.daymark.app.data.repository

import androidx.room.withTransaction
import com.daymark.app.alarm.AlarmScheduler
import com.daymark.app.data.local.AppDatabase
import com.daymark.app.data.local.dao.LinkedHabitCountRow
import com.daymark.app.data.local.dao.TemplateWithTasks
import com.daymark.app.data.local.entity.DailyLogEntity
import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.ResolutionMilestoneEntity
import com.daymark.app.data.local.entity.ResolutionType
import com.daymark.app.data.local.entity.TaskStatus
import com.daymark.app.data.local.entity.TemplateEntity
import com.daymark.app.data.local.entity.TemplateTaskEntity
import com.daymark.app.data.local.entity.YearlyResolutionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/**
 * Single source of truth coordinating Room persistence, scoring math, and exact alarm sync.
 *
 * Key invariants:
 * 1. `ensureTodayTasksExist()` is strictly idempotent and thread-safe (Mutex + DB transaction
 *    + unique `(dateIso, sourceTemplateTaskId)` index).
 * 2. Editing a Master Template never modifies past `daily_tasks` snapshots.
 * 3. Marking a task `DONE` or `SKIPPED_EXCUSED` cancels today's alarm immediately; restoring
 *    it to `PENDING` reschedules the alarm if its time is still in the future.
 */
class DayMarkRepository(
    private val database: AppDatabase,
    private val alarmScheduler: AlarmScheduler
) {
    private val templateDao = database.templateDao()
    private val dailyDao = database.dailyDao()
    private val resolutionDao = database.resolutionDao()

    private val seedMutex = Mutex()

    // --- Reactive Streams ---

    fun observeTemplates(): Flow<List<TemplateEntity>> =
        templateDao.observeAllTemplates()

    fun observeTemplatesWithTasks(): Flow<List<TemplateWithTasks>> =
        templateDao.observeTemplatesWithTasks()

    fun observeDailyLog(date: LocalDate = LocalDate.now()): Flow<DailyLogEntity?> =
        dailyDao.observeDailyLog(date.toString())

    fun observeTasksForDate(date: LocalDate = LocalDate.now()): Flow<List<DailyTaskEntity>> =
        dailyDao.observeTasksForDate(date.toString())

    fun observeDailyScore(date: LocalDate = LocalDate.now()): Flow<DailyScoreResult> =
        dailyDao.observeTasksForDate(date.toString())
            .map { ScoreCalculator.calculateDailyScore(it) }

    fun observeResolutionsForYear(year: Int): Flow<List<YearlyResolutionEntity>> =
        resolutionDao.observeResolutionsForYear(year)

    fun observeLinkedHabitCount(resolutionId: Long, year: Int): Flow<Int> =
        resolutionDao.observeLinkedHabitCompletionCount(
            resolutionId = resolutionId,
            yearStartIso = "$year-01-01",
            yearEndIso = "$year-12-31"
        )

    suspend fun getTaskById(taskId: Long): DailyTaskEntity? =
        dailyDao.getTaskById(taskId)

    // --- First-Run Blueprint Seed ---

    /**
     * Seeds sensible starter templates and resolutions once on first launch so the app
     * feels alive immediately without manual setup.
     */
    suspend fun ensureSeedDataIfNeeded() {
        if (templateDao.getTemplateCount() > 0) return

        database.withTransaction {
            if (templateDao.getTemplateCount() > 0) return@withTransaction

            val currentYear = LocalDate.now().year
            val gymResolutionId = resolutionDao.insertResolution(
                YearlyResolutionEntity(
                    year = currentYear,
                    title = "Hit the Gym 200 times",
                    description = "Auto-tracked whenever your Gym habit is checked off.",
                    type = ResolutionType.LINKED_HABIT,
                    targetCount = 200
                )
            )
            val readingResolutionId = resolutionDao.insertResolution(
                YearlyResolutionEntity(
                    year = currentYear,
                    title = "Read 12 books",
                    description = "Use +1 each time you finish a book.",
                    type = ResolutionType.COUNT,
                    targetCount = 12,
                    currentCount = 0
                )
            )
            // Keep warning clean while showing sample count resolution in DB
            @Suppress("UNUSED_VARIABLE")
            val unused = readingResolutionId

            val weekdayId = templateDao.insertTemplate(
                TemplateEntity(
                    name = "Weekday",
                    assignedDaysOfWeek = setOf(1, 2, 3, 4, 5), // Mon–Fri
                    isDefault = true,
                    sortOrder = 0
                )
            )
            val weekendId = templateDao.insertTemplate(
                TemplateEntity(
                    name = "Weekend",
                    assignedDaysOfWeek = setOf(6, 7), // Sat–Sun
                    isDefault = false,
                    sortOrder = 1
                )
            )
            val restDayId = templateDao.insertTemplate(
                TemplateEntity(
                    name = "Rest Day",
                    assignedDaysOfWeek = emptySet(), // Manual swap from header dropdown
                    isDefault = false,
                    sortOrder = 2
                )
            )

            templateDao.insertTemplateTasks(
                listOf(
                    TemplateTaskEntity(
                        templateId = weekdayId,
                        title = "Morning Hydration & Sunlight",
                        weight = 1,
                        sortOrder = 0
                    ),
                    TemplateTaskEntity(
                        templateId = weekdayId,
                        title = "Deep Work Block (90 min)",
                        weight = 2,
                        sortOrder = 1
                    ),
                    TemplateTaskEntity(
                        templateId = weekdayId,
                        title = "Gym Session",
                        weight = 2,
                        sortOrder = 2,
                        resolutionId = gymResolutionId,
                        hasAlarm = true,
                        alarmTime = "18:30"
                    ),
                    TemplateTaskEntity(
                        templateId = weekdayId,
                        title = "Read 30 minutes",
                        weight = 1,
                        sortOrder = 3
                    ),
                    TemplateTaskEntity(
                        templateId = weekdayId,
                        title = "Evening Run",
                        weight = 1,
                        sortOrder = 4,
                        hasAlarm = true,
                        alarmTime = "06:30"
                    ),
                    TemplateTaskEntity(
                        templateId = weekdayId,
                        title = "Plan Tomorrow (5 min)",
                        weight = 1,
                        sortOrder = 5
                    ),
                    // Weekend blueprint
                    TemplateTaskEntity(
                        templateId = weekendId,
                        title = "Long Outdoor Walk",
                        weight = 2,
                        sortOrder = 0,
                        hasAlarm = true,
                        alarmTime = "08:00"
                    ),
                    TemplateTaskEntity(
                        templateId = weekendId,
                        title = "Weekly Reset & Tidy",
                        weight = 2,
                        sortOrder = 1
                    ),
                    TemplateTaskEntity(
                        templateId = weekendId,
                        title = "Read & Unwind",
                        weight = 1,
                        sortOrder = 2
                    ),
                    // Rest Day blueprint
                    TemplateTaskEntity(
                        templateId = restDayId,
                        title = "Hydrate & Rest",
                        weight = 1,
                        sortOrder = 0
                    ),
                    TemplateTaskEntity(
                        templateId = restDayId,
                        title = "Light Stretching",
                        weight = 1,
                        sortOrder = 1
                    )
                )
            )
        }
    }

    // --- Core Template -> Daily Materialization ---

    /**
     * Populates `daily_tasks` for [date] from the active Master Template if no daily log exists yet.
     *
     * Safe to invoke simultaneously from `MainActivity.onStart()` and midnight `DailySeedWorker`.
     */
    suspend fun ensureTodayTasksExist(date: LocalDate = LocalDate.now()) = seedMutex.withLock {
        ensureSeedDataIfNeeded()

        val todayIso = date.toString()
        val tasksToSchedule = mutableListOf<DailyTaskEntity>()

        database.withTransaction {
            // Freeze all historical days strictly earlier than today.
            dailyDao.lockPastDailyLogs(todayIso)

            // If today already has a log header, respect the user's "Just for Today" overrides.
            if (dailyDao.getDailyLog(todayIso) != null) return@withTransaction

            val selectedTemplate = resolveTemplateForDate(date)
            val templateTasks = selectedTemplate?.let {
                templateDao.getActiveTasksForTemplate(it.id)
            }.orEmpty()

            dailyDao.insertDailyLogIfAbsent(
                DailyLogEntity(
                    dateIso = todayIso,
                    templateId = selectedTemplate?.id,
                    templateNameSnapshot = selectedTemplate?.name ?: "Custom Day",
                    isLocked = false
                )
            )

            val materialized = templateTasks.mapIndexed { index, tt ->
                DailyTaskEntity(
                    dateIso = todayIso,
                    sourceTemplateTaskId = tt.id,
                    resolutionId = tt.resolutionId,
                    title = tt.title,
                    weight = tt.weight,
                    sortOrder = index,
                    status = TaskStatus.PENDING,
                    isOneOff = false,
                    isBonus = false,
                    hasAlarm = tt.hasAlarm,
                    alarmTime = tt.alarmTime
                )
            }

            if (materialized.isNotEmpty()) {
                val insertedIds = dailyDao.insertDailyTasksIgnoreDuplicates(materialized)
                materialized.forEachIndexed { index, entity ->
                    val newId = insertedIds[index]
                    if (newId > 0L && entity.hasAlarm && !entity.alarmTime.isNullOrBlank()) {
                        tasksToSchedule += entity.copy(id = newId)
                    }
                }
            }
        }

        // Schedule alarms outside the SQLite transaction.
        if (date == LocalDate.now()) {
            tasksToSchedule.forEach { alarmScheduler.scheduleTaskAlarm(it) }
        }
    }

    /**
     * Swaps the active template for [date] while keeping any one-off/bonus tasks intact.
     * Cancels old template alarms and schedules future alarms from the new template.
     */
    suspend fun swapTodayTemplate(newTemplateId: Long, date: LocalDate = LocalDate.now()) {
        val dateIso = date.toString()
        val oldTaskIdsToCancel = mutableListOf<Long>()
        val newAlarmTasks = mutableListOf<DailyTaskEntity>()

        database.withTransaction {
            val newTemplate = templateDao.getTemplateById(newTemplateId) ?: return@withTransaction
            val existingTasks = dailyDao.getTasksForDate(dateIso)

            existingTasks.filter { !it.isOneOff }.forEach { oldTaskIdsToCancel += it.id }

            dailyDao.deleteTemplateBasedTasksForDate(dateIso)
            dailyDao.upsertDailyLog(
                DailyLogEntity(
                    dateIso = dateIso,
                    templateId = newTemplate.id,
                    templateNameSnapshot = newTemplate.name,
                    isLocked = false
                )
            )

            val newBlueprintTasks = templateDao.getActiveTasksForTemplate(newTemplate.id)
            val materialized = newBlueprintTasks.mapIndexed { index, tt ->
                DailyTaskEntity(
                    dateIso = dateIso,
                    sourceTemplateTaskId = tt.id,
                    resolutionId = tt.resolutionId,
                    title = tt.title,
                    weight = tt.weight,
                    sortOrder = index,
                    status = TaskStatus.PENDING,
                    isOneOff = false,
                    isBonus = false,
                    hasAlarm = tt.hasAlarm,
                    alarmTime = tt.alarmTime
                )
            }

            if (materialized.isNotEmpty()) {
                val insertedIds = dailyDao.insertDailyTasksIgnoreDuplicates(materialized)
                materialized.forEachIndexed { index, entity ->
                    val newId = insertedIds[index]
                    if (newId > 0L && entity.hasAlarm && !entity.alarmTime.isNullOrBlank()) {
                        newAlarmTasks += entity.copy(id = newId)
                    }
                }
            }

            refreshScoreSnapshot(dateIso)
        }

        if (date == LocalDate.now()) {
            oldTaskIdsToCancel.forEach { alarmScheduler.cancelTaskAlarm(it) }
            newAlarmTasks.forEach { alarmScheduler.scheduleTaskAlarm(it) }
        }
    }

    // --- Daily Checklist Mutations & Alarm Sync Hooks ---

    /**
     * Transitions a task to [newStatus], updates today's score snapshot, and keeps its alarm in sync:
     * - `DONE` / `SKIPPED_EXCUSED` -> cancels today's pending alarm immediately.
     * - `PENDING` -> reschedules the alarm if still in the future today.
     */
    suspend fun updateTaskStatus(taskId: Long, newStatus: TaskStatus) {
        val updatedTask: DailyTaskEntity? = database.withTransaction {
            val existing = dailyDao.getTaskById(taskId) ?: return@withTransaction null
            val completedAt = if (newStatus == TaskStatus.DONE) System.currentTimeMillis() else null
            dailyDao.updateTaskStatus(taskId, newStatus, completedAt)
            refreshScoreSnapshot(existing.dateIso)
            existing.copy(status = newStatus, completedAt = completedAt)
        }

        if (updatedTask == null) return

        when (newStatus) {
            TaskStatus.DONE,
            TaskStatus.SKIPPED_EXCUSED -> alarmScheduler.cancelTaskAlarm(updatedTask.id)

            TaskStatus.PENDING -> {
                if (updatedTask.dateIso == LocalDate.now().toString()) {
                    alarmScheduler.scheduleTaskAlarm(updatedTask)
                }
            }
        }
    }

    /**
     * Adds a task via the Today screen "+" bottom sheet.
     *
     * @param alsoAddToMasterTemplate When false (default), inserts a one-off task just for today.
     *   When true, persists the task in today's active Master Template too so future days include it.
     */
    suspend fun addTaskFromToday(
        title: String,
        weight: Int,
        hasAlarm: Boolean,
        alarmTime: String?,
        isBonus: Boolean,
        alsoAddToMasterTemplate: Boolean,
        date: LocalDate = LocalDate.now()
    ): AlarmScheduler.ScheduleResult {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return AlarmScheduler.ScheduleResult.Skipped

        val dateIso = date.toString()
        val normalizedAlarmTime = if (hasAlarm && !alarmTime.isNullOrBlank()) alarmTime.trim() else null
        val effectiveHasAlarm = hasAlarm && normalizedAlarmTime != null

        val insertedTask = database.withTransaction {
            val log = dailyDao.getDailyLog(dateIso)
            var sourceTemplateTaskId: Long? = null

            if (alsoAddToMasterTemplate && log?.templateId != null) {
                val nextTemplateOrder = templateDao.getNextSortOrder(log.templateId)
                sourceTemplateTaskId = templateDao.insertTemplateTask(
                    TemplateTaskEntity(
                        templateId = log.templateId,
                        title = cleanTitle,
                        weight = weight.coerceIn(1, 2),
                        sortOrder = nextTemplateOrder,
                        hasAlarm = effectiveHasAlarm,
                        alarmTime = normalizedAlarmTime
                    )
                )
            }

            val nextDailyOrder = dailyDao.getNextSortOrder(dateIso)
            val entity = DailyTaskEntity(
                dateIso = dateIso,
                sourceTemplateTaskId = sourceTemplateTaskId,
                title = cleanTitle,
                weight = weight.coerceIn(1, 2),
                sortOrder = nextDailyOrder,
                status = TaskStatus.PENDING,
                isOneOff = !alsoAddToMasterTemplate,
                isBonus = if (alsoAddToMasterTemplate) false else isBonus,
                hasAlarm = effectiveHasAlarm,
                alarmTime = normalizedAlarmTime
            )
            val newId = dailyDao.insertDailyTask(entity)
            refreshScoreSnapshot(dateIso)
            entity.copy(id = newId)
        }

        return if (date == LocalDate.now() && insertedTask.hasAlarm) {
            alarmScheduler.scheduleTaskAlarm(insertedTask)
        } else {
            AlarmScheduler.ScheduleResult.Skipped
        }
    }

    /**
     * Quick-edits a task's title, weight, or alarm time **for today only**.
     * Leaves the parent Master Template completely untouched.
     */
    suspend fun editTaskForTodayOnly(
        taskId: Long,
        title: String,
        weight: Int,
        hasAlarm: Boolean,
        alarmTime: String?,
        isBonus: Boolean
    ): AlarmScheduler.ScheduleResult {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return AlarmScheduler.ScheduleResult.Skipped

        val normalizedAlarmTime = if (hasAlarm && !alarmTime.isNullOrBlank()) alarmTime.trim() else null
        val effectiveHasAlarm = hasAlarm && normalizedAlarmTime != null

        val updated = database.withTransaction {
            val existing = dailyDao.getTaskById(taskId) ?: return@withTransaction null
            val edited = existing.copy(
                title = cleanTitle,
                weight = weight.coerceIn(1, 2),
                hasAlarm = effectiveHasAlarm,
                alarmTime = normalizedAlarmTime,
                isBonus = isBonus,
                isOverriddenForToday = true
            )
            dailyDao.updateDailyTask(edited)
            refreshScoreSnapshot(edited.dateIso)
            edited
        } ?: return AlarmScheduler.ScheduleResult.Skipped

        return if (updated.dateIso == LocalDate.now().toString()) {
            alarmScheduler.cancelTaskAlarm(updated.id)
            if (updated.hasAlarm && updated.status == TaskStatus.PENDING) {
                alarmScheduler.scheduleTaskAlarm(updated)
            } else {
                AlarmScheduler.ScheduleResult.Skipped
            }
        } else {
            AlarmScheduler.ScheduleResult.Skipped
        }
    }

    suspend fun deleteDailyTask(taskId: Long) {
        alarmScheduler.cancelTaskAlarm(taskId)
        database.withTransaction {
            val existing = dailyDao.getTaskById(taskId) ?: return@withTransaction
            dailyDao.deleteDailyTask(existing)
            refreshScoreSnapshot(existing.dateIso)
        }
    }

    /**
     * Reschedules all remaining `PENDING` alarms for today (called on boot / timezone change).
     */
    suspend fun rescheduleTodayAlarms(date: LocalDate = LocalDate.now()) {
        val pendingAlarms = dailyDao.getPendingAlarmTasksForDate(date.toString())
        pendingAlarms.forEach { alarmScheduler.scheduleTaskAlarm(it) }
    }

    // --- Monthly Mark & Insights ---

    suspend fun calculateMonthlySummary(month: YearMonth): MonthlyMarkSummary {
        val startIso = month.atDay(1).toString()
        val endIso = month.atEndOfMonth().toString()

        val tasksByDate = dailyDao.getTasksInRange(startIso, endIso)
            .groupBy { LocalDate.parse(it.dateIso) }

        val dailyScoresByDate = tasksByDate.mapValues { (_, tasks) ->
            ScoreCalculator.calculateDailyScore(tasks)
        }

        val scorableDays = dailyScoresByDate.values.mapNotNull { it.rawPercent }
        val avgScore = if (scorableDays.isNotEmpty()) scorableDays.average().roundToInt() else 0
        val perfectDays = dailyScoresByDate.values.count { it.isPerfectDay }
        val bestStreak = ScoreCalculator.computeBestStreak(dailyScoresByDate)
        val strongest = dailyDao.getStrongestHabit(startIso, endIso)
        val mostSkipped = dailyDao.getMostSkippedTask(startIso, endIso)

        return MonthlyMarkSummary(
            month = month,
            averageScore = avgScore,
            grade = ScoreCalculator.letterGrade(avgScore),
            loggedDays = dailyScoresByDate.size,
            perfectDays = perfectDays,
            bestStreak = bestStreak,
            strongestHabitTitle = strongest?.title,
            strongestHabitCount = strongest?.occurrences ?: 0,
            mostSkippedTitle = mostSkipped?.title,
            mostSkippedCount = mostSkipped?.occurrences ?: 0,
            dailyScoresByDate = dailyScoresByDate
        )
    }

    fun observeMonthlySummary(month: YearMonth): Flow<MonthlyMarkSummary> {
        val startIso = month.atDay(1).toString()
        val endIso = month.atEndOfMonth().toString()
        return dailyDao.observeTasksInRange(startIso, endIso).map { tasks ->
            val tasksByDate = tasks.groupBy { LocalDate.parse(it.dateIso) }
            val dailyScoresByDate = tasksByDate.mapValues { (_, dayTasks) ->
                ScoreCalculator.calculateDailyScore(dayTasks)
            }
            val scorableDays = dailyScoresByDate.values.mapNotNull { it.rawPercent }
            val avgScore = if (scorableDays.isNotEmpty()) scorableDays.average().roundToInt() else 0
            val perfectDays = dailyScoresByDate.values.count { it.isPerfectDay }
            val bestStreak = ScoreCalculator.computeBestStreak(dailyScoresByDate)
            val strongest = dailyDao.getStrongestHabit(startIso, endIso)
            val mostSkipped = dailyDao.getMostSkippedTask(startIso, endIso)

            MonthlyMarkSummary(
                month = month,
                averageScore = avgScore,
                grade = ScoreCalculator.letterGrade(avgScore),
                loggedDays = dailyScoresByDate.size,
                perfectDays = perfectDays,
                bestStreak = bestStreak,
                strongestHabitTitle = strongest?.title,
                strongestHabitCount = strongest?.occurrences ?: 0,
                mostSkippedTitle = mostSkipped?.title,
                mostSkippedCount = mostSkipped?.occurrences ?: 0,
                dailyScoresByDate = dailyScoresByDate
            )
        }
    }

    suspend fun getPastDaySnapshot(date: LocalDate): Pair<DailyLogEntity?, List<DailyTaskEntity>> {
        val iso = date.toString()
        return dailyDao.getDailyLog(iso) to dailyDao.getTasksForDate(iso)
    }

    // --- Master Template CRUD (future days only) ---

    suspend fun saveTemplate(template: TemplateEntity): Long =
        templateDao.insertTemplate(template.copy(updatedAt = System.currentTimeMillis()))

    suspend fun updateTemplate(template: TemplateEntity) =
        templateDao.updateTemplate(template.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteTemplate(template: TemplateEntity) =
        templateDao.deleteTemplate(template)

    suspend fun saveTemplateTask(task: TemplateTaskEntity): Long =
        templateDao.insertTemplateTask(task)

    suspend fun addTemplateTask(
        templateId: Long,
        title: String,
        weight: Int,
        resolutionId: Long?,
        hasAlarm: Boolean,
        alarmTime: String?
    ): Long {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return -1L
        val nextOrder = templateDao.getNextSortOrder(templateId)
        val normalizedTime = if (hasAlarm && !alarmTime.isNullOrBlank()) alarmTime.trim() else null
        return templateDao.insertTemplateTask(
            TemplateTaskEntity(
                templateId = templateId,
                title = cleanTitle,
                weight = weight.coerceIn(1, 2),
                sortOrder = nextOrder,
                resolutionId = resolutionId,
                hasAlarm = hasAlarm && normalizedTime != null,
                alarmTime = normalizedTime,
                isActive = true
            )
        )
    }

    suspend fun retireTemplateTask(taskId: Long) =
        templateDao.softDeleteTemplateTask(taskId)

    // --- Resolutions & Milestones Helpers ---

    fun observeActiveHabitResolutions(): Flow<List<YearlyResolutionEntity>> =
        resolutionDao.observeActiveHabitResolutions()

    fun observeAvailableYears(): Flow<List<Int>> =
        resolutionDao.observeAvailableYears()

    fun observeLinkedHabitCountsForYear(year: Int): Flow<Map<Long, Int>> =
        resolutionDao.observeLinkedHabitCountsForYear(
            yearStartIso = "$year-01-01",
            yearEndIso = "$year-12-31"
        ).map { rows: List<LinkedHabitCountRow> ->
            rows.associate { it.resolutionId to it.doneCount }
        }

    fun observeMilestonesForYear(year: Int): Flow<Map<Long, List<ResolutionMilestoneEntity>>> =
        resolutionDao.observeMilestonesForYear(year).map { list ->
            list.groupBy { it.resolutionId }
        }

    suspend fun saveResolution(resolution: YearlyResolutionEntity): Long =
        resolutionDao.insertResolution(resolution)

    suspend fun deleteResolution(resolution: YearlyResolutionEntity) =
        resolutionDao.deleteResolution(resolution)

    suspend fun incrementCountResolution(resolutionId: Long, delta: Int = 1) {
        database.withTransaction {
            val existing = resolutionDao.getResolutionById(resolutionId) ?: return@withTransaction
            if (existing.isArchived) return@withTransaction
            val next = (existing.currentCount.toLong() + delta.toLong())
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
            resolutionDao.updateResolution(existing.copy(currentCount = next))
        }
    }

    suspend fun addMilestone(resolutionId: Long, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val order = resolutionDao.getNextMilestoneSortOrder(resolutionId)
        resolutionDao.insertMilestone(
            ResolutionMilestoneEntity(
                resolutionId = resolutionId,
                title = clean,
                isCompleted = false,
                sortOrder = order
            )
        )
    }

    suspend fun toggleMilestone(milestone: ResolutionMilestoneEntity) {
        val nowDone = !milestone.isCompleted
        resolutionDao.updateMilestone(
            milestone.copy(
                isCompleted = nowDone,
                completedDateIso = if (nowDone) LocalDate.now().toString() else null
            )
        )
    }

    suspend fun deleteMilestone(milestone: ResolutionMilestoneEntity) =
        resolutionDao.deleteMilestone(milestone)

    suspend fun archiveYear(year: Int) =
        resolutionDao.archiveYear(year)

    // --- Private Helpers ---

    private suspend fun resolveTemplateForDate(date: LocalDate): TemplateEntity? {
        val allTemplates = templateDao.getAllTemplates()
        if (allTemplates.isEmpty()) return null
        val isoDay = date.dayOfWeek.value // 1 = Monday .. 7 = Sunday
        return allTemplates.firstOrNull { isoDay in it.assignedDaysOfWeek }
            ?: allTemplates.firstOrNull { it.isDefault }
            ?: allTemplates.first()
    }

    private suspend fun refreshScoreSnapshot(dateIso: String) {
        val tasks = dailyDao.getTasksForDate(dateIso)
        val score = ScoreCalculator.calculateDailyScore(tasks).rawPercent
        dailyDao.updateScoreSnapshot(dateIso, score)
    }
}
