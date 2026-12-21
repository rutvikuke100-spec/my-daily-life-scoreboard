package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class ScorecardRepository(
    private val dao: ScorecardDao,
    private val prefs: PreferencesManager
) {
    val allTasks: Flow<List<TaskEntity>> = dao.observeAllTasks()
    val allRecords: Flow<List<DailyRecordEntity>> = dao.observeAllRecords()
    val userNameFlow: Flow<String> = prefs.userNameFlow
    val languageFlow: Flow<AppLanguage> = prefs.languageFlow
    val sectionTitlesFlow: Flow<Map<SectionId, String>> = prefs.sectionTitlesFlow
    val reminderSettingsFlow: Flow<ReminderSettings> = prefs.reminderSettingsFlow

    suspend fun ensureDefaultTasksSeeded() {
        val currentVersion = prefs.getStructureVersion()
        if (currentVersion < CURRENT_STRUCTURE_VERSION) {
            dao.deleteAllTasks()
            dao.insertTasks(ScorecardDatabase.defaultSeedTasks())
            prefs.setStructureVersion(CURRENT_STRUCTURE_VERSION)
        } else if (dao.getTaskCount() == 0) {
            dao.insertTasks(ScorecardDatabase.defaultSeedTasks())
        }
    }

    suspend fun saveSectionTitle(section: SectionId, title: String) =
        prefs.saveSectionTitle(section, title)

    suspend fun saveUserName(name: String) = prefs.saveUserName(name)

    suspend fun saveLanguage(language: AppLanguage) = prefs.saveLanguage(language)

    suspend fun saveReminderSettings(settings: ReminderSettings) = prefs.saveReminderSettings(settings)

    suspend fun getRecord(dateKey: String): DailyRecordEntity? = dao.getRecordByDate(dateKey)

    suspend fun saveRecord(
        dateKey: String,
        userName: String,
        checkedIds: Set<Long>,
        sectionTotals: Map<SectionId, Int>,
        actualGrandTotal: Int
    ) {
        val checkedJson = JSONArray().apply {
            checkedIds.sorted().forEach { put(it) }
        }.toString()

        val subtotalsJson = JSONObject().apply {
            SectionId.entries.forEach { sec ->
                put(sec.code, (sectionTotals[sec] ?: 0).toString())
            }
        }.toString()

        dao.upsertRecord(
            DailyRecordEntity(
                dateKey = dateKey,
                userName = userName,
                checkedTaskIdsJson = checkedJson,
                manualSubtotalsJson = subtotalsJson,
                manualGrandTotal = actualGrandTotal.toString(),
                actualGrandTotal = actualGrandTotal,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteRecord(dateKey: String) = dao.deleteRecordByDate(dateKey)

    suspend fun addCustomTask(section: SectionId, title: String, points: Int) {
        dao.insertTask(
            TaskEntity(
                sectionCode = section.code,
                title = title.trim(),
                points = points.coerceIn(1, 99),
                sortOrder = 99,
                isCustom = true
            )
        )
    }

    suspend fun updateTask(task: TaskEntity, section: SectionId, title: String, points: Int) {
        dao.updateTask(
            task.copy(
                sectionCode = section.code,
                title = title.trim(),
                points = points.coerceIn(1, 99)
            )
        )
    }

    suspend fun deleteTask(taskId: Long) = dao.deleteTaskById(taskId)

    companion object {
        const val CURRENT_STRUCTURE_VERSION = 2

        fun parseCheckedIds(json: String): Set<Long> {
            val result = mutableSetOf<Long>()
            runCatching {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) {
                    result.add(arr.getLong(i))
                }
            }
            return result
        }

        fun parseManualSubtotals(json: String): Map<SectionId, String> {
            val map = SectionId.entries.associateWith { "" }.toMutableMap()
            runCatching {
                val obj = JSONObject(json)
                SectionId.entries.forEach { sec ->
                    if (obj.has(sec.code)) {
                        map[sec] = obj.optString(sec.code, "")
                    }
                }
            }
            return map
        }
    }
}
