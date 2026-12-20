package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.Membership
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AppStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.VipStatusBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VipGold

@Composable
fun ProfileScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    membershipState: UiState<Membership?>,
    isAdmin: Boolean,
    isVipActive: Boolean,
    currentLanguage: String,
    onLanguageChange: (String) -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateNotifPrefs: (Boolean, Boolean, Boolean) -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenLegal: () -> Unit,
    onRequestDeletion: () -> Unit,
    onSignOut: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val membership = (membershipState as? UiState.Success)?.data

    var showEditName by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { SectionHeader(title = strings.navProfile) }

        // Identity Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ElectricBlue.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .border(2.dp, NeonBlue, CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(ElevatedNavy)
                                .border(2.dp, NeonBlue, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (profile?.displayName?.firstOrNull() ?: 'B').uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = NeonBlue
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = profile?.displayName ?: "Blue Pay Member",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            if (profile?.emailVerified == true) {
                                Icon(Icons.Filled.Verified, "Verified", tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VipStatusBadge(status = if (isVipActive) "ACTIVE" else profile?.vipStatus ?: "NONE")
                            if (isAdmin) {
                                com.example.ui.components.StatusPill("ADMIN", VipGold)
                            }
                        }
                    }

                    IconButton(onClick = { showEditName = true }) {
                        Icon(Icons.Filled.Edit, "Edit display name", tint = NeonBlue)
                    }
                }
            }
        }

        // VIP Info
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.WorkspacePremium, null, tint = VipGold, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BLUE PAY VIP • LKR 50 / 30 Days", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(
                            text = if (isVipActive) {
                                "${membership?.remainingDays() ?: 30} ${strings.daysRemaining}"
                            } else "Inactive — Upgrade anytime from My VIP",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryGray
                        )
                    }
                }
            }
        }

        // Language Selection
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Language, null, tint = NeonBlue)
                        Text(strings.language, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = { onLanguageChange("en") },
                            modifier = Modifier.testTag("lang_en_button")
                        ) {
                            Text("English", color = if (currentLanguage == "en") NeonBlue else SecondaryGray)
                        }
                        TextButton(
                            onClick = { onLanguageChange("si") },
                            modifier = Modifier.testTag("lang_si_button")
                        ) {
                            Text("සිංහල", color = if (currentLanguage == "si") NeonBlue else SecondaryGray)
                        }
                    }
                }
            }
        }

        // Notification Toggles
        item {
            val allOn = profile?.notificationsEnabled ?: true
            val matchOn = profile?.matchAlertsEnabled ?: true
            val vipOn = profile?.vipAlertsEnabled ?: true
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Notifications, null, tint = NeonBlue, modifier = Modifier.size(20.dp))
                        Text(strings.notificationSettings, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    }
                    ToggleRow("Match start alerts", matchOn) { onUpdateNotifPrefs(allOn, it, vipOn) }
                    ToggleRow("VIP & payment alerts", vipOn) { onUpdateNotifPrefs(allOn, matchOn, it) }
                }
            }
        }

        // Action Menu
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                Column {
                    if (isAdmin) {
                        ProfileMenuRow(
                            icon = Icons.Filled.AdminPanelSettings,
                            label = strings.adminControlCenter,
                            tint = VipGold,
                            onClick = onOpenAdmin,
                            testTag = "profile_admin_button"
                        )
                    }
                    ProfileMenuRow(
                        icon = Icons.Filled.SupportAgent,
                        label = strings.aiAssistantTitle,
                        tint = NeonBlue,
                        onClick = onOpenSupport
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.Policy,
                        label = strings.legalPolicies,
                        tint = NeonBlue,
                        onClick = onOpenLegal
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.DeleteForever,
                        label = "Request Account Deletion",
                        tint = ErrorRose,
                        onClick = { showDeleteConfirm = true }
                    )
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        label = strings.logout,
                        tint = ErrorRose,
                        onClick = onSignOut,
                        testTag = "profile_logout_button"
                    )
                }
            }
        }
    }

    if (showEditName) {
        var newName by remember { mutableStateOf(profile?.displayName ?: "") }
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = ElevatedNavy,
            titleContentColor = PureWhite,
            title = { Text("Update Display Name") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { onUpdateName(newName); showEditName = false }) {
                    Text("Save", color = NeonBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) {
                    Text("Cancel", color = SecondaryGray)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ElevatedNavy,
            titleContentColor = PureWhite,
            textContentColor = SecondaryGray,
            title = { Text("Request Account Deletion?") },
            text = { Text("An administrator will process your deletion request and review any active billing records.") },
            confirmButton = {
                TextButton(onClick = { onRequestDeletion(); showDeleteConfirm = false }) {
                    Text("Submit Request", color = ErrorRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = SecondaryGray)
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = ElectricBlue
            )
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = PureWhite, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SecondaryGray)
    }
}
