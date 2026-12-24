package com.scope.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

class LocalStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("scope_native_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SUBJECTS = "scope_data"
        private const val KEY_HISTORY = "scope_history"
        private const val KEY_PROFILE = "scope_user_profile"
        private const val KEY_TOPPER_BASE = "scope_topper_base"
        private const val KEY_TIMER_SOUND = "scope_timer_sound"
        private const val KEY_AUTO_SYNC = "scope_auto_sync"
        private const val KEY_KEEP_SCREEN_ON = "scope_keep_screen_on"
        private const val KEY_LAST_SYNCED = "scope_last_synced"
        private const val KEY_AUTH = "scope_auth_user"
    }

    fun loadSubjects(): List<Subject> {
        val raw = prefs.getString(KEY_SUBJECTS, null)
        if (raw == null) {
            // Seed initial subject matching web app App.tsx
            val seed = listOf(
                Subject(
                    id = "1",
                    name = "App Development",
                    color = "#3b82f6",
                    tasks = listOf(
                        Task(id = "t1", name = "Learn React Hooks", completedUnits = 2, totalUnits = 10, unitType = UnitType.Videos, timeSpentMinutes = 45),
                        Task(id = "t2", name = "Build UI Components", completedUnits = 5, totalUnits = 12, unitType = UnitType.Modules, timeSpentMinutes = 120)
                    )
                )
            )
            saveSubjects(seed)
            return seed
        }
        return subjectsFromJsonString(raw)
    }

    fun saveSubjects(subjects: List<Subject>) {
        prefs.edit().putString(KEY_SUBJECTS, subjectsToJsonString(subjects)).apply()
    }

    fun loadSessions(): List<FocusSession> {
        return sessionsFromJsonString(prefs.getString(KEY_HISTORY, null))
    }

    fun saveSessions(sessions: List<FocusSession>) {
        prefs.edit().putString(KEY_HISTORY, sessionsToJsonString(sessions)).apply()
    }

    fun loadProfile(): UserProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return UserProfile()
        return try {
            UserProfile.fromJson(JSONObject(raw))
        } catch (_: Exception) {
            UserProfile()
        }
    }

    fun saveProfile(profile: UserProfile) {
        prefs.edit().putString(KEY_PROFILE, profile.toJson().toString()).apply()
    }

    fun clearProfile() {
        prefs.edit().remove(KEY_PROFILE).apply()
    }

    fun loadSettings(): AppSettings {
        val topper = prefs.getString(KEY_TOPPER_BASE, "7.0")?.toDoubleOrNull() ?: 7.0
        val sound = prefs.getString(KEY_TIMER_SOUND, "Bell") ?: "Bell"
        val autoSync = prefs.getBoolean(KEY_AUTO_SYNC, false)
        val keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        return AppSettings(topper, sound, autoSync, keepScreenOn)
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_TOPPER_BASE, settings.topperBase.toString())
            .putString(KEY_TIMER_SOUND, settings.timerSound)
            .putBoolean(KEY_AUTO_SYNC, settings.autoSync)
            .putBoolean(KEY_KEEP_SCREEN_ON, settings.keepScreenOn)
            .apply()
    }

    fun getLastSynced(): String = prefs.getString(KEY_LAST_SYNCED, "Never") ?: "Never"

    fun setLastSynced(value: String) {
        prefs.edit().putString(KEY_LAST_SYNCED, value).apply()
    }

    fun loadAuthUser(): AuthUser? {
        val raw = prefs.getString(KEY_AUTH, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            AuthUser(
                uid = obj.getString("uid"),
                email = obj.getString("email"),
                displayName = obj.optString("displayName", "Scholar"),
                idToken = obj.getString("idToken"),
                refreshToken = obj.getString("refreshToken"),
                expiresAtMs = obj.optLong("expiresAtMs", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveAuthUser(user: AuthUser?) {
        if (user == null) {
            prefs.edit().remove(KEY_AUTH).apply()
        } else {
            val obj = JSONObject().apply {
                put("uid", user.uid)
                put("email", user.email)
                put("displayName", user.displayName)
                put("idToken", user.idToken)
                put("refreshToken", user.refreshToken)
                put("expiresAtMs", user.expiresAtMs)
            }
            prefs.edit().putString(KEY_AUTH, obj.toString()).apply()
        }
    }
}
