package com.scope.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scope.app.data.AppSettings
import com.scope.app.data.AuthUser
import com.scope.app.data.FirebaseSyncClient
import com.scope.app.data.FocusSession
import com.scope.app.data.LocalStore
import com.scope.app.data.ScopeAnalytics
import com.scope.app.data.Subject
import com.scope.app.data.Task
import com.scope.app.data.UnitType
import com.scope.app.data.UserProfile
import com.scope.app.data.currentYearMonth
import com.scope.app.data.parseExportBackupJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

enum class AppView { DASHBOARD, FOCUS, STATISTICS, PROFILE }

class ScopeViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalStore(application)

    private val _subjects = MutableStateFlow(store.loadSubjects())
    val subjects: StateFlow<List<Subject>> = _subjects.asStateFlow()

    private val _sessions = MutableStateFlow(store.loadSessions())
    val sessions: StateFlow<List<FocusSession>> = _sessions.asStateFlow()

    private val _profile = MutableStateFlow(store.loadProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _authUser = MutableStateFlow(store.loadAuthUser())
    val authUser: StateFlow<AuthUser?> = _authUser.asStateFlow()

    private val _lastSynced = MutableStateFlow(store.getLastSynced())
    val lastSynced: StateFlow<String> = _lastSynced.asStateFlow()

    private val _currentView = MutableStateFlow(AppView.DASHBOARD)
    val currentView: StateFlow<AppView> = _currentView.asStateFlow()

    private val _activeSubjectId = MutableStateFlow<String?>(null)
    val activeSubjectId: StateFlow<String?> = _activeSubjectId.asStateFlow()

    private val _showTerms = MutableStateFlow(false)
    val showTerms: StateFlow<Boolean> = _showTerms.asStateFlow()

    private val _seasonResetAlert = MutableStateFlow<String?>(null)
    val seasonResetAlert: StateFlow<String?> = _seasonResetAlert.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _syncMessage = MutableStateFlow("")
    val syncMessage: StateFlow<String> = _syncMessage.asStateFlow()

    private val _foundBackupDate = MutableStateFlow<String?>(null)
    val foundBackupDate: StateFlow<String?> = _foundBackupDate.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        checkSeasonalReset()
        if (_authUser.value != null && _settings.value.autoSync) {
            backupToCloud(silent = true)
        }
        if (_authUser.value != null) {
            refreshProfileFromCloud()
        }
    }

    fun setCurrentView(view: AppView) {
        _currentView.value = view
    }

    fun setActiveSubjectId(id: String?) {
        _activeSubjectId.value = id
    }

    fun setShowTerms(show: Boolean) {
        _showTerms.value = show
    }

    fun clearSeasonResetAlert() {
        _seasonResetAlert.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearSyncMessage() {
        _syncMessage.value = ""
    }

    fun dismissRestorePrompt() {
        _foundBackupDate.value = null
    }

    // --- Subjects & Tasks ---

    fun addSubject(name: String, colorHex: String) {
        if (name.isBlank()) return
        val newSub = Subject(id = UUID.randomUUID().toString(), name = name.trim(), color = colorHex, tasks = emptyList())
        updateSubjects(_subjects.value + newSub)
    }

    fun deleteSubject(subjectId: String) {
        updateSubjects(_subjects.value.filterNot { it.id == subjectId })
        if (_activeSubjectId.value == subjectId) _activeSubjectId.value = null
    }

    fun addTask(subjectId: String, name: String, totalUnits: Int, unitType: UnitType, deadline: Long?) {
        if (name.isBlank()) return
        val task = Task(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            completedUnits = 0,
            totalUnits = totalUnits.coerceAtLeast(1),
            unitType = unitType,
            timeSpentMinutes = 0,
            deadline = deadline
        )
        updateSubjects(_subjects.value.map { sub ->
            if (sub.id == subjectId) sub.copy(tasks = sub.tasks + task) else sub
        })
    }

    fun updateTask(subjectId: String, updatedTask: Task) {
        updateSubjects(_subjects.value.map { sub ->
            if (sub.id == subjectId) {
                sub.copy(tasks = sub.tasks.map { if (it.id == updatedTask.id) updatedTask else it })
            } else sub
        })
    }

    fun deleteTask(subjectId: String, taskId: String) {
        updateSubjects(_subjects.value.map { sub ->
            if (sub.id == subjectId) {
                sub.copy(tasks = sub.tasks.filterNot { it.id == taskId })
            } else sub
        })
    }

    fun resetSubjectProgress(subjectId: String) {
        val subName = _subjects.value.firstOrNull { it.id == subjectId }?.name ?: return
        updateSubjects(_subjects.value.map { sub ->
            if (sub.id == subjectId) {
                sub.copy(tasks = sub.tasks.map { it.copy(completedUnits = 0) })
            } else sub
        })
        _toastMessage.value = "Progress for $subName has been reset."
    }

    // --- Focus & Revision Sessions ---

    fun completeFocusSession(subjectId: String, taskId: String, minutes: Int, unitsCompleted: Int, difficulty: Int) {
        val safeMins = minutes.coerceAtLeast(1)
        val safeUnits = unitsCompleted.coerceAtLeast(0)
        val sub = _subjects.value.firstOrNull { it.id == subjectId }
        val task = sub?.tasks?.firstOrNull { it.id == taskId }
        if (sub != null && task != null) {
            updateTask(
                subjectId,
                task.copy(
                    timeSpentMinutes = task.timeSpentMinutes + safeMins,
                    completedUnits = (task.completedUnits + safeUnits).coerceAtMost(task.totalUnits)
                )
            )
        }
        val now = System.currentTimeMillis()
        val session = FocusSession(
            id = UUID.randomUUID().toString(),
            subjectId = subjectId,
            taskId = taskId,
            durationMinutes = safeMins,
            timestamp = now - safeMins * 60_000L,
            endTime = now,
            unitsCompleted = safeUnits,
            difficulty = difficulty.coerceIn(1, 5)
        )
        updateSessions((_sessions.value + session).sortedByDescending { it.timestamp })
    }

    fun completeRevisionSession(durationMinutes: Int, revisedSessionIds: List<String>) {
        val safeMins = durationMinutes.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        val revSession = FocusSession(
            id = UUID.randomUUID().toString(),
            subjectId = "revision",
            taskId = "revision",
            durationMinutes = safeMins,
            timestamp = now - safeMins * 60_000L,
            endTime = now,
            unitsCompleted = 0,
            difficulty = 3,
            isRevisionSession = true
        )
        val updated = _sessions.value.map { s ->
            if (revisedSessionIds.contains(s.id)) s.copy(hasBeenRevised = true) else s
        } + revSession
        updateSessions(updated.sortedByDescending { it.timestamp })
    }

    fun addManualSession(subjectId: String, taskId: String, minutes: Int, endTimeMs: Long, units: Int, difficulty: Int) {
        val safeMins = minutes.coerceAtLeast(1)
        val safeUnits = units.coerceAtLeast(0)
        val sub = _subjects.value.firstOrNull { it.id == subjectId }
        val task = sub?.tasks?.firstOrNull { it.id == taskId }
        if (sub != null && task != null) {
            updateTask(
                subjectId,
                task.copy(
                    timeSpentMinutes = task.timeSpentMinutes + safeMins,
                    completedUnits = (task.completedUnits + safeUnits).coerceAtMost(task.totalUnits)
                )
            )
        }
        val session = FocusSession(
            id = UUID.randomUUID().toString(),
            subjectId = subjectId,
            taskId = taskId,
            durationMinutes = safeMins,
            timestamp = endTimeMs - safeMins * 60_000L,
            endTime = endTimeMs,
            unitsCompleted = safeUnits,
            difficulty = difficulty.coerceIn(1, 5)
        )
        updateSessions((_sessions.value + session).sortedByDescending { it.timestamp })
    }

    fun addManualRevision(endTimeMs: Long, minutes: Int, revisedSessionIds: List<String>) {
        val safeMins = minutes.coerceAtLeast(1)
        val revSession = FocusSession(
            id = UUID.randomUUID().toString(),
            subjectId = "revision",
            taskId = "revision",
            durationMinutes = safeMins,
            timestamp = endTimeMs - safeMins * 60_000L,
            endTime = endTimeMs,
            unitsCompleted = 0,
            difficulty = 3,
            isRevisionSession = true
        )
        val updated = _sessions.value.map { s ->
            if (revisedSessionIds.contains(s.id)) s.copy(hasBeenRevised = true) else s
        } + revSession
        updateSessions(updated.sortedByDescending { it.timestamp })
    }

    fun updateExistingSession(updatedSession: FocusSession) {
        val old = _sessions.value.firstOrNull { it.id == updatedSession.id } ?: return
        val timeDiff = updatedSession.durationMinutes - old.durationMinutes
        val unitsDiff = updatedSession.unitsCompleted - old.unitsCompleted
        val sub = _subjects.value.firstOrNull { it.id == updatedSession.subjectId }
        val task = sub?.tasks?.firstOrNull { it.id == updatedSession.taskId }
        if (sub != null && task != null) {
            updateTask(
                sub.id,
                task.copy(
                    timeSpentMinutes = max(0, task.timeSpentMinutes + timeDiff),
                    completedUnits = max(0, task.completedUnits + unitsDiff)
                )
            )
        }
        updateSessions(_sessions.value.map { if (it.id == updatedSession.id) updatedSession else it }.sortedByDescending { it.timestamp })
    }

    fun deleteSession(sessionId: String) {
        val target = _sessions.value.firstOrNull { it.id == sessionId } ?: return
        val sub = _subjects.value.firstOrNull { it.id == target.subjectId }
        val task = sub?.tasks?.firstOrNull { it.id == target.taskId }
        if (sub != null && task != null) {
            updateTask(
                sub.id,
                task.copy(
                    timeSpentMinutes = max(0, task.timeSpentMinutes - target.durationMinutes),
                    completedUnits = max(0, task.completedUnits - target.unitsCompleted)
                )
            )
        }
        updateSessions(_sessions.value.filterNot { it.id == sessionId })
    }

    // --- Settings ---

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        store.saveSettings(next)
    }

    // --- Backup JSON Import ---

    fun importBackupJson(json: String): Boolean {
        val parsed = parseExportBackupJson(json) ?: return false
        updateSubjects(parsed.first)
        updateSessions(parsed.second.sortedByDescending { it.timestamp })
        _toastMessage.value = "Data imported successfully."
        return true
    }

    // --- Seasonal Decay ---

    private fun checkSeasonalReset() {
        val list = _sessions.value
        if (list.isEmpty()) return
        val currentMonth = currentYearMonth()
        val p = _profile.value
        if (currentMonth != p.lastActiveMonth) {
            val totalHours = list.sumOf { it.durationMinutes } / 60.0
            val effectiveXP = max(0.0, (totalHours * 100.0) - p.seasonPenalty)
            val currentLevel = floor(0.1 * sqrt(effectiveXP)).toInt() + 1
            val targetLevel = max(1, currentLevel - 20)
            val targetXP = 100.0 * (targetLevel - 1).toDouble().pow(2)
            val penaltyDelta = max(0.0, effectiveXP - targetXP)
            val nextProfile = p.copy(seasonPenalty = p.seasonPenalty + penaltyDelta, lastActiveMonth = currentMonth)
            _profile.value = nextProfile
            store.saveProfile(nextProfile)
            _seasonResetAlert.value = "New Season Started!\n\nRank Reset Applied: -20 Levels.\nStudy hard to reclaim your glory!"
            _authUser.value?.let { user ->
                viewModelScope.launch {
                    FirebaseSyncClient.saveProfileFields(
                        user,
                        mapOf("seasonPenalty" to nextProfile.seasonPenalty, "lastActiveMonth" to currentMonth)
                    )
                }
            }
        }
    }

    // --- Cloud Auth & Sync ---

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _syncMessage.value = "Error: Please enter email and password."
            return
        }
        viewModelScope.launch {
            _authLoading.value = true
            _syncMessage.value = ""
            val result = FirebaseSyncClient.signIn(email, password)
            result.onSuccess { user ->
                _authUser.value = user
                store.saveAuthUser(user)
                refreshProfileFromCloud()
                val backupTs = FirebaseSyncClient.checkBackupTimestamp(user).getOrNull()
                if (!backupTs.isNullOrBlank()) {
                    val formatted = try {
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(Date.from(java.time.Instant.parse(backupTs)))
                    } catch (_: Exception) {
                        backupTs
                    }
                    _foundBackupDate.value = formatted
                }
                _syncMessage.value = ""
            }.onFailure {
                _syncMessage.value = "Error: ${it.message ?: "Sign in failed."}"
            }
            _authLoading.value = false
        }
    }

    fun signUp(email: String, password: String, name: String) {
        if (name.isBlank()) {
            _syncMessage.value = "Please enter your name."
            return
        }
        viewModelScope.launch {
            _authLoading.value = true
            _syncMessage.value = ""
            val result = FirebaseSyncClient.signUp(email, password, name)
            result.onSuccess { user ->
                _authUser.value = user
                store.saveAuthUser(user)
                val nextProfile = _profile.value.copy(displayName = name.trim())
                _profile.value = nextProfile
                store.saveProfile(nextProfile)
                _syncMessage.value = "Account created!"
            }.onFailure {
                _syncMessage.value = "Error: ${it.message ?: "Sign up failed."}"
            }
            _authLoading.value = false
        }
    }

    fun signOut() {
        _authUser.value = null
        store.saveAuthUser(null)
        store.clearProfile()
        _profile.value = UserProfile()
        _syncMessage.value = "Logged out."
    }

    fun updateDisplayName(newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val next = _profile.value.copy(displayName = clean)
        _profile.value = next
        store.saveProfile(next)
        _authUser.value?.let { user ->
            val updatedUser = user.copy(displayName = clean)
            _authUser.value = updatedUser
            store.saveAuthUser(updatedUser)
            viewModelScope.launch {
                FirebaseSyncClient.updateDisplayName(updatedUser, clean)
            }
        }
    }

    fun backupToCloud(silent: Boolean = false) {
        val user = _authUser.value ?: return
        viewModelScope.launch {
            if (!silent) {
                _authLoading.value = true
                _syncMessage.value = "Backing up..."
            }
            val result = FirebaseSyncClient.backupData(user, _subjects.value, _sessions.value, _profile.value, _settings.value)
            result.onSuccess { (freshUser, updatedProfile) ->
                _authUser.value = freshUser
                store.saveAuthUser(freshUser)
                _profile.value = updatedProfile
                store.saveProfile(updatedProfile)
                val ts = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date())
                _lastSynced.value = ts
                store.setLastSynced(ts)
                if (!silent) _syncMessage.value = "Success!"
            }.onFailure {
                if (!silent) _syncMessage.value = "Backup failed: ${it.message}"
            }
            if (!silent) _authLoading.value = false
        }
    }

    fun restoreFromCloud() {
        val user = _authUser.value ?: return
        viewModelScope.launch {
            _authLoading.value = true
            _syncMessage.value = "Restoring..."
            val result = FirebaseSyncClient.restoreData(user, _settings.value)
            result.onSuccess { (freshUser, bundle) ->
                _authUser.value = freshUser
                store.saveAuthUser(freshUser)
                updateSubjects(bundle.subjects)
                updateSessions(bundle.sessions.sortedByDescending { it.timestamp })
                bundle.settings?.let {
                    _settings.value = it
                    store.saveSettings(it)
                }
                bundle.profile?.let {
                    _profile.value = it
                    store.saveProfile(it)
                }
                _foundBackupDate.value = null
                _syncMessage.value = "Restore complete!"
                _toastMessage.value = "Cloud backup restored."
            }.onFailure {
                _syncMessage.value = "Restore failed: ${it.message}"
            }
            _authLoading.value = false
        }
    }

    private fun refreshProfileFromCloud() {
        val user = _authUser.value ?: return
        viewModelScope.launch {
            FirebaseSyncClient.fetchProfile(user).onSuccess { remote ->
                if (remote != null) {
                    _profile.value = remote
                    store.saveProfile(remote)
                }
            }
        }
    }

    private fun updateSubjects(next: List<Subject>) {
        _subjects.value = next
        store.saveSubjects(next)
    }

    private fun updateSessions(next: List<FocusSession>) {
        _sessions.value = next
        store.saveSessions(next)
    }
}
