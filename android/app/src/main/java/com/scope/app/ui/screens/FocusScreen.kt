package com.scope.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.scope.app.data.EfficiencyType
import com.scope.app.data.FocusSession
import com.scope.app.data.ScopeAnalytics
import com.scope.app.data.Subject
import com.scope.app.service.FocusTimerService
import com.scope.app.service.TimerMode
import com.scope.app.ui.theme.ScopeColors
import com.scope.app.util.ColorUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

private val PRESET_TIMES = listOf(25, 30, 45, 60)

@Composable
fun FocusScreen(
    subjects: List<Subject>,
    sessions: List<FocusSession>,
    keepScreenOn: Boolean,
    isNavHidden: Boolean,
    isWideScreen: Boolean,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onRevealNav: () -> Unit,
    onHideNav: () -> Unit,
    onSessionComplete: (subjectId: String, taskId: String, minutes: Int, units: Int, difficulty: Int) -> Unit,
    onRevisionComplete: (durationMinutes: Int, revisedIds: List<String>) -> Unit
) {
    val context = LocalContext.current
    val timer by FocusTimerService.state.collectAsState()

    var showSubjectPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    var showPlusFiveBubble by remember { mutableStateOf(false) }

    // Summary state
    var completedUnits by remember { mutableIntStateOf(0) }
    var difficultyRating by remember { mutableIntStateOf(3) }
    var revisedIds by remember { mutableStateOf(setOf<String>()) }

    // Auto-select first incomplete task on launch if empty
    LaunchedEffect(subjects, timer.mode) {
        if (timer.mode == TimerMode.FOCUS && subjects.isNotEmpty() && timer.subjectId.isEmpty()) {
            val validSub = subjects.firstOrNull { s -> s.tasks.any { it.completedUnits < it.totalUnits } }
            val validTask = validSub?.tasks?.firstOrNull { it.completedUnits < it.totalUnits }
            if (validSub != null && validTask != null) {
                FocusTimerService.setSelection(validSub.id, validSub.name, validTask.id, validTask.name)
            }
        }
    }

    LaunchedEffect(showPlusFiveBubble) {
        if (showPlusFiveBubble) {
            delay(1500)
            showPlusFiveBubble = false
        }
    }

    val selectedSubject = subjects.firstOrNull { it.id == timer.subjectId }
    val selectedTask = selectedSubject?.tasks?.firstOrNull { it.id == timer.taskId }
    val themeColor = if (timer.mode == TimerMode.FOCUS) {
        ColorUtils.parseHexColor(selectedSubject?.color, ScopeColors.Slate300)
    } else ScopeColors.Amber500

    val progressFraction = if (timer.targetMinutes > 0) {
        ((timer.targetMinutes * 60f) - timer.timeLeftSeconds) / (timer.targetMinutes * 60f)
    } else 0f

    val breatheTransition = rememberInfiniteTransition(label = "breathe")
    val breatheAlpha by breatheTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breatheAlpha"
    )
    val ringScale by breatheTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ringScale"
    )

    val mins = timer.timeLeftSeconds / 60
    val secs = timer.timeLeftSeconds % 60
    val timeText = String.format(Locale.US, "%02d:%02d", mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScopeColors.PureBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (timer.isActive && !isNavHidden) onHideNav()
            }
    ) {
        // Subtle Top Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(ScopeColors.Surface)
                .align(Alignment.TopCenter)
        ) {
            if (timer.isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.9f))
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (timer.isActive) {
                    Text(
                        text = if (timer.mode == TimerMode.FOCUS) "FOCUS MODE" else "REVISION MODE",
                        color = ScopeColors.Slate500,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    if (keepScreenOn) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .clip(CircleShape)
                                .background(ScopeColors.Surface.copy(alpha = 0.6f))
                                .border(1.dp, Color.White.copy(alpha = 0.06f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, null, tint = ScopeColors.Slate400, modifier = Modifier.size(13.dp))
                            Text("SCREEN ON", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                    }
                } else {
                    // Focus / Revision pill switcher
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ScopeColors.Surface)
                            .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (timer.mode == TimerMode.FOCUS) ScopeColors.Slate700 else Color.Transparent)
                                .clickable { FocusTimerService.setMode(TimerMode.FOCUS) }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "FOCUS",
                                color = if (timer.mode == TimerMode.FOCUS) Color.White else ScopeColors.Slate500,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (timer.mode == TimerMode.REVISION) ScopeColors.Amber700.copy(alpha = 0.5f) else Color.Transparent)
                                .then(
                                    if (timer.mode == TimerMode.REVISION) Modifier.border(1.dp, ScopeColors.Amber500.copy(alpha = 0.25f), CircleShape)
                                    else Modifier
                                )
                                .clickable { FocusTimerService.setMode(TimerMode.REVISION) }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "REVISION",
                                color = if (timer.mode == TimerMode.REVISION) ScopeColors.Amber200 else ScopeColors.Slate500,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            // Main Timer Display
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (timer.isActive) {
                    Box(
                        modifier = Modifier
                            .size(320.dp)
                            .scale(if (!timer.isPaused) ringScale else 1f)
                            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        if (timer.isActive) {
                            Canvas(modifier = Modifier.size(280.dp)) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(themeColor.copy(alpha = 0.14f), Color.Transparent)
                                    )
                                )
                            }
                        }
                        Text(
                            text = timeText,
                            color = if (timer.isActive) Color.White else themeColor,
                            fontSize = 86.sp,
                            fontWeight = FontWeight.Thin,
                            letterSpacing = (-2).sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier
                                .offset { IntOffset(0, -min(swipeOffset, 150f).roundToInt()) }
                                .alpha(if (timer.isActive && !timer.isPaused) breatheAlpha else 1f)
                                .pointerInput(timer.isActive) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            if (timer.isActive) onHideNav()
                                        },
                                        onDragEnd = {
                                            if (timer.isActive && swipeOffset > 100f) {
                                                FocusTimerService.adjustMinutes(context, 5)
                                                showPlusFiveBubble = true
                                            }
                                            swipeOffset = 0f
                                        },
                                        onDragCancel = { swipeOffset = 0f },
                                        onVerticalDrag = { _, dragAmount ->
                                            if (timer.isActive) {
                                                swipeOffset = (swipeOffset - dragAmount).coerceAtLeast(0f)
                                            }
                                        }
                                    )
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (timer.mode == TimerMode.FOCUS && timer.subjectId.isEmpty()) {
                                        showSubjectPicker = true
                                    } else {
                                        FocusTimerService.startOrResume(context)
                                    }
                                }
                        )
                    }

                    // Swipe up +5m cue
                    if (swipeOffset > 10f) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.alpha((swipeOffset / 100f).coerceIn(0f, 1f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(26.dp)
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, ScopeColors.Indigo500)))
                            )
                            Text("+5m", color = ScopeColors.Indigo400, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(36.dp))

                    // Status text / Start Button / Finish Session
                    Box(modifier = Modifier.height(120.dp), contentAlignment = Alignment.TopCenter) {
                        if (timer.isActive) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                Text(
                                    text = when {
                                        timer.isPaused -> "SESSION PAUSED"
                                        timer.mode == TimerMode.FOCUS -> "FOCUSING"
                                        else -> "REVISING"
                                    },
                                    color = ScopeColors.Slate500,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp
                                )
                                if (timer.isPaused) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFF450A0A).copy(alpha = 0.35f))
                                            .border(1.dp, Color(0xFF7F1D1D).copy(alpha = 0.5f), CircleShape)
                                            .clickable { FocusTimerService.finishEarly(context) }
                                            .padding(horizontal = 24.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Stop, null, tint = ScopeColors.Red400, modifier = Modifier.size(16.dp))
                                        Text("FINISH SESSION", color = ScopeColors.Red400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    }
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (timer.mode == TimerMode.FOCUS && timer.subjectId.isEmpty()) {
                                        showSubjectPicker = true
                                    } else {
                                        FocusTimerService.startOrResume(context)
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(ScopeColors.SurfaceVariant)
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(40.dp))
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "START ${if (timer.mode == TimerMode.FOCUS) "FOCUS" else "REVISION"}",
                                    color = ScopeColors.Slate500,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 2.sp
                                )
                            }
                        }
                    }

                    // Active Task Pill
                    if (timer.mode == TimerMode.FOCUS && selectedTask != null && timer.isActive) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .clip(CircleShape)
                                .background(ScopeColors.Surface.copy(alpha = 0.85f))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(ScopeColors.Green500))
                            Text(
                                text = "${selectedSubject?.name} : ${selectedTask.name}",
                                color = ScopeColors.Slate300,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // +5m Bubble Feedback
                androidx.compose.animation.AnimatedVisibility(
                    visible = showPlusFiveBubble,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ScopeColors.Indigo600)
                            .padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("+5m", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Bottom Controls Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 12.dp, bottom = if (isNavHidden || isWideScreen) 28.dp else 96.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ScopeColors.Surface)
                        .border(1.dp, ScopeColors.SurfaceVariant, CircleShape)
                        .clickable { showTimePicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Timer settings", tint = ScopeColors.Slate400, modifier = Modifier.size(20.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (timer.mode == TimerMode.FOCUS && !timer.isActive) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(themeColor.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                .clickable { showSubjectPicker = true }
                                .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(28.dp)
                                    .clip(CircleShape)
                                    .background(themeColor.copy(alpha = 0.75f))
                            )
                            Column {
                                Text("SUBJECT", color = ScopeColors.Slate400, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                                Text(
                                    text = selectedSubject?.name ?: "Select",
                                    color = ScopeColors.Slate100,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                            }
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ScopeColors.Slate400, modifier = Modifier.size(16.dp))
                        }
                    } else if (timer.mode == TimerMode.REVISION) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF78350F).copy(alpha = 0.25f))
                                .border(1.dp, ScopeColors.Amber500.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Repeat, null, tint = ScopeColors.Amber500, modifier = Modifier.size(16.dp))
                            Text("Revision Mode", color = ScopeColors.Amber200, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    if (!timer.isActive) {
                        Column(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ScopeColors.Surface)
                                .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(14.dp)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("${timer.sessionCount}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 16.sp)
                            Text("DONE", color = ScopeColors.Slate500, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Invisible bottom tap target to reveal nav when hidden
        if (isNavHidden && !isWideScreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(52.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onRevealNav() }
            )
        }

        // Alarm Ringing Overlay
        if (timer.isAlarmRinging) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .clip(CircleShape)
                            .background(ScopeColors.Surface)
                            .border(1.dp, ScopeColors.Slate700, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = ScopeColors.Indigo400, modifier = Modifier.size(64.dp))
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Text("TIME'S UP", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Thin, letterSpacing = 4.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (timer.mode == TimerMode.FOCUS) selectedSubject?.name ?: "Focus Complete" else "Revision Complete",
                        color = ScopeColors.Slate400,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(48.dp))
                    Button(
                        onClick = { FocusTimerService.stopAlarm(context) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.height(58.dp).padding(horizontal = 24.dp)
                    ) {
                        Text("Stop Alarm", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(horizontal = 20.dp))
                    }
                }
            }
        }
    }

    // Subject Picker Dialog
    if (showSubjectPicker && !timer.showSummary && !timer.isAlarmRinging) {
        val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
        Dialog(onDismissRequest = { showSubjectPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ScopeColors.Surface)
                    .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(28.dp))
                    .padding(22.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Select Focus", color = Color.White, fontSize = 20.sp)
                    IconButton(onClick = { showSubjectPicker = false }) {
                        Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate500)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val actionable = subjects.mapNotNull { sub ->
                        val incomplete = sub.tasks.filter { it.completedUnits < it.totalUnits }
                        if (incomplete.isEmpty()) null else sub to incomplete
                    }
                    if (actionable.isEmpty()) {
                        Text(
                            "No active tasks found. Great job!",
                            color = ScopeColors.Slate500,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        actionable.forEach { (sub, tasks) ->
                            val subColor = ColorUtils.parseHexColor(sub.color)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 6.dp)) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(subColor))
                                    Text(sub.name.uppercase(), color = ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                }
                                tasks.forEach { task ->
                                    val isSelected = task.id == timer.taskId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (isSelected) ScopeColors.SurfaceVariant else Color.Transparent)
                                            .then(if (isSelected) Modifier.border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp)) else Modifier)
                                            .clickable {
                                                FocusTimerService.setSelection(sub.id, sub.name, task.id, task.name)
                                                showSubjectPicker = false
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, if (isSelected) ScopeColors.Green500 else ScopeColors.Slate700, CircleShape)
                                                .background(if (isSelected) ScopeColors.Green500.copy(alpha = 0.2f) else Color.Transparent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(ScopeColors.Green500))
                                        }
                                        Column {
                                            Text(task.name, color = if (isSelected) Color.White else ScopeColors.Slate300, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                            if (task.deadline != null) {
                                                Text("Due ${dateFmt.format(Date(task.deadline))}", color = ScopeColors.Slate500, fontSize = 10.sp)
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
    }

    // Timer Settings Dialog
    if (showTimePicker && !timer.showSummary && !timer.isAlarmRinging) {
        var customMinutes by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ScopeColors.Surface)
                    .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(28.dp))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Timer Settings", color = Color.White, fontSize = 20.sp)

                if (timer.isActive) {
                    Text("ADJUST CURRENT SESSION", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdjustBtn("+5m", ScopeColors.Indigo600, Color.White, Modifier.weight(1f)) {
                                FocusTimerService.adjustMinutes(context, 5)
                                showTimePicker = false
                            }
                            AdjustBtn("-5m", ScopeColors.SurfaceVariant, ScopeColors.Slate300, Modifier.weight(1f)) {
                                FocusTimerService.adjustMinutes(context, -5)
                                showTimePicker = false
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdjustBtn("+10m", ScopeColors.Indigo600.copy(alpha = 0.8f), Color.White, Modifier.weight(1f)) {
                                FocusTimerService.adjustMinutes(context, 10)
                                showTimePicker = false
                            }
                            AdjustBtn("-10m", ScopeColors.SurfaceVariant, ScopeColors.Slate300, Modifier.weight(1f)) {
                                FocusTimerService.adjustMinutes(context, -10)
                                showTimePicker = false
                            }
                        }
                    }
                    Text("Current: ${ceil(timer.timeLeftSeconds / 60.0).toInt()}m remaining", color = ScopeColors.Slate500, fontSize = 12.sp)
                } else {
                    Text("SESSION LENGTH", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PRESET_TIMES.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { min ->
                                    val selected = timer.targetMinutes == min
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (selected) ScopeColors.Indigo600 else ScopeColors.SurfaceVariant)
                                            .clickable {
                                                FocusTimerService.setTargetMinutes(min, context)
                                                showTimePicker = false
                                            }
                                            .padding(vertical = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${min}m", color = if (selected) Color.White else ScopeColors.Slate300, fontWeight = FontWeight.Medium, fontSize = 17.sp)
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { customMinutes = it.filter { ch -> ch.isDigit() } },
                            placeholder = { Text("Custom (min)", color = ScopeColors.Slate600) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ScopeColors.Background,
                                unfocusedContainerColor = ScopeColors.Background,
                                focusedBorderColor = ScopeColors.Slate700,
                                unfocusedBorderColor = ScopeColors.SurfaceVariant,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Button(
                            onClick = {
                                val parsed = customMinutes.toIntOrNull()
                                if (parsed != null && parsed in 1..240) {
                                    FocusTimerService.setTargetMinutes(parsed, context)
                                    showTimePicker = false
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.SurfaceVariant)
                        ) {
                            Text("Set", color = Color.White)
                        }
                    }
                }

                // Keep Screen On Preference
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PREFERENCES", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ScopeColors.SurfaceVariant.copy(alpha = 0.5f))
                            .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(16.dp))
                            .clickable { onToggleKeepScreenOn(!keepScreenOn) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (keepScreenOn) ScopeColors.Yellow500.copy(alpha = 0.14f) else ScopeColors.Slate700.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (keepScreenOn) Icons.Rounded.Bolt else Icons.Rounded.FlashOff,
                                    contentDescription = null,
                                    tint = if (keepScreenOn) ScopeColors.Yellow500 else ScopeColors.Slate500,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text("Keep Screen On", color = ScopeColors.Slate200, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = onToggleKeepScreenOn,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ScopeColors.Indigo600)
                        )
                    }
                }

                TextButton(onClick = { showTimePicker = false }) {
                    Text("Close", color = ScopeColors.Slate400, fontSize = 15.sp)
                }
            }
        }
    }

    // Session Complete Summary Modal
    if (timer.showSummary) {
        val verdict = remember(timer.sessionDurationMinutes, completedUnits, difficultyRating, selectedTask, timer.mode) {
            if (timer.mode == TimerMode.FOCUS) {
                ScopeAnalytics.calculateEfficiencyVerdict(selectedTask?.unitType, timer.sessionDurationMinutes, completedUnits, difficultyRating)
            } else null
        }
        val deadlineHealth = remember(selectedTask, completedUnits, timer.sessionDurationMinutes, difficultyRating, timer.mode) {
            if (timer.mode == TimerMode.FOCUS) {
                ScopeAnalytics.calculateDeadlineHealth(selectedTask, completedUnits, timer.sessionDurationMinutes, difficultyRating)
            } else null
        }
        val todaySessions = remember(sessions) {
            val today = ScopeAnalytics.startOfDayMs()
            sessions.filter { it.timestamp >= today && !it.isRevisionSession }
        }

        Dialog(onDismissRequest = {}) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(ScopeColors.Surface)
                    .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(30.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Brush.horizontalGradient(listOf(ScopeColors.Indigo500, ScopeColors.Purple500, ScopeColors.Pink500)))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Session Complete", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (timer.mode == TimerMode.FOCUS) selectedTask?.name ?: "Focus Session" else "Revision Session Logged",
                            color = ScopeColors.Slate400,
                            fontSize = 13.sp
                        )
                    }

                    if (timer.mode == TimerMode.FOCUS) {
                        // Units stepper
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("UNITS COMPLETED", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(ScopeColors.SurfaceVariant)
                                        .border(1.dp, ScopeColors.Slate700, CircleShape)
                                        .clickable { completedUnits = (completedUnits - 1).coerceAtLeast(0) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("-", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(92.dp)) {
                                    BasicTextField(
                                        value = completedUnits.toString(),
                                        onValueChange = { value ->
                                            completedUnits = value.filter { it.isDigit() }.toIntOrNull() ?: 0
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center),
                                        cursorBrush = SolidColor(ScopeColors.Indigo400)
                                    )
                                    Text((selectedTask?.unitType?.label ?: "Units").uppercase(), color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(ScopeColors.SurfaceVariant)
                                        .border(1.dp, ScopeColors.Slate700, CircleShape)
                                        .clickable { completedUnits++ },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                                }
                            }
                        }

                        // Difficulty 1-5 stars
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ScopeColors.Background.copy(alpha = 0.6f))
                                .border(1.dp, ScopeColors.SurfaceVariant, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("DIFFICULTY", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                (1..5).forEach { star ->
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "Difficulty $star",
                                        tint = if (star <= difficultyRating) ScopeColors.Yellow400 else ScopeColors.SurfaceVariant,
                                        modifier = Modifier.size(34.dp).clickable { difficultyRating = star }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    difficultyRating <= 2 -> "Easy (1x)"
                                    difficultyRating == 3 -> "Moderate (1.5x)"
                                    else -> "Hard (3x)"
                                },
                                color = ScopeColors.Slate500,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (verdict != null) {
                            val (vCol, vBg, vBorder, vIcon) = when (verdict.type) {
                                EfficiencyType.HIGH -> VerdictColors(ScopeColors.Green400, ScopeColors.Green500.copy(alpha = 0.1f), ScopeColors.Green500.copy(alpha = 0.25f), Icons.Rounded.RocketLaunch)
                                EfficiencyType.LOW -> VerdictColors(ScopeColors.Red400, ScopeColors.Red500.copy(alpha = 0.1f), ScopeColors.Red500.copy(alpha = 0.25f), Icons.Rounded.Speed)
                                EfficiencyType.MODERATE -> VerdictColors(ScopeColors.Yellow400, ScopeColors.Yellow500.copy(alpha = 0.1f), ScopeColors.Yellow500.copy(alpha = 0.25f), Icons.Rounded.Balance)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(vBg)
                                    .border(1.dp, vBorder, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(38.dp).clip(CircleShape).background(vBg).border(1.dp, vBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(vIcon, null, tint = vCol, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text(verdict.rating, color = vCol, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(verdict.message, color = ScopeColors.Slate300.copy(alpha = 0.85f), fontSize = 11.sp)
                                }
                            }
                        } else if (deadlineHealth != null) {
                            val isRisk = deadlineHealth.status == "risk"
                            val isExc = deadlineHealth.status == "excellent"
                            val dCol = when {
                                isRisk -> ScopeColors.Red400
                                isExc -> ScopeColors.Purple400
                                else -> ScopeColors.Green400
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(dCol.copy(alpha = 0.1f))
                                    .border(1.dp, dCol.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isRisk -> Icons.Rounded.Warning
                                        isExc -> Icons.Rounded.LocalFireDepartment
                                        else -> Icons.Rounded.TrendingUp
                                    },
                                    contentDescription = null,
                                    tint = dCol,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(if (isRisk) "Projected Delay" else "Deadline Impact", color = dCol, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        "${if (deadlineHealth.impactDays > 0) "+" else ""}${deadlineHealth.impactDays} Days ${if (isRisk) "(Slipping)" else "(Banking Time)"}",
                                        color = ScopeColors.Slate300.copy(alpha = 0.85f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    } else {
                        // Revision checklist
                        Text("SELECT WHAT YOU REVISED TODAY:", color = ScopeColors.Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (todaySessions.isEmpty()) {
                                Text("No focus sessions recorded today.", color = ScopeColors.Slate600, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center)
                            } else {
                                todaySessions.forEach { s ->
                                    val sub = subjects.firstOrNull { it.id == s.subjectId }
                                    val task = sub?.tasks?.firstOrNull { it.id == s.taskId }
                                    val checked = revisedIds.contains(s.id)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (checked) ScopeColors.Indigo500.copy(alpha = 0.2f) else ScopeColors.Background)
                                            .border(1.dp, if (checked) ScopeColors.Indigo500.copy(alpha = 0.5f) else ScopeColors.SurfaceVariant, RoundedCornerShape(12.dp))
                                            .clickable {
                                                revisedIds = if (checked) revisedIds - s.id else revisedIds + s.id
                                            }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (checked) ScopeColors.Indigo500 else Color.Transparent)
                                                .border(1.5.dp, if (checked) ScopeColors.Indigo500 else ScopeColors.Slate600, RoundedCornerShape(5.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                        Column {
                                            Text(task?.name ?: "Unknown Task", color = if (checked) ScopeColors.Indigo200 else ScopeColors.Slate300, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            Text("${sub?.name ?: ""} • ${s.durationMinutes}m", color = ScopeColors.Slate500, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (timer.mode == TimerMode.FOCUS) {
                                if (timer.subjectId.isNotEmpty() && timer.taskId.isNotEmpty()) {
                                    onSessionComplete(timer.subjectId, timer.taskId, timer.sessionDurationMinutes, completedUnits, difficultyRating)
                                }
                            } else {
                                onRevisionComplete(timer.sessionDurationMinutes, revisedIds.toList())
                            }
                            completedUnits = 0
                            difficultyRating = 3
                            revisedIds = emptySet()
                            FocusTimerService.dismissSummary()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Text(
                            text = if (timer.mode == TimerMode.FOCUS) "Save Session" else "Complete Revision",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustBtn(label: String, bg: Color, textColor: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = textColor, fontWeight = FontWeight.Medium, fontSize = 15.sp)
    }
}

private data class VerdictColors(
    val color: Color,
    val bg: Color,
    val border: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
