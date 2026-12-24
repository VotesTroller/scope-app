package com.scope.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scope.app.service.FocusTimerService
import com.scope.app.ui.components.AmbientBackground
import com.scope.app.ui.components.BrandLogo
import com.scope.app.ui.components.liquidGlass
import com.scope.app.ui.screens.DashboardScreen
import com.scope.app.ui.screens.FocusScreen
import com.scope.app.ui.screens.ProfileScreen
import com.scope.app.ui.screens.StatisticsScreen
import com.scope.app.ui.screens.TermsOverlay
import com.scope.app.ui.theme.ScopeColors
import com.scope.app.ui.theme.ScopeTheme
import com.scope.app.viewmodel.AppView
import com.scope.app.viewmodel.ScopeViewModel

class MainActivity : ComponentActivity() {

    private var openFocusTrigger by mutableIntStateOf(0)

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional permission handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra(FocusTimerService.EXTRA_OPEN_FOCUS, false) == true) {
            openFocusTrigger++
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            ScopeTheme {
                ScopeRoot(
                    activity = this,
                    openFocusTrigger = openFocusTrigger,
                    onMinimize = { moveTaskToBack(true) },
                    onExit = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(FocusTimerService.EXTRA_OPEN_FOCUS, false)) {
            openFocusTrigger++
        }
    }
}

@Composable
private fun ScopeRoot(
    activity: ComponentActivity,
    openFocusTrigger: Int,
    onMinimize: () -> Unit,
    onExit: () -> Unit,
    vm: ScopeViewModel = viewModel()
) {
    val context = LocalContext.current
    val subjects by vm.subjects.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val profile by vm.profile.collectAsState()
    val settings by vm.settings.collectAsState()
    val authUser by vm.authUser.collectAsState()
    val lastSynced by vm.lastSynced.collectAsState()
    val currentView by vm.currentView.collectAsState()
    val activeSubjectId by vm.activeSubjectId.collectAsState()
    val showTerms by vm.showTerms.collectAsState()
    val seasonResetAlert by vm.seasonResetAlert.collectAsState()
    val authLoading by vm.authLoading.collectAsState()
    val syncMessage by vm.syncMessage.collectAsState()
    val foundBackupDate by vm.foundBackupDate.collectAsState()
    val toastMessage by vm.toastMessage.collectAsState()
    val timer by FocusTimerService.state.collectAsState()

    val isTimerRunning = timer.isActive && !timer.isPaused
    var isNavHidden by remember { mutableStateOf(false) }
    val stateHolder = rememberSaveableStateHolder()

    LaunchedEffect(openFocusTrigger) {
        if (openFocusTrigger > 0) vm.setCurrentView(AppView.FOCUS)
    }

    LaunchedEffect(timer.isAlarmRinging) {
        if (timer.isAlarmRinging) vm.setCurrentView(AppView.FOCUS)
    }

    LaunchedEffect(isTimerRunning, currentView) {
        isNavHidden = currentView == AppView.FOCUS && isTimerRunning
    }

    DisposableEffect(isTimerRunning, settings.keepScreenOn, currentView) {
        if (currentView == AppView.FOCUS && isTimerRunning && settings.keepScreenOn) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.clearToast()
        }
    }

    BackHandler {
        when {
            isTimerRunning -> onMinimize()
            showTerms -> vm.setShowTerms(false)
            activeSubjectId != null -> vm.setActiveSubjectId(null)
            currentView != AppView.DASHBOARD -> vm.setCurrentView(AppView.DASHBOARD)
            else -> onExit()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ScopeColors.Background)) {
        val isWideScreen = maxWidth >= 840.dp

        // Persistent Liquid Glass refraction backdrop across all screens
        AmbientBackground(dimmed = currentView == AppView.FOCUS)

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen) {
                ScopeLiquidSidebar(
                    currentView = currentView,
                    onSelect = { view ->
                        vm.setCurrentView(view)
                        if (view == AppView.DASHBOARD) vm.setActiveSubjectId(null)
                    }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Crossfade(
                    targetState = currentView,
                    animationSpec = tween(durationMillis = 190),
                    label = "tabTransition"
                ) { view ->
                    stateHolder.SaveableStateProvider(view.name) {
                        when (view) {
                            AppView.DASHBOARD -> DashboardScreen(
                                subjects = subjects,
                                sessions = sessions,
                                activeSubjectId = activeSubjectId,
                                isWideScreen = isWideScreen,
                                onSelectSubject = vm::setActiveSubjectId,
                                onAddSubject = vm::addSubject,
                                onDeleteSubject = vm::deleteSubject,
                                onAddTask = vm::addTask,
                                onUpdateTask = vm::updateTask,
                                onDeleteTask = vm::deleteTask
                            )
                            AppView.FOCUS -> FocusScreen(
                                subjects = subjects,
                                sessions = sessions,
                                keepScreenOn = settings.keepScreenOn,
                                isNavHidden = isNavHidden,
                                isWideScreen = isWideScreen,
                                onToggleKeepScreenOn = { enabled -> vm.updateSettings { it.copy(keepScreenOn = enabled) } },
                                onRevealNav = { isNavHidden = false },
                                onHideNav = { if (isTimerRunning) isNavHidden = true },
                                onSessionComplete = vm::completeFocusSession,
                                onRevisionComplete = vm::completeRevisionSession
                            )
                            AppView.STATISTICS -> StatisticsScreen(
                                sessions = sessions,
                                subjects = subjects,
                                settings = settings,
                                authUser = authUser,
                                lastSynced = lastSynced,
                                isLoadingCloud = authLoading,
                                syncMessage = syncMessage,
                                isWideScreen = isWideScreen,
                                onManualAdd = vm::addManualSession,
                                onManualRevision = vm::addManualRevision,
                                onUpdateSession = vm::updateExistingSession,
                                onDeleteSession = vm::deleteSession,
                                onResetSubject = vm::resetSubjectProgress,
                                onUpdateSettings = vm::updateSettings,
                                onImportJson = vm::importBackupJson,
                                onSignIn = vm::signIn,
                                onSignUp = vm::signUp,
                                onSignOut = vm::signOut,
                                onBackup = { vm.backupToCloud(false) },
                                onRestore = vm::restoreFromCloud
                            )
                            AppView.PROFILE -> ProfileScreen(
                                sessions = sessions,
                                subjects = subjects,
                                profile = profile,
                                authUser = authUser,
                                isLoading = authLoading,
                                statusMessage = syncMessage,
                                foundBackupDate = foundBackupDate,
                                isWideScreen = isWideScreen,
                                onSignIn = vm::signIn,
                                onSignUp = vm::signUp,
                                onSignOut = vm::signOut,
                                onUpdateName = vm::updateDisplayName,
                                onRestoreBackup = vm::restoreFromCloud,
                                onDismissBackupPrompt = vm::dismissRestorePrompt,
                                onOpenTerms = { vm.setShowTerms(true) }
                            )
                        }
                    }
                }
            }
        }

        // Floating iOS 26 Liquid Glass Pill Dock (OpenBlast Blueprint)
        if (!isWideScreen) {
            AnimatedVisibility(
                visible = !isNavHidden,
                enter = slideInVertically(animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                exit = slideOutVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ScopeLiquidDock(
                    currentView = currentView,
                    onSelect = { view ->
                        vm.setCurrentView(view)
                        if (view == AppView.DASHBOARD) vm.setActiveSubjectId(null)
                    }
                )
            }
        }

        if (showTerms) {
            TermsOverlay(onClose = { vm.setShowTerms(false) })
        }
    }

    seasonResetAlert?.let { msg ->
        AlertDialog(
            onDismissRequest = vm::clearSeasonResetAlert,
            containerColor = ScopeColors.SurfaceModal,
            title = { Text("Season Reset", color = Color.White) },
            text = { Text(msg, color = ScopeColors.Slate300) },
            confirmButton = {
                TextButton(onClick = vm::clearSeasonResetAlert) { Text("Got it", color = ScopeColors.Indigo200) }
            }
        )
    }
}

private data class NavItem(val view: AppView, val label: String, val icon: ImageVector)

private val NAV_ITEMS = listOf(
    NavItem(AppView.DASHBOARD, "Dashboard", Icons.Rounded.Home),
    NavItem(AppView.FOCUS, "Focus", Icons.Rounded.TrackChanges),
    NavItem(AppView.STATISTICS, "Statistics", Icons.Rounded.BarChart),
    NavItem(AppView.PROFILE, "Profile", Icons.Rounded.Person)
)

@Composable
private fun ScopeLiquidDock(currentView: AppView, onSelect: (AppView) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .liquidGlass(
                    cornerRadius = 33.dp,
                    bevel = 22.dp,
                    tintColor = ScopeColors.GlassMaterialBg,
                    chromatic = true,
                    elevation = 20.dp,
                    rimAlphaScale = 1.15f
                )
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NAV_ITEMS.forEach { item ->
                val selected = currentView == item.view
                Row(
                    modifier = Modifier
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                        .then(
                            if (selected) {
                                Modifier
                                    .liquidGlass(
                                        cornerRadius = 24.dp,
                                        bevel = 16.dp,
                                        tintColor = Color.White.copy(alpha = 0.14f),
                                        accentColor = ScopeColors.Indigo400,
                                        elevation = 6.dp,
                                        rimAlphaScale = 1.1f
                                    )
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(item.view)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected) Color.White else ScopeColors.Slate400,
                        modifier = Modifier.size(22.dp)
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            item.label,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.1.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeLiquidSidebar(currentView: AppView, onSelect: (AppView) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
            .width(228.dp)
            .fillMaxHeight()
            .liquidGlass(
                cornerRadius = 30.dp,
                bevel = 22.dp,
                tintColor = ScopeColors.GlassMaterialBg,
                chromatic = true,
                elevation = 18.dp
            )
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BrandLogo(textSize = 24, modifier = Modifier.padding(bottom = 22.dp, start = 4.dp, top = 6.dp))
        NAV_ITEMS.forEach { item ->
            val selected = currentView == item.view
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (selected) {
                            Modifier.liquidGlass(
                                cornerRadius = 18.dp,
                                bevel = 14.dp,
                                tintColor = ScopeColors.Indigo500.copy(alpha = 0.24f),
                                accentColor = ScopeColors.Indigo400,
                                elevation = 6.dp
                            )
                        } else {
                            Modifier.clip(RoundedCornerShape(18.dp))
                        }
                    )
                    .clickable {
                        if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(item.view)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(item.icon, null, tint = if (selected) Color.White else ScopeColors.Slate400, modifier = Modifier.size(22.dp))
                Text(item.label, color = if (selected) Color.White else ScopeColors.Slate300, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}
