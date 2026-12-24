package com.scope.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

/**
 * Connects directly to the existing Scope Firebase project (`scope-app-2e815`)
 * using the Firebase Auth & Firestore REST APIs so cloud accounts and backups
 * stay 100% compatible with the web app without needing a separate google-services.json.
 */
object FirebaseSyncClient {
    private const val API_KEY = "AIzaSyCv_6VN83U1KcbP92gPAMgtkN_PU-_9jbI"
    private const val PROJECT_ID = "scope-app-2e815"
    private const val AUTH_BASE = "https://identitytoolkit.googleapis.com/v1"
    private const val TOKEN_REFRESH_URL = "https://securetoken.googleapis.com/v1/token?key=$API_KEY"
    private const val FIRESTORE_BASE = "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents"

    private fun httpRequest(
        urlStr: String,
        method: String,
        body: String? = null,
        idToken: String? = null
    ): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            if (!idToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            if (body != null) {
                doOutput = true
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = if (stream != null) {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        } else ""
        conn.disconnect()
        return code to text
    }

    private fun extractError(text: String, fallback: String): String {
        return try {
            val err = JSONObject(text).optJSONObject("error")
            val msg = err?.optString("message").orEmpty()
            when {
                msg.contains("INVALID_LOGIN_CREDENTIALS", true) ||
                msg.contains("INVALID_PASSWORD", true) ||
                msg.contains("EMAIL_NOT_FOUND", true) -> "Invalid email or password."
                msg.contains("EMAIL_EXISTS", true) -> "An account with this email already exists."
                msg.contains("WEAK_PASSWORD", true) -> "Password should be at least 6 characters."
                msg.contains("INVALID_EMAIL", true) -> "Please enter a valid email address."
                msg.isNotBlank() -> msg
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    suspend fun signUp(email: String, password: String, name: String): Result<AuthUser> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
                put("returnSecureToken", true)
            }.toString()
            val (code, resp) = httpRequest("$AUTH_BASE/accounts:signUp?key=$API_KEY", "POST", payload)
            if (code !in 200..299) return@withContext Result.failure(Exception(extractError(resp, "Sign up failed")))

            val obj = JSONObject(resp)
            val idToken = obj.getString("idToken")
            val refreshToken = obj.getString("refreshToken")
            val uid = obj.getString("localId")
            val expiresIn = obj.optLong("expiresIn", 3600L)
            val user = AuthUser(
                uid = uid,
                email = obj.optString("email", email.trim()),
                displayName = name.ifBlank { "Scholar" },
                idToken = idToken,
                refreshToken = refreshToken,
                expiresAtMs = System.currentTimeMillis() + (expiresIn - 60) * 1000L
            )
            updateAuthDisplayName(user.idToken, user.displayName)
            saveProfileFields(user, mapOf("displayName" to user.displayName))
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signIn(email: String, password: String): Result<AuthUser> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
                put("returnSecureToken", true)
            }.toString()
            val (code, resp) = httpRequest("$AUTH_BASE/accounts:signInWithPassword?key=$API_KEY", "POST", payload)
            if (code !in 200..299) return@withContext Result.failure(Exception(extractError(resp, "Sign in failed")))

            val obj = JSONObject(resp)
            val expiresIn = obj.optLong("expiresIn", 3600L)
            Result.success(
                AuthUser(
                    uid = obj.getString("localId"),
                    email = obj.optString("email", email.trim()),
                    displayName = obj.optString("displayName", "Scholar").ifBlank { "Scholar" },
                    idToken = obj.getString("idToken"),
                    refreshToken = obj.getString("refreshToken"),
                    expiresAtMs = System.currentTimeMillis() + (expiresIn - 60) * 1000L
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureFreshToken(user: AuthUser): Result<AuthUser> = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() < user.expiresAtMs) return@withContext Result.success(user)
        try {
            val payload = JSONObject().apply {
                put("grant_type", "refresh_token")
                put("refresh_token", user.refreshToken)
            }.toString()
            val (code, resp) = httpRequest(TOKEN_REFRESH_URL, "POST", payload)
            if (code !in 200..299) return@withContext Result.failure(Exception("Session expired. Please sign in again."))
            val obj = JSONObject(resp)
            val expiresIn = obj.optLong("expires_in", 3600L)
            Result.success(
                user.copy(
                    idToken = obj.getString("id_token"),
                    refreshToken = obj.optString("refresh_token", user.refreshToken),
                    expiresAtMs = System.currentTimeMillis() + (expiresIn - 60) * 1000L
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun updateAuthDisplayName(idToken: String, name: String) {
        try {
            val payload = JSONObject().apply {
                put("idToken", idToken)
                put("displayName", name)
                put("returnSecureToken", false)
            }.toString()
            httpRequest("$AUTH_BASE/accounts:update?key=$API_KEY", "POST", payload)
        } catch (_: Exception) {
        }
    }

    private fun toFirestoreValue(value: Any?): JSONObject = JSONObject().apply {
        when (value) {
            is String -> put("stringValue", value)
            is Int -> put("integerValue", value.toString())
            is Long -> put("integerValue", value.toString())
            is Double -> put("doubleValue", value)
            is Float -> put("doubleValue", value.toDouble())
            is Boolean -> put("booleanValue", value)
            else -> put("stringValue", value?.toString().orEmpty())
        }
    }

    private fun readFirestoreField(fields: JSONObject, key: String): Any? {
        val f = fields.optJSONObject(key) ?: return null
        return when {
            f.has("stringValue") -> f.optString("stringValue")
            f.has("integerValue") -> f.optString("integerValue").toLongOrNull()
            f.has("doubleValue") -> f.optDouble("doubleValue")
            f.has("booleanValue") -> f.optBoolean("booleanValue")
            else -> null
        }
    }

    suspend fun saveProfileFields(user: AuthUser, map: Map<String, Any?>): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val fresh = ensureFreshToken(user).getOrElse { return@withContext Result.failure(it) }
            val fields = JSONObject()
            val maskParams = mutableListOf<String>()
            map.forEach { (k, v) ->
                fields.put(k, toFirestoreValue(v))
                maskParams.add("updateMask.fieldPaths=$k")
            }
            val url = "$FIRESTORE_BASE/users/${fresh.uid}/profile/info?${maskParams.joinToString("&")}"
            val body = JSONObject().put("fields", fields).toString()
            val (code, resp) = httpRequest(url, "PATCH", body, fresh.idToken)
            if (code !in 200..299) return@withContext Result.failure(Exception(extractError(resp, "Profile update failed")))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(user: AuthUser, newName: String): Result<Unit> = withContext(Dispatchers.IO) {
        val fresh = ensureFreshToken(user).getOrElse { return@withContext Result.failure(it) }
        updateAuthDisplayName(fresh.idToken, newName)
        saveProfileFields(fresh, mapOf("displayName" to newName))
    }

    suspend fun fetchProfile(user: AuthUser): Result<UserProfile?> = withContext(Dispatchers.IO) {
        try {
            val fresh = ensureFreshToken(user).getOrElse { return@withContext Result.failure(it) }
            val (code, resp) = httpRequest("$FIRESTORE_BASE/users/${fresh.uid}/profile/info", "GET", idToken = fresh.idToken)
            if (code == 404) return@withContext Result.success(null)
            if (code !in 200..299) return@withContext Result.failure(Exception(extractError(resp, "Failed to load profile")))
            val fields = JSONObject(resp).optJSONObject("fields") ?: return@withContext Result.success(null)
            Result.success(
                UserProfile(
                    displayName = (readFirestoreField(fields, "displayName") as? String)?.ifBlank { null } ?: user.displayName,
                    highestStreak = (readFirestoreField(fields, "highestStreak") as? Number)?.toInt() ?: 0,
                    maxHoursOneDay = (readFirestoreField(fields, "maxHoursOneDay") as? Number)?.toDouble() ?: 0.0,
                    totalHoursLifetime = (readFirestoreField(fields, "totalHoursLifetime") as? Number)?.toDouble() ?: 0.0,
                    seasonPenalty = (readFirestoreField(fields, "seasonPenalty") as? Number)?.toDouble() ?: 0.0,
                    lastActiveMonth = (readFirestoreField(fields, "lastActiveMonth") as? String)?.ifBlank { null } ?: currentYearMonth(),
                    lastSynced = (readFirestoreField(fields, "lastSynced") as? String).orEmpty()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun backupData(
        user: AuthUser,
        subjects: List<Subject>,
        sessions: List<FocusSession>,
        profile: UserProfile,
        settings: AppSettings
    ): Result<Pair<AuthUser, UserProfile>> = withContext(Dispatchers.IO) {
        try {
            val fresh = ensureFreshToken(user).getOrElse { return@withContext Result.failure(it) }
            val milestones = ScopeAnalytics.calculateMilestones(sessions)
            val nowIso = Instant.now().toString()
            val settingsJson = JSONObject().apply {
                put("topperBase", settings.topperBase.toString())
                put("timerSound", settings.timerSound)
                put("autoSync", settings.autoSync.toString())
            }.toString()

            val backupFields = JSONObject().apply {
                put("subjects", toFirestoreValue(subjectsToJsonString(subjects)))
                put("sessions", toFirestoreValue(sessionsToJsonString(sessions)))
                put("settings", toFirestoreValue(settingsJson))
                put("timestamp", toFirestoreValue(nowIso))
            }
            val backupUrl = "$FIRESTORE_BASE/users/${fresh.uid}/backup/data"
            val (code, resp) = httpRequest(backupUrl, "PATCH", JSONObject().put("fields", backupFields).toString(), fresh.idToken)
            if (code !in 200..299) return@withContext Result.failure(Exception(extractError(resp, "Backup failed")))

            saveProfileFields(
                fresh,
                mapOf(
                    "highestStreak" to milestones.highestStreak,
                    "maxHoursOneDay" to milestones.maxHoursOneDay,
                    "totalHoursLifetime" to milestones.totalHoursLifetime,
                    "seasonPenalty" to profile.seasonPenalty,
                    "lastActiveMonth" to profile.lastActiveMonth,
                    "lastSynced" to nowIso
                )
            )
            val updatedProfile = profile.copy(
                highestStreak = milestones.highestStreak,
                maxHoursOneDay = milestones.maxHoursOneDay,
                totalHoursLifetime = milestones.totalHoursLifetime,
                lastSynced = nowIso
            )
            Result.success(fresh to updatedProfile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    data class BackupBundle(
        val timestamp: String,
        val subjects: List<Subject>,
        val sessions: List<FocusSession>,
        val settings: AppSettings?,
        val profile: UserProfile?
    )

    suspend fun checkBackupTimestamp(user: AuthUser): Result<String?> = withContext(Dispatchers.IO) {
        try {
            val fresh = ensureFreshToken(user).getOrElse { return@withContext Result.failure(it) }
            val (code, resp) = httpRequest("$FIRESTORE_BASE/users/${fresh.uid}/backup/data", "GET", idToken = fresh.idToken)
            if (code == 404) return@withContext Result.success(null)
            if (code !in 200..299) return@withContext Result.success(null)
            val fields = JSONObject(resp).optJSONObject("fields") ?: return@withContext Result.success(null)
            Result.success(readFirestoreField(fields, "timestamp") as? String)
        } catch (_: Exception) {
            Result.success(null)
        }
    }

    suspend fun restoreData(user: AuthUser, currentSettings: AppSettings): Result<Pair<AuthUser, BackupBundle>> = withContext(Dispatchers.IO) {
        try {
            val fresh = ensureFreshToken(user).getOrElse { return@withContext Result.failure(it) }
            val (code, resp) = httpRequest("$FIRESTORE_BASE/users/${fresh.uid}/backup/data", "GET", idToken = fresh.idToken)
            if (code == 404) return@withContext Result.failure(Exception("No backup found in cloud."))
            if (code !in 200..299) return@withContext Result.failure(Exception(extractError(resp, "Restore failed")))
            val fields = JSONObject(resp).optJSONObject("fields")
                ?: return@withContext Result.failure(Exception("Backup data is empty."))

            val subjects = subjectsFromJsonString(readFirestoreField(fields, "subjects") as? String)
            val sessions = sessionsFromJsonString(readFirestoreField(fields, "sessions") as? String)
            val timestamp = (readFirestoreField(fields, "timestamp") as? String).orEmpty()
            val settingsStr = readFirestoreField(fields, "settings") as? String
            val restoredSettings = if (!settingsStr.isNullOrBlank()) {
                try {
                    val sObj = JSONObject(settingsStr)
                    currentSettings.copy(
                        topperBase = sObj.optString("topperBase").toDoubleOrNull() ?: currentSettings.topperBase,
                        timerSound = sObj.optString("timerSound").ifBlank { currentSettings.timerSound },
                        autoSync = if (sObj.has("autoSync") && !sObj.isNull("autoSync")) sObj.optString("autoSync") == "true" else currentSettings.autoSync
                    )
                } catch (_: Exception) {
                    null
                }
            } else null

            val profile = fetchProfile(fresh).getOrNull()
            Result.success(fresh to BackupBundle(timestamp, subjects, sessions, restoredSettings, profile))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
