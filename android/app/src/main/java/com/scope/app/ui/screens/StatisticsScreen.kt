package com.scope.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.scope.app.data.AppSettings
import com.scope.app.data.AuthUser
import com.scope.app.data.CalendarDay
import com.scope.app.data.FocusSession
import com.scope.app.data.HistoryPoint
import com.scope.app.data.ScopeAnalytics
import com.scope.app.data.Subject
import com.scope.app.data.buildExportBackupJson
import com.scope.app.service.AlarmSynthesizer
import com.scope.app.ui.theme.ScopeColors
import com.scope.app.util.ColorUtils
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StatisticsScreen(
    sessions: List<FocusSession>,
    subjects: List<Subject>,
    settings: AppSettings,
    authUser: AuthUser?,
    lastSynced: String,
    isLoadingCloud: Boolean,
    syncMessage: String,
    isWideScreen: Boolean,
    onManualAdd: (subjectId: String, taskId: String, minutes: Int, endTimeMs: Long, units: Int, difficulty: Int) -> Unit,
    onManualRevision: (endTimeMs: Long, minutes: Int, revisedIds: List<String>) -> Unit,
    onUpdateSession: (FocusSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onResetSubject: (String) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onImportJson: (String) -> Boolean,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Overview, 1 = Timeline
    var showLogModal by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<FocusSession?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showBackupModal by remember { mutableStateOf(false) }
    var showCloudModal by remember { mutableStateOf(false) }
    var showFullHistory by remember { mutableStateOf(false) }
    var deleteConfirmSessionId by remember { mutableStateOf<String?>(null) }

    // Calendar month viewing state
    val nowCal = remember { Calendar.getInstance() }
    var viewYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }
    var showMonthNav by remember { mutableStateOf(false) }
    var selectedCalDay by remember { mutableStateOf<CalendarDay?>(null) }

    // SAF launchers for local JSON export/import
    val saveJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                val json = buildExportBackupJson(subjects, sessions)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                Toast.makeText(context, "Backup saved!", Toast.LENGTH_SHORT).show()
                showBackupModal = false
            } catch (e: Exception) {
                Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val ok = onImportJson(json)
                if (!ok) {
                    Toast.makeText(context, "Invalid backup file format.", Toast.LENGTH_SHORT).show()
                } else {
                    showBackupModal = false
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to parse JSON file.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Derived analytics
    val todayStart = remember(sessions) { ScopeAnalytics.startOfDayMs() }
    val weekStart = remember(sessions) { ScopeAnalytics.startOfWeekMondayMs() }
    val todayHours = remember(sessions) { ScopeAnalytics.round1(sessions.filter { it.timestamp >= todayStart }.sumOf { it.durationMinutes } / 60.0) }
    val weekHours = remember(sessions) { ScopeAnalytics.round1(sessions.filter { it.timestamp >= weekStart }.sumOf { it.durationMinutes } / 60.0) }
    val totalHours = remember(sessions) { ScopeAnalytics.round1(sessions.sumOf { it.durationMinutes } / 60.0) }
    val retention = remember(sessions) { ScopeAnalytics.calculateRetention(sessions) }
    val activityIndex = remember(sessions, subjects, settings.topperBase) {
        ScopeAnalytics.calculateActivityIndex(sessions, subjects, settings.topperBase)
    }
    val history7d = remember(sessions) { ScopeAnalytics.calculateLast7DaysHistory(sessions) }
    val productiveHours = remember(sessions) { ScopeAnalytics.calculateProductiveHours(sessions) }
    val peakHour = remember(productiveHours) { productiveHours.maxByOrNull { it.hours }?.takeIf { it.hours > 0.0 } }
    val calendarDays = remember(viewYear, viewMonth, sessions) {
        ScopeAnalytics.calculateCalendarMonth(viewYear, viewMonth, sessions)
    }
    val streak = remember(sessions) { ScopeAnalytics.calculateCurrentStreak(sessions) }
    val easterEgg = remember(streak) { ScopeAnalytics.calculateStreakEasterEgg(streak) }
    val distribution = remember(sessions, subjects) { ScopeAnalytics.calculateDistribution(sessions, subjects) }
    val speeds = remember(sessions, subjects) { ScopeAnalytics.calculateSubjectSpeeds(sessions, subjects) }

    val monthName = remember(viewYear, viewMonth) {
        val c = Calendar.getInstance().apply { set(viewYear, viewMonth, 1) }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(c.time)
    }
    val shortMonth = remember { SimpleDateFormat("MMM", Locale.getDefault()).format(Date()).uppercase() }

    Column(modifier = Modifier.fillMaxSize().background(ScopeColors.Background)) {
        // Header + Tabs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScopeColors.Background.copy(alpha = 0.85f))
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Statistics", color = ScopeColors.Slate100, fontSize = 22.sp, fontWeight = FontWeight.Normal)
                Row {
                    IconButton(onClick = { showBackupModal = true }) {
                        Icon(Icons.Rounded.Download, "Backup & Restore", tint = ScopeColors.Slate400)
                    }
                    IconButton(onClick = { showCloudModal = true }) {
                        Icon(Icons.Rounded.Cloud, "Cloud Sync", tint = ScopeColors.Slate400)
                    }
                    IconButton(onClick = {
                        editingSession = null
                        showLogModal = true
                    }) {
                        Icon(Icons.Rounded.Add, "Log Session", tint = ScopeColors.Slate400)
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Rounded.Settings, "Settings", tint = ScopeColors.Slate400)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Overview", "Timeline").forEachIndexed { idx, title ->
                    val selected = activeTab == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = idx }
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            title,
                            color = if (selected) ScopeColors.Indigo300 else ScopeColors.Slate400,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (selected) ScopeColors.Indigo300 else Color.Transparent)
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ScopeColors.SurfaceVariant.copy(alpha = 0.5f)))
        }

        if (activeTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = if (isWideScreen) 48.dp else 116.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Activity Index Gauge Card
                item {
                    val idxColor = ColorUtils.parseHexColor(activityIndex.colorHex)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(ScopeColors.Surface)
                            .border(
                                width = 1.dp,
                                color = if (activityIndex.isTopper) ScopeColors.Yellow500.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(28.dp)
                            )
                            .padding(22.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Activity Index", color = ScopeColors.Slate200, fontSize = 18.sp)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (activityIndex.isTopper) ScopeColors.Yellow400 else ScopeColors.SurfaceVariant)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (activityIndex.isTopper) "TOPPER MODE" else "BETA",
                                            color = if (activityIndex.isTopper) Color.Black else ScopeColors.Slate400,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    "Goal: ${settings.topperBase}h",
                                    color = ScopeColors.Indigo400,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.clickable { showSettings = true }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.BottomCenter) {
                                Canvas(modifier = Modifier.size(220.dp)) {
                                    val strokePx = 28.dp.toPx()
                                    val inset = strokePx / 2f
                                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                    val topLeft = Offset(inset, size.height / 2f - arcSize.height / 2f + 36.dp.toPx())
                                    drawArc(
                                        color = ScopeColors.SurfaceVariant,
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                    )
                                    val sweep = (activityIndex.pct.coerceIn(0, 100) / 100f) * 180f
                                    if (sweep > 0f) {
                                        drawArc(
                                            color = idxColor,
                                            startAngle = 180f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 4.dp)) {
                                    Icon(Icons.Rounded.Bolt, null, tint = idxColor, modifier = Modifier.size(28.dp))
                                    Text("${activityIndex.pct}%", color = if (activityIndex.isTopper) ScopeColors.Yellow300 else Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)
                                    Text("WEEKLY WEIGHTED", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    if (activityIndex.percentageDiff != 0) {
                                        val up = activityIndex.percentageDiff > 0
                                        Row(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .clip(CircleShape)
                                                .background(ScopeColors.SurfaceVariant.copy(alpha = 0.6f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                if (up) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                                                null,
                                                tint = if (up) ScopeColors.Emerald400 else ScopeColors.Red400,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                "${kotlin.math.abs(activityIndex.percentageDiff)}%",
                                                color = if (up) ScopeColors.Emerald400 else ScopeColors.Red400,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            val msg = when {
                                activityIndex.pct < 40 -> "Let's pick up the pace!"
                                activityIndex.pct < 80 -> "Steady progress."
                                else -> "Excellent consistency!"
                            }
                            Text(
                                "${activityIndex.avgHours} hrs/day avg (x${activityIndex.efficiency} eff). $msg",
                                color = ScopeColors.Slate400,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // 2. Summary 2x2 Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            StatSummaryCard("Today", "$todayHours", "hrs", ScopeColors.Blue400, Icons.Rounded.Schedule, Modifier.weight(1f))
                            StatSummaryCard("This Week", "$weekHours", "hrs", ScopeColors.Emerald400, Icons.Rounded.TrendingUp, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            StatSummaryCard("Total Time", "$totalHours", "hrs", ScopeColors.Indigo400, Icons.Rounded.Layers, Modifier.weight(1f))
                            StatSummaryCard("Retention", retention.level, "${retention.rate}%", ScopeColors.Orange400, Icons.Rounded.Psychology, Modifier.weight(1f))
                        }
                    }
                }

                // 3. Activity History (7-day area chart)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(ScopeColors.Surface)
                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(24.dp))
                            .padding(20.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Activity History", color = ScopeColors.Slate200, fontSize = 18.sp)
                            IconButton(onClick = { showFullHistory = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.OpenInFull, "Expand history", tint = ScopeColors.Slate500, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        AreaHistoryChart(points = history7d, modifier = Modifier.fillMaxWidth().height(175.dp), showMaxLine = false)
                    }
                }

                // 4. Focus History Calendar (Heatmap)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(ScopeColors.Surface)
                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(24.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { showMonthNav = !showMonthNav }
                            )
                            .padding(20.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Focus history calendar", color = ScopeColors.Slate200, fontSize = 18.sp)
                                if (showMonthNav) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ScopeColors.SurfaceVariant)
                                                .clickable {
                                                    if (viewMonth == 0) { viewMonth = 11; viewYear-- } else viewMonth--
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = ScopeColors.Slate300, modifier = Modifier.size(18.dp))
                                        }
                                        Text(monthName, color = ScopeColors.Slate300, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ScopeColors.SurfaceVariant)
                                                .clickable {
                                                    val maxY = nowCal.get(Calendar.YEAR)
                                                    val maxM = nowCal.get(Calendar.MONTH)
                                                    if (viewYear < maxY || (viewYear == maxY && viewMonth < maxM)) {
                                                        if (viewMonth == 11) { viewMonth = 0; viewYear++ } else viewMonth++
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ScopeColors.Slate300, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ScopeColors.SurfaceVariant.copy(alpha = 0.6f))
                                        .border(1.dp, Color.White.copy(alpha = 0.06f), CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(easterEgg?.icon ?: "\uD83D\uDD25", fontSize = 15.sp)
                                    Text("$streak Day Streak", color = ScopeColors.Slate200, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                if (easterEgg != null) {
                                    Text(easterEgg.message.uppercase(), color = ScopeColors.Indigo400, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, modifier = Modifier.padding(top = 3.dp))
                                }
                            }
                        }

                        if (selectedCalDay != null) {
                            val dFmt = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(selectedCalDay!!.dateMs))
                            Text(
                                "$dFmt: ${selectedCalDay!!.minutes} mins focused",
                                color = ScopeColors.Emerald300,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        // Weekday headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { d ->
                                Text(d, color = ScopeColors.Slate600, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        // 6 weeks x 7 days
                        calendarDays.chunked(7).forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                week.forEach { day ->
                                    val (bg, fg, borderCol) = calendarDayColors(day)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg)
                                            .then(
                                                when {
                                                    day.isToday -> Modifier.border(1.5.dp, ScopeColors.Indigo500, RoundedCornerShape(10.dp))
                                                    borderCol != Color.Transparent -> Modifier.border(1.dp, borderCol, RoundedCornerShape(10.dp))
                                                    else -> Modifier
                                                }
                                            )
                                            .clickable { selectedCalDay = if (day.hasActivity) day else null },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${day.dayOfMonth}", color = fg, fontSize = 12.sp, fontWeight = if (day.minutes >= 420) FontWeight.Bold else FontWeight.Medium)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Tip: Long-press card to browse months", color = ScopeColors.Slate600, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }

                // 5. Productive Hours (24h Bar Chart)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(ScopeColors.Surface)
                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(24.dp))
                            .padding(20.dp)
                    ) {
                        Text("Productive Hours", color = ScopeColors.Slate200, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        if (peakHour != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Bolt, null, tint = ScopeColors.Emerald400, modifier = Modifier.size(13.dp))
                                Text("Peak activity at ${peakHour.label} (${peakHour.hours}h)", color = ScopeColors.Emerald400, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        } else {
                            Text("No data yet", color = ScopeColors.Slate500, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        val maxHr = max(0.5, productiveHours.maxOfOrNull { it.hours } ?: 0.5)
                        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            val barSpace = size.width / 24f
                            val barW = barSpace * 0.7f
                            productiveHours.forEachIndexed { idx, pt ->
                                val ratio = (pt.hours / maxHr).toFloat().coerceIn(0f, 1f)
                                val h = if (pt.hours > 0.0) max(8f, ratio * (size.height - 8f)) else 6f
                                val x = idx * barSpace + (barSpace - barW) / 2f
                                val y = size.height - h
                                val brush = if (pt.hours > 0.0) {
                                    Brush.verticalGradient(listOf(ScopeColors.Emerald400, Color(0xFF059669)))
                                } else {
                                    Brush.verticalGradient(listOf(ScopeColors.Slate700.copy(alpha = 0.5f), ScopeColors.SurfaceVariant.copy(alpha = 0.3f)))
                                }
                                drawRoundRect(brush = brush, topLeft = Offset(x, y), size = Size(barW, h), cornerRadius = CornerRadius(6f, 6f))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("12a", "4a", "8a", "12p", "4p", "8p", "11p").forEach { lbl ->
                                Text(lbl, color = ScopeColors.Slate500, fontSize = 10.sp)
                            }
                        }
                    }
                }

                // 6. Focus Distribution (Donut Chart)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(ScopeColors.Surface)
                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(24.dp))
                            .padding(20.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Focus Distribution", color = ScopeColors.Slate200, fontSize = 18.sp)
                            Text(shortMonth, color = ScopeColors.Slate500, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        if (distribution.isEmpty()) {
                            Text("No focus data yet.", color = ScopeColors.Slate500, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), textAlign = TextAlign.Center)
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(168.dp)) {
                                    val strokePx = 22.dp.toPx()
                                    val inset = strokePx / 2f
                                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                    val total = distribution.sumOf { it.valueMinutes }.coerceAtLeast(1)
                                    var startAngle = -90f
                                    val gap = if (distribution.size > 1) 4f else 0f
                                    distribution.forEach { slice ->
                                        val sweep = ((slice.valueMinutes.toFloat() / total) * 360f - gap).coerceAtLeast(1f)
                                        drawArc(
                                            color = ColorUtils.parseHexColor(slice.colorHex),
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokePx)
                                        )
                                        startAngle += sweep + gap
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                distribution.chunked(2).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        row.forEach { slice ->
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(ColorUtils.parseHexColor(slice.colorHex)))
                                                Text("${slice.name} (${slice.percentage}%)", color = ScopeColors.Slate400, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Average Pace
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(ScopeColors.Surface)
                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(24.dp))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Average Pace", color = ScopeColors.Slate200, fontSize = 18.sp)
                            Icon(Icons.Rounded.Bolt, null, tint = ScopeColors.Indigo400, modifier = Modifier.size(20.dp))
                        }
                        if (speeds.isEmpty()) {
                            Text("Complete focus sessions with units to calculate pace.", color = ScopeColors.Slate500, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                        } else {
                            val maxSpeed = speeds.maxOf { it.speed }
                            speeds.forEach { sub ->
                                val pct = if (maxSpeed > 0) ((sub.speed / maxSpeed) * 100.0).toFloat() else 0f
                                val isTurbo = sub.speed >= 10.0
                                val subColor = ColorUtils.parseHexColor(sub.colorHex)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isTurbo) ScopeColors.Surface else ScopeColors.Background.copy(alpha = 0.4f))
                                        .border(1.dp, if (isTurbo) ScopeColors.Cyan400.copy(alpha = 0.5f) else ScopeColors.SurfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Box(
                                                modifier = Modifier.size(38.dp).clip(CircleShape).background(subColor),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(sub.name.firstOrNull()?.uppercase() ?: "S", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Column {
                                                Text(sub.name, color = ScopeColors.Slate200, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("${sub.totalUnits} units", color = ScopeColors.Slate500, fontSize = 11.sp)
                                                    Text("•", color = ScopeColors.Slate700, fontSize = 11.sp)
                                                    if (isTurbo) {
                                                        Text("⚡ TURBO", color = ScopeColors.Cyan400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    } else {
                                                        val tag = when {
                                                            pct >= 80f -> "Fast"
                                                            pct >= 40f -> "Steady"
                                                            else -> "Slow"
                                                        }
                                                        Text(tag, color = ScopeColors.Indigo400, fontSize = 11.sp)
                                                    }
                                                }
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${sub.speed}", color = if (isTurbo) ScopeColors.Cyan100 else ScopeColors.Slate100, fontSize = 20.sp, fontWeight = FontWeight.Light)
                                            Text("UNITS/HR", color = ScopeColors.Slate600, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                            .height(3.dp)
                                            .background(Brush.horizontalGradient(listOf(Color.Transparent, subColor.copy(alpha = 0.6f))))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // TIMELINE TAB
            val grouped = remember(sessions) {
                val todayStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                val yCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }
                val yesterdayStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(yCal.time)
                val keyFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
                val dispFmt = SimpleDateFormat("EEE MMM d yyyy", Locale.US)
                sessions.sortedByDescending { it.timestamp }.groupBy { s ->
                    val k = keyFmt.format(Date(s.timestamp))
                    when (k) {
                        todayStr -> "Today"
                        yesterdayStr -> "Yesterday"
                        else -> dispFmt.format(Date(s.timestamp))
                    }
                }
            }
            val timeFmt = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = if (isWideScreen) 48.dp else 116.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (grouped.isEmpty()) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(ScopeColors.Surface).border(1.dp, ScopeColors.SurfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Schedule, null, tint = ScopeColors.Slate600, modifier = Modifier.size(30.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No activity yet.", color = ScopeColors.Slate500, fontWeight = FontWeight.Medium)
                        }
                    }
                } else {
                    grouped.forEach { (dateLabel, list) ->
                        stickyHeader {
                            Box(modifier = Modifier.fillMaxWidth().background(ScopeColors.Background.copy(alpha = 0.9f)).padding(vertical = 6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ScopeColors.SurfaceVariant)
                                        .border(1.dp, ScopeColors.Slate700, CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(dateLabel, color = ScopeColors.Slate300, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        items(list, key = { it.id }) { session ->
                            val sub = subjects.firstOrNull { it.id == session.subjectId }
                            val task = sub?.tasks?.firstOrNull { it.id == session.taskId }
                            val startStr = timeFmt.format(Date(session.timestamp))
                            val endMs = session.endTime ?: (session.timestamp + session.durationMinutes * 60_000L)
                            val endStr = timeFmt.format(Date(endMs))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(ScopeColors.Surface.copy(alpha = 0.7f))
                                    .border(1.dp, ScopeColors.SurfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(ScopeColors.SurfaceVariant.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (session.isRevisionSession) {
                                            Icon(Icons.Rounded.ShowChart, null, tint = ScopeColors.Amber500, modifier = Modifier.size(20.dp))
                                        } else {
                                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(ColorUtils.parseHexColor(sub?.color, ScopeColors.Slate300)))
                                        }
                                    }
                                    Column {
                                        Text(if (session.isRevisionSession) "Revision Session" else sub?.name ?: "Unknown Subject", color = ScopeColors.Slate200, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                        Text(if (session.isRevisionSession) "Review" else task?.name ?: "Task deleted", color = ScopeColors.Slate500, fontSize = 12.sp)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 3.dp)) {
                                            Icon(Icons.Rounded.Schedule, null, tint = ScopeColors.Slate500, modifier = Modifier.size(12.dp))
                                            Text("$startStr - $endStr", color = ScopeColors.Slate500, fontSize = 10.sp)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("+${session.durationMinutes}m", color = ScopeColors.Emerald400, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    if (session.unitsCompleted > 0) {
                                        Text("${session.unitsCompleted} units", color = ScopeColors.Slate400, fontSize = 10.sp)
                                    }
                                    Row {
                                        IconButton(onClick = { editingSession = session; showLogModal = true }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.Edit, "Edit", tint = ScopeColors.Slate500, modifier = Modifier.size(15.dp))
                                        }
                                        IconButton(onClick = { deleteConfirmSessionId = session.id }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ScopeColors.Slate500, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete Session Confirm
    deleteConfirmSessionId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteConfirmSessionId = null },
            containerColor = ScopeColors.Surface,
            title = { Text("Delete Session?", color = Color.White) },
            text = { Text("This will revert the progress recorded on the associated task.", color = ScopeColors.Slate400) },
            confirmButton = {
                TextButton(onClick = { onDeleteSession(id); deleteConfirmSessionId = null }) {
                    Text("Delete", color = ScopeColors.Red400, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmSessionId = null }) { Text("Cancel", color = ScopeColors.Slate400) }
            }
        )
    }

    // Full History Modal
    if (showFullHistory) {
        val fullPoints = remember(sessions) { ScopeAnalytics.calculateFullHistory(sessions) }
        Dialog(onDismissRequest = { showFullHistory = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ScopeColors.Surface)
                    .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Full Activity History", color = Color.White, fontSize = 19.sp)
                    IconButton(onClick = { showFullHistory = false }) { Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate500) }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (fullPoints.isEmpty()) {
                    Text("No history yet.", color = ScopeColors.Slate500, modifier = Modifier.padding(vertical = 40.dp).fillMaxWidth(), textAlign = TextAlign.Center)
                } else {
                    val widthDp = max(300, fullPoints.size * 52).dp
                    Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        AreaHistoryChart(points = fullPoints, modifier = Modifier.width(widthDp).height(220.dp), showMaxLine = true)
                    }
                }
            }
        }
    }

    // Log / Edit Session Modal
    if (showLogModal) {
        LogSessionDialog(
            editingSession = editingSession,
            subjects = subjects,
            sessions = sessions,
            onDismiss = { showLogModal = false },
            onSaveFocus = { subId, taskId, mins, endMs, units, diff ->
                val ed = editingSession
                if (ed != null) {
                    onUpdateSession(ed.copy(subjectId = subId, taskId = taskId, durationMinutes = mins, unitsCompleted = units, difficulty = diff, endTime = endMs, timestamp = endMs - mins * 60_000L))
                } else {
                    onManualAdd(subId, taskId, mins, endMs, units, diff)
                }
                showLogModal = false
            },
            onSaveRevision = { endMs, mins, revIds ->
                val ed = editingSession
                if (ed != null) {
                    onUpdateSession(ed.copy(durationMinutes = mins, endTime = endMs, timestamp = endMs - mins * 60_000L))
                } else {
                    onManualRevision(endMs, mins, revIds)
                }
                showLogModal = false
            }
        )
    }

    // Settings Modal
    if (showSettings) {
        var resetSubId by remember { mutableStateOf("") }
        var resetDropdown by remember { mutableStateOf(false) }
        var confirmReset by remember { mutableStateOf(false) }
        Dialog(onDismissRequest = { showSettings = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ScopeColors.Surface)
                    .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(28.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Settings", color = Color.White, fontSize = 20.sp)
                    IconButton(onClick = { showSettings = false }, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate500) }
                }

                // Activity Index Goal Slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ACTIVITY INDEX GOAL", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Slider(
                            value = settings.topperBase.toFloat(),
                            onValueChange = { raw ->
                                val stepped = (raw * 2f).roundToInt() / 2.0
                                onUpdateSettings { s -> s.copy(topperBase = stepped.coerceIn(1.0, 12.0)) }
                            },
                            valueRange = 1f..12f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = ScopeColors.Indigo500, activeTrackColor = ScopeColors.Indigo500)
                        )
                        Text("${settings.topperBase}h", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp), textAlign = TextAlign.End)
                    }
                    Text("Daily goal for 100% activity score.", color = ScopeColors.Slate500, fontSize = 11.sp)
                }

                // Timer Sound
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TIMER SOUND", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    listOf("Bell", "Chime", "Digital", "Alarm").chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { sound ->
                                val selected = settings.timerSound == sound
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) ScopeColors.Indigo600 else ScopeColors.Background)
                                        .border(1.dp, if (selected) ScopeColors.Indigo500 else ScopeColors.SurfaceVariant, RoundedCornerShape(10.dp))
                                        .clickable {
                                            onUpdateSettings { s -> s.copy(timerSound = sound) }
                                            AlarmSynthesizer.playOnce(sound)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(sound.uppercase(), color = if (selected) Color.White else ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Reset Subject Progress
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("RESET SUBJECT PROGRESS", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ScopeColors.Background)
                            .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Reset all task counters to 0 (e.g., 16/16 → 0/16). Sessions & history are preserved.", color = ScopeColors.Slate400, fontSize = 11.sp, lineHeight = 16.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ScopeColors.Surface)
                                        .border(1.dp, ScopeColors.Slate700, RoundedCornerShape(10.dp))
                                        .clickable { resetDropdown = true }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(subjects.firstOrNull { it.id == resetSubId }?.name ?: "Select subject...", color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ScopeColors.Slate500, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = resetDropdown, onDismissRequest = { resetDropdown = false }, modifier = Modifier.background(ScopeColors.Surface)) {
                                    subjects.forEach { s ->
                                        DropdownMenuItem(text = { Text(s.name, color = Color.White) }, onClick = { resetSubId = s.id; resetDropdown = false })
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ScopeColors.Red500.copy(alpha = if (resetSubId.isNotEmpty()) 0.14f else 0.05f))
                                    .border(1.dp, ScopeColors.Red500.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .clickable(enabled = resetSubId.isNotEmpty()) { confirmReset = true }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("Reset", color = ScopeColors.Red400.copy(alpha = if (resetSubId.isNotEmpty()) 1f else 0.4f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                // Auto Sync Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ScopeColors.Background)
                        .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-sync on startup", color = ScopeColors.Slate300, fontSize = 13.sp)
                    Switch(
                        checked = settings.autoSync,
                        onCheckedChange = { checked -> onUpdateSettings { s -> s.copy(autoSync = checked) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ScopeColors.Emerald500)
                    )
                }
            }
        }
        if (confirmReset && resetSubId.isNotEmpty()) {
            val sName = subjects.firstOrNull { it.id == resetSubId }?.name ?: ""
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                containerColor = ScopeColors.Surface,
                title = { Text("Reset \"$sName\"?", color = Color.White) },
                text = { Text("This sets completed units to 0 for all tasks in this subject. Timeline & stats are kept.", color = ScopeColors.Slate400) },
                confirmButton = {
                    TextButton(onClick = { onResetSubject(resetSubId); resetSubId = ""; confirmReset = false }) {
                        Text("Reset", color = ScopeColors.Red400, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel", color = ScopeColors.Slate400) } }
            )
        }
    }

    // Backup & Restore Modal
    if (showBackupModal) {
        val dateSlug = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        Dialog(onDismissRequest = { showBackupModal = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ScopeColors.Surface)
                    .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(28.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Backup & Restore", color = Color.White, fontSize = 20.sp)
                    IconButton(onClick = { showBackupModal = false }, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate500) }
                }
                BackupActionRow("Share Backup File", "Send via Email, Drive, etc.", Icons.Rounded.Share, ScopeColors.Indigo400) {
                    try {
                        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
                        val file = File(dir, "scope-backup-$dateSlug.json")
                        file.writeText(buildExportBackupJson(subjects, sessions))
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Scope Backup")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Scope Backup"))
                    } catch (e: Exception) {
                        Toast.makeText(context, "Share failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
                BackupActionRow("Copy to Clipboard", "Paste into Notes or another app.", Icons.Rounded.ContentCopy, ScopeColors.Emerald400) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Scope Backup", buildExportBackupJson(subjects, sessions)))
                    Toast.makeText(context, "Backup data copied to clipboard!", Toast.LENGTH_SHORT).show()
                    showBackupModal = false
                }
                BackupActionRow("Save JSON", "Save file to device storage.", Icons.Rounded.Download, ScopeColors.Blue400) {
                    saveJsonLauncher.launch("scope-backup-$dateSlug.json")
                }
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                    Text("OR RESTORE", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                BackupActionRow("Import Backup", "Select .json file to restore.", Icons.Rounded.Upload, ScopeColors.Orange400) {
                    openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            }
        }
    }

    // Cloud Sync Modal
    if (showCloudModal) {
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCloudModal = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ScopeColors.SurfaceModal)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Cloud Sync", color = ScopeColors.Slate100, fontSize = 22.sp)
                    IconButton(onClick = { showCloudModal = false }, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate400) }
                }

                if (authUser != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ScopeColors.Indigo500.copy(alpha = 0.12f))
                            .border(1.dp, ScopeColors.Indigo500.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(ScopeColors.Indigo500), contentAlignment = Alignment.Center) {
                            Text(authUser.email.firstOrNull()?.uppercase() ?: "U", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Currently signed in as", color = ScopeColors.Indigo200, fontSize = 12.sp)
                            Text(authUser.email, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("LAST SYNCHRONIZATION", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(lastSynced, color = ScopeColors.Slate300, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(ScopeColors.Indigo600)
                                .clickable(enabled = !isLoadingCloud) { onBackup() }
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isLoadingCloud) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(26.dp))
                            Text("Backup", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(ScopeColors.SurfaceVariant)
                                .border(1.dp, ScopeColors.Slate700, RoundedCornerShape(20.dp))
                                .clickable(enabled = !isLoadingCloud) { onRestore() }
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = ScopeColors.Slate300, modifier = Modifier.size(26.dp))
                            Text("Restore", color = ScopeColors.Slate200, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }
                    }

                    if (syncMessage.isNotBlank()) {
                        val isErr = syncMessage.contains("Error", true) || syncMessage.contains("fail", true)
                        Text(syncMessage, color = if (isErr) ScopeColors.Red400 else ScopeColors.Emerald400, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }

                    TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = ScopeColors.Slate400, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out", color = ScopeColors.Slate400)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(58.dp).clip(CircleShape).background(ScopeColors.SurfaceVariant).border(1.dp, ScopeColors.Slate700, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Cloud, null, tint = ScopeColors.Indigo400, modifier = Modifier.size(28.dp))
                        }
                        Text("Sign in to sync your progress across devices.", color = ScopeColors.Slate400, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email", color = ScopeColors.Slate500) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = ScopeColors.SurfaceVariant.copy(alpha = 0.5f), unfocusedContainerColor = ScopeColors.SurfaceVariant.copy(alpha = 0.5f), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password", color = ScopeColors.Slate500) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = ScopeColors.SurfaceVariant.copy(alpha = 0.5f), unfocusedContainerColor = ScopeColors.SurfaceVariant.copy(alpha = 0.5f), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    if (syncMessage.isNotBlank()) {
                        val isErr = syncMessage.contains("Error", true) || syncMessage.contains("fail", true)
                        Text(syncMessage, color = if (isErr) ScopeColors.Red300 else ScopeColors.Emerald400, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    Button(
                        onClick = { onSignIn(email, password) },
                        enabled = !isLoadingCloud,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (isLoadingCloud) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Sign In", fontWeight = FontWeight.Medium)
                    }
                    TextButton(onClick = { onSignUp(email, password, "Scholar") }, enabled = !isLoadingCloud, modifier = Modifier.fillMaxWidth()) {
                        Text("Create Account", color = ScopeColors.Indigo300)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryCard(
    title: String,
    value: String,
    unit: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(ScopeColors.Surface)
            .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = ScopeColors.Slate400, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)).border(1.dp, accent.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = ScopeColors.Slate50, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Text(unit, color = ScopeColors.Slate500, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
        }
    }
}

@Composable
private fun AreaHistoryChart(points: List<HistoryPoint>, modifier: Modifier = Modifier, showMaxLine: Boolean) {
    Column(modifier = modifier) {
        val maxVal = max(1.0, points.maxOfOrNull { it.hours } ?: 1.0)
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (points.isEmpty()) return@Canvas
            val padTop = 14f
            val padBottom = 8f
            val chartH = size.height - padTop - padBottom

            // Grid lines
            for (i in 0..3) {
                val y = padTop + (chartH * i / 3f)
                drawLine(ScopeColors.SurfaceVariant, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            }

            val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width
            val coords = points.mapIndexed { idx, p ->
                Offset(idx * stepX, padTop + chartH * (1f - (p.hours / maxVal).toFloat().coerceIn(0f, 1f)))
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, size.height)
                lineTo(coords.first().x, size.height)
                close()
            }

            drawPath(fillPath, brush = Brush.verticalGradient(listOf(ScopeColors.Indigo400.copy(alpha = 0.25f), Color.Transparent)))
            drawPath(linePath, color = ScopeColors.Indigo400, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

            if (showMaxLine) {
                val peak = points.maxOfOrNull { it.hours } ?: 0.0
                if (peak > 0.0) {
                    val y = padTop + chartH * (1f - (peak / maxVal).toFloat())
                    drawLine(ScopeColors.Yellow500, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEach { p ->
                Text(p.label, color = ScopeColors.Slate500, fontSize = 10.sp)
            }
        }
    }
}

private fun calendarDayColors(day: CalendarDay): Triple<Color, Color, Color> {
    if (!day.hasActivity) {
        return if (day.isCurrentMonth) Triple(ScopeColors.SurfaceVariant.copy(alpha = 0.3f), ScopeColors.Slate400, Color.Transparent)
        else Triple(Color.Transparent, ScopeColors.Slate700, Color.Transparent)
    }
    return when {
        day.minutes >= 420 -> Triple(ScopeColors.Emerald400, Color(0xFF022C22), ScopeColors.Emerald300)
        day.minutes >= 300 -> Triple(ScopeColors.Emerald500.copy(alpha = 0.8f), Color(0xFFD1FAE5), ScopeColors.Emerald400.copy(alpha = 0.8f))
        day.minutes >= 180 -> Triple(ScopeColors.Emerald500.copy(alpha = 0.6f), Color(0xFFD1FAE5), ScopeColors.Emerald400.copy(alpha = 0.6f))
        day.minutes >= 120 -> Triple(ScopeColors.Emerald500.copy(alpha = 0.4f), Color(0xFFA7F3D0), ScopeColors.Emerald400.copy(alpha = 0.5f))
        day.minutes >= 60 -> Triple(Color(0xFF059669).copy(alpha = 0.4f), ScopeColors.Emerald300, ScopeColors.Emerald500.copy(alpha = 0.4f))
        day.minutes >= 30 -> Triple(Color(0xFF065F46).copy(alpha = 0.5f), ScopeColors.Emerald400, Color(0xFF047857).copy(alpha = 0.5f))
        else -> Triple(Color(0xFF022C22).copy(alpha = 0.65f), ScopeColors.Emerald500, Color(0xFF064E3B).copy(alpha = 0.6f))
    }
}

@Composable
private fun BackupActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ScopeColors.Background)
            .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(ScopeColors.Surface).border(1.dp, ScopeColors.SurfaceVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(title, color = ScopeColors.Slate200, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = ScopeColors.Slate500, fontSize = 11.sp)
        }
    }
}

@Composable
private fun LogSessionDialog(
    editingSession: FocusSession?,
    subjects: List<Subject>,
    sessions: List<FocusSession>,
    onDismiss: () -> Unit,
    onSaveFocus: (subId: String, taskId: String, mins: Int, endMs: Long, units: Int, diff: Int) -> Unit,
    onSaveRevision: (endMs: Long, mins: Int, revIds: List<String>) -> Unit
) {
    val context = LocalContext.current
    val initialCal = remember(editingSession) {
        Calendar.getInstance().apply {
            if (editingSession != null) {
                timeInMillis = editingSession.endTime ?: (editingSession.timestamp + editingSession.durationMinutes * 60_000L)
            }
        }
    }
    var isRevision by remember(editingSession) { mutableStateOf(editingSession?.isRevisionSession ?: false) }
    var dateTimeMs by remember(editingSession) { mutableStateOf(initialCal.timeInMillis) }
    var durationStr by remember(editingSession) { mutableStateOf((editingSession?.durationMinutes ?: 30).toString()) }
    var subId by remember(editingSession) { mutableStateOf(editingSession?.subjectId ?: "") }
    var taskId by remember(editingSession) { mutableStateOf(editingSession?.taskId ?: "") }
    var unitsStr by remember(editingSession) { mutableStateOf((editingSession?.unitsCompleted ?: 0).toString()) }
    var difficulty by remember(editingSession) { mutableIntStateOf(editingSession?.difficulty ?: 3) }
    var revisedIds by remember { mutableStateOf(setOf<String>()) }
    var subDropdown by remember { mutableStateOf(false) }
    var taskDropdown by remember { mutableStateOf(false) }

    val selectedSubject = subjects.firstOrNull { it.id == subId }
    val selectedTask = selectedSubject?.tasks?.firstOrNull { it.id == taskId }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

    val checklist = remember(sessions, dateTimeMs, isRevision) {
        if (!isRevision) emptyList()
        else {
            val start = ScopeAnalytics.startOfDayMs(dateTimeMs)
            sessions.filter { it.timestamp in start until (start + 86_400_000L) && !it.isRevisionSession }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(ScopeColors.Surface)
                .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(28.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(if (editingSession != null) "Edit Session" else "Log Session", color = Color.White, fontSize = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

            // Mode Toggle
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ScopeColors.Background).padding(4.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!isRevision) ScopeColors.SurfaceVariant else Color.Transparent)
                        .clickable(enabled = editingSession == null || !editingSession.isRevisionSession) { isRevision = false }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("FOCUS", color = if (!isRevision) Color.White else ScopeColors.Slate500, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isRevision) ScopeColors.Amber700.copy(alpha = 0.35f) else Color.Transparent)
                        .clickable(enabled = editingSession == null || editingSession.isRevisionSession) { isRevision = true }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("REVISION", color = if (isRevision) ScopeColors.Amber400 else ScopeColors.Slate500, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Date & Time Pickers
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ScopeColors.Background)
                        .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(14.dp))
                        .clickable {
                            val c = Calendar.getInstance().apply { timeInMillis = dateTimeMs }
                            DatePickerDialog(context, { _, y, m, d ->
                                c.set(y, m, d)
                                dateTimeMs = c.timeInMillis
                            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                        }
                        .padding(12.dp)
                ) {
                    Text("DATE", color = ScopeColors.Slate500, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(dateFmt.format(Date(dateTimeMs)), color = Color.White, fontSize = 13.sp)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ScopeColors.Background)
                        .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(14.dp))
                        .clickable {
                            val c = Calendar.getInstance().apply { timeInMillis = dateTimeMs }
                            TimePickerDialog(context, { _, h, min ->
                                c.set(Calendar.HOUR_OF_DAY, h)
                                c.set(Calendar.MINUTE, min)
                                dateTimeMs = c.timeInMillis
                            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
                        }
                        .padding(12.dp)
                ) {
                    Text("END TIME", color = ScopeColors.Slate500, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(timeFmt.format(Date(dateTimeMs)), color = Color.White, fontSize = 13.sp)
                }
            }

            OutlinedTextField(
                value = durationStr,
                onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                label = { Text("DURATION (MIN)", color = ScopeColors.Slate500, fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = ScopeColors.Background, unfocusedContainerColor = ScopeColors.Background, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )

            if (!isRevision) {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ScopeColors.Background)
                            .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(14.dp))
                            .clickable { subDropdown = true }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("SUBJECT", color = ScopeColors.Slate500, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(selectedSubject?.name ?: "Select Subject", color = Color.White, fontSize = 13.sp)
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ScopeColors.Slate500)
                    }
                    DropdownMenu(expanded = subDropdown, onDismissRequest = { subDropdown = false }, modifier = Modifier.background(ScopeColors.Surface)) {
                        subjects.forEach { s ->
                            DropdownMenuItem(text = { Text(s.name, color = Color.White) }, onClick = { subId = s.id; taskId = ""; subDropdown = false })
                        }
                    }
                }

                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ScopeColors.Background)
                            .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(14.dp))
                            .clickable(enabled = selectedSubject != null) { taskDropdown = true }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("TASK", color = ScopeColors.Slate500, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(selectedTask?.name ?: "Select Task", color = if (selectedSubject != null) Color.White else ScopeColors.Slate600, fontSize = 13.sp)
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ScopeColors.Slate500)
                    }
                    DropdownMenu(expanded = taskDropdown, onDismissRequest = { taskDropdown = false }, modifier = Modifier.background(ScopeColors.Surface)) {
                        selectedSubject?.tasks?.forEach { t ->
                            DropdownMenuItem(text = { Text(t.name, color = Color.White) }, onClick = { taskId = t.id; taskDropdown = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = unitsStr,
                    onValueChange = { unitsStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("UNITS (${selectedTask?.unitType?.label ?: "Units"})", color = ScopeColors.Slate500, fontSize = 10.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = ScopeColors.Background, unfocusedContainerColor = ScopeColors.Background, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ScopeColors.Background).border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(14.dp)).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("DIFFICULTY (1-5)", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        (1..5).forEach { star ->
                            Icon(Icons.Rounded.Star, null, tint = if (star <= difficulty) ScopeColors.Yellow400 else ScopeColors.Slate700, modifier = Modifier.size(28.dp).clickable { difficulty = star })
                        }
                    }
                }
            } else {
                Text("REVISED SESSIONS (${checklist.size})", color = ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (editingSession != null) {
                    Text("Editing checklist not supported. You can only update time/duration.", color = ScopeColors.Slate500, fontSize = 12.sp)
                } else if (checklist.isEmpty()) {
                    Text("No sessions found on ${dateFmt.format(Date(dateTimeMs))}", color = ScopeColors.Slate500, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
                } else {
                    Column(modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        checklist.forEach { s ->
                            val sub = subjects.firstOrNull { it.id == s.subjectId }
                            val task = sub?.tasks?.firstOrNull { it.id == s.taskId }
                            val checked = revisedIds.contains(s.id) || s.hasBeenRevised
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (revisedIds.contains(s.id)) ScopeColors.Amber700.copy(alpha = 0.25f) else ScopeColors.Background)
                                    .border(1.dp, if (revisedIds.contains(s.id)) ScopeColors.Amber500.copy(alpha = 0.5f) else ScopeColors.SurfaceVariant, RoundedCornerShape(12.dp))
                                    .clickable(enabled = !s.hasBeenRevised) {
                                        revisedIds = if (revisedIds.contains(s.id)) revisedIds - s.id else revisedIds + s.id
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(if (revisedIds.contains(s.id)) ScopeColors.Amber500 else Color.Transparent).border(1.5.dp, if (checked) ScopeColors.Amber500 else ScopeColors.Slate600, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                                Column {
                                    Text(task?.name ?: "Unknown", color = ScopeColors.Slate300, fontSize = 13.sp)
                                    Text("${sub?.name ?: ""} • ${s.durationMinutes}m${if (s.hasBeenRevised) " (Revised)" else ""}", color = ScopeColors.Slate500, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = ScopeColors.Slate400) }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val mins = durationStr.toIntOrNull()?.coerceAtLeast(1) ?: 30
                        if (isRevision) {
                            onSaveRevision(dateTimeMs, mins, revisedIds.toList())
                        } else if (subId.isNotEmpty() && taskId.isNotEmpty()) {
                            onSaveFocus(subId, taskId, mins, dateTimeMs, unitsStr.toIntOrNull() ?: 0, difficulty)
                        }
                    },
                    enabled = isRevision || (subId.isNotEmpty() && taskId.isNotEmpty()),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600)
                ) {
                    Text("Save", color = Color.White)
                }
            }
        }
    }
}
