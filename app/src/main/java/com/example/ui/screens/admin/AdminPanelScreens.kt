package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CategoryCatalog
import com.example.model.FeatureFlags
import com.example.model.MarketplaceCategory
import com.example.model.ProductStatus
import com.example.model.SubcategoryOption
import com.example.model.SupportConfig
import com.example.model.formatInr
import com.example.ui.screens.settings.SettingsCategoryHeader
import com.example.ui.screens.settings.SettingsGroupCard
import com.example.ui.screens.settings.SettingsInfoBanner
import com.example.ui.screens.settings.SettingsScaffold
import com.example.viewmodel.MarketplaceUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    adminViewModel: AdminViewModel,
    marketplaceUiState: MarketplaceUiState,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val state by adminViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var deleteProductId by remember { mutableStateOf<String?>(null) }

    val updatedMsg = stringResource(R.string.admin_action_saved)

    LaunchedEffect(state.message) {
        val m = state.message
        if (m != null) {
            onShowMessage(m)
            adminViewModel.clearFeedback()
        }
    }
    LaunchedEffect(state.error) {
        val e = state.error
        if (e != null) {
            onShowMessage(e)
            adminViewModel.clearFeedback()
        }
    }

    SettingsScaffold(
        title = stringResource(R.string.admin_title),
        onBack = onBack,
        actions = {
            if (state.isAuthorized) {
                IconButton(
                    onClick = { adminViewModel.refreshAll() },
                    modifier = Modifier.testTag("admin_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                    )
                }
            }
        },
    ) {
        if (!state.isAuthorized) {
            SettingsInfoBanner(
                icon = Icons.Outlined.AdminPanelSettings,
                text = stringResource(R.string.admin_access_denied),
            )
            return@SettingsScaffold
        }

        val tabs = listOf(
            R.string.admin_tab_dashboard to Icons.Outlined.Dashboard,
            R.string.admin_tab_users to Icons.Outlined.People,
            R.string.admin_tab_products to Icons.Outlined.Inventory2,
            R.string.admin_tab_categories to Icons.Outlined.Category,
            R.string.admin_tab_ads to Icons.Outlined.Campaign,
            R.string.admin_tab_orders to Icons.Outlined.ReceiptLong,
            R.string.admin_tab_verify to Icons.Outlined.Verified,
            R.string.admin_tab_reports to Icons.Outlined.BugReport,
            R.string.admin_tab_blocked to Icons.Outlined.Block,
            R.string.admin_tab_settings to Icons.Outlined.Settings,
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 0.dp,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            tabs.forEachIndexed { idx, (labelRes, icon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(stringResource(labelRes), maxLines = 1) },
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("admin_tab_$idx"),
                )
            }
        }

        if (state.isLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
            }
        }

        when (selectedTab) {
            0 -> AdminDashboardSection(state = state)
            1 -> AdminUsersSection(
                state = state,
                onToggleBan = { adminViewModel.toggleUserBan(it, updatedMsg) },
                onToggleVerified = { adminViewModel.toggleUserVerified(it, updatedMsg) },
            )
            2 -> AdminProductsSection(
                state = state,
                onSetStatus = { id, status -> adminViewModel.setProductStatus(id, status, updatedMsg) },
                onToggleFeatured = { adminViewModel.toggleProductFeatured(it, updatedMsg) },
                onRequestDelete = { deleteProductId = it },
            )
            3 -> AdminCategoriesSection(
                marketplaceUiState = marketplaceUiState,
                onAddOrUpdateSub = { adminViewModel.upsertSubcategory(it, updatedMsg) },
            )
            4 -> AdminAdsSection(
                state = state,
                onSetStatus = { id, status -> adminViewModel.setAdStatus(id, status, updatedMsg) },
            )
            5 -> AdminOrdersSection(
                state = state,
                onSetStatus = { id, status -> adminViewModel.setOrderStatus(id, status, updatedMsg) },
            )
            6 -> AdminVerificationsSection(
                state = state,
                onResolve = { reqId, userId, approve ->
                    adminViewModel.resolveVerification(reqId, userId, approve, updatedMsg)
                },
            )
            7 -> AdminReportsSection(
                state = state,
                onSetStatus = { id, status -> adminViewModel.setReportStatus(id, status, updatedMsg) },
            )
            8 -> AdminBlockedSection(state = state)
            9 -> AdminSettingsSection(
                initialSupport = marketplaceUiState.supportConfig,
                initialFlags = marketplaceUiState.featureFlags,
                isSaving = state.isActionRunning,
                onSave = { support, flags ->
                    adminViewModel.saveAppConfig(support, flags, updatedMsg)
                },
            )
        }
    }

    val pendingDeleteId = deleteProductId
    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { deleteProductId = null },
            title = { Text(stringResource(R.string.profile_delete_confirm_title)) },
            text = { Text(stringResource(R.string.profile_delete_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        deleteProductId = null
                        adminViewModel.deleteProduct(pendingDeleteId, updatedMsg)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.common_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteProductId = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun AdminDashboardSection(state: AdminUiState) {
    val s = state.stats
    SettingsCategoryHeader(stringResource(R.string.admin_kpi_header))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(stringResource(R.string.admin_kpi_users), s.totalUsers.toString(), Modifier.weight(1f))
            KpiCard(stringResource(R.string.admin_kpi_products), s.totalProducts.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(stringResource(R.string.admin_kpi_active), s.activeProducts.toString(), Modifier.weight(1f))
            KpiCard(stringResource(R.string.admin_kpi_sold), s.soldProducts.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(stringResource(R.string.admin_kpi_reports), s.reportedItems.toString(), Modifier.weight(1f))
            KpiCard(stringResource(R.string.admin_kpi_verifications), s.pendingVerifications.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(stringResource(R.string.admin_kpi_pending_ads), s.pendingAds.toString(), Modifier.weight(1f))
            KpiCard(stringResource(R.string.admin_kpi_pending_orders), s.pendingOrders.toString(), Modifier.weight(1f))
        }
    }
    SettingsInfoBanner(
        icon = Icons.Outlined.AdminPanelSettings,
        text = stringResource(R.string.admin_rls_notice),
    )
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersSection(
    state: AdminUiState,
    onToggleBan: (com.example.model.AdminUserRecord) -> Unit,
    onToggleVerified: (com.example.model.AdminUserRecord) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        label = { Text(stringResource(R.string.admin_search_users)) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    val filtered = state.users.filter {
        val q = search.trim().lowercase()
        q.isEmpty() || it.displayName.lowercase().contains(q) || it.phone.contains(q) || it.city.lowercase().contains(q)
    }
    if (filtered.isEmpty()) {
        SettingsInfoBanner(icon = Icons.Outlined.People, text = stringResource(R.string.admin_empty))
        return
    }
    filtered.forEach { user ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${user.displayName} (${user.role})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "${user.phone.ifBlank { "-" }} • ${user.city.ifBlank { "-" }} • ${user.membershipTier}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onToggleVerified(user) }, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(if (user.isVerifiedSeller) R.string.admin_unverify else R.string.admin_verify))
                    }
                    if (user.role != "ADMIN") {
                        Button(
                            onClick = { onToggleBan(user) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (user.isBanned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            ),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(stringResource(if (user.isBanned) R.string.admin_unban else R.string.admin_ban))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminProductsSection(
    state: AdminUiState,
    onSetStatus: (String, ProductStatus) -> Unit,
    onToggleFeatured: (com.example.model.Product) -> Unit,
    onRequestDelete: (String) -> Unit,
) {
    if (state.products.isEmpty()) {
        SettingsInfoBanner(icon = Icons.Outlined.Inventory2, text = stringResource(R.string.admin_empty))
        return
    }
    state.products.forEach { product ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatInr(product.priceInr)} • ${product.status.name} • ${product.city} • ${product.seller.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onToggleFeatured(product) }, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(if (product.isFeatured) R.string.admin_unfeature else R.string.admin_feature))
                    }
                    if (product.status != ProductStatus.ACTIVE) {
                        OutlinedButton(onClick = { onSetStatus(product.id, ProductStatus.ACTIVE) }, modifier = Modifier.height(48.dp)) {
                            Text(stringResource(R.string.status_active))
                        }
                    }
                    if (product.status != ProductStatus.INACTIVE) {
                        OutlinedButton(onClick = { onSetStatus(product.id, ProductStatus.INACTIVE) }, modifier = Modifier.height(48.dp)) {
                            Text(stringResource(R.string.status_inactive))
                        }
                    }
                    IconButton(onClick = { onRequestDelete(product.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.common_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCategoriesSection(
    marketplaceUiState: MarketplaceUiState,
    onAddOrUpdateSub: (SubcategoryOption) -> Unit,
) {
    val allCats = MarketplaceCategory.entries.filter { it != MarketplaceCategory.ALL }
    var selectedCategory by remember { mutableStateOf(allCats.first()) }
    var showCatMenu by remember { mutableStateOf(false) }
    var nameEn by remember { mutableStateOf("") }
    var nameHi by remember { mutableStateOf("") }

    SettingsCategoryHeader(stringResource(R.string.admin_add_subcategory_header))
    SettingsGroupCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                onClick = { showCatMenu = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(selectedCategory.labelRes), style = MaterialTheme.typography.bodyMedium)
                    Icon(Icons.Outlined.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
                    allCats.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(stringResource(cat.labelRes)) },
                            onClick = {
                                selectedCategory = cat
                                showCatMenu = false
                            },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = nameEn,
                onValueChange = { nameEn = it },
                label = { Text(stringResource(R.string.admin_subcat_name_en)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = nameHi,
                onValueChange = { nameHi = it },
                label = { Text(stringResource(R.string.admin_subcat_name_hi)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val cleanId = "${selectedCategory.id}_${nameEn.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                    onAddOrUpdateSub(
                        SubcategoryOption(
                            id = cleanId,
                            categoryId = selectedCategory.id,
                            nameEn = nameEn.trim(),
                            nameHi = nameHi.trim().ifBlank { nameEn.trim() },
                            isActive = true,
                        ),
                    )
                    nameEn = ""
                    nameHi = ""
                },
                enabled = nameEn.trim().length >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.common_save))
            }
        }
    }

    SettingsCategoryHeader("${stringResource(R.string.home_categories_title)} (${allCats.size})")
    SettingsGroupCard {
        allCats.forEachIndexed { idx, cat ->
            val subCount = CategoryCatalog.subcategoriesFor(cat, marketplaceUiState.dynamicSubcategories).size
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(cat.labelRes), style = MaterialTheme.typography.bodyMedium)
                Text("$subCount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (idx < allCats.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminAdsSection(
    state: AdminUiState,
    onSetStatus: (String, String) -> Unit,
) {
    if (state.ads.isEmpty()) {
        SettingsInfoBanner(icon = Icons.Outlined.Campaign, text = stringResource(R.string.admin_empty))
        return
    }
    state.ads.forEach { ad ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${ad.businessName} • ${ad.status}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(ad.headline, style = MaterialTheme.typography.bodyMedium)
                Text("${ad.city} • ${ad.placement} • ${ad.contactPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("APPROVED", "PAUSED", "REJECTED").forEach { status ->
                        FilterChip(
                            selected = ad.status == status,
                            onClick = { onSetStatus(ad.id, status) },
                            label = { Text(status) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrdersSection(
    state: AdminUiState,
    onSetStatus: (String, String) -> Unit,
) {
    if (state.orders.isEmpty()) {
        SettingsInfoBanner(icon = Icons.Outlined.ReceiptLong, text = stringResource(R.string.admin_empty))
        return
    }
    state.orders.forEach { order ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${order.planCode} • ₹${order.amountInr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text("${order.orderType} • ${order.status} • ${order.createdLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PENDING_GATEWAY", "FAILED", "CANCELLED", "REFUNDED").forEach { st ->
                        FilterChip(
                            selected = order.status == st,
                            onClick = { onSetStatus(order.id, st) },
                            label = { Text(st) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminVerificationsSection(
    state: AdminUiState,
    onResolve: (reqId: String, userId: String, approve: Boolean) -> Unit,
) {
    if (state.verifications.isEmpty()) {
        SettingsInfoBanner(icon = Icons.Outlined.Verified, text = stringResource(R.string.admin_empty))
        return
    }
    state.verifications.forEach { v ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${v.businessName} • ${v.status}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                if (v.documentNote.isNotBlank()) {
                    Text(v.documentNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onResolve(v.id, v.userId, true) }, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.admin_approve))
                    }
                    OutlinedButton(onClick = { onResolve(v.id, v.userId, false) }, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.admin_reject))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminReportsSection(
    state: AdminUiState,
    onSetStatus: (String, String) -> Unit,
) {
    if (state.reports.isEmpty()) {
        SettingsInfoBanner(icon = Icons.Outlined.BugReport, text = stringResource(R.string.admin_empty))
        return
    }
    state.reports.forEach { report ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${report.category} • ${report.status}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(report.description, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                if (!report.listingId.isNullOrBlank()) {
                    Text("Listing ID: ${report.listingId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("OPEN", "IN_REVIEW", "RESOLVED").forEach { st ->
                        FilterChip(
                            selected = report.status == st,
                            onClick = { onSetStatus(report.id, st) },
                            label = { Text(st) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBlockedSection(state: AdminUiState) {
    if (state.blockedUsers.isEmpty()) {
        SettingsInfoBanner(icon = Icons.Outlined.Block, text = stringResource(R.string.admin_empty))
        return
    }
    SettingsGroupCard {
        state.blockedUsers.forEachIndexed { idx, row ->
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(row.blockedUserName.ifBlank { row.blockedUserId }, style = MaterialTheme.typography.titleSmall)
                Text("Blocker: ${row.blockerId.take(8)}… • ${row.createdLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (idx < state.blockedUsers.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun AdminSettingsSection(
    initialSupport: SupportConfig,
    initialFlags: FeatureFlags,
    isSaving: Boolean,
    onSave: (SupportConfig, FeatureFlags) -> Unit,
) {
    var email by remember(initialSupport.email) { mutableStateOf(initialSupport.email.orEmpty()) }
    var phone by remember(initialSupport.phone) { mutableStateOf(initialSupport.phone.orEmpty()) }
    var hours by remember(initialSupport.hours) { mutableStateOf(initialSupport.hours.orEmpty()) }
    var adsEnabled by remember(initialFlags.adsEnabled) { mutableStateOf(initialFlags.adsEnabled) }
    var commissionEnabled by remember(initialFlags.transactionCommissionEnabled) {
        mutableStateOf(initialFlags.transactionCommissionEnabled)
    }
    var gatewayReady by remember(initialFlags.paymentGatewayConfigured) {
        mutableStateOf(initialFlags.paymentGatewayConfigured)
    }

    SettingsCategoryHeader(stringResource(R.string.admin_flags_header))
    SettingsGroupCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminToggleRow(stringResource(R.string.admin_flag_ads), adsEnabled) { adsEnabled = it }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AdminToggleRow(stringResource(R.string.admin_flag_commission), commissionEnabled) { commissionEnabled = it }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AdminToggleRow(stringResource(R.string.admin_flag_gateway), gatewayReady) { gatewayReady = it }
        }
    }

    SettingsCategoryHeader(stringResource(R.string.help_contact_header))
    SettingsGroupCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(stringResource(R.string.help_email_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(stringResource(R.string.help_phone_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = hours,
                onValueChange = { hours = it },
                label = { Text(stringResource(R.string.help_hours_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    Button(
        onClick = {
            onSave(
                SupportConfig(
                    email = email.trim().ifBlank { null },
                    phone = phone.trim().ifBlank { null },
                    hours = hours.trim().ifBlank { null },
                ),
                FeatureFlags(
                    adsEnabled = adsEnabled,
                    transactionCommissionEnabled = commissionEnabled,
                    paymentGatewayConfigured = gatewayReady,
                ),
            )
        },
        enabled = !isSaving,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("admin_save_config_button"),
    ) {
        if (isSaving) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(stringResource(R.string.common_save))
    }
}

@Composable
private fun AdminToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
