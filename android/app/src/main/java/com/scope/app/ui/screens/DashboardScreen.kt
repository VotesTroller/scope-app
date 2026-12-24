package com.scope.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.scope.app.data.EfficiencyType
import com.scope.app.data.FocusSession
import com.scope.app.data.ScopeAnalytics
import com.scope.app.data.Subject
import com.scope.app.data.Task
import com.scope.app.data.UnitType
import com.scope.app.ui.components.BrandLogo
import com.scope.app.ui.components.DonutProgress
import com.scope.app.ui.components.ScopeColorPicker
import com.scope.app.ui.components.liquidGlass
import com.scope.app.ui.theme.ScopeColors
import com.scope.app.util.ColorUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    subjects: List<Subject>,
    sessions: List<FocusSession>,
    activeSubjectId: String?,
    isWideScreen: Boolean,
    onSelectSubject: (String?) -> Unit,
    onAddSubject: (String, String) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onAddTask: (String, String, Int, UnitType, Long?) -> Unit,
    onUpdateTask: (String, Task) -> Unit,
    onDeleteTask: (String, String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var showAddSubject by remember { mutableStateOf(false) }
    val activeSubject = subjects.firstOrNull { it.id == activeSubjectId }

    Column(modifier = Modifier.fillMaxSize()) {
        // Floating Liquid Glass Top Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (activeSubject != null && !isWideScreen) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .liquidGlass(cornerRadius = 20.dp, bevel = 14.dp, tintColor = ScopeColors.GlassMaterialBg, elevation = 8.dp)
                                .clickable { onSelectSubject(null) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                    if (!isWideScreen) {
                        BrandLogo(textSize = 22)
                    }
                }
                if (activeSubject != null && isWideScreen) {
                    Row(
                        modifier = Modifier
                            .liquidGlass(
                                cornerRadius = 20.dp,
                                bevel = 14.dp,
                                tintColor = ScopeColors.GlassMaterialBg,
                                accentColor = ColorUtils.parseHexColor(activeSubject.color),
                                elevation = 8.dp
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ColorUtils.parseHexColor(activeSubject.color))
                        )
                        Text(activeSubject.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        if (activeSubject == null) {
            Box(modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = if (maxWidth >= 600.dp) 2 else 1
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 168.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)) {
                                Text(
                                    text = "Dashboard",
                                    color = Color.White,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = (-0.8).sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Your progress at a glance.",
                                    color = ScopeColors.Slate300.copy(alpha = 0.78f),
                                    fontSize = 16.sp
                                )
                            }
                        }

                        if (subjects.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidGlass(cornerRadius = 30.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgSubtle, elevation = 12.dp)
                                        .padding(vertical = 64.dp, horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .liquidGlass(cornerRadius = 32.dp, bevel = 16.dp, tintColor = Color.White.copy(alpha = 0.08f), elevation = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.GridView, null, tint = ScopeColors.Slate300, modifier = Modifier.size(30.dp))
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("No subjects yet", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                                    Text("Create a subject to start tracking your progress", color = ScopeColors.Slate400, fontSize = 13.sp)
                                }
                            }
                        } else {
                            items(subjects, key = { it.id }) { subject ->
                                Box(modifier = Modifier.animateItem()) {
                                    SubjectCardView(
                                        subject = subject,
                                        sessions = sessions.filter { it.subjectId == subject.id },
                                        onClick = { onSelectSubject(subject.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Liquid Glass Pill FAB: New Subject
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = if (isWideScreen) 30.dp else 108.dp)
                        .liquidGlass(
                            cornerRadius = 26.dp,
                            bevel = 18.dp,
                            tintColor = ScopeColors.Indigo600.copy(alpha = 0.72f),
                            accentColor = ScopeColors.Indigo300,
                            chromatic = true,
                            elevation = 18.dp,
                            rimAlphaScale = 1.15f
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showAddSubject = true
                        }
                        .padding(start = 18.dp, end = 22.dp, top = 15.dp, bottom = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                    Text("New Subject", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            SubjectDetailView(
                subject = activeSubject,
                sessions = sessions,
                isWideScreen = isWideScreen,
                onBack = { onSelectSubject(null) },
                onDeleteSubject = { onDeleteSubject(activeSubject.id) },
                onAddTask = { name, total, type, deadline ->
                    onAddTask(activeSubject.id, name, total, type, deadline)
                },
                onUpdateTask = { onUpdateTask(activeSubject.id, it) },
                onDeleteTask = { onDeleteTask(activeSubject.id, it) }
            )
        }
    }

    if (showAddSubject) {
        CreateSubjectDialog(
            onDismiss = { showAddSubject = false },
            onCreate = { name, color ->
                onAddSubject(name, color)
                showAddSubject = false
            }
        )
    }
}

@Composable
private fun SubjectCardView(
    subject: Subject,
    sessions: List<FocusSession>,
    onClick: () -> Unit
) {
    val stats = remember(subject, sessions) { ScopeAnalytics.calculateSubjectCardStats(subject, sessions) }
    val themeColor = remember(subject.color) { ColorUtils.parseHexColor(subject.color) }
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mounted = true }
    val animatedPct by animateIntAsState(
        targetValue = if (mounted) stats.percentage else 0,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "pct"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                cornerRadius = 28.dp,
                bevel = 22.dp,
                tintColor = ScopeColors.GlassMaterialBg,
                accentColor = themeColor,
                chromatic = false,
                elevation = 16.dp
            )
            .clickable(onClick = onClick)
            .padding(22.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subject.name,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${subject.tasks.size} ${if (subject.tasks.size == 1) "task" else "tasks"}",
                    color = ScopeColors.Slate300.copy(alpha = 0.72f),
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$animatedPct",
                        color = Color.White,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-1.5).sp
                    )
                    Text(
                        text = "%",
                        color = ScopeColors.Slate300.copy(alpha = 0.65f),
                        fontSize = 20.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (stats.remainingUnits > 0) {
                    val (tint, contentCol, label, icon) = when (stats.efficiencyType) {
                        EfficiencyType.HIGH -> BadgeStyle(ScopeColors.Green500.copy(alpha = 0.24f), ScopeColors.Green300, "High Efficiency", Icons.Rounded.RocketLaunch)
                        EfficiencyType.LOW -> BadgeStyle(ScopeColors.Red500.copy(alpha = 0.24f), ScopeColors.Red300, "Low Efficiency", Icons.Rounded.Speed)
                        EfficiencyType.MODERATE -> BadgeStyle(ScopeColors.Yellow500.copy(alpha = 0.18f), ScopeColors.Yellow300, "Moderate", Icons.Rounded.Balance)
                    }
                    Row(
                        modifier = Modifier
                            .liquidGlass(cornerRadius = 12.dp, bevel = 10.dp, tintColor = tint, accentColor = contentCol, elevation = 4.dp)
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, null, tint = contentCol, modifier = Modifier.size(14.dp))
                        Text(
                            text = "$label (${stats.efficiencyScore}x)",
                            color = contentCol,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .liquidGlass(cornerRadius = 12.dp, bevel = 10.dp, tintColor = ScopeColors.Green500.copy(alpha = 0.22f), accentColor = ScopeColors.Green400, elevation = 4.dp)
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = ScopeColors.Green300, modifier = Modifier.size(14.dp))
                        Text("Completed", color = ScopeColors.Green300, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            DonutProgress(percentage = stats.percentage, color = themeColor, size = 96.dp, strokeWidth = 8.dp) {
                Icon(
                    imageVector = if (stats.remainingUnits == 0) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = null,
                    tint = if (stats.remainingUnits == 0) Color.White else ScopeColors.Slate300.copy(alpha = 0.7f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(Color.White.copy(alpha = 0.12f)))
        Spacer(modifier = Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            FooterMetric("TIME", ScopeAnalytics.formatDuration(stats.totalTimeMinutes), Icons.Rounded.Schedule, Modifier.weight(1f))
            FooterMetric("AVG PACE", "${stats.averagePace} u/hr", Icons.Rounded.Bolt, Modifier.weight(1f))
            if (stats.nearestDeadline != null && stats.deadlineDaysLeft != null) {
                val isRisk = stats.deadlineStatus == "risk"
                FooterMetric(
                    "DEADLINE",
                    "${stats.deadlineDaysLeft}d left",
                    if (isRisk) Icons.Rounded.Warning else Icons.Rounded.CalendarToday,
                    Modifier.weight(1f),
                    valueColor = if (isRisk) ScopeColors.Red300 else ScopeColors.Slate200
                )
            } else {
                FooterMetric("LEFT", "${stats.remainingUnits} units", Icons.Rounded.Anchor, Modifier.weight(1f))
            }
        }
    }
}

private data class BadgeStyle(
    val tint: Color,
    val content: Color,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
private fun FooterMetric(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    valueColor: Color = ScopeColors.Slate200
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = ScopeColors.Slate400.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = valueColor, modifier = Modifier.size(13.dp))
            Text(value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SubjectDetailView(
    subject: Subject,
    sessions: List<FocusSession>,
    isWideScreen: Boolean,
    onBack: () -> Unit,
    onDeleteSubject: () -> Unit,
    onAddTask: (String, Int, UnitType, Long?) -> Unit,
    onUpdateTask: (Task) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val context = LocalContext.current
    val subjectPace = remember(subject.id, sessions) { ScopeAnalytics.calculateSubjectPace(subject.id, sessions) }
    var isAddingTask by remember { mutableStateOf(false) }
    var taskName by remember { mutableStateOf("") }
    var taskTotalStr by remember { mutableStateOf("10") }
    var taskUnitType by remember { mutableStateOf(UnitType.Pages) }
    var taskDeadlineMs by remember { mutableStateOf<Long?>(null) }
    var unitMenuExpanded by remember { mutableStateOf(false) }
    var confirmDeleteSubject by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = if (isWideScreen) 48.dp else 132.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    if (isWideScreen) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onBack)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = ScopeColors.Slate300, modifier = Modifier.size(16.dp))
                            Text("Back to Dashboard", color = ScopeColors.Slate300, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(subject.name, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.8).sp)
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlass(cornerRadius = 22.dp, bevel = 14.dp, tintColor = ScopeColors.GlassMaterialBg, elevation = 6.dp)
                        .clickable { confirmDeleteSubject = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Subject", tint = ScopeColors.Slate300, modifier = Modifier.size(20.dp))
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 20.dp,
                        bevel = 16.dp,
                        tintColor = ScopeColors.Indigo600.copy(alpha = 0.65f),
                        accentColor = ScopeColors.Indigo300,
                        elevation = 12.dp
                    )
                    .clickable { isAddingTask = !isAddingTask }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Text("Add Task", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }

        item {
            AnimatedVisibility(visible = isAddingTask, enter = fadeIn(), exit = fadeOut()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = 26.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBgStrong, chromatic = true, elevation = 16.dp)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("New Task", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        IconButton(onClick = { isAddingTask = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate300)
                        }
                    }

                    Text("TASK NAME", color = ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    OutlinedTextField(
                        value = taskName,
                        onValueChange = { taskName = it },
                        placeholder = { Text("e.g. Chapter 4 Reading", color = ScopeColors.Slate500) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Black.copy(alpha = 0.28f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.20f),
                            focusedBorderColor = Color.White.copy(alpha = 0.45f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("TOTAL UNITS", color = ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            OutlinedTextField(
                                value = taskTotalStr,
                                onValueChange = { taskTotalStr = it.filter { ch -> ch.isDigit() } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.Black.copy(alpha = 0.28f),
                                    unfocusedContainerColor = Color.Black.copy(alpha = 0.20f),
                                    focusedBorderColor = Color.White.copy(alpha = 0.45f),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("TYPE", color = ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            Box {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .liquidGlass(cornerRadius = 14.dp, bevel = 12.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp)
                                        .clickable { unitMenuExpanded = true }
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(taskUnitType.label, color = Color.White, fontSize = 14.sp)
                                    Icon(Icons.Rounded.Layers, null, tint = ScopeColors.Slate300, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(
                                    expanded = unitMenuExpanded,
                                    onDismissRequest = { unitMenuExpanded = false },
                                    modifier = Modifier.background(ScopeColors.SurfaceModal)
                                ) {
                                    UnitType.entries.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text(t.label, color = Color.White) },
                                            onClick = {
                                                taskUnitType = t
                                                unitMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text("TARGET DATE (OPTIONAL)", color = ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 14.dp, bevel = 12.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp)
                            .clickable {
                                val cal = Calendar.getInstance()
                                if (taskDeadlineMs != null) cal.timeInMillis = taskDeadlineMs!!
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        taskDeadlineMs = Calendar.getInstance().apply { set(y, m, d, 23, 59, 59) }.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = taskDeadlineMs?.let { dateFmt.format(Date(it)) } ?: "Pick a target date",
                            color = if (taskDeadlineMs != null) Color.White else ScopeColors.Slate400,
                            fontSize = 14.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (taskDeadlineMs != null) {
                                Icon(Icons.Rounded.Close, "Clear date", tint = ScopeColors.Slate300, modifier = Modifier.size(16.dp).clickable { taskDeadlineMs = null })
                            }
                            Icon(Icons.Rounded.CalendarToday, null, tint = ScopeColors.Slate300, modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { isAddingTask = false }) { Text("Cancel", color = ScopeColors.Slate300) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (taskName.isNotBlank()) {
                                    onAddTask(taskName, taskTotalStr.toIntOrNull()?.coerceAtLeast(1) ?: 10, taskUnitType, taskDeadlineMs)
                                    taskName = ""
                                    taskTotalStr = "10"
                                    taskDeadlineMs = null
                                    isAddingTask = false
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600)
                        ) {
                            Text("Add Task", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (subject.tasks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = 30.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBgSubtle, elevation = 10.dp)
                        .padding(vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Layers, null, tint = ScopeColors.Slate400, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No tasks yet", color = Color.White, fontWeight = FontWeight.Medium)
                    Text("Add one manually.", color = ScopeColors.Slate400, fontSize = 13.sp)
                }
            }
        } else {
            items(subject.tasks, key = { it.id }) { task ->
                Box(modifier = Modifier.animateItem()) {
                    TaskItemCard(
                        task = task,
                        averagePace = subjectPace,
                        onUpdate = onUpdateTask,
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }
    }

    if (confirmDeleteSubject) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSubject = false },
            containerColor = ScopeColors.SurfaceModal,
            title = { Text("Delete Subject?", color = Color.White) },
            text = { Text("Are you sure? This will delete all tracked data for \"${subject.name}\".", color = ScopeColors.Slate300) },
            confirmButton = {
                TextButton(onClick = { confirmDeleteSubject = false; onDeleteSubject() }) {
                    Text("Delete", color = ScopeColors.Red400, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSubject = false }) { Text("Cancel", color = ScopeColors.Slate300) }
            }
        )
    }
}

@Composable
private fun TaskItemCard(
    task: Task,
    averagePace: Double,
    onUpdate: (Task) -> Unit,
    onDelete: () -> Unit
) {
    var localTotalText by remember(task.id, task.totalUnits) { mutableStateOf(task.totalUnits.toString()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf(false) }

    val pct = if (task.totalUnits > 0) ((task.completedUnits.toFloat() / task.totalUnits) * 100f).coerceIn(0f, 100f) else 0f
    val isComplete = pct >= 100f
    val barColor = remember(pct) { ColorUtils.progressColor(pct) }

    LaunchedEffect(isComplete) {
        if (isComplete) {
            flash = true
            delay(500)
            flash = false
        }
    }

    val estimated = remember(task, averagePace) {
        if (isComplete) null
        else if (averagePace > 0.0) {
            val remaining = (task.totalUnits - task.completedUnits).coerceAtLeast(0)
            if (remaining <= 0) null
            else {
                val hrs = remaining / averagePace
                val h = floor(hrs).toInt()
                val m = ((hrs - h) * 60).roundToInt()
                if (h > 0) "${h}h ${m}m" else "${m}m"
            }
        } else if (task.completedUnits > 0 && task.timeSpentMinutes > 0) {
            val rate = task.timeSpentMinutes.toDouble() / task.completedUnits
            val minsLeft = (rate * (task.totalUnits - task.completedUnits)).roundToInt()
            val h = minsLeft / 60
            val m = minsLeft % 60
            if (h > 0) "${h}h ${m}m" else "${m}m"
        } else null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                cornerRadius = 22.dp,
                bevel = 16.dp,
                tintColor = if (flash) ScopeColors.Green500.copy(alpha = 0.28f) else ScopeColors.GlassMaterialBg,
                accentColor = if (isComplete) ScopeColors.Green500 else barColor.copy(alpha = 0.4f),
                elevation = 10.dp
            )
            .alpha(if (isComplete) 0.80f else 1f)
            .clip(RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Text(
                    text = task.name,
                    color = if (isComplete) ScopeColors.Slate400 else Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (isComplete) TextDecoration.LineThrough else TextDecoration.None,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = ScopeColors.Slate400, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${task.completedUnits}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("/", color = ScopeColors.Slate400, fontSize = 14.sp)
                BasicTextField(
                    value = localTotalText,
                    onValueChange = { value ->
                        val digits = value.filter { it.isDigit() }
                        localTotalText = digits
                        val parsed = digits.toIntOrNull()
                        if (parsed != null && parsed > 0 && parsed != task.totalUnits) {
                            onUpdate(task.copy(totalUnits = parsed))
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(color = ScopeColors.Slate200, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(ScopeColors.Indigo300),
                    modifier = Modifier.width(52.dp)
                )
                Text(task.unitType.label.lowercase(), color = ScopeColors.Slate300.copy(alpha = 0.8f), fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier
                        .liquidGlass(cornerRadius = 12.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, null, tint = ScopeColors.Slate300, modifier = Modifier.size(16.dp))
                    Column {
                        Text("Time Spent (min)", color = ScopeColors.Slate400, fontSize = 9.sp)
                        Text("${task.timeSpentMinutes}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (estimated != null) {
                    Box(
                        modifier = Modifier
                            .liquidGlass(cornerRadius = 12.dp, bevel = 10.dp, tintColor = ScopeColors.Indigo500.copy(alpha = 0.24f), accentColor = ScopeColors.Indigo300, elevation = 4.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Est: $estimated", color = ScopeColors.Indigo200, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Dynamic glowing meniscus progress bar along bottom edge
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(4.dp)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(4.dp)
                    .background(barColor)
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = ScopeColors.SurfaceModal,
            title = { Text("Remove Task?", color = Color.White) },
            text = { Text("Are you sure you want to remove \"${task.name}\"?", color = ScopeColors.Slate300) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = ScopeColors.Red400, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = ScopeColors.Slate300) }
            }
        )
    }
}

@Composable
private fun CreateSubjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf("#3b82f6") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    cornerRadius = 32.dp,
                    bevel = 22.dp,
                    tintColor = ScopeColors.GlassMaterialBgStrong,
                    accentColor = ColorUtils.parseHexColor(colorHex),
                    chromatic = true,
                    elevation = 24.dp
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Create Subject", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Normal)
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ScopeColors.Slate300)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SUBJECT NAME", color = ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Quantum Physics", color = ScopeColors.Slate500) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Black.copy(alpha = 0.28f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.20f),
                        focusedBorderColor = Color.White.copy(alpha = 0.45f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            ScopeColorPicker(selectedColor = colorHex, onSelect = { colorHex = it }, subjectName = name)

            Button(
                onClick = { onCreate(name, colorHex) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScopeColors.Indigo600,
                    disabledContainerColor = ScopeColors.Indigo600.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Create Subject", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
