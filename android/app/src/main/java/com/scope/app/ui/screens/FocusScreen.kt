package com.scope.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.scope.app.data.EfficiencyType
import com.scope.app.data.FocusSession
import com.scope.app.data.ScopeAnalytics
import com.scope.app.data.Subject
import com.scope.app.service.FocusTimerService
import com.scope.app.service.TimerMode
import com.scope.app.ui.components.liquidGlass
import com.scope.app.ui.theme.ScopeColors
import com.scope.app.util.ColorUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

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
    val haptics = LocalHapticFeedback.current
    val timer by FocusTimerService.state.collectAsState()

    var showSubjectPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    var thresholdCrossed by remember { mutableStateOf(false) }
    var showPlusFiveBubble by remember { mutableStateOf(false) }
    val smoothSwipeOffset by animateFloatAsState(
        targetValue = swipeOffset,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "swipeOffset"
    )

    var completedUnits by remember { mutableIntStateOf(0) }
    var difficultyRating by remember { mutableIntStateOf(3) }
    var revisedIds by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(subjects, timer.mode) {
        if (timer.mode == TimerMode.FOCUS && subjects.isNotEmpty() && timer.subjectId.isEmpty()) {
            val validSub = subjects.firstOrNull { s -> s.tasks.any { it.completedUnits < it.totalUnits } }
            val validTask = validSub?.tasks?.firstOrNull { it.completedUnits < it.totalUnits }
            if (validSub != null && validTask != null) {
                FocusTimerService.setSelection(validSub.id, validSub.name, validTask.id, validTask.name, validSub.color)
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (timer.isActive && !isNavHidden) onHideNav()
            }
    ) {
        // Subtle Top Liquid Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.06f))
                .align(Alignment.TopCenter)
        ) {
            if (timer.isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(Brush.horizontalGradient(listOf(themeColor.copy(alpha = 0.8f), Color.White)))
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
                    .height(74.dp)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                if (timer.isActive) {
                    Text(
                        text = if (timer.mode == TimerMode.FOCUS) "FOCUS MODE" else "REVISION MODE",
                        color = ScopeColors.Slate300.copy(alpha = 0.75f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    if (keepScreenOn) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .liquidGlass(cornerRadius = 18.dp, bevel = 12.dp, tintColor = ScopeColors.GlassMaterialBgSubtle, elevation = 4.dp)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, null, tint = ScopeColors.Yellow300, modifier = Modifier.size(13.dp))
                            Text("SCREEN ON", color = ScopeColors.Slate200, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                    }
                } else {
                    // Liquid Glass Focus / Revision Segmented Pill
                    Row(
                        modifier = Modifier
                            .liquidGlass(cornerRadius = 26.dp, bevel = 16.dp, tintColor = ScopeColors.GlassMaterialBg, chromatic = true, elevation = 12.dp)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (timer.mode == TimerMode.FOCUS) Modifier.liquidGlass(cornerRadius = 22.dp, bevel = 12.dp, tintColor = Color.White.copy(alpha = 0.16f), elevation = 4.dp)
                                    else Modifier.clip(CircleShape)
                                )
                                .clickable { FocusTimerService.setMode(TimerMode.FOCUS) }
                                .padding(horizontal = 20.dp, vertical = 9.dp)
                        ) {
                            Text(
                                "FOCUS",
                                color = if (timer.mode == TimerMode.FOCUS) Color.White else ScopeColors.Slate400,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .then(
                                    if (timer.mode == TimerMode.REVISION) Modifier.liquidGlass(cornerRadius = 22.dp, bevel = 12.dp, tintColor = ScopeColors.Amber500.copy(alpha = 0.28f), accentColor = ScopeColors.Amber400, elevation = 4.dp)
                                    else Modifier.clip(CircleShape)
                                )
                                .clickable { FocusTimerService.setMode(TimerMode.REVISION) }
                                .padding(horizontal = 20.dp, vertical = 9.dp)
                        ) {
                            Text(
                                "REVISION",
                                color = if (timer.mode == TimerMode.REVISION) ScopeColors.Amber200 else ScopeColors.Slate400,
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
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (timer.isActive) {
                    Box(
                        modifier = Modifier
                            .size(310.dp)
                            .graphicsLayer {
                                val s = if (!timer.isPaused) ringScale else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(290.dp)) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(themeColor.copy(alpha = if (timer.isActive) 0.22f else 0.10f), Color.Transparent)
                                )
                            )
                        }
                        Text(
                            text = timeText,
                            color = if (timer.isActive) Color.White else themeColor,
                            fontSize = 86.sp,
                            fontWeight = FontWeight.Thin,
                            letterSpacing = (-2).sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier
                                .graphicsLayer {
                                    translationY = -min(smoothSwipeOffset, 150f)
                                    alpha = if (timer.isActive && !timer.isPaused) breatheAlpha else 1f
                                }
                                .pointerInput(timer.isActive) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            thresholdCrossed = false
                                            if (timer.isActive) onHideNav()
                                        },
                                        onDragEnd = {
                                            if (timer.isActive && swipeOffset > 100f) {
                                                FocusTimerService.adjustMinutes(context, 5)
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showPlusFiveBubble = true
                                            }
                                            swipeOffset = 0f
                                            thresholdCrossed = false
                                        },
                                        onDragCancel = {
                                            swipeOffset = 0f
                                            thresholdCrossed = false
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            if (timer.isActive) {
                                                val next = (swipeOffset - dragAmount).coerceAtLeast(0f)
                                                if (!thresholdCrossed && next > 100f) {
                                                    thresholdCrossed = true
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                } else if (thresholdCrossed && next <= 100f) {
                                                    thresholdCrossed = false
                                                }
                                                swipeOffset = next
                                            }
                                        }
                                    )
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (timer.mode == TimerMode.FOCUS && timer.subjectId.isEmpty()) {
                                        showSubjectPicker = true
                                    } else {
                                        FocusTimerService.startOrResume(context)
                                    }
                                }
                        )
                    }

                    if (smoothSwipeOffset > 10f) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer { alpha = (smoothSwipeOffset / 100f).coerceIn(0f, 1f) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(26.dp)
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, ScopeColors.Indigo400)))
                            )
                            Text("+5m", color = ScopeColors.Indigo300, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(34.dp))

                    Box(modifier = Modifier.height(126.dp), contentAlignment = Alignment.TopCenter) {
                        if (timer.isActive) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                Text(
                                    text = when {
                                        timer.isPaused -> "SESSION PAUSED"
                                        timer.mode == TimerMode.FOCUS -> "FOCUSING"
                                        else -> "REVISING"
                                    },
                                    color = ScopeColors.Slate300.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp
                                )
                                if (timer.isPaused) {
                                    Row(
                                        modifier = Modifier
                                            .liquidGlass(cornerRadius = 24.dp, bevel = 14.dp, tintColor = ScopeColors.Red500.copy(alpha = 0.22f), accentColor = ScopeColors.Red400, elevation = 10.dp)
                                            .clickable { FocusTimerService.finishEarly(context) }
                                            .padding(horizontal = 24.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Stop, null, tint = ScopeColors.Red300, modifier = Modifier.size(16.dp))
                                        Text("FINISH SESSION", color = ScopeColors.Red300, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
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
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (timer.mode == TimerMode.FOCUS && timer.subjectId.isEmpty()) {
                                        showSubjectPicker = true
                                    } else {
                                        FocusTimerService.startOrResume(context)
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .liquidGlass(
                                            cornerRadius = 28.dp,
                                            bevel = 22.dp,
                                            tintColor = ScopeColors.GlassMaterialBg,
                                            accentColor = themeColor,
                                            chromatic = true,
                                            elevation = 18.dp,
                                            rimAlphaScale = 1.2f
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(42.dp))
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "START ${if (timer.mode == TimerMode.FOCUS) "FOCUS" else "REVISION"}",
                                    color = ScopeColors.Slate300.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 2.sp
                                )
                            }
                        }
                    }

                    // Active Task Glass Pill
                    if (timer.mode == TimerMode.FOCUS && selectedTask != null && timer.isActive) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .liquidGlass(cornerRadius = 24.dp, bevel = 14.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = themeColor, elevation = 10.dp)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(ScopeColors.Green400))
                            Text(
                                text = "${selectedSubject?.name} : ${selectedTask.name}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showPlusFiveBubble,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Row(
                        modifier = Modifier
                            .liquidGlass(cornerRadius = 26.dp, bevel = 14.dp, tintColor = ScopeColors.Indigo600.copy(alpha = 0.85f), chromatic = true, elevation = 16.dp)
                            .padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("+5m", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Bottom Liquid Glass Controls Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(top = 12.dp, bottom = if (isNavHidden || isWideScreen) 28.dp else 102.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .liquidGlass(cornerRadius = 25.dp, bevel = 16.dp, tintColor = ScopeColors.GlassMaterialBg, chromatic = true, elevation = 12.dp)
                        .clickable { showTimePicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Timer settings", tint = Color.White, modifier = Modifier.size(20.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (timer.mode == TimerMode.FOCUS && !timer.isActive) {
                        Row(
                            modifier = Modifier
                                .liquidGlass(cornerRadius = 18.dp, bevel = 16.dp, tintColor = themeColor.copy(alpha = 0.22f), accentColor = themeColor, elevation = 12.dp)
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
                                    .background(themeColor)
                            )
                            Column {
                                Text("SUBJECT", color = ScopeColors.Slate300.copy(alpha = 0.8f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                                Text(
                                    text = selectedSubject?.name ?: "Select",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                        }
                    } else if (timer.mode == TimerMode.REVISION) {
                        Row(
                            modifier = Modifier
                                .liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = ScopeColors.Amber500.copy(alpha = 0.22f), accentColor = ScopeColors.Amber400, elevation = 10.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Repeat, null, tint = ScopeColors.Amber400, modifier = Modifier.size(16.dp))
                            Text("Revision Mode", color = ScopeColors.Amber200, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    if (!timer.isActive) {
                        Column(
                            modifier = Modifier
                                .size(50.dp)
                                .liquidGlass(cornerRadius = 16.dp, bevel = 14.dp, tintColor = ScopeColors.GlassMaterialBg, elevation = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("${timer.sessionCount}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 16.sp)
                            Text("DONE", color = ScopeColors.Slate300.copy(alpha = 0.7f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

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

        // Alarm Ringing Glass Overlay
        if (timer.isAlarmRinging) {
            val pulseTransition = rememberInfiniteTransition(label = "alarmPulse")
            val pulse1 by pulseTransition.animateFloat(1f, 1.85f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "p1")
            val pulseAlpha1 by pulseTransition.animateFloat(0.35f, 0f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "pa1")
            val pulse2 by pulseTransition.animateFloat(1f, 1.65f, infiniteRepeatable(tween(1800, delayMillis = 500, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "p2")
            val pulseAlpha2 by pulseTransition.animateFloat(0.25f, 0f, infiniteRepeatable(tween(1800, delayMillis = 500, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "pa2")
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.90f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(132.dp).graphicsLayer { scaleX = pulse1; scaleY = pulse1; alpha = pulseAlpha1 }.clip(CircleShape).background(ScopeColors.Indigo500))
                        Box(modifier = Modifier.size(132.dp).graphicsLayer { scaleX = pulse2; scaleY = pulse2; alpha = pulseAlpha2 }.clip(CircleShape).background(ScopeColors.Indigo400))
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .liquidGlass(cornerRadius = 66.dp, bevel = 28.dp, tintColor = ScopeColors.GlassMaterialBgStrong, accentColor = ScopeColors.Indigo400, chromatic = true, elevation = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = Color.White, modifier = Modifier.size(62.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(34.dp))
                    Text("TIME'S UP", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Thin, letterSpacing = 4.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (timer.mode == TimerMode.FOCUS) selectedSubject?.name ?: "Focus Complete" else "Revision Complete",
                        color = ScopeColors.Slate300,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(48.dp))
                    Row(
                        modifier = Modifier
                            .liquidGlass(cornerRadius = 32.dp, bevel = 18.dp, tintColor = Color.White.copy(alpha = 0.92f), elevation = 20.dp)
                            .clickable { FocusTimerService.stopAlarm(context) }
                            .padding(horizontal = 42.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Stop Alarm", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                }
            }
        }
    }

    // Subject Picker Liquid Glass Sheet
    if (showSubjectPicker && !timer.showSummary && !timer.isAlarmRinging) {
        val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
        Dialog(onDismissRequest = { showSubjectPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 32.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, chromatic = true, elevation = 24.dp)
                    .padding(22.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Select Focus", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    IconButton(onClick = { showSubjectPicker = false }) {
                        Icon(Icons.Rounded.Close, null, tint = ScopeColors.Slate300)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val actionable = subjects.mapNotNull { sub ->
                        val incomplete = sub.tasks.filter { it.completedUnits < it.totalUnits }
                        if (incomplete.isEmpty()) null else sub to incomplete
                    }
                    if (actionable.isEmpty()) {
                        Text("No active tasks found. Great job!", color = ScopeColors.Slate400, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), textAlign = TextAlign.Center)
                    } else {
                        actionable.forEach { (sub, tasks) ->
                            val subColor = ColorUtils.parseHexColor(sub.color)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 6.dp)) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(subColor))
                                    Text(sub.name.uppercase(), color = ScopeColors.Slate300, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                }
                                tasks.forEach { task ->
                                    val isSelected = task.id == timer.taskId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isSelected) Modifier.liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = Color.White.copy(alpha = 0.14f), accentColor = subColor, elevation = 6.dp)
                                                else Modifier.clip(RoundedCornerShape(18.dp))
                                            )
                                            .clickable {
                                                FocusTimerService.setSelection(sub.id, sub.name, task.id, task.name, sub.color)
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
                                                .border(1.5.dp, if (isSelected) ScopeColors.Green400 else ScopeColors.Slate500, CircleShape)
                                                .background(if (isSelected) ScopeColors.Green500.copy(alpha = 0.25f) else Color.Transparent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(ScopeColors.Green400))
                                        }
                                        Column {
                                            Text(task.name, color = if (isSelected) Color.White else ScopeColors.Slate200, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                            if (task.deadline != null) {
                                                Text("Due ${dateFmt.format(Date(task.deadline))}", color = ScopeColors.Slate400, fontSize = 10.sp)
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

    // Timer Settings Liquid Glass Modal
    if (showTimePicker && !timer.showSummary && !timer.isAlarmRinging) {
        var customMinutes by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 32.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, chromatic = true, elevation = 24.dp)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Timer Settings", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)

                if (timer.isActive) {
                    Text("ADJUST CURRENT SESSION", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdjustBtn("+5m", ScopeColors.Indigo600.copy(alpha = 0.72f), Color.White, Modifier.weight(1f)) { FocusTimerService.adjustMinutes(context, 5); showTimePicker = false }
                            AdjustBtn("-5m", ScopeColors.GlassMaterialBg, ScopeColors.Slate200, Modifier.weight(1f)) { FocusTimerService.adjustMinutes(context, -5); showTimePicker = false }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdjustBtn("+10m", ScopeColors.Indigo500.copy(alpha = 0.55f), Color.White, Modifier.weight(1f)) { FocusTimerService.adjustMinutes(context, 10); showTimePicker = false }
                            AdjustBtn("-10m", ScopeColors.GlassMaterialBg, ScopeColors.Slate200, Modifier.weight(1f)) { FocusTimerService.adjustMinutes(context, -10); showTimePicker = false }
                        }
                    }
                    Text("Current: ${ceil(timer.timeLeftSeconds / 60.0).toInt()}m remaining", color = ScopeColors.Slate400, fontSize = 12.sp)
                } else {
                    Text("SESSION LENGTH", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PRESET_TIMES.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { min ->
                                    val selected = timer.targetMinutes == min
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .liquidGlass(
                                                cornerRadius = 18.dp,
                                                bevel = 14.dp,
                                                tintColor = if (selected) ScopeColors.Indigo600.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.08f),
                                                accentColor = if (selected) ScopeColors.Indigo300 else null,
                                                elevation = if (selected) 10.dp else 2.dp
                                            )
                                            .clickable { FocusTimerService.setTargetMinutes(min, context); showTimePicker = false }
                                            .padding(vertical = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${min}m", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { customMinutes = it.filter { ch -> ch.isDigit() } },
                            placeholder = { Text("Custom (min)", color = ScopeColors.Slate500) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Black.copy(alpha = 0.28f),
                                unfocusedContainerColor = Color.Black.copy(alpha = 0.20f),
                                focusedBorderColor = Color.White.copy(alpha = 0.45f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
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
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600)
                        ) {
                            Text("Set", color = Color.White)
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PREFERENCES", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = Color.Black.copy(alpha = 0.22f), elevation = 0.dp)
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
                                    .background(if (keepScreenOn) ScopeColors.Yellow500.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(if (keepScreenOn) Icons.Rounded.Bolt else Icons.Rounded.FlashOff, null, tint = if (keepScreenOn) ScopeColors.Yellow300 else ScopeColors.Slate400, modifier = Modifier.size(18.dp))
                            }
                            Text("Keep Screen On", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = onToggleKeepScreenOn,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ScopeColors.Indigo600)
                        )
                    }
                }

                TextButton(onClick = { showTimePicker = false }) {
                    Text("Close", color = ScopeColors.Slate300, fontSize = 15.sp)
                }
            }
        }
    }

    // Session Complete Liquid Glass Summary Modal
    if (timer.showSummary) {
        val verdict = remember(timer.sessionDurationMinutes, completedUnits, difficultyRating, selectedTask, timer.mode) {
            if (timer.mode == TimerMode.FOCUS) ScopeAnalytics.calculateEfficiencyVerdict(selectedTask?.unitType, timer.sessionDurationMinutes, completedUnits, difficultyRating) else null
        }
        val deadlineHealth = remember(selectedTask, completedUnits, timer.sessionDurationMinutes, difficultyRating, timer.mode) {
            if (timer.mode == TimerMode.FOCUS) ScopeAnalytics.calculateDeadlineHealth(selectedTask, completedUnits, timer.sessionDurationMinutes, difficultyRating) else null
        }
        val todaySessions = remember(sessions) {
            val today = ScopeAnalytics.startOfDayMs()
            sessions.filter { it.timestamp >= today && !it.isRevisionSession }
        }

        Dialog(onDismissRequest = {}) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 32.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, accentColor = themeColor, chromatic = true, elevation = 26.dp)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Session Complete", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(if (timer.mode == TimerMode.FOCUS) selectedTask?.name ?: "Focus Session" else "Revision Session Logged", color = ScopeColors.Slate300, fontSize = 13.sp)
                }

                if (timer.mode == TimerMode.FOCUS) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("UNITS COMPLETED", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            Box(
                                modifier = Modifier.size(46.dp).liquidGlass(cornerRadius = 23.dp, bevel = 14.dp, tintColor = Color.White.copy(alpha = 0.10f), elevation = 4.dp).clickable { completedUnits = (completedUnits - 1).coerceAtLeast(0) },
                                contentAlignment = Alignment.Center
                            ) { Text("-", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light) }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(92.dp)) {
                                BasicTextField(
                                    value = completedUnits.toString(),
                                    onValueChange = { value -> completedUnits = value.filter { it.isDigit() }.toIntOrNull() ?: 0 },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = TextStyle(color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center),
                                    cursorBrush = SolidColor(ScopeColors.Indigo300)
                                )
                                Text((selectedTask?.unitType?.label ?: "Units").uppercase(), color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier.size(46.dp).liquidGlass(cornerRadius = 23.dp, bevel = 14.dp, tintColor = Color.White.copy(alpha = 0.10f), elevation = 4.dp).clickable { completedUnits++ },
                                contentAlignment = Alignment.Center
                            ) { Text("+", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light) }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = Color.Black.copy(alpha = 0.24f), elevation = 0.dp).padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("DIFFICULTY", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            (1..5).forEach { star ->
                                Icon(Icons.Rounded.Star, "Difficulty $star", tint = if (star <= difficultyRating) ScopeColors.Yellow400 else Color.White.copy(alpha = 0.16f), modifier = Modifier.size(34.dp).clickable { difficultyRating = star })
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(when { difficultyRating <= 2 -> "Easy (1x)"; difficultyRating == 3 -> "Moderate (1.5x)"; else -> "Hard (3x)" }, color = ScopeColors.Slate300, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }

                    if (verdict != null) {
                        val (vCol, vIcon) = when (verdict.type) {
                            EfficiencyType.HIGH -> ScopeColors.Green300 to Icons.Rounded.RocketLaunch
                            EfficiencyType.LOW -> ScopeColors.Red300 to Icons.Rounded.Speed
                            EfficiencyType.MODERATE -> ScopeColors.Yellow300 to Icons.Rounded.Balance
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = vCol.copy(alpha = 0.18f), accentColor = vCol, elevation = 6.dp).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(vCol.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                Icon(vIcon, null, tint = vCol, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text(verdict.rating, color = vCol, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(verdict.message, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                    } else if (deadlineHealth != null) {
                        val isRisk = deadlineHealth.status == "risk"
                        val isExc = deadlineHealth.status == "excellent"
                        val dCol = when { isRisk -> ScopeColors.Red300; isExc -> ScopeColors.Purple400; else -> ScopeColors.Green300 }
                        Row(
                            modifier = Modifier.fillMaxWidth().liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = dCol.copy(alpha = 0.18f), accentColor = dCol, elevation = 6.dp).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(when { isRisk -> Icons.Rounded.Warning; isExc -> Icons.Rounded.LocalFireDepartment; else -> Icons.AutoMirrored.Rounded.TrendingUp }, null, tint = dCol, modifier = Modifier.size(22.dp))
                            Column {
                                Text(if (isRisk) "Projected Delay" else "Deadline Impact", color = dCol, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${if (deadlineHealth.impactDays > 0) "+" else ""}${deadlineHealth.impactDays} Days ${if (isRisk) "(Slipping)" else "(Banking Time)"}", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                    }
                } else {
                    Text("SELECT WHAT YOU REVISED TODAY:", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Column(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (todaySessions.isEmpty()) {
                            Text("No focus sessions recorded today.", color = ScopeColors.Slate400, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center)
                        } else {
                            todaySessions.forEach { s ->
                                val sub = subjects.firstOrNull { it.id == s.subjectId }
                                val task = sub?.tasks?.firstOrNull { it.id == s.taskId }
                                val checked = revisedIds.contains(s.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidGlass(cornerRadius = 14.dp, bevel = 10.dp, tintColor = if (checked) ScopeColors.Indigo500.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.20f), elevation = 0.dp)
                                        .clickable { revisedIds = if (checked) revisedIds - s.id else revisedIds + s.id }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).background(if (checked) ScopeColors.Indigo500 else Color.Transparent).border(1.5.dp, if (checked) ScopeColors.Indigo400 else ScopeColors.Slate400, RoundedCornerShape(5.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                    Column {
                                        Text(task?.name ?: "Unknown Task", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("${sub?.name ?: ""} • ${s.durationMinutes}m", color = ScopeColors.Slate300, fontSize = 11.sp)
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
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        FocusTimerService.dismissSummary(context)
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text(if (timer.mode == TimerMode.FOCUS) "Save Session" else "Complete Revision", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun AdjustBtn(label: String, tint: Color, textColor: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .liquidGlass(cornerRadius = 18.dp, bevel = 14.dp, tintColor = tint, elevation = 6.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}
