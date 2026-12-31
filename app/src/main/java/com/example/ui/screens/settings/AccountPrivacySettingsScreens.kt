package com.example.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SupabaseAuthClient
import com.example.model.PreferredContact
import com.example.model.formatDisplayDate
import com.example.model.formatEpochDateTime
import com.example.viewmodel.MarketplaceUiState

// ==================== SECTION 1: ACCOUNT SETTINGS ====================

@Composable
fun AccountSettingsScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onUploadAvatar: (Uri) -> Unit,
    onSaveProfile: (name: String, phone: String, city: String) -> Unit,
    onChangePassword: (currentPwd: String, newPwd: String, onSuccess: () -> Unit) -> Unit,
    onDeleteAccount: () -> Unit,
) {
    val user = uiState.currentUser
    var name by remember(user.userId, user.name) { mutableStateOf(user.name) }
    var phone by remember(user.userId, user.phone) { mutableStateOf(user.phone) }
    var city by remember(user.userId, user.city) { mutableStateOf(user.city) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onUploadAvatar(uri)
    }

    SettingsScaffold(
        title = stringResource(R.string.settings_account_title),
        onBack = onBack,
    ) {
        // Profile photo card
        SettingsGroupCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (!user.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = user.avatarUrl,
                            contentDescription = stringResource(R.string.cd_user_avatar),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = user.initials,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    if (uiState.isUploadingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        enabled = !uiState.isUploadingPhoto,
                        modifier = Modifier.testTag("change_avatar_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(
                                if (uiState.isUploadingPhoto) R.string.account_photo_uploading else R.string.account_photo_change,
                            ),
                        )
                    }
                }
            }
        }

        // Read-only account info
        SettingsCategoryHeader(stringResource(R.string.account_info_header))
        SettingsGroupCard {
            InfoKeyValueRow(
                label = stringResource(R.string.account_registered_mobile),
                value = if (user.phone.isNotBlank()) "+91 ${user.phone}" else stringResource(R.string.common_not_set),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val joined = remember(user.createdAt) { formatDisplayDate(user.createdAt) }
            InfoKeyValueRow(
                label = stringResource(R.string.account_joined_date),
                value = joined.ifBlank { stringResource(R.string.common_not_available) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            InfoKeyValueRow(
                label = stringResource(R.string.account_user_id),
                value = user.userId.take(12) + if (user.userId.length > 12) "…" else "",
            )
        }

        // Edit profile form
        SettingsCategoryHeader(stringResource(R.string.account_edit_profile_header))
        SettingsGroupCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.auth_full_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = SupabaseAuthClient.sanitizeMobileDigits(it) },
                    label = { Text(stringResource(R.string.auth_phone)) },
                    prefix = { Text("+91 ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_phone_input"),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text(stringResource(R.string.sell_field_city)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_city_input"),
                )
                Button(
                    onClick = { onSaveProfile(name, phone, city) },
                    enabled = !uiState.isSubmitting && name.trim().length >= 2 && city.trim().isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("account_save_profile_button"),
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(stringResource(R.string.account_save_profile))
                    }
                }
            }
        }

        // Password & Delete Account
        SettingsCategoryHeader(stringResource(R.string.account_security_header))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.account_change_password),
                subtitle = stringResource(R.string.account_change_password_sub),
                testTag = "account_change_password_row",
                onClick = { showPasswordDialog = true },
            )
            SettingsNavRow(
                icon = Icons.Outlined.DeleteForever,
                title = stringResource(R.string.account_delete_title),
                subtitle = stringResource(R.string.account_delete_sub),
                iconTint = MaterialTheme.colorScheme.error,
                iconBg = MaterialTheme.colorScheme.errorContainer,
                titleColor = MaterialTheme.colorScheme.error,
                testTag = "account_delete_row",
                onClick = { showDeleteDialog = true },
                showDivider = false,
            )
        }
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            isSubmitting = uiState.isSubmitting,
            onDismiss = { showPasswordDialog = false },
            onSubmit = { currentPwd, newPwd ->
                onChangePassword(currentPwd, newPwd) {
                    showPasswordDialog = false
                }
            },
        )
    }

    if (showDeleteDialog) {
        DeleteAccountConfirmDialog(
            isSubmitting = uiState.isSubmitting,
            onDismiss = { showDeleteDialog = false },
            onConfirmDelete = {
                showDeleteDialog = false
                onDeleteAccount()
            },
        )
    }
}

// ==================== SECTION 6: PRIVACY & SECURITY ====================

@Composable
fun PrivacySecurityScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onTogglePhoneVisibility: (Boolean) -> Unit,
    onChangePassword: (currentPwd: String, newPwd: String, onSuccess: () -> Unit) -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onOpenContactPrefs: () -> Unit,
    onConfirmLogout: () -> Unit,
) {
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(R.string.settings_privacy_title),
        onBack = onBack,
    ) {
        SettingsInfoBanner(
            icon = Icons.Outlined.VerifiedUser,
            text = stringResource(R.string.privacy_data_protection),
        )

        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.privacy_phone_title),
                subtitle = stringResource(R.string.privacy_phone_sub),
                checked = uiState.settings.showPhoneNumber,
                onCheckedChange = onTogglePhoneVisibility,
                icon = Icons.Outlined.PhoneAndroid,
                testTag = "privacy_phone_toggle",
            )
            SettingsNavRow(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.account_change_password),
                subtitle = stringResource(R.string.account_change_password_sub),
                testTag = "privacy_change_password_row",
                onClick = { showPasswordDialog = true },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Block,
                title = stringResource(R.string.privacy_manage_blocked),
                subtitle = stringResource(R.string.settings_blocked_users_sub),
                badgeText = uiState.blockedUsers.size.takeIf { it > 0 }?.toString(),
                testTag = "privacy_blocked_users_row",
                onClick = onOpenBlockedUsers,
            )
            SettingsNavRow(
                icon = Icons.Outlined.ContactPhone,
                title = stringResource(R.string.privacy_manage_contact),
                subtitle = stringResource(R.string.settings_contact_prefs_sub),
                testTag = "privacy_contact_prefs_row",
                onClick = onOpenContactPrefs,
                showDivider = false,
            )
        }

        SettingsCategoryHeader(stringResource(R.string.privacy_session_header))
        SettingsGroupCard {
            InfoKeyValueRow(
                label = stringResource(R.string.privacy_session_mobile),
                value = if (uiState.currentUser.phone.isNotBlank()) "+91 ${uiState.currentUser.phone}" else uiState.currentUser.name,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            InfoKeyValueRow(
                label = "Status",
                value = stringResource(R.string.privacy_session_status),
            )
            val expiry = remember(uiState.sessionExpiresAtEpochSec) {
                formatEpochDateTime(uiState.sessionExpiresAtEpochSec)
            }
            if (expiry.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoKeyValueRow(
                    label = stringResource(R.string.privacy_session_expires),
                    value = expiry,
                )
            }
        }

        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.AutoMirrored.Outlined.Logout,
                title = stringResource(R.string.settings_logout_title),
                subtitle = stringResource(R.string.settings_logout_sub),
                iconTint = MaterialTheme.colorScheme.error,
                iconBg = MaterialTheme.colorScheme.errorContainer,
                titleColor = MaterialTheme.colorScheme.error,
                testTag = "privacy_logout_row",
                onClick = { showLogoutDialog = true },
                showDivider = false,
            )
        }
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            isSubmitting = uiState.isSubmitting,
            onDismiss = { showPasswordDialog = false },
            onSubmit = { curr, next ->
                onChangePassword(curr, next) { showPasswordDialog = false }
            },
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(R.string.logout_confirm_title)) },
            text = { Text(stringResource(R.string.logout_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onConfirmLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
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

// ==================== SECTION 14: CONTACT PREFERENCES ====================

@Composable
fun ContactPreferencesScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onSave: (allowCalls: Boolean, allowWhatsapp: Boolean, showPhone: Boolean, preferred: PreferredContact) -> Unit,
) {
    var allowCalls by remember(uiState.settings.allowCalls) { mutableStateOf(uiState.settings.allowCalls) }
    var allowWhatsapp by remember(uiState.settings.allowWhatsapp) { mutableStateOf(uiState.settings.allowWhatsapp) }
    var showPhone by remember(uiState.settings.showPhoneNumber) { mutableStateOf(uiState.settings.showPhoneNumber) }
    var preferred by remember(uiState.settings.preferredContact) { mutableStateOf(uiState.settings.preferredContact) }

    SettingsScaffold(
        title = stringResource(R.string.settings_contact_prefs_title),
        onBack = onBack,
    ) {
        SettingsInfoBanner(
            icon = Icons.Outlined.Security,
            text = stringResource(R.string.contact_apply_note),
        )

        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.contact_phone_title),
                subtitle = stringResource(R.string.contact_phone_sub),
                checked = showPhone,
                onCheckedChange = { showPhone = it },
                icon = Icons.Outlined.PhoneAndroid,
                testTag = "contact_show_phone_toggle",
            )
            SettingsToggleRow(
                title = stringResource(R.string.contact_call_title),
                subtitle = stringResource(R.string.contact_call_sub),
                checked = allowCalls,
                onCheckedChange = { allowCalls = it },
                icon = Icons.Outlined.Call,
                testTag = "contact_allow_calls_toggle",
            )
            SettingsToggleRow(
                title = stringResource(R.string.contact_whatsapp_title),
                subtitle = stringResource(R.string.contact_whatsapp_sub),
                checked = allowWhatsapp,
                onCheckedChange = { allowWhatsapp = it },
                icon = Icons.Outlined.Chat,
                testTag = "contact_allow_whatsapp_toggle",
                showDivider = false,
            )
        }

        SettingsCategoryHeader(stringResource(R.string.contact_preferred_header))
        SettingsGroupCard {
            PreferredContact.entries.forEachIndexed { idx, option ->
                val isSelected = preferred == option
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_pref_${option.name.lowercase()}")
                        .clickable { preferred = option },
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = isSelected, onClick = { preferred = option })
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(option.labelRes),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(option.subRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (idx < PreferredContact.entries.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }

        Button(
            onClick = { onSave(allowCalls, allowWhatsapp, showPhone, preferred) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_contact_prefs_button"),
        ) {
            Text(stringResource(R.string.contact_save_button))
        }
    }
}

// ==================== SHARED HELPERS & DIALOGS ====================

@Composable
private fun InfoKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (currentPwd: String, newPwd: String) -> Unit,
) {
    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var showPwd by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val errRequired = stringResource(R.string.account_password_required)
    val errShort = stringResource(R.string.account_password_too_short)
    val errMismatch = stringResource(R.string.account_password_mismatch)

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(stringResource(R.string.account_change_password)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val transform = if (showPwd) VisualTransformation.None else PasswordVisualTransformation()
                OutlinedTextField(
                    value = currentPwd,
                    onValueChange = { currentPwd = it; localError = null },
                    label = { Text(stringResource(R.string.account_current_password)) },
                    visualTransformation = transform,
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showPwd = !showPwd }) {
                            Icon(
                                imageVector = if (showPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newPwd,
                    onValueChange = { newPwd = it; localError = null },
                    label = { Text(stringResource(R.string.account_new_password)) },
                    visualTransformation = transform,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirmPwd,
                    onValueChange = { confirmPwd = it; localError = null },
                    label = { Text(stringResource(R.string.account_confirm_new_password)) },
                    visualTransformation = transform,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val errMsg = localError
                if (errMsg != null) {
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPwd.isBlank() -> localError = errRequired
                        newPwd.length < 8 -> localError = errShort
                        newPwd != confirmPwd -> localError = errMismatch
                        else -> onSubmit(currentPwd, newPwd)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("confirm_change_password_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.common_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun DeleteAccountConfirmDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    var confirmText by remember { mutableStateOf("") }
    val ready = confirmText.trim().equals("DELETE", ignoreCase = true)

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text(stringResource(R.string.account_delete_confirm_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.account_delete_confirm_body))
                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    label = { Text(stringResource(R.string.account_delete_type_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_confirm_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = ready && !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_account_button"),
            ) {
                Text(stringResource(R.string.account_delete_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}
