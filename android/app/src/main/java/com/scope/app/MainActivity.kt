package com.scope.app

import android.Manifest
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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scope.app.service.FocusTimerService
import com.scope.app.ui.components.AmbientBackground
import com.scope.app.ui.components.BrandLogo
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

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional permission handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            ScopeTheme {
                ScopeRoot(
                    activity = this,
                    onMinimize = { moveTaskToBack(true) },
                    onExit = { finish() }
                )
            }
        }
    }
}

@Composable
private fun ScopeRoot(
    activity: ComponentActivity,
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

    LaunchedEffect(isTimerRunning, currentView) {
        isNavHidden = currentView == AppView.FOCUS && isTimerRunning
    }

    // Native Keep Screen On window flag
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

    // Native Android Back Handling matching App.tsx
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

        if (currentView == AppView.DASHBOARD) {
            AmbientBackground()
        }

        Row(modifier = Modifier.fillMaxSize()) {
            // Wide screen Sidebar matching Sidebar.tsx
            if (isWideScreen) {
                ScopeSidebar(
                    currentView = currentView,
                    onSelect = { view ->
                        vm.setCurrentView(view)
                        if (view == AppView.DASHBOARD) vm.setActiveSubjectId(null)
                    }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (currentView) {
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

        // Liquid-Glass Bottom Navigation (compact screens)
        if (!isWideScreen) {
            AnimatedVisibility(
                visible = !isNavHidden,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ScopeBottomNav(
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
            containerColor = ScopeColors.Surface,
            title = { Text("Season Reset", color = Color.White) },
            text = { Text(msg, color = ScopeColors.Slate300) },
            confirmButton = {
                TextButton(onClick = vm::clearSeasonResetAlert) { Text("Got it", color = ScopeColors.Indigo300) }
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
private fun ScopeBottomNav(currentView: AppView, onSelect: (AppView) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ScopeColors.Background.copy(alpha = 0.88f))
            .navigationBarsPadding()
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ScopeColors.SurfaceVariant.copy(alpha = 0.6f)))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NAV_ITEMS.forEach { item ->
                val selected = currentView == item.view
                Row(
                    modifier = Modifier
                        .animateContentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (selected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f))
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            } else {
                                Modifier.padding(10.dp)
                            }
                        )
                        .clickable { onSelect(item.view) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected) Color.White else ScopeColors.Slate500,
                        modifier = Modifier.size(24.dp)
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(item.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeSidebar(currentView: AppView, onSelect: (AppView) -> Unit) {
    Column(
        modifier = Modifier
            .width(236.dp)
            .fillMaxHeight()
            .background(ScopeColors.Background.copy(alpha = 0.95f))
            .border(width = 1.dp, color = ScopeColors.SurfaceVariant.copy(alpha = 0.6f))
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BrandLogo(textSize = 24, modifier = Modifier.padding(bottom = 24.dp, start = 4.dp))
        NAV_ITEMS.forEach { item ->
            val selected = currentView == item.view
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) ScopeColors.Indigo600.copy(alpha = 0.18f) else Color.Transparent)
                    .then(if (selected) Modifier.border(1.dp, ScopeColors.Indigo500.copy(alpha = 0.35f), RoundedCornerShape(16.dp)) else Modifier)
                    .clickable { onSelect(item.view) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(item.icon, null, tint = if (selected) ScopeColors.Indigo300 else ScopeColors.Slate500, modifier = Modifier.size(22.dp))
                Text(item.label, color = if (selected) Color.White else ScopeColors.Slate400, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
