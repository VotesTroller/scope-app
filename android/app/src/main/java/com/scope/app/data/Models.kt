package com.scope.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class UnitType(val label: String) {
    Pages("Pages"),
    Modules("Modules"),
    Videos("Videos"),
    Lines("Lines"),
    Problems("Problems"),
    Percent("Percent");

    companion object {
        fun fromString(value: String?): UnitType {
            return entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: Pages
        }
    }
}

data class Task(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val completedUnits: Int = 0,
    val totalUnits: Int = 10,
    val unitType: UnitType = UnitType.Pages,
    val timeSpentMinutes: Int = 0,
    val deadline: Long? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("completedUnits", completedUnits)
        put("totalUnits", totalUnits)
        put("unitType", unitType.label)
        put("timeSpentMinutes", timeSpentMinutes)
        if (deadline != null) put("deadline", deadline)
    }

    companion object {
        fun fromJson(obj: JSONObject): Task = Task(
            id = obj.optString("id", UUID.randomUUID().toString()),
            name = obj.optString("name", ""),
            completedUnits = obj.optInt("completedUnits", 0),
            totalUnits = obj.optInt("totalUnits", 10).coerceAtLeast(1),
            unitType = UnitType.fromString(obj.optString("unitType", "Pages")),
            timeSpentMinutes = obj.optInt("timeSpentMinutes", 0),
            deadline = if (obj.has("deadline") && !obj.isNull("deadline")) obj.optLong("deadline") else null
        )
    }
}

data class Subject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val color: String = "#3b82f6",
    val description: String? = null,
    val tasks: List<Task> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("color", color)
        if (description != null) put("description", description)
        val arr = JSONArray()
        tasks.forEach { arr.put(it.toJson()) }
        put("tasks", arr)
    }

    companion object {
        fun fromJson(obj: JSONObject): Subject {
            val tasksArr = obj.optJSONArray("tasks") ?: JSONArray()
            val tasks = buildList {
                for (i in 0 until tasksArr.length()) {
                    tasksArr.optJSONObject(i)?.let { add(Task.fromJson(it)) }
                }
            }
            return Subject(
                id = obj.optString("id", UUID.randomUUID().toString()),
                name = obj.optString("name", ""),
                color = obj.optString("color", "#3b82f6"),
                description = if (obj.has("description") && !obj.isNull("description")) obj.optString("description") else null,
                tasks = tasks
            )
        }
    }
}

data class FocusSession(
    val id: String = UUID.randomUUID().toString(),
    val subjectId: String,
    val taskId: String,
    val durationMinutes: Int,
    val timestamp: Long, // Start time (epoch ms)
    val endTime: Long? = null,
    val unitsCompleted: Int = 0,
    val difficulty: Int = 3, // 1-5
    val hasBeenRevised: Boolean = false,
    val isRevisionSession: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("subjectId", subjectId)
        put("taskId", taskId)
        put("durationMinutes", durationMinutes)
        put("timestamp", timestamp)
        if (endTime != null) put("endTime", endTime)
        put("unitsCompleted", unitsCompleted)
        put("difficulty", difficulty)
        if (hasBeenRevised) put("hasBeenRevised", true)
        if (isRevisionSession) put("isRevisionSession", true)
    }

    companion object {
        fun fromJson(obj: JSONObject): FocusSession = FocusSession(
            id = obj.optString("id", UUID.randomUUID().toString()),
            subjectId = obj.optString("subjectId", ""),
            taskId = obj.optString("taskId", ""),
            durationMinutes = obj.optInt("durationMinutes", 0),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            endTime = if (obj.has("endTime") && !obj.isNull("endTime")) obj.optLong("endTime") else null,
            unitsCompleted = obj.optInt("unitsCompleted", 0),
            difficulty = obj.optInt("difficulty", 3).coerceIn(1, 5),
            hasBeenRevised = obj.optBoolean("hasBeenRevised", false),
            isRevisionSession = obj.optBoolean("isRevisionSession", false)
        )
    }
}

data class UserProfile(
    val displayName: String = "Scholar",
    val highestStreak: Int = 0,
    val maxHoursOneDay: Double = 0.0,
    val totalHoursLifetime: Double = 0.0,
    val seasonPenalty: Double = 0.0,
    val lastActiveMonth: String = currentYearMonth(),
    val lastSynced: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("displayName", displayName)
        put("highestStreak", highestStreak)
        put("maxHoursOneDay", maxHoursOneDay)
        put("totalHoursLifetime", totalHoursLifetime)
        put("seasonPenalty", seasonPenalty)
        put("lastActiveMonth", lastActiveMonth)
        if (lastSynced.isNotEmpty()) put("lastSynced", lastSynced)
    }

    companion object {
        fun fromJson(obj: JSONObject): UserProfile = UserProfile(
            displayName = obj.optString("displayName", "Scholar").ifBlank { "Scholar" },
            highestStreak = obj.optInt("highestStreak", 0),
            maxHoursOneDay = obj.optDouble("maxHoursOneDay", 0.0),
            totalHoursLifetime = obj.optDouble("totalHoursLifetime", 0.0),
            seasonPenalty = obj.optDouble("seasonPenalty", 0.0),
            lastActiveMonth = obj.optString("lastActiveMonth", currentYearMonth()).ifBlank { currentYearMonth() },
            lastSynced = obj.optString("lastSynced", "")
        )
    }
}

data class AppSettings(
    val topperBase: Double = 7.0,
    val timerSound: String = "Bell",
    val autoSync: Boolean = false,
    val keepScreenOn: Boolean = true
)

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val idToken: String,
    val refreshToken: String,
    val expiresAtMs: Long
)

fun currentYearMonth(): String {
    val cal = java.util.Calendar.getInstance()
    val y = cal.get(java.util.Calendar.YEAR)
    val m = cal.get(java.util.Calendar.MONTH) + 1
    return String.format(java.util.Locale.US, "%04d-%02d", y, m)
}

fun subjectsToJsonString(subjects: List<Subject>): String {
    val arr = JSONArray()
    subjects.forEach { arr.put(it.toJson()) }
    return arr.toString()
}

fun subjectsFromJsonString(json: String?): List<Subject> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(Subject.fromJson(it)) }
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun sessionsToJsonString(sessions: List<FocusSession>): String {
    val arr = JSONArray()
    sessions.forEach { arr.put(it.toJson()) }
    return arr.toString()
}

fun sessionsFromJsonString(json: String?): List<FocusSession> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(FocusSession.fromJson(it)) }
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun buildExportBackupJson(subjects: List<Subject>, sessions: List<FocusSession>): String {
    return JSONObject().apply {
        put("version", 1)
        put("exportDate", java.time.Instant.now().toString())
        put("subjects", JSONArray().apply { subjects.forEach { put(it.toJson()) } })
        put("sessions", JSONArray().apply { sessions.forEach { put(it.toJson()) } })
    }.toString(2)
}

fun parseExportBackupJson(json: String): Pair<List<Subject>, List<FocusSession>>? {
    return try {
        val obj = JSONObject(json)
        if (!obj.has("subjects") || !obj.has("sessions")) return null
        val subArr = obj.getJSONArray("subjects")
        val sesArr = obj.getJSONArray("sessions")
        val subjects = buildList {
            for (i in 0 until subArr.length()) {
                subArr.optJSONObject(i)?.let { add(Subject.fromJson(it)) }
            }
        }
        val sessions = buildList {
            for (i in 0 until sesArr.length()) {
                sesArr.optJSONObject(i)?.let { add(FocusSession.fromJson(it)) }
            }
        }
        subjects to sessions
    } catch (_: Exception) {
        null
    }
}
