package com.attendance.tracker.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.attendance.tracker.data.model.Profile
import com.attendance.tracker.ui.components.Defaults
import com.attendance.tracker.ui.components.MainPagerScaffold
import com.attendance.tracker.ui.components.MainTab
import com.attendance.tracker.ui.components.PageHeader
import com.attendance.tracker.ui.components.PinnedHeaderPage
import com.attendance.tracker.ui.components.TitleAction
import com.attendance.tracker.ui.components.TitleActionStyle
import com.attendance.tracker.ui.components.verticalScrollFade
import com.attendance.tracker.ui.theme.appearanceTokens
import com.attendance.tracker.ui.theme.attendanceColors

@Composable
fun MainShellScreen(
    email: String?,
    profile: Profile,
    isSigningOut: Boolean,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = MainTab.TODAY.ordinal) { MainTab.entries.size }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val subtitle = remember(profile) {
        listOfNotNull(
            profile.house?.takeIf { it.isNotBlank() },
            profile.branch?.takeIf { it.isNotBlank() },
            profile.semester?.let { "Sem $it" }
        ).joinToString(" · ")
    }

    MainPagerScaffold(
        pagerState = pagerState,
        modifier = modifier
    ) { tab, bottomBarHeight ->
        when (tab) {
            MainTab.TODAY -> Batch1TabPage(
                title = "Hello, ${profile.firstName}",
                subtitle = subtitle.ifBlank { "Today" },
                bottomBarHeight = bottomBarHeight,
                headerActions = {
                    TitleAction(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Log Out",
                        onClick = { showSignOutDialog = true },
                        style = TitleActionStyle.Neutral
                    )
                }
            ) {
                ConnectedAccountCard(email = email ?: profile.email, profile = profile)
                BatchPreviewCard(
                    title = "Batch 1 Ready",
                    description = "Authentication, onboarding, Supabase profile sync, and the Morphe-inspired floating pill bar & pinned blurred header are live. Next in Batch 2: Subjects CRUD, quick attendance chips, Today's Log, Subject Breakdown, and the pinned 4:3 image."
                )
            }

            MainTab.SUBJECTS -> Batch1TabPage(
                title = "Subjects",
                subtitle = profile.semester?.let { "Manage subjects for Semester $it" } ?: "Manage subjects",
                bottomBarHeight = bottomBarHeight
            ) {
                BatchPreviewCard(
                    title = "Coming in Batch 2",
                    description = "Add, edit, and delete Theory & Lab subjects per semester with optimistic updates and live parity with /Users/aftab/ams."
                )
            }

            MainTab.HISTORY -> Batch1TabPage(
                title = "Attendance History",
                subtitle = profile.semester?.let { "Semester $it · Current" } ?: "Past records",
                bottomBarHeight = bottomBarHeight
            ) {
                BatchPreviewCard(
                    title = "Coming in Batch 3",
                    description = "Semester switcher, expandable subject summary card, date-grouped expandable logs, and Synced baseline badges."
                )
            }

            MainTab.SYNC -> Batch1TabPage(
                title = "Import from Portal",
                subtitle = profile.semester?.let { "Sync college portal stats for Semester $it" } ?: "Portal Sync",
                bottomBarHeight = bottomBarHeight
            ) {
                BatchPreviewCard(
                    title = "Coming in Batch 3",
                    description = "Enter your college portal Held and Attended counts with automatic subtraction of today's logged classes so nothing is double-counted."
                )
            }

            MainTab.SETTINGS -> Batch1TabPage(
                title = "Settings",
                subtitle = "Profile, appearance, and account",
                bottomBarHeight = bottomBarHeight
            ) {
                ConnectedAccountCard(email = email ?: profile.email, profile = profile)
                BatchPreviewCard(
                    title = "Customization & Clear Data in Batch 4",
                    description = "Profile editing, active semester switching, Theme/Scale/Corner Radius/Blur sliders synced with Supabase user_metadata, and 5-second guarded Clear All Data will arrive in Batch 4."
                )
                SignOutCard(
                    isSigningOut = isSigningOut,
                    onRequestSignOut = { showSignOutDialog = true }
                )
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSigningOut) showSignOutDialog = false },
            title = { Text("Log Out?") },
            text = { Text("Sign out of ${email ?: profile.email ?: "your account"} on this device?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) {
                    Text("Log Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun Batch1TabPage(
    title: String,
    subtitle: String?,
    bottomBarHeight: Dp,
    headerActions: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val scrollState = rememberScrollState()
    PinnedHeaderPage(
        header = {
            PageHeader(
                title = title,
                subtitle = subtitle,
                actions = headerActions
            )
        },
        scrollState = scrollState,
        bottomBarHeight = bottomBarHeight
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollFade(scrollState)
                .verticalScroll(scrollState)
                .padding(insets.contentPadding()),
            verticalArrangement = Arrangement.spacedBy(Defaults.SpaceLarge)
        ) {
            content()
        }
    }
}

@Composable
private fun ConnectedAccountCard(
    email: String?,
    profile: Profile
) {
    val semantic = MaterialTheme.attendanceColors
    val tokens = MaterialTheme.appearanceTokens

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardRadius),
        color = semantic.cardBackground,
        border = BorderStroke(1.dp, semantic.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(Defaults.SpaceLarge),
            verticalArrangement = Arrangement.spacedBy(Defaults.SpaceMedium)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = semantic.safeText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Connected to Supabase",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            ProfileDetailRow("Name", profile.name ?: "—")
            ProfileDetailRow("Email", email ?: "—")
            ProfileDetailRow("Branch", profile.branch ?: "—")
            ProfileDetailRow("Semester", profile.semester?.let { "Semester $it" } ?: "—")
            if (!profile.house.isNullOrBlank()) {
                ProfileDetailRow("House", profile.house)
            }

            if (profile.isAdmin) {
                Surface(
                    shape = RoundedCornerShape(tokens.smallRadius),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Admin Account (House management unlocks in Batch 4)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BatchPreviewCard(
    title: String,
    description: String
) {
    val semantic = MaterialTheme.attendanceColors
    val tokens = MaterialTheme.appearanceTokens

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardRadius),
        color = semantic.cardBackground,
        border = BorderStroke(1.dp, semantic.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(Defaults.SpaceLarge),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SignOutCard(
    isSigningOut: Boolean,
    onRequestSignOut: () -> Unit
) {
    val semantic = MaterialTheme.attendanceColors
    val tokens = MaterialTheme.appearanceTokens

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardRadius),
        color = semantic.cardBackground,
        border = BorderStroke(1.dp, semantic.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(Defaults.SpaceLarge),
            verticalArrangement = Arrangement.spacedBy(Defaults.SpaceMedium)
        ) {
            Text(
                text = "Account",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Sign out of your session on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            OutlinedButton(
                onClick = onRequestSignOut,
                enabled = !isSigningOut,
                shape = RoundedCornerShape(tokens.controlRadius),
                border = BorderStroke(1.dp, semantic.warningBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = semantic.warningText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Defaults.ButtonHeight)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (isSigningOut) "Logging out..." else "Log Out",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
