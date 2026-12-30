package com.daymark.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.daymark.app.data.local.AppDatabase
import com.daymark.app.data.local.entity.DailyLogEntity
import com.daymark.app.data.local.entity.DailyTaskEntity
import com.daymark.app.data.local.entity.ResolutionMilestoneEntity
import com.daymark.app.data.local.entity.ResolutionType
import com.daymark.app.data.local.entity.TaskStatus
import com.daymark.app.data.local.entity.TemplateEntity
import com.daymark.app.data.local.entity.TemplateTaskEntity
import com.daymark.app.data.local.entity.YearlyResolutionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Offline JSON backup & restore utility using Android's built-in `org.json` and SAF URIs.
 * Zero extra libraries and zero storage permissions required.
 */
class BackupManager(
    private val context: Context,
    private val database: AppDatabase
) {
    data class BackupStats(
        val templates: Int,
        val templateTasks: Int,
        val resolutions: Int,
        val milestones: Int,
        val dailyLogs: Int,
        val dailyTasks: Int
    )

    suspend fun exportToUri(uri: Uri): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(payload.first.toString(2))
                }
            } ?: error("Could not open destination file for writing.")
            payload.second
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } ?: error("Could not open backup file for reading.")

            val root = JSONObject(rawJson)
            require(root.optString("app") == "DayMark") {
                "Selected file is not a valid DayMark backup."
            }

            val resolutions = parseResolutions(root.optJSONArray("yearly_resolutions"))
            val milestones = parseMilestones(root.optJSONArray("resolution_milestones"))
            val templates = parseTemplates(root.optJSONArray("templates"))
            val templateTasks = parseTemplateTasks(root.optJSONArray("template_tasks"))
            val dailyLogs = parseDailyLogs(root.optJSONArray("daily_logs"))
            val dailyTasks = parseDailyTasks(root.optJSONArray("daily_tasks"))

            database.withTransaction {
                // Clear in dependency-safe order (children before parents).
                val sqlite = database.openHelper.writableDatabase
                sqlite.execSQL("DELETE FROM daily_tasks")
                sqlite.execSQL("DELETE FROM daily_logs")
                sqlite.execSQL("DELETE FROM template_tasks")
                sqlite.execSQL("DELETE FROM resolution_milestones")
                sqlite.execSQL("DELETE FROM templates")
                sqlite.execSQL("DELETE FROM yearly_resolutions")

                val resDao = database.resolutionDao()
                val tplDao = database.templateDao()
                val dailyDao = database.dailyDao()

                resolutions.forEach { resDao.insertResolution(it) }
                milestones.forEach { resDao.insertMilestone(it) }
                templates.forEach { tplDao.insertTemplate(it) }
                templateTasks.forEach { tplDao.insertTemplateTask(it) }
                dailyLogs.forEach { dailyDao.upsertDailyLog(it) }
                dailyTasks.forEach { dailyDao.insertDailyTask(it) }
            }

            BackupStats(
                templates = templates.size,
                templateTasks = templateTasks.size,
                resolutions = resolutions.size,
                milestones = milestones.size,
                dailyLogs = dailyLogs.size,
                dailyTasks = dailyTasks.size
            )
        }
    }

    private fun buildBackupJson(): Pair<JSONObject, BackupStats> {
        val db = database.openHelper.readableDatabase

        val resolutions = queryRows(db, "SELECT * FROM yearly_resolutions ORDER BY id ASC") { c ->
            JSONObject().apply {
                put("id", c.getLong(c.getColumnIndexOrThrow("id")))
                put("year", c.getInt(c.getColumnIndexOrThrow("year")))
                put("title", c.getString(c.getColumnIndexOrThrow("title")))
                put("description", c.getString(c.getColumnIndexOrThrow("description")))
                put("type", c.getString(c.getColumnIndexOrThrow("type")))
                put("targetCount", c.getInt(c.getColumnIndexOrThrow("targetCount")))
                put("currentCount", c.getInt(c.getColumnIndexOrThrow("currentCount")))
                put("isArchived", c.getInt(c.getColumnIndexOrThrow("isArchived")) == 1)
                put("createdAt", c.getLong(c.getColumnIndexOrThrow("createdAt")))
            }
        }

        val milestones = queryRows(db, "SELECT * FROM resolution_milestones ORDER BY id ASC") { c ->
            JSONObject().apply {
                put("id", c.getLong(c.getColumnIndexOrThrow("id")))
                put("resolutionId", c.getLong(c.getColumnIndexOrThrow("resolutionId")))
                put("title", c.getString(c.getColumnIndexOrThrow("title")))
                put("isCompleted", c.getInt(c.getColumnIndexOrThrow("isCompleted")) == 1)
                val dateIdx = c.getColumnIndexOrThrow("completedDateIso")
                put("completedDateIso", if (c.isNull(dateIdx)) JSONObject.NULL else c.getString(dateIdx))
                put("sortOrder", c.getInt(c.getColumnIndexOrThrow("sortOrder")))
            }
        }

        val templates = queryRows(db, "SELECT * FROM templates ORDER BY id ASC") { c ->
            JSONObject().apply {
                put("id", c.getLong(c.getColumnIndexOrThrow("id")))
                put("name", c.getString(c.getColumnIndexOrThrow("name")))
                put("assignedDaysOfWeek", c.getString(c.getColumnIndexOrThrow("assignedDaysOfWeek")))
                put("isDefault", c.getInt(c.getColumnIndexOrThrow("isDefault")) == 1)
                put("sortOrder", c.getInt(c.getColumnIndexOrThrow("sortOrder")))
                put("createdAt", c.getLong(c.getColumnIndexOrThrow("createdAt")))
                put("updatedAt", c.getLong(c.getColumnIndexOrThrow("updatedAt")))
            }
        }

        val templateTasks = queryRows(db, "SELECT * FROM template_tasks ORDER BY id ASC") { c ->
            JSONObject().apply {
                put("id", c.getLong(c.getColumnIndexOrThrow("id")))
                put("templateId", c.getLong(c.getColumnIndexOrThrow("templateId")))
                put("title", c.getString(c.getColumnIndexOrThrow("title")))
                put("weight", c.getInt(c.getColumnIndexOrThrow("weight")))
                put("sortOrder", c.getInt(c.getColumnIndexOrThrow("sortOrder")))
                val resIdx = c.getColumnIndexOrThrow("resolutionId")
                put("resolutionId", if (c.isNull(resIdx)) JSONObject.NULL else c.getLong(resIdx))
                put("hasAlarm", c.getInt(c.getColumnIndexOrThrow("hasAlarm")) == 1)
                val timeIdx = c.getColumnIndexOrThrow("alarmTime")
                put("alarmTime", if (c.isNull(timeIdx)) JSONObject.NULL else c.getString(timeIdx))
                put("isActive", c.getInt(c.getColumnIndexOrThrow("isActive")) == 1)
            }
        }

        val dailyLogs = queryRows(db, "SELECT * FROM daily_logs ORDER BY dateIso ASC") { c ->
            JSONObject().apply {
                put("dateIso", c.getString(c.getColumnIndexOrThrow("dateIso")))
                val tplIdx = c.getColumnIndexOrThrow("templateId")
                put("templateId", if (c.isNull(tplIdx)) JSONObject.NULL else c.getLong(tplIdx))
                put("templateNameSnapshot", c.getString(c.getColumnIndexOrThrow("templateNameSnapshot")))
                val scoreIdx = c.getColumnIndexOrThrow("scoreSnapshot")
                put("scoreSnapshot", if (c.isNull(scoreIdx)) JSONObject.NULL else c.getDouble(scoreIdx))
                put("isLocked", c.getInt(c.getColumnIndexOrThrow("isLocked")) == 1)
                put("createdAt", c.getLong(c.getColumnIndexOrThrow("createdAt")))
            }
        }

        val dailyTasks = queryRows(db, "SELECT * FROM daily_tasks ORDER BY id ASC") { c ->
            JSONObject().apply {
                put("id", c.getLong(c.getColumnIndexOrThrow("id")))
                put("dateIso", c.getString(c.getColumnIndexOrThrow("dateIso")))
                val srcIdx = c.getColumnIndexOrThrow("sourceTemplateTaskId")
                put("sourceTemplateTaskId", if (c.isNull(srcIdx)) JSONObject.NULL else c.getLong(srcIdx))
                val resIdx = c.getColumnIndexOrThrow("resolutionId")
                put("resolutionId", if (c.isNull(resIdx)) JSONObject.NULL else c.getLong(resIdx))
                put("title", c.getString(c.getColumnIndexOrThrow("title")))
                put("weight", c.getInt(c.getColumnIndexOrThrow("weight")))
                put("sortOrder", c.getInt(c.getColumnIndexOrThrow("sortOrder")))
                put("status", c.getString(c.getColumnIndexOrThrow("status")))
                put("isOneOff", c.getInt(c.getColumnIndexOrThrow("isOneOff")) == 1)
                put("isBonus", c.getInt(c.getColumnIndexOrThrow("isBonus")) == 1)
                put("hasAlarm", c.getInt(c.getColumnIndexOrThrow("hasAlarm")) == 1)
                val timeIdx = c.getColumnIndexOrThrow("alarmTime")
                put("alarmTime", if (c.isNull(timeIdx)) JSONObject.NULL else c.getString(timeIdx))
                val doneIdx = c.getColumnIndexOrThrow("completedAt")
                put("completedAt", if (c.isNull(doneIdx)) JSONObject.NULL else c.getLong(doneIdx))
                put("isOverriddenForToday", c.getInt(c.getColumnIndexOrThrow("isOverriddenForToday")) == 1)
            }
        }

        val root = JSONObject().apply {
            put("app", "DayMark")
            put("schemaVersion", 1)
            put("exportedDate", LocalDate.now().toString())
            put("yearly_resolutions", resolutions)
            put("resolution_milestones", milestones)
            put("templates", templates)
            put("template_tasks", templateTasks)
            put("daily_logs", dailyLogs)
            put("daily_tasks", dailyTasks)
        }

        val stats = BackupStats(
            templates = templates.length(),
            templateTasks = templateTasks.length(),
            resolutions = resolutions.length(),
            milestones = milestones.length(),
            dailyLogs = dailyLogs.length(),
            dailyTasks = dailyTasks.length()
        )
        return root to stats
    }

    private fun queryRows(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        sql: String,
        mapper: (android.database.Cursor) -> JSONObject
    ): JSONArray {
        val arr = JSONArray()
        db.query(sql).use { cursor ->
            while (cursor.moveToNext()) {
                arr.put(mapper(cursor))
            }
        }
        return arr
    }

    private fun parseResolutions(arr: JSONArray?): List<YearlyResolutionEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            YearlyResolutionEntity(
                id = o.getLong("id"),
                year = o.getInt("year"),
                title = o.getString("title"),
                description = o.optString("description", ""),
                type = ResolutionType.valueOf(o.getString("type")),
                targetCount = o.optInt("targetCount", 1),
                currentCount = o.optInt("currentCount", 0),
                isArchived = o.optBoolean("isArchived", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseMilestones(arr: JSONArray?): List<ResolutionMilestoneEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ResolutionMilestoneEntity(
                id = o.getLong("id"),
                resolutionId = o.getLong("resolutionId"),
                title = o.getString("title"),
                isCompleted = o.optBoolean("isCompleted", false),
                completedDateIso = if (o.isNull("completedDateIso")) null else o.getString("completedDateIso"),
                sortOrder = o.optInt("sortOrder", 0)
            )
        }
    }

    private fun parseTemplates(arr: JSONArray?): List<TemplateEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val daysCsv = o.optString("assignedDaysOfWeek", "")
            val daysSet = daysCsv.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..7 }
                .toSet()
            TemplateEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                assignedDaysOfWeek = daysSet,
                isDefault = o.optBoolean("isDefault", false),
                sortOrder = o.optInt("sortOrder", 0),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseTemplateTasks(arr: JSONArray?): List<TemplateTaskEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            TemplateTaskEntity(
                id = o.getLong("id"),
                templateId = o.getLong("templateId"),
                title = o.getString("title"),
                weight = o.optInt("weight", 1),
                sortOrder = o.optInt("sortOrder", 0),
                resolutionId = if (o.isNull("resolutionId")) null else o.getLong("resolutionId"),
                hasAlarm = o.optBoolean("hasAlarm", false),
                alarmTime = if (o.isNull("alarmTime")) null else o.getString("alarmTime"),
                isActive = o.optBoolean("isActive", true)
            )
        }
    }

    private fun parseDailyLogs(arr: JSONArray?): List<DailyLogEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DailyLogEntity(
                dateIso = o.getString("dateIso"),
                templateId = if (o.isNull("templateId")) null else o.getLong("templateId"),
                templateNameSnapshot = o.getString("templateNameSnapshot"),
                scoreSnapshot = if (o.isNull("scoreSnapshot")) null else o.getDouble("scoreSnapshot"),
                isLocked = o.optBoolean("isLocked", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseDailyTasks(arr: JSONArray?): List<DailyTaskEntity> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DailyTaskEntity(
                id = o.getLong("id"),
                dateIso = o.getString("dateIso"),
                sourceTemplateTaskId = if (o.isNull("sourceTemplateTaskId")) null else o.getLong("sourceTemplateTaskId"),
                resolutionId = if (o.isNull("resolutionId")) null else o.getLong("resolutionId"),
                title = o.getString("title"),
                weight = o.optInt("weight", 1),
                sortOrder = o.optInt("sortOrder", 0),
                status = TaskStatus.valueOf(o.getString("status")),
                isOneOff = o.optBoolean("isOneOff", false),
                isBonus = o.optBoolean("isBonus", false),
                hasAlarm = o.optBoolean("hasAlarm", false),
                alarmTime = if (o.isNull("alarmTime")) null else o.getString("alarmTime"),
                completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
                isOverriddenForToday = o.optBoolean("isOverriddenForToday", false)
            )
        }
    }
}
