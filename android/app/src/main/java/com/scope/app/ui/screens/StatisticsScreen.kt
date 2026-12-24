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
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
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
import androidx.compose.material.icons.rounded.Star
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
import com.scope.app.ui.components.liquidGlass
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
    var activeTab by remember { mutableStateOf(0) }
    var showLogModal by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<FocusSession?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showBackupModal by remember { mutableStateOf(false) }
    var showCloudModal by remember { mutableStateOf(false) }
    var showFullHistory by remember { mutableStateOf(false) }
    var deleteConfirmSessionId by remember { mutableStateOf<String?>(null) }

    val nowCal = remember { Calendar.getInstance() }
    var viewYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }
    var showMonthNav by remember { mutableStateOf(false) }
    var selectedCalDay by remember { mutableStateOf<CalendarDay?>(null) }

    val saveJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(buildExportBackupJson(subjects, sessions).toByteArray(Charsets.UTF_8)) }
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
                if (onImportJson(json)) showBackupModal = false
                else Toast.makeText(context, "Invalid backup file format.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to parse JSON file.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val todayStart = remember(sessions) { ScopeAnalytics.startOfDayMs() }
    val weekStart = remember(sessions) { ScopeAnalytics.startOfWeekMondayMs() }
    val todayHours = remember(sessions) { ScopeAnalytics.round1(sessions.filter { it.timestamp >= todayStart }.sumOf { it.durationMinutes } / 60.0) }
    val weekHours = remember(sessions) { ScopeAnalytics.round1(sessions.filter { it.timestamp >= weekStart }.sumOf { it.durationMinutes } / 60.0) }
    val totalHours = remember(sessions) { ScopeAnalytics.round1(sessions.sumOf { it.durationMinutes } / 60.0) }
    val retention = remember(sessions) { ScopeAnalytics.calculateRetention(sessions) }
    val activityIndex = remember(sessions, subjects, settings.topperBase) { ScopeAnalytics.calculateActivityIndex(sessions, subjects, settings.topperBase) }
    val history7d = remember(sessions) { ScopeAnalytics.calculateLast7DaysHistory(sessions) }
    val productiveHours = remember(sessions) { ScopeAnalytics.calculateProductiveHours(sessions) }
    val peakHour = remember(productiveHours) { productiveHours.maxByOrNull { it.hours }?.takeIf { it.hours > 0.0 } }
    val calendarDays = remember(viewYear, viewMonth, sessions) { ScopeAnalytics.calculateCalendarMonth(viewYear, viewMonth, sessions) }
    val streak = remember(sessions) { ScopeAnalytics.calculateCurrentStreak(sessions) }
    val easterEgg = remember(streak) { ScopeAnalytics.calculateStreakEasterEgg(streak) }
    val distribution = remember(sessions, subjects) { ScopeAnalytics.calculateDistribution(sessions, subjects) }
    val speeds = remember(sessions, subjects) { ScopeAnalytics.calculateSubjectSpeeds(sessions, subjects) }

    val monthName = remember(viewYear, viewMonth) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Calendar.getInstance().apply { set(viewYear, viewMonth, 1) }.time)
    }
    val shortMonth = remember { SimpleDateFormat("MMM", Locale.getDefault()).format(Date()).uppercase() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Glass Header + Floating Segmented Tab Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Statistics", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 4.dp))
                Row(
                    modifier = Modifier
                        .liquidGlass(cornerRadius = 22.dp, bevel = 14.dp, tintColor = ScopeColors.GlassMaterialBg, elevation = 10.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showBackupModal = true }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Download, "Backup & Restore", tint = ScopeColors.Slate200, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showCloudModal = true }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Cloud, "Cloud Sync", tint = ScopeColors.Slate200, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { editingSession = null; showLogModal = true }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Add, "Log Session", tint = ScopeColors.Slate200, modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = { showSettings = true }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Settings, "Settings", tint = ScopeColors.Slate200, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Glass Pill Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 22.dp, bevel = 14.dp, tintColor = ScopeColors.GlassMaterialBgSubtle, elevation = 8.dp)
                    .padding(4.dp)
            ) {
                listOf("Overview", "Timeline").forEachIndexed { idx, title ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (selected) Modifier.liquidGlass(cornerRadius = 18.dp, bevel = 12.dp, tintColor = Color.White.copy(alpha = 0.16f), accentColor = ScopeColors.Indigo400, elevation = 4.dp)
                                else Modifier.clip(RoundedCornerShape(18.dp))
                            )
                            .clickable { activeTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(title, color = if (selected) Color.White else ScopeColors.Slate400, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (activeTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (isWideScreen) 48.dp else 132.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Activity Index Glass Gauge Card (chromatic!)
                item {
                    val idxColor = ColorUtils.parseHexColor(activityIndex.colorHex)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                cornerRadius = 30.dp,
                                bevel = 22.dp,
                                tintColor = if (activityIndex.isTopper) ScopeColors.Yellow500.copy(alpha = 0.14f) else ScopeColors.GlassMaterialBg,
                                accentColor = idxColor,
                                chromatic = true,
                                elevation = 18.dp
                            )
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Activity Index", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (activityIndex.isTopper) ScopeColors.Yellow400 else Color.White.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(if (activityIndex.isTopper) "TOPPER MODE" else "BETA", color = if (activityIndex.isTopper) Color.Black else ScopeColors.Slate200, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("Goal: ${settings.topperBase}h", color = ScopeColors.Indigo200, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { showSettings = true })
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.BottomCenter) {
                            Canvas(modifier = Modifier.size(220.dp)) {
                                val strokePx = 28.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                val topLeft = Offset(inset, size.height / 2f - arcSize.height / 2f + 36.dp.toPx())
                                drawArc(color = Color.White.copy(alpha = 0.08f), startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width = strokePx, cap = StrokeCap.Butt))
                                val sweep = (activityIndex.pct.coerceIn(0, 100) / 100f) * 180f
                                if (sweep > 0f) {
                                    drawArc(color = idxColor.copy(alpha = 0.28f), startAngle = 180f, sweepAngle = sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width = strokePx + 6f, cap = StrokeCap.Butt))
                                    drawArc(color = idxColor, startAngle = 180f, sweepAngle = sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width = strokePx, cap = StrokeCap.Butt))
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 4.dp)) {
                                Icon(Icons.Rounded.Bolt, null, tint = idxColor, modifier = Modifier.size(28.dp))
                                Text("${activityIndex.pct}%", color = if (activityIndex.isTopper) ScopeColors.Yellow300 else Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)
                                Text("WEEKLY WEIGHTED", color = ScopeColors.Slate300.copy(alpha = 0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                if (activityIndex.percentageDiff != 0) {
                                    val up = activityIndex.percentageDiff > 0
                                    Row(
                                        modifier = Modifier.padding(top = 4.dp).liquidGlass(cornerRadius = 10.dp, bevel = 8.dp, tintColor = Color.Black.copy(alpha = 0.25f), elevation = 0.dp).padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(if (up) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown, null, tint = if (up) ScopeColors.Emerald300 else ScopeColors.Red300, modifier = Modifier.size(12.dp))
                                        Text("${kotlin.math.abs(activityIndex.percentageDiff)}%", color = if (up) ScopeColors.Emerald300 else ScopeColors.Red300, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                        Text("${activityIndex.avgHours} hrs/day avg (x${activityIndex.efficiency} eff). $msg", color = ScopeColors.Slate300, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }

                // 2. Summary 2x2 Glass Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            StatSummaryCard("Today", "$todayHours", "hrs", ScopeColors.Blue400, Icons.Rounded.Schedule, Modifier.weight(1f))
                            StatSummaryCard("This Week", "$weekHours", "hrs", ScopeColors.Emerald400, Icons.AutoMirrored.Rounded.TrendingUp, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            StatSummaryCard("Total Time", "$totalHours", "hrs", ScopeColors.Indigo300, Icons.Rounded.Layers, Modifier.weight(1f))
                            StatSummaryCard("Retention", retention.level, "${retention.rate}%", ScopeColors.Orange400, Icons.Rounded.Psychology, Modifier.weight(1f))
                        }
                    }
                }

                // 3. Activity History Glass Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 26.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = ScopeColors.Indigo400, elevation = 14.dp)
                            .padding(20.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Activity History", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            IconButton(onClick = { showFullHistory = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.OpenInFull, "Expand history", tint = ScopeColors.Slate300, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        AreaHistoryChart(points = history7d, modifier = Modifier.fillMaxWidth().height(175.dp), showMaxLine = false)
                    }
                }

                // 4. Focus History Calendar Glass Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 26.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = ScopeColors.Emerald500, elevation = 14.dp)
                            .combinedClickable(onClick = {}, onLongClick = { showMonthNav = !showMonthNav })
                            .padding(20.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Focus history calendar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                                if (showMonthNav) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier.size(28.dp).liquidGlass(cornerRadius = 9.dp, bevel = 8.dp, tintColor = Color.White.copy(alpha = 0.1f), elevation = 2.dp)
                                                .clickable { if (viewMonth == 0) { viewMonth = 11; viewYear-- } else viewMonth-- },
                                            contentAlignment = Alignment.Center
                                        ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                                        Text(monthName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Box(
                                            modifier = Modifier.size(28.dp).liquidGlass(cornerRadius = 9.dp, bevel = 8.dp, tintColor = Color.White.copy(alpha = 0.1f), elevation = 2.dp)
                                                .clickable {
                                                    val maxY = nowCal.get(Calendar.YEAR)
                                                    val maxM = nowCal.get(Calendar.MONTH)
                                                    if (viewYear < maxY || (viewYear == maxY && viewMonth < maxM)) {
                                                        if (viewMonth == 11) { viewMonth = 0; viewYear++ } else viewMonth++
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Row(
                                    modifier = Modifier
                                        .liquidGlass(cornerRadius = 18.dp, bevel = 12.dp, tintColor = Color.White.copy(alpha = 0.10f), elevation = 4.dp)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(easterEgg?.icon ?: "\uD83D\uDD25", fontSize = 15.sp)
                                    Text("$streak Day Streak", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                if (easterEgg != null) {
                                    Text(easterEgg.message.uppercase(), color = ScopeColors.Indigo200, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, modifier = Modifier.padding(top = 3.dp))
                                }
                            }
                        }

                        if (selectedCalDay != null) {
                            val dFmt = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(selectedCalDay!!.dateMs))
                            Text("$dFmt: ${selectedCalDay!!.minutes} mins focused", color = ScopeColors.Emerald300, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { d ->
                                Text(d, color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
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
                                                    day.isToday -> Modifier.border(1.5.dp, Color.White, RoundedCornerShape(10.dp))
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
                        Text("Tip: Long-press card to browse months", color = ScopeColors.Slate400.copy(alpha = 0.7f), fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }

                // 5. Productive Hours Glass Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 26.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = ScopeColors.Emerald400, elevation = 14.dp)
                            .padding(20.dp)
                    ) {
                        Text("Productive Hours", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(4.dp))
                        if (peakHour != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Bolt, null, tint = ScopeColors.Emerald300, modifier = Modifier.size(13.dp))
                                Text("Peak activity at ${peakHour.label} (${peakHour.hours}h)", color = ScopeColors.Emerald300, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        } else {
                            Text("No data yet", color = ScopeColors.Slate400, fontSize = 12.sp)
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
                                val brush = if (pt.hours > 0.0) Brush.verticalGradient(listOf(ScopeColors.Emerald300, Color(0xFF059669)))
                                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f)))
                                drawRoundRect(brush = brush, topLeft = Offset(x, y), size = Size(barW, h), cornerRadius = CornerRadius(6f, 6f))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("12a", "4a", "8a", "12p", "4p", "8p", "11p").forEach { lbl ->
                                Text(lbl, color = ScopeColors.Slate400, fontSize = 10.sp)
                            }
                        }
                    }
                }

                // 6. Focus Distribution Glass Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 26.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBg, elevation = 14.dp)
                            .padding(20.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Focus Distribution", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            Text(shortMonth, color = ScopeColors.Slate300, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        if (distribution.isEmpty()) {
                            Text("No focus data yet.", color = ScopeColors.Slate400, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), textAlign = TextAlign.Center)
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
                                        drawArc(color = ColorUtils.parseHexColor(slice.colorHex), startAngle = startAngle, sweepAngle = sweep, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(width = strokePx))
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
                                                Text("${slice.name} (${slice.percentage}%)", color = ScopeColors.Slate200, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Average Pace Glass Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 26.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBg, elevation = 14.dp)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Average Pace", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            Icon(Icons.Rounded.Bolt, null, tint = ScopeColors.Indigo300, modifier = Modifier.size(20.dp))
                        }
                        if (speeds.isEmpty()) {
                            Text("Complete focus sessions with units to calculate pace.", color = ScopeColors.Slate400, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                        } else {
                            val maxSpeed = speeds.maxOf { it.speed }
                            speeds.forEach { sub ->
                                val pct = if (maxSpeed > 0) ((sub.speed / maxSpeed) * 100.0).toFloat() else 0f
                                val isTurbo = sub.speed >= 10.0
                                val subColor = ColorUtils.parseHexColor(sub.colorHex)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidGlass(
                                            cornerRadius = 18.dp,
                                            bevel = 14.dp,
                                            tintColor = if (isTurbo) ScopeColors.Cyan400.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.22f),
                                            accentColor = if (isTurbo) ScopeColors.Cyan400 else subColor,
                                            chromatic = isTurbo,
                                            elevation = if (isTurbo) 8.dp else 0.dp
                                        )
                                        .clip(RoundedCornerShape(18.dp))
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(subColor).border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape), contentAlignment = Alignment.Center) {
                                                Text(sub.name.firstOrNull()?.uppercase() ?: "S", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Column {
                                                Text(sub.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("${sub.totalUnits} units", color = ScopeColors.Slate300, fontSize = 11.sp)
                                                    Text("•", color = ScopeColors.Slate500, fontSize = 11.sp)
                                                    if (isTurbo) Text("⚡ TURBO", color = ScopeColors.Cyan100, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    else Text(when { pct >= 80f -> "Fast"; pct >= 40f -> "Steady"; else -> "Slow" }, color = ScopeColors.Indigo200, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${sub.speed}", color = if (isTurbo) ScopeColors.Cyan100 else Color.White, fontSize = 20.sp, fontWeight = FontWeight.Light)
                                            Text("UNITS/HR", color = ScopeColors.Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                                        }
                                    }
                                    Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth((pct / 100f).coerceIn(0f, 1f)).height(3.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, subColor))))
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
                val yesterdayStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }.time)
                val keyFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
                val dispFmt = SimpleDateFormat("EEE MMM d yyyy", Locale.US)
                sessions.sortedByDescending { it.timestamp }.groupBy { s ->
                    when (keyFmt.format(Date(s.timestamp))) {
                        todayStr -> "Today"
                        yesterdayStr -> "Yesterday"
                        else -> dispFmt.format(Date(s.timestamp))
                    }
                }
            }
            val timeFmt = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (isWideScreen) 48.dp else 132.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (grouped.isEmpty()) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.size(64.dp).liquidGlass(cornerRadius = 32.dp, bevel = 16.dp, tintColor = ScopeColors.GlassMaterialBg, elevation = 8.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Schedule, null, tint = ScopeColors.Slate300, modifier = Modifier.size(30.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No activity yet.", color = ScopeColors.Slate300, fontWeight = FontWeight.Medium)
                        }
                    }
                } else {
                    grouped.forEach { (dateLabel, list) ->
                        stickyHeader {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .liquidGlass(cornerRadius = 16.dp, bevel = 10.dp, tintColor = ScopeColors.GlassMaterialBgStrong, elevation = 6.dp)
                                        .padding(horizontal = 13.dp, vertical = 5.dp)
                                ) {
                                    Text(dateLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        items(list, key = { it.id }) { session ->
                            val sub = subjects.firstOrNull { it.id == session.subjectId }
                            val task = sub?.tasks?.firstOrNull { it.id == session.taskId }
                            val startStr = timeFmt.format(Date(session.timestamp))
                            val endMs = session.endTime ?: (session.timestamp + session.durationMinutes * 60_000L)
                            val endStr = timeFmt.format(Date(endMs))
                            val dotColor = ColorUtils.parseHexColor(sub?.color, ScopeColors.Slate300)
                            Row(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .liquidGlass(cornerRadius = 22.dp, bevel = 16.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = if (session.isRevisionSession) ScopeColors.Amber500 else dotColor, elevation = 10.dp)
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                    Box(modifier = Modifier.size(40.dp).liquidGlass(cornerRadius = 20.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp), contentAlignment = Alignment.Center) {
                                        if (session.isRevisionSession) Icon(Icons.AutoMirrored.Rounded.ShowChart, null, tint = ScopeColors.Amber400, modifier = Modifier.size(20.dp))
                                        else Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(dotColor))
                                    }
                                    Column {
                                        Text(if (session.isRevisionSession) "Revision Session" else sub?.name ?: "Unknown Subject", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                        Text(if (session.isRevisionSession) "Review" else task?.name ?: "Task deleted", color = ScopeColors.Slate300.copy(alpha = 0.78f), fontSize = 12.sp)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 3.dp)) {
                                            Icon(Icons.Rounded.Schedule, null, tint = ScopeColors.Slate400, modifier = Modifier.size(12.dp))
                                            Text("$startStr - $endStr", color = ScopeColors.Slate400, fontSize = 10.sp)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("+${session.durationMinutes}m", color = ScopeColors.Emerald300, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    if (session.unitsCompleted > 0) Text("${session.unitsCompleted} units", color = ScopeColors.Slate300, fontSize = 10.sp)
                                    Row {
                                        IconButton(onClick = { editingSession = session; showLogModal = true }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.Edit, "Edit", tint = ScopeColors.Slate300, modifier = Modifier.size(15.dp))
                                        }
                                        IconButton(onClick = { deleteConfirmSessionId = session.id }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ScopeColors.Slate300, modifier = Modifier.size(15.dp))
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

    deleteConfirmSessionId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteConfirmSessionId = null },
            containerColor = ScopeColors.SurfaceModal,
            title = { Text("Delete Session?", color = Color.White) },
            text = { Text("This will revert the progress recorded on the associated task.", color = ScopeColors.Slate300) },
            confirmButton = {
                TextButton(onClick = { onDeleteSession(id); deleteConfirmSessionId = null }) { Text("Delete", color = ScopeColors.Red400, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmSessionId = null }) { Text("Cancel", color = ScopeColors.Slate300) } }
        )
    }

    if (showFullHistory) {
        val fullPoints = remember(sessions) { ScopeAnalytics.calculateFullHistory(sessions) }
        Dialog(onDismissRequest = { showFullHistory = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 30.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, chromatic = true, elevation = 24.dp).padding(20.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Full Activity History", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                    IconButton(onClick = { showFullHistory = false }) { Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate300) }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (fullPoints.isEmpty()) Text("No history yet.", color = ScopeColors.Slate400, modifier = Modifier.padding(vertical = 40.dp).fillMaxWidth(), textAlign = TextAlign.Center)
                else Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    AreaHistoryChart(points = fullPoints, modifier = Modifier.width(max(300, fullPoints.size * 52).dp).height(220.dp), showMaxLine = true)
                }
            }
        }
    }

    if (showLogModal) {
        LogSessionDialog(
            editingSession = editingSession,
            subjects = subjects,
            sessions = sessions,
            onDismiss = { showLogModal = false },
            onSaveFocus = { subId, taskId, mins, endMs, units, diff ->
                val ed = editingSession
                if (ed != null) onUpdateSession(ed.copy(subjectId = subId, taskId = taskId, durationMinutes = mins, unitsCompleted = units, difficulty = diff, endTime = endMs, timestamp = endMs - mins * 60_000L))
                else onManualAdd(subId, taskId, mins, endMs, units, diff)
                showLogModal = false
            },
            onSaveRevision = { endMs, mins, revIds ->
                val ed = editingSession
                if (ed != null) onUpdateSession(ed.copy(durationMinutes = mins, endTime = endMs, timestamp = endMs - mins * 60_000L))
                else onManualRevision(endMs, mins, revIds)
                showLogModal = false
            }
        )
    }

    if (showSettings) {
        var resetSubId by remember { mutableStateOf("") }
        var resetDropdown by remember { mutableStateOf(false) }
        var confirmReset by remember { mutableStateOf(false) }
        Dialog(onDismissRequest = { showSettings = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 32.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, chromatic = true, elevation = 24.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Settings", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    IconButton(onClick = { showSettings = false }, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate300) }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ACTIVITY INDEX GOAL", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Slider(
                            value = settings.topperBase.toFloat(),
                            onValueChange = { raw -> onUpdateSettings { s -> s.copy(topperBase = ((raw * 2f).roundToInt() / 2.0).coerceIn(1.0, 12.0)) } },
                            valueRange = 1f..12f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = ScopeColors.Indigo400)
                        )
                        Text("${settings.topperBase}h", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp), textAlign = TextAlign.End)
                    }
                    Text("Daily goal for 100% activity score.", color = ScopeColors.Slate400, fontSize = 11.sp)
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TIMER SOUND", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    listOf("Bell", "Chime", "Digital", "Alarm").chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { sound ->
                                val selected = settings.timerSound == sound
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .liquidGlass(cornerRadius = 12.dp, bevel = 10.dp, tintColor = if (selected) ScopeColors.Indigo600.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.22f), elevation = if (selected) 6.dp else 0.dp)
                                        .clickable { onUpdateSettings { s -> s.copy(timerSound = sound) }; AlarmSynthesizer.playOnce(sound) }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(sound.uppercase(), color = if (selected) Color.White else ScopeColors.Slate300, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("RESET SUBJECT PROGRESS", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Column(
                        modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 16.dp, bevel = 12.dp, tintColor = Color.Black.copy(alpha = 0.22f), elevation = 0.dp).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Reset all task counters to 0 (e.g., 16/16 → 0/16). Sessions & history are preserved.", color = ScopeColors.Slate300, fontSize = 11.sp, lineHeight = 16.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 10.dp, bevel = 8.dp, tintColor = Color.White.copy(alpha = 0.08f), elevation = 0.dp).clickable { resetDropdown = true }.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(subjects.firstOrNull { it.id == resetSubId }?.name ?: "Select subject...", color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ScopeColors.Slate300, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = resetDropdown, onDismissRequest = { resetDropdown = false }, modifier = Modifier.background(ScopeColors.SurfaceModal)) {
                                    subjects.forEach { s -> DropdownMenuItem(text = { Text(s.name, color = Color.White) }, onClick = { resetSubId = s.id; resetDropdown = false }) }
                                }
                            }
                            Box(
                                modifier = Modifier.liquidGlass(cornerRadius = 10.dp, bevel = 8.dp, tintColor = ScopeColors.Red500.copy(alpha = if (resetSubId.isNotEmpty()) 0.24f else 0.08f), elevation = 0.dp).clickable(enabled = resetSubId.isNotEmpty()) { confirmReset = true }.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("Reset", color = ScopeColors.Red300.copy(alpha = if (resetSubId.isNotEmpty()) 1f else 0.45f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 16.dp, bevel = 12.dp, tintColor = Color.Black.copy(alpha = 0.22f), elevation = 0.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-sync on startup", color = Color.White, fontSize = 13.sp)
                    Switch(checked = settings.autoSync, onCheckedChange = { checked -> onUpdateSettings { s -> s.copy(autoSync = checked) } }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ScopeColors.Emerald500))
                }
            }
        }
        if (confirmReset && resetSubId.isNotEmpty()) {
            val sName = subjects.firstOrNull { it.id == resetSubId }?.name ?: ""
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                containerColor = ScopeColors.SurfaceModal,
                title = { Text("Reset \"$sName\"?", color = Color.White) },
                text = { Text("This sets completed units to 0 for all tasks in this subject. Timeline & stats are kept.", color = ScopeColors.Slate300) },
                confirmButton = { TextButton(onClick = { onResetSubject(resetSubId); resetSubId = ""; confirmReset = false }) { Text("Reset", color = ScopeColors.Red400, fontWeight = FontWeight.Bold) } },
                dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel", color = ScopeColors.Slate300) } }
            )
        }
    }

    if (showBackupModal) {
        val dateSlug = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        Dialog(onDismissRequest = { showBackupModal = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 32.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, chromatic = true, elevation = 24.dp).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Backup & Restore", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    IconButton(onClick = { showBackupModal = false }, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate300) }
                }
                BackupActionRow("Share Backup File", "Send via Email, Drive, etc.", Icons.Rounded.Share, ScopeColors.Indigo300) {
                    try {
                        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
                        val file = File(dir, "scope-backup-$dateSlug.json")
                        file.writeText(buildExportBackupJson(subjects, sessions))
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Scope Backup")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }, "Share Scope Backup"))
                    } catch (e: Exception) {
                        Toast.makeText(context, "Share failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
                BackupActionRow("Copy to Clipboard", "Paste into Notes or another app.", Icons.Rounded.ContentCopy, ScopeColors.Emerald300) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Scope Backup", buildExportBackupJson(subjects, sessions)))
                    Toast.makeText(context, "Backup data copied to clipboard!", Toast.LENGTH_SHORT).show()
                    showBackupModal = false
                }
                BackupActionRow("Save JSON", "Save file to device storage.", Icons.Rounded.Download, ScopeColors.Blue400) {
                    saveJsonLauncher.launch("scope-backup-$dateSlug.json")
                }
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                    Text("OR RESTORE", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                BackupActionRow("Import Backup", "Select .json file to restore.", Icons.Rounded.Upload, ScopeColors.Orange400) {
                    openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            }
        }
    }

    if (showCloudModal) {
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCloudModal = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 32.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, accentColor = ScopeColors.Indigo500, chromatic = true, elevation = 24.dp).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Cloud Sync", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    IconButton(onClick = { showCloudModal = false }, modifier = Modifier.size(30.dp)) { Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate300) }
                }

                if (authUser != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = ScopeColors.Indigo500.copy(alpha = 0.22f), accentColor = ScopeColors.Indigo300, elevation = 4.dp).padding(14.dp),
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
                        Text("LAST SYNCHRONIZATION", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(lastSynced, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.weight(1f).liquidGlass(cornerRadius = 22.dp, bevel = 16.dp, tintColor = ScopeColors.Indigo600.copy(alpha = 0.72f), accentColor = ScopeColors.Indigo300, elevation = 10.dp).clickable(enabled = !isLoadingCloud) { onBackup() }.padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isLoadingCloud) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(26.dp))
                            Text("Backup", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        Column(
                            modifier = Modifier.weight(1f).liquidGlass(cornerRadius = 22.dp, bevel = 16.dp, tintColor = Color.White.copy(alpha = 0.10f), elevation = 6.dp).clickable(enabled = !isLoadingCloud) { onRestore() }.padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = Color.White, modifier = Modifier.size(26.dp))
                            Text("Restore", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }

                    if (syncMessage.isNotBlank()) {
                        val isErr = syncMessage.contains("Error", true) || syncMessage.contains("fail", true)
                        Text(syncMessage, color = if (isErr) ScopeColors.Red300 else ScopeColors.Emerald300, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }

                    TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = ScopeColors.Slate300, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out", color = ScopeColors.Slate300)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(58.dp).liquidGlass(cornerRadius = 29.dp, bevel = 14.dp, tintColor = ScopeColors.Indigo500.copy(alpha = 0.18f), elevation = 6.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Cloud, null, tint = ScopeColors.Indigo200, modifier = Modifier.size(28.dp))
                        }
                        Text("Sign in to sync your progress across devices.", color = ScopeColors.Slate300, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email", color = ScopeColors.Slate400) }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.Black.copy(alpha = 0.25f), unfocusedContainerColor = Color.Black.copy(alpha = 0.20f), focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password", color = ScopeColors.Slate400) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.Black.copy(alpha = 0.25f), unfocusedContainerColor = Color.Black.copy(alpha = 0.20f), focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    if (syncMessage.isNotBlank()) {
                        val isErr = syncMessage.contains("Error", true) || syncMessage.contains("fail", true)
                        Text(syncMessage, color = if (isErr) ScopeColors.Red300 else ScopeColors.Emerald300, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    Button(onClick = { onSignIn(email, password) }, enabled = !isLoadingCloud, shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        if (isLoadingCloud) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Sign In", fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { onSignUp(email, password, "Scholar") }, enabled = !isLoadingCloud, modifier = Modifier.fillMaxWidth()) {
                        Text("Create Account", color = ScopeColors.Indigo200)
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
            .liquidGlass(cornerRadius = 24.dp, bevel = 18.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = accent, elevation = 12.dp)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = ScopeColors.Slate300, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Box(
                modifier = Modifier.size(32.dp).liquidGlass(cornerRadius = 16.dp, bevel = 10.dp, tintColor = accent.copy(alpha = 0.22f), elevation = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Text(unit, color = ScopeColors.Slate300.copy(alpha = 0.72f), fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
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

            for (i in 0..3) {
                val y = padTop + (chartH * i / 3f)
                drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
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

            drawPath(fillPath, brush = Brush.verticalGradient(listOf(ScopeColors.Indigo300.copy(alpha = 0.34f), Color.Transparent)))
            drawPath(linePath, color = ScopeColors.Indigo300, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

            if (showMaxLine) {
                val peak = points.maxOfOrNull { it.hours } ?: 0.0
                if (peak > 0.0) {
                    val y = padTop + chartH * (1f - (peak / maxVal).toFloat())
                    drawLine(ScopeColors.Yellow400, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEach { p -> Text(p.label, color = ScopeColors.Slate300, fontSize = 10.sp) }
        }
    }
}

private fun calendarDayColors(day: CalendarDay): Triple<Color, Color, Color> {
    if (!day.hasActivity) {
        return if (day.isCurrentMonth) Triple(Color.White.copy(alpha = 0.07f), ScopeColors.Slate300, Color.White.copy(alpha = 0.08f))
        else Triple(Color.Transparent, ScopeColors.Slate600, Color.Transparent)
    }
    return when {
        day.minutes >= 420 -> Triple(ScopeColors.Emerald300, Color(0xFF022C22), Color.White.copy(alpha = 0.6f))
        day.minutes >= 300 -> Triple(ScopeColors.Emerald400.copy(alpha = 0.85f), Color(0xFF022C22), ScopeColors.Emerald200)
        day.minutes >= 180 -> Triple(ScopeColors.Emerald500.copy(alpha = 0.68f), Color(0xFFD1FAE5), ScopeColors.Emerald300.copy(alpha = 0.7f))
        day.minutes >= 120 -> Triple(ScopeColors.Emerald500.copy(alpha = 0.48f), Color(0xFFA7F3D0), ScopeColors.Emerald400.copy(alpha = 0.55f))
        day.minutes >= 60 -> Triple(Color(0xFF059669).copy(alpha = 0.42f), ScopeColors.Emerald300, ScopeColors.Emerald400.copy(alpha = 0.4f))
        day.minutes >= 30 -> Triple(Color(0xFF065F46).copy(alpha = 0.52f), ScopeColors.Emerald300, Color(0xFF047857).copy(alpha = 0.55f))
        else -> Triple(Color(0xFF022C22).copy(alpha = 0.68f), ScopeColors.Emerald400, Color(0xFF064E3B).copy(alpha = 0.65f))
    }
}

private val ScopeColors.Emerald200: Color get() = Color(0xFFA7F3D0)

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
            .liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = Color.Black.copy(alpha = 0.24f), accentColor = tint, elevation = 4.dp)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(40.dp).liquidGlass(cornerRadius = 20.dp, bevel = 10.dp, tintColor = tint.copy(alpha = 0.16f), elevation = 0.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = ScopeColors.Slate300.copy(alpha = 0.78f), fontSize = 11.sp)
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
            if (editingSession != null) timeInMillis = editingSession.endTime ?: (editingSession.timestamp + editingSession.durationMinutes * 60_000L)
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
                .liquidGlass(cornerRadius = 32.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, chromatic = true, elevation = 24.dp)
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(if (editingSession != null) "Edit Session" else "Log Session", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 14.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.25f), elevation = 0.dp).padding(4.dp)) {
                Box(
                    modifier = Modifier.weight(1f).then(if (!isRevision) Modifier.liquidGlass(cornerRadius = 10.dp, bevel = 8.dp, tintColor = Color.White.copy(alpha = 0.14f), elevation = 2.dp) else Modifier.clip(RoundedCornerShape(10.dp)))
                        .clickable(enabled = editingSession == null || !editingSession.isRevisionSession) { isRevision = false }.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) { Text("FOCUS", color = if (!isRevision) Color.White else ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                Box(
                    modifier = Modifier.weight(1f).then(if (isRevision) Modifier.liquidGlass(cornerRadius = 10.dp, bevel = 8.dp, tintColor = ScopeColors.Amber500.copy(alpha = 0.28f), elevation = 2.dp) else Modifier.clip(RoundedCornerShape(10.dp)))
                        .clickable(enabled = editingSession == null || editingSession.isRevisionSession) { isRevision = true }.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) { Text("REVISION", color = if (isRevision) ScopeColors.Amber200 else ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier.weight(1f).liquidGlass(cornerRadius = 14.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp)
                        .clickable {
                            val c = Calendar.getInstance().apply { timeInMillis = dateTimeMs }
                            DatePickerDialog(context, { _, y, m, d -> c.set(y, m, d); dateTimeMs = c.timeInMillis }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                        }.padding(12.dp)
                ) {
                    Text("DATE", color = ScopeColors.Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(dateFmt.format(Date(dateTimeMs)), color = Color.White, fontSize = 13.sp)
                }
                Column(
                    modifier = Modifier.weight(1f).liquidGlass(cornerRadius = 14.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp)
                        .clickable {
                            val c = Calendar.getInstance().apply { timeInMillis = dateTimeMs }
                            TimePickerDialog(context, { _, h, min -> c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, min); dateTimeMs = c.timeInMillis }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
                        }.padding(12.dp)
                ) {
                    Text("END TIME", color = ScopeColors.Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(timeFmt.format(Date(dateTimeMs)), color = Color.White, fontSize = 13.sp)
                }
            }

            OutlinedTextField(
                value = durationStr, onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                label = { Text("DURATION (MIN)", color = ScopeColors.Slate400, fontSize = 10.sp) },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.Black.copy(alpha = 0.26f), unfocusedContainerColor = Color.Black.copy(alpha = 0.20f), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )

            if (!isRevision) {
                Box {
                    Row(
                        modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 14.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp).clickable { subDropdown = true }.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("SUBJECT", color = ScopeColors.Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(selectedSubject?.name ?: "Select Subject", color = Color.White, fontSize = 13.sp)
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ScopeColors.Slate300)
                    }
                    DropdownMenu(expanded = subDropdown, onDismissRequest = { subDropdown = false }, modifier = Modifier.background(ScopeColors.SurfaceModal)) {
                        subjects.forEach { s -> DropdownMenuItem(text = { Text(s.name, color = Color.White) }, onClick = { subId = s.id; taskId = ""; subDropdown = false }) }
                    }
                }

                Box {
                    Row(
                        modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 14.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp).clickable(enabled = selectedSubject != null) { taskDropdown = true }.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("TASK", color = ScopeColors.Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(selectedTask?.name ?: "Select Task", color = if (selectedSubject != null) Color.White else ScopeColors.Slate500, fontSize = 13.sp)
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ScopeColors.Slate300)
                    }
                    DropdownMenu(expanded = taskDropdown, onDismissRequest = { taskDropdown = false }, modifier = Modifier.background(ScopeColors.SurfaceModal)) {
                        selectedSubject?.tasks?.forEach { t -> DropdownMenuItem(text = { Text(t.name, color = Color.White) }, onClick = { taskId = t.id; taskDropdown = false }) }
                    }
                }

                OutlinedTextField(
                    value = unitsStr, onValueChange = { unitsStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("UNITS (${selectedTask?.unitType?.label ?: "Units"})", color = ScopeColors.Slate400, fontSize = 10.sp) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.Black.copy(alpha = 0.26f), unfocusedContainerColor = Color.Black.copy(alpha = 0.20f), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                Column(modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 14.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DIFFICULTY (1-5)", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        (1..5).forEach { star -> Icon(Icons.Rounded.Star, null, tint = if (star <= difficulty) ScopeColors.Yellow400 else Color.White.copy(alpha = 0.16f), modifier = Modifier.size(28.dp).clickable { difficulty = star }) }
                    }
                }
            } else {
                Text("REVISED SESSIONS (${checklist.size})", color = ScopeColors.Slate300, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (editingSession != null) Text("Editing checklist not supported. You can only update time/duration.", color = ScopeColors.Slate400, fontSize = 12.sp)
                else if (checklist.isEmpty()) Text("No sessions found on ${dateFmt.format(Date(dateTimeMs))}", color = ScopeColors.Slate400, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
                else Column(modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    checklist.forEach { s ->
                        val sub = subjects.firstOrNull { it.id == s.subjectId }
                        val task = sub?.tasks?.firstOrNull { it.id == s.taskId }
                        val checked = revisedIds.contains(s.id) || s.hasBeenRevised
                        Row(
                            modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 12.dp, bevel = 8.dp, tintColor = if (revisedIds.contains(s.id)) ScopeColors.Amber500.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.20f), elevation = 0.dp)
                                .clickable(enabled = !s.hasBeenRevised) { revisedIds = if (revisedIds.contains(s.id)) revisedIds - s.id else revisedIds + s.id }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(if (revisedIds.contains(s.id)) ScopeColors.Amber500 else Color.Transparent).border(1.5.dp, if (checked) ScopeColors.Amber400 else ScopeColors.Slate400, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                                if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                            Column {
                                Text(task?.name ?: "Unknown", color = Color.White, fontSize = 13.sp)
                                Text("${sub?.name ?: ""} • ${s.durationMinutes}m${if (s.hasBeenRevised) " (Revised)" else ""}", color = ScopeColors.Slate300, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = ScopeColors.Slate300) }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val mins = durationStr.toIntOrNull()?.coerceAtLeast(1) ?: 30
                        if (isRevision) onSaveRevision(dateTimeMs, mins, revisedIds.toList())
                        else if (subId.isNotEmpty() && taskId.isNotEmpty()) onSaveFocus(subId, taskId, mins, dateTimeMs, unitsStr.toIntOrNull() ?: 0, difficulty)
                    },
                    enabled = isRevision || (subId.isNotEmpty() && taskId.isNotEmpty()),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600)
                ) { Text("Save", color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
