package com.scope.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ShowChart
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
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
    var showAddSubject by remember { mutableStateOf(false) }
    val activeSubject = subjects.firstOrNull { it.id == activeSubjectId }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Navbar matching App.tsx
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScopeColors.Background.copy(alpha = 0.8f))
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeSubject != null && !isWideScreen) {
                    IconButton(onClick = { onSelectSubject(null) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ScopeColors.Slate400)
                    }
                }
                if (!isWideScreen) {
                    BrandLogo(textSize = 22)
                }
            }
            if (activeSubject != null && isWideScreen) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ScopeColors.Surface)
                        .border(1.dp, ScopeColors.SurfaceVariant, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ColorUtils.parseHexColor(activeSubject.color))
                    )
                    Text(activeSubject.name, color = ScopeColors.Slate300, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ScopeColors.SurfaceVariant.copy(alpha = 0.5f)))

        if (activeSubject == null) {
            Box(modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = if (maxWidth >= 600.dp) 2 else 1
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 156.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                Text(
                                    text = "Dashboard",
                                    color = Color.White,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = (-0.8).sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Your progress at a glance.",
                                    color = ScopeColors.Slate400,
                                    fontSize = 17.sp
                                )
                            }
                        }

                        if (subjects.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(32.dp))
                                        .background(ScopeColors.Surface.copy(alpha = 0.5f))
                                        .border(2.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(32.dp))
                                        .padding(vertical = 64.dp, horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(ScopeColors.SurfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.GridView, null, tint = ScopeColors.Slate600, modifier = Modifier.size(30.dp))
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("No subjects yet", color = ScopeColors.Slate400, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                                    Text("Create a subject to start tracking your progress", color = ScopeColors.Slate600, fontSize = 13.sp)
                                }
                            }
                        } else {
                            items(subjects, key = { it.id }) { subject ->
                                SubjectCardView(
                                    subject = subject,
                                    sessions = sessions.filter { it.subjectId == subject.id },
                                    onClick = { onSelectSubject(subject.id) }
                                )
                            }
                        }
                    }
                }

                // Floating Action Button: New Subject
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 24.dp, bottom = if (isWideScreen) 32.dp else 104.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(ScopeColors.Indigo600)
                        .clickable { showAddSubject = true }
                        .padding(start = 18.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Text("New Subject", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(ScopeColors.Surface)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        // Ambient subject-colored corner glow + soft tint
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(color = themeColor.copy(alpha = 0.05f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(themeColor.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.08f),
                    radius = size.maxDimension * 0.72f
                ),
                center = Offset(size.width * 0.92f, size.height * 0.08f),
                radius = size.maxDimension * 0.72f
            )
        }

        Column(modifier = Modifier.padding(22.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subject.name,
                        color = ScopeColors.Slate100,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${subject.tasks.size} ${if (subject.tasks.size == 1) "task" else "tasks"}",
                        color = ScopeColors.Slate400,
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
                            color = ScopeColors.Slate100,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-1.5).sp
                        )
                        Text(
                            text = "%",
                            color = ScopeColors.Slate500,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (stats.remainingUnits > 0) {
                        val (bg, borderCol, contentCol, label, icon) = when (stats.efficiencyType) {
                            EfficiencyType.HIGH -> BadgeStyle(
                                ScopeColors.Green500.copy(alpha = 0.2f),
                                ScopeColors.Green500.copy(alpha = 0.3f),
                                ScopeColors.Green300,
                                "High Efficiency",
                                Icons.Rounded.RocketLaunch
                            )
                            EfficiencyType.LOW -> BadgeStyle(
                                ScopeColors.Red500.copy(alpha = 0.2f),
                                ScopeColors.Red500.copy(alpha = 0.3f),
                                ScopeColors.Red300,
                                "Low Efficiency",
                                Icons.Rounded.Speed
                            )
                            EfficiencyType.MODERATE -> BadgeStyle(
                                ScopeColors.Yellow500.copy(alpha = 0.12f),
                                ScopeColors.Yellow500.copy(alpha = 0.25f),
                                ScopeColors.Yellow300,
                                "Moderate",
                                Icons.Rounded.Balance
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .border(1.dp, borderCol, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(icon, null, tint = contentCol, modifier = Modifier.size(14.dp))
                            Text(
                                text = "$label (${stats.efficiencyScore}x)",
                                color = contentCol,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ScopeColors.Green500.copy(alpha = 0.12f))
                                .border(1.dp, ScopeColors.Green500.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = ScopeColors.Green400, modifier = Modifier.size(14.dp))
                            Text("Completed", color = ScopeColors.Green300, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                DonutProgress(percentage = stats.percentage, color = themeColor, size = 96.dp, strokeWidth = 8.dp) {
                    Icon(
                        imageVector = if (stats.remainingUnits == 0) Icons.Rounded.CheckCircle else Icons.Rounded.ShowChart,
                        contentDescription = null,
                        tint = if (stats.remainingUnits == 0) Color.White else ScopeColors.Slate400.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                FooterMetric(
                    label = "TIME",
                    value = ScopeAnalytics.formatDuration(stats.totalTimeMinutes),
                    icon = Icons.Rounded.Schedule,
                    modifier = Modifier.weight(1f)
                )
                FooterMetric(
                    label = "AVG PACE",
                    value = "${stats.averagePace} u/hr",
                    icon = Icons.Rounded.Bolt,
                    modifier = Modifier.weight(1f)
                )
                if (stats.nearestDeadline != null && stats.deadlineDaysLeft != null) {
                    val isRisk = stats.deadlineStatus == "risk"
                    FooterMetric(
                        label = "DEADLINE",
                        value = "${stats.deadlineDaysLeft}d left",
                        icon = if (isRisk) Icons.Rounded.Warning else Icons.Rounded.CalendarToday,
                        valueColor = if (isRisk) ScopeColors.Red300 else ScopeColors.Slate300,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    FooterMetric(
                        label = "LEFT",
                        value = "${stats.remainingUnits} units",
                        icon = Icons.Rounded.Anchor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private data class BadgeStyle(
    val bg: Color,
    val border: Color,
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
    valueColor: Color = ScopeColors.Slate300
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = if (isWideScreen) 48.dp else 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    if (isWideScreen) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onBack)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = ScopeColors.Slate400, modifier = Modifier.size(16.dp))
                            Text("Back to Dashboard", color = ScopeColors.Slate400, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(subject.name, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.8).sp)
                }
                IconButton(onClick = { confirmDeleteSubject = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Subject", tint = ScopeColors.Slate500)
                }
            }
        }

        item {
            Button(
                onClick = { isAddingTask = !isAddingTask },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Task", fontWeight = FontWeight.Medium, fontSize = 15.sp)
            }
        }

        item {
            AnimatedVisibility(visible = isAddingTask, enter = fadeIn(), exit = fadeOut()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(ScopeColors.Surface)
                        .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("New Task", color = Color.White, fontSize = 18.sp)
                        IconButton(onClick = { isAddingTask = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate500)
                        }
                    }

                    Text("TASK NAME", color = ScopeColors.Slate500, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    OutlinedTextField(
                        value = taskName,
                        onValueChange = { taskName = it },
                        placeholder = { Text("e.g. Chapter 4 Reading", color = ScopeColors.Slate600) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ScopeColors.Background,
                            unfocusedContainerColor = ScopeColors.Background,
                            focusedBorderColor = ScopeColors.Indigo500,
                            unfocusedBorderColor = ScopeColors.SurfaceVariant,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("TOTAL UNITS", color = ScopeColors.Slate500, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            OutlinedTextField(
                                value = taskTotalStr,
                                onValueChange = { taskTotalStr = it.filter { ch -> ch.isDigit() } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ScopeColors.Background,
                                    unfocusedContainerColor = ScopeColors.Background,
                                    focusedBorderColor = ScopeColors.Indigo500,
                                    unfocusedBorderColor = ScopeColors.SurfaceVariant,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("TYPE", color = ScopeColors.Slate500, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            Box {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ScopeColors.Background)
                                        .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(12.dp))
                                        .clickable { unitMenuExpanded = true }
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(taskUnitType.label, color = Color.White, fontSize = 14.sp)
                                    Icon(Icons.Rounded.Layers, null, tint = ScopeColors.Slate500, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(
                                    expanded = unitMenuExpanded,
                                    onDismissRequest = { unitMenuExpanded = false },
                                    modifier = Modifier.background(ScopeColors.Surface)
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

                    Text("TARGET DATE (OPTIONAL)", color = ScopeColors.Slate500, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ScopeColors.Background)
                            .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(12.dp))
                            .clickable {
                                val cal = Calendar.getInstance()
                                if (taskDeadlineMs != null) cal.timeInMillis = taskDeadlineMs!!
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val chosen = Calendar.getInstance().apply {
                                            set(y, m, d, 23, 59, 59)
                                        }
                                        taskDeadlineMs = chosen.timeInMillis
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
                            color = if (taskDeadlineMs != null) Color.White else ScopeColors.Slate500,
                            fontSize = 14.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (taskDeadlineMs != null) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear date",
                                    tint = ScopeColors.Slate500,
                                    modifier = Modifier.size(16.dp).clickable { taskDeadlineMs = null }
                                )
                            }
                            Icon(Icons.Rounded.CalendarToday, null, tint = ScopeColors.Slate500, modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { isAddingTask = false }) { Text("Cancel", color = ScopeColors.Slate400) }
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
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600)
                        ) {
                            Text("Add Task", color = Color.White, fontWeight = FontWeight.Medium)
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
                        .clip(RoundedCornerShape(32.dp))
                        .background(ScopeColors.Surface)
                        .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(32.dp))
                        .padding(vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Layers, null, tint = ScopeColors.Slate700, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No tasks yet", color = ScopeColors.Slate400, fontWeight = FontWeight.Medium)
                    Text("Add one manually.", color = ScopeColors.Slate500, fontSize = 13.sp)
                }
            }
        } else {
            items(subject.tasks, key = { it.id }) { task ->
                TaskItemCard(
                    task = task,
                    averagePace = subjectPace,
                    onUpdate = onUpdateTask,
                    onDelete = { onDeleteTask(task.id) }
                )
            }
        }
    }

    if (confirmDeleteSubject) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSubject = false },
            containerColor = ScopeColors.Surface,
            title = { Text("Delete Subject?", color = Color.White) },
            text = { Text("Are you sure? This will delete all tracked data for \"${subject.name}\".", color = ScopeColors.Slate400) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteSubject = false
                    onDeleteSubject()
                }) { Text("Delete", color = ScopeColors.Red400, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSubject = false }) { Text("Cancel", color = ScopeColors.Slate400) }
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
            .clip(RoundedCornerShape(16.dp))
            .background(ScopeColors.Surface)
            .border(1.dp, ScopeColors.SurfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .alpha(if (isComplete) 0.78f else 1f)
    ) {
        if (flash) {
            Box(modifier = Modifier.matchParentSize().background(ScopeColors.Green500.copy(alpha = 0.2f)))
        }

        Column(modifier = Modifier.padding(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Text(
                    text = task.name,
                    color = if (isComplete) ScopeColors.Slate500 else ScopeColors.Slate200,
                    fontSize = 16.sp,
                    textDecoration = if (isComplete) TextDecoration.LineThrough else TextDecoration.None,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = ScopeColors.Slate600, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${task.completedUnits}", color = ScopeColors.Slate200, fontWeight = FontWeight.Medium, fontSize = 14.sp)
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
                    textStyle = TextStyle(color = ScopeColors.Slate300, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(ScopeColors.Indigo400),
                    modifier = Modifier.width(52.dp)
                )
                Text(task.unitType.label.lowercase(), color = ScopeColors.Slate400, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(ScopeColors.SurfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, null, tint = ScopeColors.Slate500, modifier = Modifier.size(16.dp))
                    Column {
                        Text("Time Spent (min)", color = ScopeColors.Slate500, fontSize = 9.sp)
                        Text("${task.timeSpentMinutes}", color = ScopeColors.Slate300, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }

                if (estimated != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ScopeColors.Indigo500.copy(alpha = 0.12f))
                            .border(1.dp, ScopeColors.Indigo500.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Est: $estimated", color = ScopeColors.Indigo300, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Dynamic progress bar along the bottom edge
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(4.dp)
                .background(ScopeColors.SurfaceVariant)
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
            containerColor = ScopeColors.Surface,
            title = { Text("Remove Task?", color = Color.White) },
            text = { Text("Are you sure you want to remove \"${task.name}\"?", color = ScopeColors.Slate400) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete", color = ScopeColors.Red400, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = ScopeColors.Slate400) }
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
                .clip(RoundedCornerShape(30.dp))
                .background(ScopeColors.Surface)
                .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(30.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Create Subject", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Normal)
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ScopeColors.Slate500)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SUBJECT NAME", color = ScopeColors.Slate500, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Quantum Physics", color = ScopeColors.Slate600) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ScopeColors.Background,
                        unfocusedContainerColor = ScopeColors.Background,
                        focusedBorderColor = ScopeColors.Indigo500,
                        unfocusedBorderColor = ScopeColors.SurfaceVariant,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            ScopeColorPicker(
                selectedColor = colorHex,
                onSelect = { colorHex = it },
                subjectName = name
            )

            Button(
                onClick = { onCreate(name, colorHex) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScopeColors.Indigo600,
                    disabledContainerColor = ScopeColors.Indigo600.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Create Subject", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
