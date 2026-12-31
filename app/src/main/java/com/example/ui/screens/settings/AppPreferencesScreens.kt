package com.example.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GpsOff
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AppLanguage
import com.example.model.IndianStates
import com.example.model.NearbyRadiusOption
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.viewmodel.MarketplaceUiState

// ==================== SECTION 2: LANGUAGE SETTINGS ====================

@Composable
fun LanguageSettingsScreen(
    selectedLanguage: AppLanguage,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_language_title),
        onBack = onBack,
    ) {
        SettingsInfoBanner(
            icon = Icons.Outlined.Language,
            text = stringResource(R.string.lang_note),
        )

        AppLanguage.entries.forEach { lang ->
            val selected = lang == selectedLanguage
            val titleRes = if (lang == AppLanguage.ENGLISH) R.string.lang_english else R.string.lang_hindi
            val subRes = if (lang == AppLanguage.ENGLISH) R.string.lang_english_sub else R.string.lang_hindi_sub
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lang_option_${lang.code}")
                    .clickable { onSelectLanguage(lang) },
                shape = RoundedCornerShape(18.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = { onSelectLanguage(lang) })
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(subRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

// ==================== SECTION 3: APPEARANCE SETTINGS ====================

@Composable
fun AppearanceSettingsScreen(
    selectedTheme: ThemeMode,
    onBack: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_appearance_title),
        onBack = onBack,
    ) {
        val options = listOf(
            Triple(ThemeMode.LIGHT, R.string.theme_light, R.string.theme_light_sub) to Icons.Outlined.LightMode,
            Triple(ThemeMode.DARK, R.string.theme_dark, R.string.theme_dark_sub) to Icons.Outlined.DarkMode,
            Triple(ThemeMode.SYSTEM, R.string.theme_system, R.string.theme_system_sub) to Icons.Outlined.SettingsBrightness,
        )

        options.forEach { (meta, icon) ->
            val (mode, titleRes, subRes) = meta
            val selected = mode == selectedTheme
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_option_${mode.name.lowercase()}")
                    .clickable { onSelectTheme(mode) },
                shape = RoundedCornerShape(18.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(subRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    RadioButton(selected = selected, onClick = { onSelectTheme(mode) })
                }
            }
        }

        // Live preview card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.theme_preview_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.theme_preview_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ==================== SECTION 4: NOTIFICATION SETTINGS ====================

@Composable
fun NotificationSettingsScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val s = uiState.settings
    val savedToast = stringResource(R.string.notif_saved_toast)

    var hasOsPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            },
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasOsPermission = granted
        if (granted) {
            onUpdateSettings { it.copy(notificationsEnabled = true) }
            onShowMessage(savedToast)
        }
    }

    SettingsScaffold(
        title = stringResource(R.string.settings_notifications_title),
        onBack = onBack,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SettingsInfoBanner(
                icon = if (hasOsPermission) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                text = stringResource(
                    if (hasOsPermission) R.string.notif_permission_granted else R.string.notif_permission_denied,
                ),
            )
            if (!hasOsPermission) {
                OutlinedButton(
                    onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("notif_grant_permission_button"),
                ) {
                    Text(stringResource(R.string.notif_grant_permission))
                }
            }
        }

        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.notif_master_title),
                subtitle = stringResource(R.string.notif_master_sub),
                checked = s.notificationsEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasOsPermission) {
                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                        onShowMessage(savedToast)
                    }
                },
                icon = Icons.Outlined.Notifications,
                testTag = "notif_master_toggle",
                showDivider = false,
            )
        }

        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.notif_chat_title),
                subtitle = stringResource(R.string.notif_chat_sub),
                checked = s.notifChat,
                enabled = s.notificationsEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(notifChat = v) } },
                icon = Icons.Outlined.NotificationsActive,
                testTag = "notif_chat_toggle",
            )
            SettingsToggleRow(
                title = stringResource(R.string.notif_inquiry_title),
                subtitle = stringResource(R.string.notif_inquiry_sub),
                checked = s.notifInquiry,
                enabled = s.notificationsEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(notifInquiry = v) } },
                icon = Icons.Outlined.Sell,
                testTag = "notif_inquiry_toggle",
            )
            SettingsToggleRow(
                title = stringResource(R.string.notif_product_title),
                subtitle = stringResource(R.string.notif_product_sub),
                checked = s.notifProductUpdates,
                enabled = s.notificationsEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(notifProductUpdates = v) } },
                icon = Icons.Outlined.PhoneAndroid,
                testTag = "notif_product_toggle",
            )
            SettingsToggleRow(
                title = stringResource(R.string.notif_saved_title),
                subtitle = stringResource(R.string.notif_saved_sub),
                checked = s.notifSavedUpdates,
                enabled = s.notificationsEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(notifSavedUpdates = v) } },
                icon = Icons.Outlined.BookmarkBorder,
                testTag = "notif_saved_toggle",
            )
            SettingsToggleRow(
                title = stringResource(R.string.notif_account_title),
                subtitle = stringResource(R.string.notif_account_sub),
                checked = s.notifAccount,
                enabled = s.notificationsEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(notifAccount = v) } },
                icon = Icons.Outlined.Security,
                testTag = "notif_account_toggle",
                showDivider = false,
            )
        }
    }
}

// ==================== SECTION 5: LOCATION SETTINGS ====================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LocationSettingsScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onAllowAndDetectGps: (apply10Km: Boolean) -> Unit,
    onDisableGps: () -> Unit,
    onSaveLocation: (state: String, district: String, cityVillage: String, radiusKm: Int) -> Unit,
    onFind10KmNow: () -> Unit,
) {
    val context = LocalContext.current
    val s = uiState.settings

    var stateName by remember(s.locationState) { mutableStateOf(s.locationState) }
    var district by remember(s.locationDistrict) { mutableStateOf(s.locationDistrict) }
    var cityVillage by remember(s.locationCityVillage) {
        mutableStateOf(s.locationCityVillage.ifBlank { uiState.currentUser.city })
    }
    var radiusKm by remember(s.nearbyRadiusKm) { mutableIntStateOf(s.nearbyRadiusKm) }
    var stateMenuExpanded by remember { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var pending10KmSearch by remember { mutableStateOf(false) }

    val locPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            onAllowAndDetectGps(pending10KmSearch)
            if (pending10KmSearch) {
                pending10KmSearch = false
                onFind10KmNow()
            }
        } else {
            pending10KmSearch = false
        }
    }

    SettingsScaffold(
        title = stringResource(R.string.settings_location_title),
        onBack = onBack,
    ) {
        // GPS Permission Card
        SettingsCategoryHeader(stringResource(R.string.loc_permission_header))
        SettingsGroupCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (hasLocationPermission && uiState.settings.locationPermissionPref) {
                            Icons.Outlined.GpsFixed
                        } else {
                            Icons.Outlined.GpsOff
                        },
                        contentDescription = null,
                        tint = if (hasLocationPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(
                            if (hasLocationPermission) R.string.loc_permission_granted else R.string.loc_permission_denied,
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.loc_permission_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (hasLocationPermission) {
                                onAllowAndDetectGps(false)
                            } else {
                                pending10KmSearch = false
                                locPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                        },
                        enabled = !uiState.isFetchingLocation,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("loc_allow_gps_button"),
                    ) {
                        if (uiState.isFetchingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.loc_allow_gps))
                        }
                    }
                    if (uiState.userLocation != null || uiState.settings.locationPermissionPref) {
                        OutlinedButton(
                            onClick = onDisableGps,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("loc_disable_gps_button"),
                        ) {
                            Text(stringResource(R.string.loc_disable_gps))
                        }
                    }
                }
            }
        }

        // Quick 10 KM Nearest Finder
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.GpsFixed,
                title = stringResource(R.string.loc_find_10km),
                subtitle = stringResource(R.string.loc_find_10km_sub),
                badgeText = "10 km",
                testTag = "loc_find_10km_row",
                onClick = {
                    radiusKm = 10
                    if (hasLocationPermission) {
                        onAllowAndDetectGps(true)
                        onFind10KmNow()
                    } else {
                        pending10KmSearch = true
                        locPermLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                },
                showDivider = false,
            )
        }

        // Manual State / District / City-Village form
        SettingsCategoryHeader(stringResource(R.string.loc_manual_header))
        SettingsGroupCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExposedDropdownMenuBox(
                    expanded = stateMenuExpanded,
                    onExpandedChange = { stateMenuExpanded = !stateMenuExpanded },
                ) {
                    OutlinedTextField(
                        value = stateName,
                        onValueChange = { stateName = it },
                        readOnly = true,
                        label = { Text(stringResource(R.string.loc_state)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("loc_state_input"),
                    )
                    ExposedDropdownMenu(
                        expanded = stateMenuExpanded,
                        onDismissRequest = { stateMenuExpanded = false },
                    ) {
                        IndianStates.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st) },
                                onClick = {
                                    stateName = st
                                    stateMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text(stringResource(R.string.loc_district)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loc_district_input"),
                )
                OutlinedTextField(
                    value = cityVillage,
                    onValueChange = { cityVillage = it },
                    label = { Text(stringResource(R.string.loc_city_village)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loc_city_village_input"),
                )

                Text(
                    text = stringResource(R.string.loc_default_radius),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NearbyRadiusOption.entries.forEach { opt ->
                        FilterChip(
                            selected = radiusKm == opt.wireKm,
                            onClick = { radiusKm = opt.wireKm },
                            label = { Text(stringResource(opt.labelRes)) },
                            modifier = Modifier.testTag("loc_radius_chip_${opt.wireKm}"),
                        )
                    }
                }

                Button(
                    onClick = { onSaveLocation(stateName, district, cityVillage, radiusKm) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("loc_save_button"),
                ) {
                    Text(stringResource(R.string.loc_save_button))
                }
            }
        }
    }
}
