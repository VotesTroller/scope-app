package com.scope.app.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.scope.app.data.Achievement
import com.scope.app.data.AchievementIcon
import com.scope.app.data.AchievementTier
import com.scope.app.data.AuthUser
import com.scope.app.data.FocusSession
import com.scope.app.data.RankTier
import com.scope.app.data.ScopeAnalytics
import com.scope.app.data.Subject
import com.scope.app.data.UserProfile
import com.scope.app.ui.components.liquidGlass
import com.scope.app.ui.theme.ScopeColors
import com.scope.app.util.ColorUtils

@Composable
fun ProfileScreen(
    sessions: List<FocusSession>,
    subjects: List<Subject>,
    profile: UserProfile,
    authUser: AuthUser?,
    isLoading: Boolean,
    statusMessage: String,
    foundBackupDate: String?,
    isWideScreen: Boolean,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onUpdateName: (String) -> Unit,
    onRestoreBackup: () -> Unit,
    onDismissBackupPrompt: () -> Unit,
    onOpenTerms: () -> Unit
) {
    val mastery = remember(sessions, profile.seasonPenalty) {
        ScopeAnalytics.calculateMasteryStats(sessions, profile.seasonPenalty)
    }
    val peakDailyHours = remember(sessions) { ScopeAnalytics.calculatePeakDailyHours(sessions) }
    val achievements = remember(sessions, subjects) { ScopeAnalytics.calculateAchievements(sessions, subjects) }

    var isEditingName by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf("") }
    var selectedAchievementId by remember { mutableStateOf<String?>(null) }

    var isSignUpMode by remember { mutableStateOf(false) }
    var authName by remember { mutableStateOf("") }
    var authEmail by remember { mutableStateOf("") }
    var authPass by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Glass Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Profile", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                if (mastery.level >= 50) {
                    Icon(Icons.Rounded.WorkspacePremium, null, tint = ScopeColors.Yellow400, modifier = Modifier.size(20.dp))
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .liquidGlass(cornerRadius = 20.dp, bevel = 14.dp, tintColor = ScopeColors.GlassMaterialBg, elevation = 6.dp)
                    .clickable(onClick = onOpenTerms),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Info, contentDescription = "Terms & Conditions", tint = ScopeColors.Slate200, modifier = Modifier.size(20.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (isWideScreen) 48.dp else 132.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (authUser != null) {
                // User Info Glass Card
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 28.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = ScopeColors.Indigo500, elevation = 14.dp)
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(ScopeColors.Indigo500, ScopeColors.Purple600)))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(profile.displayName.firstOrNull()?.uppercase() ?: "S", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                if (isEditingName) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = tempName,
                                            onValueChange = { tempName = it },
                                            singleLine = true,
                                            modifier = Modifier.width(140.dp),
                                            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.Black.copy(alpha = 0.25f), unfocusedContainerColor = Color.Black.copy(alpha = 0.2f), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                        )
                                        IconButton(onClick = { onUpdateName(tempName); isEditingName = false }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.Check, null, tint = ScopeColors.Green400)
                                        }
                                        IconButton(onClick = { isEditingName = false }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.Close, null, tint = ScopeColors.Red400)
                                        }
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(profile.displayName, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Edit name",
                                            tint = ScopeColors.Slate300,
                                            modifier = Modifier.size(16.dp).clickable { tempName = profile.displayName; isEditingName = true }
                                        )
                                    }
                                }
                                Text(authUser.email, color = ScopeColors.Slate300.copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .liquidGlass(cornerRadius = 19.dp, bevel = 12.dp, tintColor = Color.White.copy(alpha = 0.08f), elevation = 4.dp)
                                .clickable(onClick = onSignOut),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Logout", tint = ScopeColors.Slate200, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Mastery Rank Glass Card (chromatic!)
                item {
                    val rankColor = ColorUtils.parseHexColor(mastery.rankColorHex)
                    val rankIcon = when (mastery.rankTier) {
                        RankTier.GRANDMASTER -> Icons.Rounded.WorkspacePremium
                        RankTier.MASTER -> Icons.Rounded.Person
                        RankTier.HEROIC -> Icons.Rounded.MilitaryTech
                        RankTier.SPECIALIST -> Icons.Rounded.Speed
                        RankTier.SCHOLAR -> Icons.Rounded.School
                        RankTier.APPRENTICE -> Icons.Rounded.Hardware
                        RankTier.NOVICE -> Icons.Rounded.Spa
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                cornerRadius = 30.dp,
                                bevel = 22.dp,
                                tintColor = rankColor.copy(alpha = 0.16f),
                                accentColor = rankColor,
                                chromatic = true,
                                elevation = 18.dp
                            )
                            .padding(22.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column {
                                Text("CURRENT RANK", color = rankColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(rankIcon, null, tint = rankColor, modifier = Modifier.size(26.dp))
                                    Text(mastery.rankTitle, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${mastery.level}", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black, lineHeight = 36.sp)
                                Text("LEVEL", color = ScopeColors.Slate300, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Progress to Lvl ${mastery.level + 1}", color = ScopeColors.Slate300, fontSize = 12.sp)
                            Text("${mastery.xpToNext} XP left", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.35f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((mastery.progressPercent / 100f).coerceIn(0f, 1f))
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(rankColor)
                            )
                        }
                        if (mastery.level < 100) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("NEXT: ", color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(mastery.nextRankTitle, color = ScopeColors.Slate200, fontSize = 11.sp)
                                Icon(Icons.Rounded.ArrowUpward, null, tint = ScopeColors.Slate300, modifier = Modifier.size(13.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(Color.White.copy(alpha = 0.14f)))
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Shield, null, tint = ScopeColors.Slate300, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                            Text(
                                "Season Reset: Your rank decays by 20 levels at the start of every month. Consistency is key to maintaining your status.",
                                color = ScopeColors.Slate300.copy(alpha = 0.85f),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Stats 3-col Glass Grid
                item {
                    val xpFormatted = if (mastery.totalXP >= 10000) String.format("%.1fk", mastery.totalXP / 1000.0) else "${mastery.totalXP}"
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MiniStatCard("STREAK", "${profile.highestStreak}d", ScopeColors.Amber400, Icons.Rounded.LocalFireDepartment, Modifier.weight(1f))
                        MiniStatCard("PEAK DAY", "${peakDailyHours}h", ScopeColors.Indigo300, Icons.Rounded.Landscape, Modifier.weight(1f))
                        MiniStatCard("TOTAL XP", xpFormatted, ScopeColors.Purple400, Icons.Rounded.AutoAwesome, Modifier.weight(1f))
                    }
                }

                // Achievements Glass Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Achievements", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val cols = if (maxWidth >= 600.dp) 4 else 2
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                achievements.chunked(cols).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        row.forEach { ach ->
                                            AchievementCard(
                                                achievement = ach,
                                                isExpanded = selectedAchievementId == ach.id,
                                                onClick = { selectedAchievementId = if (selectedAchievementId == ach.id) null else ach.id },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(cols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Logged-Out Sync Profile Liquid Glass Screen
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .liquidGlass(cornerRadius = 26.dp, bevel = 20.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = ScopeColors.Indigo400, chromatic = true, elevation = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Cloud, null, tint = ScopeColors.Indigo300, modifier = Modifier.size(38.dp))
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 24.dp)) {
                            Text("Sync Profile", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Sign in to track your mastery rank, seasonal decay, and sync your data across devices.",
                                color = ScopeColors.Slate300.copy(alpha = 0.8f),
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(cornerRadius = 30.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBg, chromatic = true, elevation = 18.dp)
                                .padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Glass Sign In / Sign Up segmented switch
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(cornerRadius = 16.dp, bevel = 12.dp, tintColor = Color.Black.copy(alpha = 0.25f), elevation = 0.dp)
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (!isSignUpMode) Modifier.liquidGlass(cornerRadius = 12.dp, bevel = 10.dp, tintColor = Color.White.copy(alpha = 0.14f), elevation = 4.dp)
                                            else Modifier.clip(RoundedCornerShape(12.dp))
                                        )
                                        .clickable { isSignUpMode = false }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Sign In", color = if (!isSignUpMode) Color.White else ScopeColors.Slate400, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (isSignUpMode) Modifier.liquidGlass(cornerRadius = 12.dp, bevel = 10.dp, tintColor = Color.White.copy(alpha = 0.14f), elevation = 4.dp)
                                            else Modifier.clip(RoundedCornerShape(12.dp))
                                        )
                                        .clickable { isSignUpMode = true }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Sign Up", color = if (isSignUpMode) Color.White else ScopeColors.Slate400, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            if (isSignUpMode) {
                                OutlinedTextField(
                                    value = authName,
                                    onValueChange = { authName = it },
                                    placeholder = { Text("Full Name", color = ScopeColors.Slate500) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.Black.copy(alpha = 0.28f), unfocusedContainerColor = Color.Black.copy(alpha = 0.20f), focusedBorderColor = Color.White.copy(alpha = 0.45f), unfocusedBorderColor = Color.White.copy(alpha = 0.16f), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                            }

                            OutlinedTextField(
                                value = authEmail,
                                onValueChange = { authEmail = it },
                                placeholder = { Text("Email Address", color = ScopeColors.Slate500) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.Black.copy(alpha = 0.28f), unfocusedContainerColor = Color.Black.copy(alpha = 0.20f), focusedBorderColor = Color.White.copy(alpha = 0.45f), unfocusedBorderColor = Color.White.copy(alpha = 0.16f), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                            )

                            OutlinedTextField(
                                value = authPass,
                                onValueChange = { authPass = it },
                                placeholder = { Text("Password", color = ScopeColors.Slate500) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.Black.copy(alpha = 0.28f), unfocusedContainerColor = Color.Black.copy(alpha = 0.20f), focusedBorderColor = Color.White.copy(alpha = 0.45f), unfocusedBorderColor = Color.White.copy(alpha = 0.16f), focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                            )

                            if (statusMessage.isNotBlank()) {
                                val isErr = statusMessage.contains("Error", true) || statusMessage.contains("fail", true) || statusMessage.contains("Please", true)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidGlass(cornerRadius = 12.dp, bevel = 10.dp, tintColor = Color.Black.copy(alpha = 0.26f), elevation = 0.dp)
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(statusMessage, color = if (isErr) ScopeColors.Red300 else ScopeColors.Emerald300, fontSize = 12.sp, textAlign = TextAlign.Center)
                                }
                            }

                            Button(
                                onClick = {
                                    if (isSignUpMode) onSignUp(authEmail, authPass, authName)
                                    else onSignIn(authEmail, authPass)
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600),
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            ) {
                                if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                else Text(if (isSignUpMode) "Create Account" else "Sign In", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                Text("By continuing, you agree to our ", color = ScopeColors.Slate400, fontSize = 10.sp)
                                Text(
                                    "Terms & Conditions",
                                    color = ScopeColors.Indigo200,
                                    fontSize = 10.sp,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.clickable(onClick = onOpenTerms)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (foundBackupDate != null) {
        Dialog(onDismissRequest = onDismissBackupPrompt) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 32.dp, bevel = 22.dp, tintColor = ScopeColors.GlassMaterialBgStrong, accentColor = ScopeColors.Indigo400, chromatic = true, elevation = 24.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(62.dp).liquidGlass(cornerRadius = 31.dp, bevel = 14.dp, tintColor = ScopeColors.Indigo500.copy(alpha = 0.22f), elevation = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Cloud, null, tint = ScopeColors.Indigo200, modifier = Modifier.size(30.dp))
                }
                Text("Backup Found", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Text(
                    "We found a backup from $foundBackupDate. Would you like to restore your data?",
                    color = ScopeColors.Slate300,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRestoreBackup,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ScopeColors.Indigo600),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore Now", fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(onClick = onDismissBackupPrompt) {
                    Text("Cancel", color = ScopeColors.Slate300)
                }
            }
        }
    }
}

@Composable
private fun MiniStatCard(label: String, value: String, color: Color, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .liquidGlass(cornerRadius = 22.dp, bevel = 16.dp, tintColor = ScopeColors.GlassMaterialBg, accentColor = color, elevation = 10.dp)
            .padding(vertical = 18.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, color = ScopeColors.Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AchievementCard(
    achievement: Achievement,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locked = !achievement.isUnlocked
    val (tint, iconCol, chromatic) = if (locked) {
        Triple(ScopeColors.GlassMaterialBgSubtle, ScopeColors.Slate400, false)
    } else when (achievement.tier) {
        AchievementTier.BRONZE -> Triple(Color(0xFF78350F).copy(alpha = 0.30f), ScopeColors.Amber500, false)
        AchievementTier.SILVER -> Triple(ScopeColors.Slate400.copy(alpha = 0.16f), ScopeColors.Slate200, false)
        AchievementTier.GOLD -> Triple(Color(0xFF713F12).copy(alpha = 0.34f), ScopeColors.Yellow400, true)
        AchievementTier.PLATINUM -> Triple(Color(0xFF312E81).copy(alpha = 0.40f), ScopeColors.Indigo200, true)
        AchievementTier.COMMON -> Triple(ScopeColors.GlassMaterialBg, ScopeColors.Slate200, false)
    }

    val iconVec = when (achievement.icon) {
        AchievementIcon.SHIELD -> Icons.Rounded.Shield
        AchievementIcon.SWORD -> Icons.Rounded.MilitaryTech
        AchievementIcon.SPARKLES -> Icons.Rounded.AutoAwesome
        AchievementIcon.CROWN -> Icons.Rounded.WorkspacePremium
        AchievementIcon.TARGET -> Icons.Rounded.TrackChanges
        AchievementIcon.FLAME -> Icons.Rounded.LocalFireDepartment
        AchievementIcon.ZAP -> Icons.Rounded.Bolt
        AchievementIcon.SUNRISE -> Icons.Rounded.WbTwilight
        AchievementIcon.MOON -> Icons.Rounded.NightsStay
        AchievementIcon.CALENDAR -> Icons.Rounded.CalendarToday
        AchievementIcon.MEDAL -> Icons.Rounded.MilitaryTech
        AchievementIcon.TROPHY -> Icons.Rounded.EmojiEvents
    }

    Box(
        modifier = modifier
            .height(144.dp)
            .liquidGlass(
                cornerRadius = 22.dp,
                bevel = 16.dp,
                tintColor = tint,
                accentColor = if (locked) null else iconCol,
                chromatic = chromatic,
                elevation = if (locked) 4.dp else 12.dp
            )
            .alpha(if (locked) 0.70f else 1f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .liquidGlass(cornerRadius = 23.dp, bevel = 12.dp, tintColor = if (locked) Color.Black.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f), elevation = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(if (locked) Icons.Rounded.Lock else iconVec, null, tint = if (locked) ScopeColors.Slate400 else iconCol, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                achievement.title.uppercase(),
                color = if (locked) ScopeColors.Slate300 else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (locked && achievement.maxProgress > 1) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((achievement.progress.toFloat() / achievement.maxProgress).coerceIn(0f, 1f))
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(ScopeColors.Slate300)
                    )
                }
                Text("${achievement.progress}/${achievement.maxProgress}", color = ScopeColors.Slate400, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 3.dp))
            }
        }

        if (isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(achievement.title, color = if (locked) ScopeColors.Slate300 else iconCol, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(4.dp))
                Text(achievement.description, color = ScopeColors.Slate300, fontSize = 10.sp, lineHeight = 13.sp, textAlign = TextAlign.Center)
            }
        }
    }
}
