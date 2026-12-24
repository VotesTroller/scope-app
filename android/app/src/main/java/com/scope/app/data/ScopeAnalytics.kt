package com.scope.app.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class EfficiencyType { HIGH, MODERATE, LOW }

data class EfficiencyVerdict(
    val type: EfficiencyType,
    val rating: String,
    val message: String,
    val score: Double
)

data class DeadlineHealth(
    val impactDays: Double,
    val status: String // "risk", "good", "excellent"
)

data class SubjectCardStats(
    val totalUnits: Int,
    val completedUnits: Int,
    val remainingUnits: Int,
    val totalTimeMinutes: Int,
    val percentage: Int,
    val averagePace: Double,
    val efficiencyScore: Double,
    val efficiencyType: EfficiencyType,
    val nearestDeadline: Long?,
    val deadlineDaysLeft: Int?,
    val deadlineStatus: String? // "track" or "risk"
)

data class RetentionStats(
    val rate: Int,
    val level: String // "Low", "Med", "High"
)

data class ActivityIndexStats(
    val pct: Int,
    val avgHours: Double,
    val efficiency: Double,
    val isTopper: Boolean,
    val percentageDiff: Int,
    val colorHex: String
)

data class HistoryPoint(
    val label: String,
    val fullDate: String,
    val hours: Double
)

data class ProductiveHourPoint(
    val hour: Int,
    val label: String,
    val hours: Double
)

data class CalendarDay(
    val dateMs: Long,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val minutes: Int,
    val hasActivity: Boolean
)

data class StreakEasterEgg(
    val icon: String,
    val message: String
)

data class DistributionSlice(
    val name: String,
    val valueMinutes: Int,
    val percentage: Int,
    val colorHex: String
)

data class SubjectSpeed(
    val id: String,
    val name: String,
    val colorHex: String,
    val speed: Double,
    val totalUnits: Int
)

enum class RankTier { NOVICE, APPRENTICE, SCHOLAR, SPECIALIST, HEROIC, MASTER, GRANDMASTER }

data class MasteryStats(
    val totalHours: Double,
    val totalXP: Int,
    val level: Int,
    val rankTitle: String,
    val rankTier: RankTier,
    val rankColorHex: String,
    val nextRankTitle: String,
    val progressPercent: Int,
    val xpToNext: Int
)

enum class AchievementTier(val order: Int) {
    COMMON(0), BRONZE(1), SILVER(2), GOLD(3), PLATINUM(4)
}

enum class AchievementIcon {
    SHIELD, SWORD, SPARKLES, CROWN, TARGET, FLAME, ZAP, SUNRISE, MOON, CALENDAR, MEDAL, TROPHY
}

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: AchievementIcon,
    val isUnlocked: Boolean,
    val progress: Int,
    val maxProgress: Int,
    val tier: AchievementTier,
    val isDynamic: Boolean = false
)

data class Milestones(
    val highestStreak: Int,
    val maxHoursOneDay: Double,
    val totalHoursLifetime: Double
)

object ScopeAnalytics {

    fun startOfDayMs(timeMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timeMs
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfWeekMondayMs(timeMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timeMs
        val day = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, ..., Sat=7
        val diff = if (day == Calendar.SUNDAY) -6 else Calendar.MONDAY - day
        cal.add(Calendar.DAY_OF_MONTH, diff)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun round1(v: Double): Double = round(v * 10.0) / 10.0
    fun round2(v: Double): Double = round(v * 100.0) / 100.0

    fun formatDuration(mins: Int): String {
        if (mins <= 0) return "0m"
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    fun allowedMinutesForSession(unitType: UnitType?, units: Int, difficulty: Int): Double {
        return if (unitType == UnitType.Problems) {
            val minsPerUnit = when {
                difficulty <= 2 -> 1.8
                difficulty >= 4 -> 12.0
                else -> 4.5
            }
            units * minsPerUnit
        } else {
            val base = 10.0
            val multiplier = when {
                difficulty <= 2 -> 1.0
                difficulty == 3 -> 1.5
                else -> 3.0
            }
            units * base * multiplier
        }
    }

    fun calculateEfficiencyVerdict(
        unitType: UnitType?,
        sessionDurationMinutes: Int,
        completedUnits: Int,
        difficultyRating: Int
    ): EfficiencyVerdict? {
        if (sessionDurationMinutes <= 0 || completedUnits <= 0) return null
        val allowed = allowedMinutesForSession(unitType, completedUnits, difficultyRating)
        val score = allowed / sessionDurationMinutes.toDouble()
        return when {
            score >= 1.2 -> EfficiencyVerdict(
                EfficiencyType.HIGH,
                "High Efficiency",
                "Excellent! Faster than expected.",
                round2(score)
            )
            score < 0.8 -> EfficiencyVerdict(
                EfficiencyType.LOW,
                "Low Efficiency",
                "A bit slow. Try breaking it down.",
                round2(score)
            )
            else -> EfficiencyVerdict(
                EfficiencyType.MODERATE,
                "Moderate",
                "Solid pace. You matched the standard.",
                round2(score)
            )
        }
    }

    fun calculateDeadlineHealth(
        task: Task?,
        completedUnitsInSession: Int,
        sessionDurationMinutes: Int,
        difficultyRating: Int
    ): DeadlineHealth? {
        val deadline = task?.deadline ?: return null
        if (completedUnitsInSession <= 0) return null
        val dailyHours = 2.0
        val now = System.currentTimeMillis()
        val daysUntil = max(1.0, (deadline - now) / 86_400_000.0)
        val remainingUnits = (task.totalUnits - task.completedUnits).coerceAtLeast(0)
        val factor = when {
            difficultyRating >= 4 -> 2.0
            difficultyRating == 3 -> 1.5
            else -> 1.0
        }
        val actualSpeedPerHour = completedUnitsInSession / (max(1, sessionDurationMinutes) / 60.0)
        val effectiveVelocity = actualSpeedPerHour * factor
        if (effectiveVelocity <= 0.0) return null
        val projectedDays = remainingUnits / (effectiveVelocity * dailyHours)
        val diff = daysUntil - projectedDays
        val status = if (diff >= 0) {
            if (factor >= 2.0) "excellent" else "good"
        } else {
            "risk"
        }
        return DeadlineHealth(round1(diff), status)
    }

    fun calculateSubjectPace(subjectId: String, sessions: List<FocusSession>): Double {
        val valid = sessions.filter { it.subjectId == subjectId && !it.isRevisionSession }
        val totalUnits = valid.sumOf { it.unitsCompleted }
        val totalMinutes = valid.sumOf { it.durationMinutes }
        if (totalMinutes <= 0) return 0.0
        return (totalUnits.toDouble() / totalMinutes.toDouble()) * 60.0
    }

    fun calculateSubjectCardStats(subject: Subject, sessions: List<FocusSession>): SubjectCardStats {
        var totalUnits = 0
        var completedUnits = 0
        var totalTimeMinutes = 0
        var nearestDeadline: Long? = null
        subject.tasks.forEach { t ->
            totalUnits += t.totalUnits
            completedUnits += t.completedUnits
            totalTimeMinutes += t.timeSpentMinutes
            if (t.deadline != null && (nearestDeadline == null || t.deadline < nearestDeadline!!)) {
                nearestDeadline = t.deadline
            }
        }
        val pct = if (totalUnits > 0) ((completedUnits.toDouble() / totalUnits) * 100.0).roundToInt().coerceIn(0, 100) else 0
        val remaining = (totalUnits - completedUnits).coerceAtLeast(0)
        val subSessions = sessions.filter { it.subjectId == subject.id && !it.isRevisionSession }

        val totalSessUnits = subSessions.sumOf { it.unitsCompleted }
        val totalSessMins = subSessions.sumOf { it.durationMinutes }
        val avgPace = if (totalSessMins > 0) round1((totalSessUnits.toDouble() / totalSessMins) * 60.0) else 0.0

        var totalAllowed = 0.0
        var totalActual = 0.0
        subSessions.forEach { s ->
            val task = subject.tasks.firstOrNull { it.id == s.taskId }
            totalAllowed += allowedMinutesForSession(task?.unitType, s.unitsCompleted, s.difficulty)
            totalActual += max(1, s.durationMinutes)
        }
        val effScore = if (totalActual > 0.0) round2(totalAllowed / totalActual) else 1.0
        val effType = when {
            effScore >= 1.2 -> EfficiencyType.HIGH
            effScore < 0.8 -> EfficiencyType.LOW
            else -> EfficiencyType.MODERATE
        }

        var deadlineDaysLeft: Int? = null
        var deadlineStatus: String? = null
        if (nearestDeadline != null && remaining > 0) {
            val dailyHours = 2.0
            val daysUntil = max(1.0, (nearestDeadline!! - System.currentTimeMillis()) / 86_400_000.0)
            val requiredSpeedHour = remaining / (daysUntil * dailyHours)
            val recent = subSessions.sortedByDescending { it.timestamp }.take(5)
            val effectiveVelocity = if (recent.isNotEmpty()) {
                val sum = recent.sumOf { s ->
                    val sSpeed = s.unitsCompleted / (max(1, s.durationMinutes) / 60.0)
                    val factor = when {
                        s.difficulty >= 4 -> 2.0
                        s.difficulty == 3 -> 1.5
                        else -> 1.0
                    }
                    sSpeed * factor
                }
                sum / recent.size
            } else 0.0
            val ratio = if (requiredSpeedHour > 0) effectiveVelocity / requiredSpeedHour else 1.0
            deadlineDaysLeft = daysUntil.roundToInt()
            deadlineStatus = if (ratio >= 1.0) "track" else "risk"
        }

        return SubjectCardStats(
            totalUnits = totalUnits,
            completedUnits = completedUnits,
            remainingUnits = remaining,
            totalTimeMinutes = totalTimeMinutes,
            percentage = pct,
            averagePace = avgPace,
            efficiencyScore = effScore,
            efficiencyType = effType,
            nearestDeadline = nearestDeadline,
            deadlineDaysLeft = deadlineDaysLeft,
            deadlineStatus = deadlineStatus
        )
    }

    fun calculateRetention(sessions: List<FocusSession>): RetentionStats {
        val start = startOfWeekMondayMs()
        val end = start + 7L * 86_400_000L
        val eligible = sessions.filter { it.timestamp in start until end && !it.isRevisionSession }
        val revised = eligible.count { it.hasBeenRevised }
        val rate = if (eligible.isNotEmpty()) (revised.toDouble() / eligible.size) * 100.0 else 0.0
        val level = when {
            rate >= 75.0 -> "High"
            rate >= 50.0 -> "Med"
            else -> "Low"
        }
        return RetentionStats(rate.roundToInt(), level)
    }

    fun calculateActivityIndex(
        sessions: List<FocusSession>,
        subjects: List<Subject>,
        topperBaseHours: Double
    ): ActivityIndexStats {
        fun weightedEfficiency(target: List<FocusSession>): Double {
            var totalAllowed = 0.0
            var totalActual = 0.0
            target.forEach { s ->
                if (s.isRevisionSession) return@forEach
                val sub = subjects.firstOrNull { it.id == s.subjectId }
                val task = sub?.tasks?.firstOrNull { it.id == s.taskId } ?: return@forEach
                totalAllowed += allowedMinutesForSession(task.unitType, s.unitsCompleted, s.difficulty)
                totalActual += max(1, s.durationMinutes)
            }
            return if (totalActual > 0.0) totalAllowed / totalActual else 1.0
        }

        val topperEfficiency = 1.5
        val topperWeighted = topperBaseHours * topperEfficiency

        val today = startOfDayMs()
        val startOfWeek = startOfWeekMondayMs(today)
        val weekSessions = sessions.filter { it.timestamp >= startOfWeek }
        val totalHoursThisWeek = weekSessions.sumOf { it.durationMinutes } / 60.0
        val userEff = weightedEfficiency(weekSessions)
        val daysPassed = ((today - startOfWeek) / 86_400_000L).toInt() + 1
        val userDailyAvg = totalHoursThisWeek / daysPassed.coerceAtLeast(1)
        val userWeighted = userDailyAvg * userEff
        val pct = min(200.0, if (topperWeighted > 0) (userWeighted / topperWeighted) * 100.0 else 0.0)

        val yesterday = today - 86_400_000L
        val startOfYesterdayWeek = startOfWeekMondayMs(yesterday)
        val ySessions = sessions.filter { it.timestamp in startOfYesterdayWeek until today }
        val avgHoursY = (ySessions.sumOf { it.durationMinutes } / 60.0) / daysPassed.coerceAtLeast(1)
        val effY = weightedEfficiency(ySessions)
        val pctY = min(200.0, if (topperWeighted > 0) ((avgHoursY * effY) / topperWeighted) * 100.0 else 0.0)
        val diff = (pct - pctY).roundToInt()

        val colorHex = when {
            pct >= 100.0 -> "#eab308"
            pct >= 80.0 -> "#22c55e"
            pct >= 40.0 -> "#eab308"
            else -> "#ef4444"
        }

        return ActivityIndexStats(
            pct = pct.roundToInt(),
            avgHours = round1(userDailyAvg),
            efficiency = round2(userEff),
            isTopper = pct >= 100.0,
            percentageDiff = diff,
            colorHex = colorHex
        )
    }

    fun calculateLast7DaysHistory(sessions: List<FocusSession>): List<HistoryPoint> {
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val fullFmt = SimpleDateFormat("M/d/yyyy", Locale.US)
        val today = startOfDayMs()
        return (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.timeInMillis = today
            cal.add(Calendar.DAY_OF_MONTH, -offset)
            val dStart = cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val dEnd = cal.timeInMillis
            val mins = sessions.filter { it.timestamp in dStart until dEnd }.sumOf { it.durationMinutes }
            val d = Date(dStart)
            HistoryPoint(dayFmt.format(d), fullFmt.format(d), round1(mins / 60.0))
        }
    }

    fun calculateFullHistory(sessions: List<FocusSession>): List<HistoryPoint> {
        if (sessions.isEmpty()) return emptyList()
        val labelFmt = SimpleDateFormat("MMM d", Locale.US)
        val fullFmt = SimpleDateFormat("M/d/yyyy", Locale.US)
        val minTs = sessions.minOf { it.timestamp }
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDayMs(minTs)
        val end = startOfDayMs()
        val points = mutableListOf<HistoryPoint>()
        var guard = 0
        while (cal.timeInMillis <= end && guard < 1825) {
            val dStart = cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val dEnd = cal.timeInMillis
            val mins = sessions.filter { it.timestamp in dStart until dEnd }.sumOf { it.durationMinutes }
            val d = Date(dStart)
            points.add(HistoryPoint(labelFmt.format(d), fullFmt.format(d), round1(mins / 60.0)))
            guard++
        }
        return points
    }

    fun calculateProductiveHours(sessions: List<FocusSession>): List<ProductiveHourPoint> {
        val buckets = DoubleArray(24)
        sessions.forEach { s ->
            var curr = s.timestamp
            val end = s.endTime ?: (curr + s.durationMinutes * 60_000L)
            var guard = 0
            while (curr < end && guard < 48) {
                val cal = Calendar.getInstance()
                cal.timeInMillis = curr
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                cal.add(Calendar.HOUR_OF_DAY, 1)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val nextHour = cal.timeInMillis
                val segEnd = min(end, nextHour)
                buckets[hour] += (segEnd - curr) / 60_000.0
                curr = segEnd
                guard++
            }
        }
        return (0..23).map { h ->
            val label = when {
                h == 0 -> "12a"
                h == 12 -> "12p"
                h > 12 -> "${h - 12}p"
                else -> "${h}a"
            }
            ProductiveHourPoint(h, label, round1(buckets[h] / 60.0))
        }
    }

    fun calculateCalendarMonth(year: Int, monthZeroIndexed: Int, sessions: List<FocusSession>): List<CalendarDay> {
        val minutesByDay = mutableMapOf<Long, Int>()
        sessions.forEach { s ->
            val dayKey = startOfDayMs(s.timestamp)
            minutesByDay[dayKey] = (minutesByDay[dayKey] ?: 0) + s.durationMinutes
        }
        val today = startOfDayMs()
        val cal = Calendar.getInstance()
        cal.set(year, monthZeroIndexed, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val diff = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_MONTH, -diff)

        return (0 until 42).map {
            val dMs = cal.timeInMillis
            val mins = minutesByDay[dMs] ?: 0
            val day = CalendarDay(
                dateMs = dMs,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                isCurrentMonth = cal.get(Calendar.MONTH) == monthZeroIndexed && cal.get(Calendar.YEAR) == year,
                isToday = dMs == today,
                minutes = mins,
                hasActivity = mins > 0
            )
            cal.add(Calendar.DAY_OF_MONTH, 1)
            day
        }
    }

    fun calculateCurrentStreak(sessions: List<FocusSession>): Int {
        val uniqueDays = sessions.map { startOfDayMs(it.timestamp) }.distinct().sortedDescending()
        if (uniqueDays.isEmpty()) return 0
        val today = startOfDayMs()
        val yesterday = today - 86_400_000L
        val lastActive = uniqueDays[0]
        if (lastActive != today && lastActive != yesterday) return 0
        var streak = 1
        var expected = lastActive
        for (i in 1 until uniqueDays.size) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = expected
            cal.add(Calendar.DAY_OF_MONTH, -1)
            expected = cal.timeInMillis
            if (uniqueDays[i] == expected) {
                streak++
            } else {
                break
            }
        }
        return streak
    }

    fun calculateStreakEasterEgg(streak: Int): StreakEasterEgg? = when {
        streak >= 100 -> StreakEasterEgg("\uD83D\uDC7D", "Universal!")
        streak >= 30 -> StreakEasterEgg("\uD83D\uDC51", "Godlike!")
        streak >= 14 -> StreakEasterEgg("\uD83D\uDC8E", "Diamond Focus!")
        streak >= 7 -> StreakEasterEgg("\uD83D\uDE80", "Unstoppable!")
        streak >= 3 -> StreakEasterEgg("\uD83D\uDD25", "Heating up!")
        else -> null
    }

    fun calculateDistribution(sessions: List<FocusSession>, subjects: List<Subject>): List<DistributionSlice> {
        val map = mutableMapOf<String, Int>()
        sessions.forEach { map[it.subjectId] = (map[it.subjectId] ?: 0) + it.durationMinutes }
        val total = map.values.sum()
        return map.entries.map { (subId, mins) ->
            val sub = subjects.firstOrNull { it.id == subId }
            DistributionSlice(
                name = sub?.name ?: if (subId == "revision") "Revision" else "Unknown",
                valueMinutes = mins,
                percentage = if (total > 0) ((mins.toDouble() / total) * 100.0).roundToInt() else 0,
                colorHex = sub?.color ?: if (subId == "revision") "#f59e0b" else "#64748b"
            )
        }.sortedByDescending { it.valueMinutes }
    }

    fun calculateSubjectSpeeds(sessions: List<FocusSession>, subjects: List<Subject>): List<SubjectSpeed> {
        return subjects.mapNotNull { sub ->
            val subSessions = sessions.filter { it.subjectId == sub.id && !it.isRevisionSession }
            val totalUnits = subSessions.sumOf { it.unitsCompleted }
            val totalMinutes = subSessions.sumOf { it.durationMinutes }
            if (totalMinutes <= 0) return@mapNotNull null
            val speed = round1((totalUnits.toDouble() / totalMinutes) * 60.0)
            if (speed <= 0.0) return@mapNotNull null
            SubjectSpeed(sub.id, sub.name, sub.color, speed, totalUnits)
        }.sortedByDescending { it.speed }
    }

    fun calculateTotalXP(sessions: List<FocusSession>): Int {
        return sessions.sumOf { it.durationMinutes * it.difficulty.coerceIn(1, 5) }
    }

    fun calculatePeakDailyHours(sessions: List<FocusSession>): Double {
        if (sessions.isEmpty()) return 0.0
        val daily = mutableMapOf<Long, Int>()
        sessions.forEach { s ->
            val k = startOfDayMs(s.timestamp)
            daily[k] = (daily[k] ?: 0) + s.durationMinutes
        }
        val maxMins = daily.values.maxOrNull() ?: 0
        return round1(maxMins / 60.0)
    }

    fun calculateMilestones(sessions: List<FocusSession>): Milestones {
        if (sessions.isEmpty()) return Milestones(0, 0.0, 0.0)
        val totalMins = sessions.sumOf { it.durationMinutes }
        val daily = mutableMapOf<Long, Int>()
        sessions.forEach { s ->
            val k = startOfDayMs(s.timestamp)
            daily[k] = (daily[k] ?: 0) + s.durationMinutes
        }
        val maxDay = daily.values.maxOrNull() ?: 0
        val uniqueDays = daily.keys.sorted()
        var current = 0
        var highest = 0
        var prev = 0L
        uniqueDays.forEachIndexed { idx, d ->
            if (idx == 0) {
                current = 1
            } else {
                val cal = Calendar.getInstance()
                cal.timeInMillis = prev
                cal.add(Calendar.DAY_OF_MONTH, 1)
                if (abs(d - cal.timeInMillis) < 4 * 3_600_000L) {
                    current++
                } else {
                    current = 1
                }
            }
            if (current > highest) highest = current
            prev = d
        }
        return Milestones(highest, round1(maxDay / 60.0), round1(totalMins / 60.0))
    }

    fun calculateMasteryStats(sessions: List<FocusSession>, seasonPenalty: Double): MasteryStats {
        val totalHours = sessions.sumOf { it.durationMinutes } / 60.0
        val rawXP = calculateTotalXP(sessions).toDouble()
        val effectiveXP = max(0.0, rawXP - seasonPenalty)
        val level = floor(0.1 * sqrt(effectiveXP)).toInt() + 1
        val xpForNext = (level / 0.1).pow(2)
        val xpForCurrent = ((level - 1) / 0.1).pow(2)
        val progressXP = effectiveXP - xpForCurrent
        val requiredXP = xpForNext - xpForCurrent
        val progressPct = if (requiredXP > 0) ((progressXP / requiredXP) * 100.0).coerceIn(0.0, 100.0).roundToInt() else 0

        val (title, tier, color, nextTitle) = when {
            level >= 100 -> Quad("The Grandmaster", RankTier.GRANDMASTER, "#FFD700", "Max Rank")
            level >= 50 -> Quad("The Master", RankTier.MASTER, "#7B1FA2", "The Grandmaster (Lvl 100)")
            level >= 30 -> Quad("The Heroic", RankTier.HEROIC, "#D32F2F", "The Master (Lvl 50)")
            level >= 20 -> Quad("The Specialist", RankTier.SPECIALIST, "#00BCD4", "The Heroic (Lvl 30)")
            level >= 10 -> Quad("The Scholar", RankTier.SCHOLAR, "#3F51B5", "The Specialist (Lvl 20)")
            level >= 5 -> Quad("The Apprentice", RankTier.APPRENTICE, "#607D8B", "The Scholar (Lvl 10)")
            else -> Quad("The Novice", RankTier.NOVICE, "#4CAF50", "The Apprentice (Lvl 5)")
        }

        return MasteryStats(
            totalHours = round1(totalHours),
            totalXP = rawXP.roundToInt(),
            level = level,
            rankTitle = title,
            rankTier = tier,
            rankColorHex = color,
            nextRankTitle = nextTitle,
            progressPercent = progressPct,
            xpToNext = (requiredXP - progressXP).roundToInt().coerceAtLeast(0)
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    fun calculateAchievements(sessions: List<FocusSession>, subjects: List<Subject>): List<Achievement> {
        val list = mutableListOf<Achievement>()
        val totalXP = calculateTotalXP(sessions)
        val currentStreak = calculateCurrentStreak(sessions)
        val oneWeekAgo = System.currentTimeMillis() - 7L * 86_400_000L
        val recent = sessions.filter { it.timestamp >= oneWeekAgo }
        val cal = Calendar.getInstance()
        val hasSat = recent.any { cal.timeInMillis = it.timestamp; cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY }
        val hasSun = recent.any { cal.timeInMillis = it.timestamp; cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY }

        list += Achievement("rank_novice", "Novice", "Reach 1,000 Total XP.", AchievementIcon.SHIELD, totalXP >= 1000, totalXP, 1000, AchievementTier.COMMON)
        list += Achievement("rank_apprentice", "Apprentice", "Reach 5,000 Total XP.", AchievementIcon.SWORD, totalXP >= 5000, totalXP, 5000, AchievementTier.BRONZE)
        list += Achievement("rank_adept", "Adept", "Reach 10,000 Total XP.", AchievementIcon.SPARKLES, totalXP >= 10000, totalXP, 10000, AchievementTier.SILVER)
        list += Achievement("rank_master", "Master", "Reach 50,000 Total XP.", AchievementIcon.CROWN, totalXP >= 50000, totalXP, 50000, AchievementTier.GOLD)

        list += Achievement("first_step", "First Step", "Complete at least 1 session.", AchievementIcon.TARGET, sessions.isNotEmpty(), sessions.size, 1, AchievementTier.COMMON)
        list += Achievement("ignition", "Ignition", "Maintain a 3-day streak.", AchievementIcon.FLAME, currentStreak >= 3, currentStreak, 3, AchievementTier.BRONZE)
        list += Achievement("iron_will", "Iron Will", "Maintain a 14-day streak.", AchievementIcon.ZAP, currentStreak >= 14, currentStreak, 14, AchievementTier.GOLD)

        val earlyCount = sessions.count {
            cal.timeInMillis = it.timestamp
            val h = cal.get(Calendar.HOUR_OF_DAY)
            h in 5..7
        }
        list += Achievement("early_bird", "Early Bird", "Complete a session between 5 AM and 8 AM.", AchievementIcon.SUNRISE, earlyCount > 0, earlyCount, 1, AchievementTier.BRONZE)

        val nightCount = sessions.count {
            cal.timeInMillis = it.timestamp
            val h = cal.get(Calendar.HOUR_OF_DAY)
            h in 1..3
        }
        list += Achievement("night_watch", "Night Watch", "Complete a session between 1 AM and 4 AM.", AchievementIcon.MOON, nightCount > 0, nightCount, 1, AchievementTier.BRONZE)

        val hyperCount = sessions.count { it.durationMinutes >= 240 }
        list += Achievement("hyperfocus", "Hyperfocus", "Complete a single session of at least 4 hours.", AchievementIcon.TARGET, hyperCount > 0, hyperCount, 1, AchievementTier.GOLD)

        val weekendProgress = (if (hasSat) 1 else 0) + (if (hasSun) 1 else 0)
        list += Achievement("weekend_warrior", "Weekend Warrior", "Log sessions on both Saturday and Sunday this week.", AchievementIcon.CALENDAR, hasSat && hasSun, weekendProgress, 2, AchievementTier.SILVER)

        subjects.forEach { sub ->
            val mins = sessions.filter { it.subjectId == sub.id }.sumOf { it.durationMinutes }
            val hrs = mins / 60.0
            list += Achievement("sub_${sub.id}_bronze", "${sub.name} Bronze", "Reach 10 hours in ${sub.name}.", AchievementIcon.MEDAL, hrs >= 10.0, floor(hrs).toInt(), 10, AchievementTier.BRONZE, true)
            list += Achievement("sub_${sub.id}_silver", "${sub.name} Silver", "Reach 50 hours in ${sub.name}.", AchievementIcon.TROPHY, hrs >= 50.0, floor(hrs).toInt(), 50, AchievementTier.SILVER, true)
            list += Achievement("sub_${sub.id}_gold", "${sub.name} Gold", "Reach 100 hours in ${sub.name}.", AchievementIcon.CROWN, hrs >= 100.0, floor(hrs).toInt(), 100, AchievementTier.GOLD, true)
        }

        return list.sortedWith(compareByDescending<Achievement> { it.isUnlocked }.thenByDescending { it.tier.order })
    }
}
