package com.scope.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scope.app.ui.components.AmbientBackground
import com.scope.app.ui.components.liquidGlass
import com.scope.app.ui.theme.ScopeColors

@Composable
fun TermsOverlay(onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .liquidGlass(
                    cornerRadius = 30.dp,
                    bevel = 22.dp,
                    tintColor = ScopeColors.GlassMaterialBgStrong,
                    chromatic = true,
                    elevation = 22.dp
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = ScopeColors.Indigo300, modifier = Modifier.size(20.dp))
                    Text("Terms & Conditions", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ScopeColors.Slate300)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column {
                    Text("Terms and Conditions", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("LAST UPDATED: JANUARY 8, 2026", color = ScopeColors.Slate400, fontSize = 11.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.sp)
                }

                TermsBody(
                    "Welcome to Scope! Please read these Terms and Conditions (\"Terms\", \"Terms of Service\") carefully before using the Scope mobile application and website (collectively, the \"Service\") operated by Sangeeth (\"us\", \"we\", or \"our\").\n\nBy accessing or using the Service, you agree to be bound by these Terms. If you disagree with any part of the terms, you may not access the Service."
                )

                TermsSection("1. Accounts and Eligibility",
                    "1.1 Account Creation\nTo access certain features of the Service, you may be required to create an account using a valid email address. You are responsible for safeguarding your login credentials and for any activities or actions under your password.\n\n1.2 Age Limitation\nThe Service is not intended for individuals under the age of 13. By using Scope, you verify that you are at least 13 years of age (or the age of digital consent in your country). We do not knowingly collect personal information from children under 13.")

                TermsSection("2. The \"Path to Mastery\" (Gamification)",
                    "Scope utilizes a gamified system involving Experience Points (XP), Levels, Ranks (e.g., \"Grandmaster\"), and virtual Badges.\n\n• No Monetary Value: XP, Ranks, Badges, and other virtual rewards have no real-world monetary value and cannot be exchanged for cash.\n• Seasonal Decay (The Reset Mechanic): At the start of each calendar month, your Level and/or Rank may automatically decrease. This is a deliberate core feature designed to encourage consistency, not a technical error or data loss.\n• Modifications: We reserve the right to modify leveling logic, XP values, or achievement criteria at any time to balance the application.")

                TermsSection("3. Algorithmic Disclaimers (Metrics & Scores)",
                    "The Service employs proprietary algorithms to generate productivity metrics including \"Activity Index,\" \"Efficiency Score,\" and \"Retention Meter.\"\n\n• Estimations Only: These metrics are mathematical estimations based on your input patterns and are not scientifically verified medical, psychological, or academic assessments.\n• No Academic Guarantee: A \"Green/Safe\" status or high Efficiency Score does not guarantee retention of material or exam success.\n• Algorithm Changes: Formulas may be updated at any time and can cause scores to fluctuate.")

                TermsSection("4. System Reliability and Data Sync",
                    "4.1 Cloud Synchronization\nScope uses cloud services (Firebase) to synchronize your study data across multiple devices. Offline entries sync when connectivity returns. You are encouraged to maintain your own JSON backups of critical schedules.\n\n4.2 Timers and Notifications\nMobile operating systems may manage background processes to save battery life. Scope is not responsible for missed study sessions or deadlines caused by device-specific battery optimization settings.")

                TermsSection("5. User Content and Conduct",
                    "You represent that you own or have the right to use content you input (Subject Names, Tasks, Notes). You must not reverse engineer the app, manipulate the XP/Leveling system via scripts or exploits, or upload malicious code.")

                TermsSection("6. Easter Eggs and Hidden Features",
                    "The Service contains hidden features, visual rewards, and unlockable achievements known as \"Easter Eggs.\" We are under no obligation to reveal unlock criteria and may disable or change them at any time.")

                TermsSection("7. Intellectual Property",
                    "The Service and its original content (including the \"Scope\" brand, \"Path to Mastery\" concept, logo, visual badge designs, and software code) remain the exclusive property of Sangeeth Kamalasan, protected by copyright and other laws of India and foreign countries.")

                TermsSection("8. Limitation of Liability",
                    "In no event shall Sangeeth or affiliates be liable for any indirect, incidental, special, consequential, or punitive damages resulting from your use of or inability to use the Service, unauthorized server access, or software bugs.")

                TermsSection("9. Disclaimer of Warranties",
                    "The Service is provided on an \"AS IS\" and \"AS AVAILABLE\" basis without warranties of any kind, whether express or implied.")

                TermsSection("10. Governing Law",
                    "These Terms shall be governed and construed in accordance with the laws of India, without regard to its conflict of law provisions.")

                TermsSection("11. Changes to Terms",
                    "We reserve the right to modify or replace these Terms at any time. Continuing to use the Service after revisions become effective constitutes acceptance of the revised terms.")

                TermsSection("12. Contact Us",
                    "If you have any questions about these Terms, please contact us at:\nVotesTroller@gmail.com")

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TermsSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = ScopeColors.Indigo200, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        TermsBody(body)
    }
}

@Composable
private fun TermsBody(text: String) {
    Text(text, color = ScopeColors.Slate200.copy(alpha = 0.88f), fontSize = 13.5.sp, lineHeight = 20.sp)
}
