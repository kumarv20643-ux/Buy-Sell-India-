package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.viewmodel.MarketplaceUiState

@Composable
fun SettingsMainScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onConfirmLogout: () -> Unit,
) {
    var showLogoutDialog by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
    ) {
        // Profile summary header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!uiState.currentUser.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = uiState.currentUser.avatarUrl,
                        contentDescription = stringResource(R.string.cd_user_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = uiState.currentUser.initials,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.currentUser.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (uiState.currentUser.phone.isNotBlank()) "+91 ${uiState.currentUser.phone}" else uiState.currentUser.city,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Category 1: Account & Activity (Sections 1, 9, 12)
        SettingsCategoryHeader(stringResource(R.string.settings_cat_account))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.ManageAccounts,
                title = stringResource(R.string.settings_account_title),
                subtitle = stringResource(R.string.settings_account_sub),
                testTag = "settings_row_account",
                onClick = { onNavigate(SettingsRoutes.ACCOUNT) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Inventory2,
                title = stringResource(R.string.settings_activity_title),
                subtitle = stringResource(R.string.settings_activity_sub),
                badgeText = uiState.ownerListings.size.toString(),
                testTag = "settings_row_activity",
                onClick = { onNavigate(SettingsRoutes.ACTIVITY) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.History,
                title = stringResource(R.string.settings_search_history_title),
                subtitle = stringResource(R.string.settings_search_history_sub),
                badgeText = uiState.recentSearches.size.takeIf { it > 0 }?.toString(),
                testTag = "settings_row_search_history",
                onClick = { onNavigate(SettingsRoutes.SEARCH_HISTORY) },
                showDivider = false,
            )
        }

        // Category 2: App Preferences (Sections 2, 3, 4)
        SettingsCategoryHeader(stringResource(R.string.settings_cat_preferences))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.Language,
                title = stringResource(R.string.settings_language_title),
                subtitle = stringResource(R.string.settings_language_sub),
                badgeText = stringResource(uiState.settings.language.labelRes),
                testTag = "settings_row_language",
                onClick = { onNavigate(SettingsRoutes.LANGUAGE) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Palette,
                title = stringResource(R.string.settings_appearance_title),
                subtitle = stringResource(R.string.settings_appearance_sub),
                badgeText = stringResource(uiState.settings.themeMode.labelRes),
                testTag = "settings_row_appearance",
                onClick = { onNavigate(SettingsRoutes.APPEARANCE) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Notifications,
                title = stringResource(R.string.settings_notifications_title),
                subtitle = stringResource(R.string.settings_notifications_sub),
                badgeText = stringResource(
                    if (uiState.settings.notificationsEnabled) R.string.common_enabled else R.string.common_disabled,
                ),
                testTag = "settings_row_notifications",
                onClick = { onNavigate(SettingsRoutes.NOTIFICATIONS) },
                showDivider = false,
            )
        }

        // Category 3: Location & Contact (Sections 5, 14)
        SettingsCategoryHeader(stringResource(R.string.settings_cat_location_contact))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.LocationOn,
                title = stringResource(R.string.settings_location_title),
                subtitle = stringResource(R.string.settings_location_sub),
                badgeText = "${uiState.settings.nearbyRadiusKm.takeIf { it > 0 } ?: 10} km",
                testTag = "settings_row_location",
                onClick = { onNavigate(SettingsRoutes.LOCATION) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.ContactPhone,
                title = stringResource(R.string.settings_contact_prefs_title),
                subtitle = stringResource(R.string.settings_contact_prefs_sub),
                badgeText = stringResource(uiState.settings.preferredContact.labelRes),
                testTag = "settings_row_contact_prefs",
                onClick = { onNavigate(SettingsRoutes.CONTACT_PREFS) },
                showDivider = false,
            )
        }

        // Category 4: Privacy & Safety (Sections 6, 13)
        SettingsCategoryHeader(stringResource(R.string.settings_cat_privacy_safety))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.Security,
                title = stringResource(R.string.settings_privacy_title),
                subtitle = stringResource(R.string.settings_privacy_sub),
                testTag = "settings_row_privacy",
                onClick = { onNavigate(SettingsRoutes.PRIVACY) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Block,
                title = stringResource(R.string.settings_blocked_users_title),
                subtitle = stringResource(R.string.settings_blocked_users_sub),
                badgeText = uiState.blockedUsers.size.takeIf { it > 0 }?.toString(),
                testTag = "settings_row_blocked_users",
                onClick = { onNavigate(SettingsRoutes.BLOCKED_USERS) },
                showDivider = false,
            )
        }

        // Category 5: Help & About (Sections 7, 8, 11, 15)
        SettingsCategoryHeader(stringResource(R.string.settings_cat_support_info))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                title = stringResource(R.string.settings_help_title),
                subtitle = stringResource(R.string.settings_help_sub),
                testTag = "settings_row_help",
                onClick = { onNavigate(SettingsRoutes.HELP) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.BugReport,
                title = stringResource(R.string.settings_report_problem_title),
                subtitle = stringResource(R.string.settings_report_problem_sub),
                testTag = "settings_row_report_problem",
                onClick = { onNavigate(SettingsRoutes.REPORT_PROBLEM) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Info,
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_about_sub),
                testTag = "settings_row_about",
                onClick = { onNavigate(SettingsRoutes.ABOUT) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.SystemUpdate,
                title = stringResource(R.string.settings_version_title),
                subtitle = stringResource(R.string.settings_version_sub, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                testTag = "settings_row_version",
                onClick = { onNavigate(SettingsRoutes.VERSION) },
                showDivider = false,
            )
        }

        // Seller Growth & Monetization Hub
        SettingsCategoryHeader(stringResource(R.string.monetize_title))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.WorkspacePremium,
                title = stringResource(R.string.monetize_title),
                subtitle = stringResource(R.string.monetize_settings_sub),
                testTag = "settings_row_monetization",
                onClick = { onNavigate(SettingsRoutes.MONETIZATION) },
                showDivider = uiState.currentUser.isAdmin,
            )
            if (uiState.currentUser.isAdmin) {
                SettingsNavRow(
                    icon = Icons.Outlined.AdminPanelSettings,
                    title = stringResource(R.string.admin_title),
                    subtitle = stringResource(R.string.admin_settings_sub),
                    testTag = "settings_row_admin_panel",
                    onClick = { onNavigate(SettingsRoutes.ADMIN_PANEL) },
                    showDivider = false,
                )
            }
        }

        // Category 6: Session (Section 10)
        SettingsCategoryHeader(stringResource(R.string.settings_cat_session))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.AutoMirrored.Outlined.Logout,
                title = stringResource(R.string.settings_logout_title),
                subtitle = stringResource(R.string.settings_logout_sub),
                iconTint = MaterialTheme.colorScheme.error,
                iconBg = MaterialTheme.colorScheme.errorContainer,
                titleColor = MaterialTheme.colorScheme.error,
                testTag = "settings_row_logout",
                onClick = { showLogoutDialog = true },
                showDivider = false,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${stringResource(R.string.brand_wordmark)} • v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 12.dp),
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(stringResource(R.string.logout_confirm_title)) },
            text = { Text(stringResource(R.string.logout_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onConfirmLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_logout_button"),
                ) {
                    Text(stringResource(R.string.logout_confirm_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}
