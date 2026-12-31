package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.CrashDiagnostics
import com.example.R
import com.example.model.ProblemReportCategory
import com.example.viewmodel.MarketplaceUiState

// ==================== SECTION 7: HELP & SUPPORT ====================

@Composable
fun HelpSupportScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onOpenReportProblem: (ProblemReportCategory) -> Unit,
) {
    val context = LocalContext.current
    val support = uiState.supportConfig
    var expandedFaq by remember { mutableStateOf<Int?>(0) }

    val faqs = listOf(
        R.string.faq_q1 to R.string.faq_a1,
        R.string.faq_q2 to R.string.faq_a2,
        R.string.faq_q3 to R.string.faq_a3,
        R.string.faq_q4 to R.string.faq_a4,
        R.string.faq_q5 to R.string.faq_a5,
    )

    SettingsScaffold(
        title = stringResource(R.string.settings_help_title),
        onBack = onBack,
    ) {
        SettingsCategoryHeader(stringResource(R.string.help_contact_header))
        if (!support.hasAnyContact) {
            SettingsInfoBanner(
                icon = Icons.Outlined.Info,
                text = stringResource(R.string.help_not_configured),
            )
        } else {
            SettingsGroupCard {
                if (!support.email.isNullOrBlank()) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Email,
                        title = stringResource(R.string.help_email_label),
                        subtitle = support.email,
                        testTag = "help_support_email_row",
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${support.email}")))
                            }
                        },
                        showDivider = !support.phone.isNullOrBlank() || !support.hours.isNullOrBlank(),
                    )
                }
                if (!support.phone.isNullOrBlank()) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Phone,
                        title = stringResource(R.string.help_phone_label),
                        subtitle = support.phone,
                        testTag = "help_support_phone_row",
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${support.phone}")))
                            }
                        },
                        showDivider = !support.hours.isNullOrBlank(),
                    )
                }
                if (!support.hours.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.help_hours_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = support.hours,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        SettingsCategoryHeader(stringResource(R.string.help_quick_actions))
        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.ReportProblem,
                title = stringResource(R.string.help_submit_complaint),
                subtitle = stringResource(R.string.report_cat_complaint),
                testTag = "help_complaint_row",
                onClick = { onOpenReportProblem(ProblemReportCategory.COMPLAINT) },
            )
            SettingsNavRow(
                icon = Icons.Outlined.BugReport,
                title = stringResource(R.string.help_report_tech),
                subtitle = stringResource(R.string.report_cat_bug),
                testTag = "help_tech_problem_row",
                onClick = { onOpenReportProblem(ProblemReportCategory.APP_BUG) },
                showDivider = false,
            )
        }

        // Buyer & Seller Guides
        SettingsGroupCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.help_buyer_guide_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.help_buyer_guide_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = stringResource(R.string.help_seller_guide_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.help_seller_guide_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // FAQ Accordion
        SettingsCategoryHeader(stringResource(R.string.help_faq_header))
        SettingsGroupCard {
            faqs.forEachIndexed { idx, (qRes, aRes) ->
                val isExpanded = expandedFaq == idx
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedFaq = if (isExpanded) null else idx }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(qRes),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Text(
                            text = stringResource(aRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        )
                    }
                    if (idx < faqs.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

// ==================== SECTION 8: ABOUT APP ====================

@Composable
fun AboutAppScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val packageName = context.packageName
    var activeDialog by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val shareText = stringResource(R.string.about_share_text, packageName)
    val noStoreMsg = stringResource(R.string.about_no_store_app)

    SettingsScaffold(
        title = stringResource(R.string.settings_about_title),
        onBack = onBack,
    ) {
        SettingsGroupCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.brand_wordmark),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.settings_version_sub, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.Policy,
                title = stringResource(R.string.about_privacy_policy),
                subtitle = stringResource(R.string.app_name),
                testTag = "about_privacy_row",
                onClick = { activeDialog = R.string.about_privacy_policy to R.string.about_privacy_body },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Description,
                title = stringResource(R.string.about_terms),
                subtitle = stringResource(R.string.app_name),
                testTag = "about_terms_row",
                onClick = { activeDialog = R.string.about_terms to R.string.about_terms_body },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Gavel,
                title = stringResource(R.string.about_disclaimer),
                subtitle = stringResource(R.string.app_name),
                testTag = "about_disclaimer_row",
                onClick = { activeDialog = R.string.about_disclaimer to R.string.about_disclaimer_body },
                showDivider = false,
            )
        }

        SettingsGroupCard {
            SettingsNavRow(
                icon = Icons.Outlined.StarRate,
                title = stringResource(R.string.about_rate_us),
                subtitle = "Google Play",
                testTag = "about_rate_row",
                onClick = {
                    val opened = runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")),
                        )
                    }.isSuccess || runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
                            ),
                        )
                    }.isSuccess
                    if (!opened) onShowMessage(noStoreMsg)
                },
            )
            SettingsNavRow(
                icon = Icons.Outlined.Share,
                title = stringResource(R.string.about_share_app),
                subtitle = stringResource(R.string.brand_tagline),
                testTag = "about_share_row",
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
                },
                showDivider = false,
            )
        }
    }

    val dialogPair = activeDialog
    if (dialogPair != null) {
        AlertDialog(
            onDismissRequest = { activeDialog = null },
            title = { Text(stringResource(dialogPair.first)) },
            text = { Text(stringResource(dialogPair.second)) },
            confirmButton = {
                TextButton(onClick = { activeDialog = null }) {
                    Text(stringResource(R.string.common_close))
                }
            },
        )
    }
}

// ==================== SECTION 11: APP VERSION & UPDATES ====================

@Composable
fun AppVersionScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    val context = LocalContext.current
    val info = uiState.appUpdateInfo

    SettingsScaffold(
        title = stringResource(R.string.settings_version_title),
        onBack = onBack,
    ) {
        SettingsCategoryHeader(stringResource(R.string.version_installed_header))
        SettingsGroupCard {
            VersionInfoRow(stringResource(R.string.version_name_label), BuildConfig.VERSION_NAME)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            VersionInfoRow(stringResource(R.string.version_code_label), BuildConfig.VERSION_CODE.toString())
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            VersionInfoRow(stringResource(R.string.version_package_label), context.packageName)
        }

        Button(
            onClick = onCheckUpdates,
            enabled = !uiState.isCheckingUpdate,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("version_check_button"),
        ) {
            if (uiState.isCheckingUpdate) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.version_checking))
            } else {
                Icon(imageVector = Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.version_check_button))
            }
        }

        if (uiState.hasCheckedUpdate) {
            when {
                !info.isConfigured -> {
                    SettingsInfoBanner(
                        icon = Icons.Outlined.Info,
                        text = stringResource(R.string.version_no_service),
                    )
                }
                uiState.hasUpdateAvailable -> {
                    SettingsInfoBanner(
                        icon = Icons.Outlined.SystemUpdate,
                        text = stringResource(R.string.version_update_available, info.latestVersionName.orEmpty()),
                    )
                    if (!info.updateUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.updateUrl)))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text(stringResource(R.string.version_open_update))
                        }
                    }
                }
                else -> {
                    SettingsInfoBanner(
                        icon = Icons.Outlined.CheckCircle,
                        text = stringResource(R.string.version_up_to_date, BuildConfig.VERSION_NAME),
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

// ==================== SECTION 15: REPORT A PROBLEM ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportProblemScreen(
    uiState: MarketplaceUiState,
    initialCategory: ProblemReportCategory = ProblemReportCategory.APP_BUG,
    listingId: String? = null,
    onBack: () -> Unit,
    onLoadReports: () -> Unit,
    onSubmit: (category: ProblemReportCategory, description: String, screenshotUri: Uri?, onDone: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var description by remember { mutableStateOf("") }
    var screenshotUri by remember { mutableStateOf<Uri?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var lastCrash by remember { mutableStateOf(CrashDiagnostics.readLastCrash(context)) }
    val minCharsMsg = stringResource(R.string.report_min_chars)

    LaunchedEffect(Unit) { onLoadReports() }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) screenshotUri = uri
    }

    SettingsScaffold(
        title = stringResource(R.string.settings_report_problem_title),
        onBack = onBack,
    ) {
        if (!listingId.isNullOrBlank()) {
            SettingsInfoBanner(
                icon = Icons.Outlined.ReportProblem,
                text = stringResource(R.string.report_listing_badge, listingId),
            )
        }

        // Local Crash Diagnostics card
        val crashText = lastCrash
        if (!crashText.isNullOrBlank()) {
            SettingsCategoryHeader(stringResource(R.string.crash_diag_title))
            SettingsGroupCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.crash_diag_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = crashText.take(400),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                category = ProblemReportCategory.APP_BUG
                                description = "Crash Log:\n${crashText.take(1200)}"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("crash_attach_button"),
                        ) {
                            Text(stringResource(R.string.crash_diag_attach), maxLines = 1)
                        }
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(crashText))
                            },
                            modifier = Modifier.testTag("crash_copy_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.crash_diag_copy),
                            )
                        }
                        IconButton(
                            onClick = {
                                CrashDiagnostics.clearLastCrash(context)
                                lastCrash = null
                            },
                            modifier = Modifier.testTag("crash_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.crash_diag_clear),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        SettingsCategoryHeader(stringResource(R.string.report_category_header))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProblemReportCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(stringResource(cat.labelRes)) },
                    modifier = Modifier.testTag("report_cat_${cat.name.lowercase()}"),
                )
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it; localError = null },
            label = { Text(stringResource(R.string.report_desc_label)) },
            placeholder = { Text(stringResource(R.string.report_desc_hint)) },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("report_description_input"),
        )
        val errMsg = localError
        if (errMsg != null) {
            Text(
                text = errMsg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (screenshotUri != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = screenshotUri,
                        contentDescription = stringResource(R.string.report_screenshot_attached),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.report_screenshot_attached),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { screenshotUri = null }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_remove_photo),
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("report_attach_screenshot_button"),
        ) {
            Icon(imageVector = Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.report_attach_screenshot))
        }

        Button(
            onClick = {
                if (description.trim().length < 10) {
                    localError = minCharsMsg
                } else {
                    onSubmit(category, description.trim(), screenshotUri) {
                        description = ""
                        screenshotUri = null
                    }
                }
            },
            enabled = !uiState.isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("report_submit_button"),
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(
                        if (uiState.isUploadingPhoto) R.string.report_uploading else R.string.common_loading,
                    ),
                )
            } else {
                Text(stringResource(R.string.report_submit_button))
            }
        }

        if (uiState.problemReports.isNotEmpty()) {
            SettingsCategoryHeader(stringResource(R.string.report_recent_header))
            SettingsGroupCard {
                uiState.problemReports.forEachIndexed { idx, r ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(r.category.labelRes),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            val statusRes = when (r.status) {
                                "IN_REVIEW" -> R.string.report_status_in_review
                                "RESOLVED" -> R.string.report_status_resolved
                                else -> R.string.report_status_open
                            }
                            Text(
                                text = stringResource(statusRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = r.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                        )
                        Text(
                            text = r.createdLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (idx < uiState.problemReports.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}
