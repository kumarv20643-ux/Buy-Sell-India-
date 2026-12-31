package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Product
import com.example.model.ProductStatus
import com.example.model.formatInr
import com.example.ui.components.ProductVisual
import com.example.viewmodel.MarketplaceUiState

// ==================== SECTION 9: MY ACTIVITY ====================

@Composable
fun MyActivityScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    onSetListingStatus: (String, ProductStatus) -> Unit,
    onDeleteListing: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onEditListing: (String) -> Unit = {},
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var deleteCandidateId by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        R.string.activity_tab_all,
        R.string.activity_tab_active,
        R.string.activity_tab_sold,
        R.string.activity_tab_inactive,
        R.string.activity_tab_saved,
        R.string.activity_tab_recent,
    )

    val displayed = when (selectedTab) {
        0 -> uiState.ownerListings
        1 -> uiState.activeOwnerListings
        2 -> uiState.soldOwnerListings
        3 -> uiState.inactiveOwnerListings
        4 -> uiState.savedProducts
        else -> uiState.recentlyViewedProducts
    }
    val isManageableOwnerTab = selectedTab in 0..3

    SettingsScaffold(
        title = stringResource(R.string.settings_activity_title),
        onBack = onBack,
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 0.dp,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            tabs.forEachIndexed { idx, resId ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(stringResource(resId)) },
                    modifier = Modifier.testTag("activity_tab_$idx"),
                )
            }
        }

        if (displayed.isEmpty()) {
            SettingsInfoBanner(
                icon = Icons.Outlined.Inventory2,
                text = stringResource(R.string.activity_empty_generic),
            )
        } else {
            displayed.forEach { product ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onProductClick(product.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProductVisual(
                                product = product,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formatInr(product.priceInr),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = product.city,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = when (product.status) {
                                            ProductStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
                                            ProductStatus.SOLD -> MaterialTheme.colorScheme.secondaryContainer
                                            ProductStatus.INACTIVE -> MaterialTheme.colorScheme.errorContainer
                                        },
                                    ) {
                                        Text(
                                            text = stringResource(product.status.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (product.status) {
                                                ProductStatus.ACTIVE -> MaterialTheme.colorScheme.onPrimaryContainer
                                                ProductStatus.SOLD -> MaterialTheme.colorScheme.onSecondaryContainer
                                                ProductStatus.INACTIVE -> MaterialTheme.colorScheme.onErrorContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (isManageableOwnerTab && product.isOwnerListing) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (product.isActive) {
                                    OutlinedButton(
                                        onClick = { onSetListingStatus(product.id, ProductStatus.SOLD) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.profile_mark_sold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { onSetListingStatus(product.id, ProductStatus.INACTIVE) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.profile_mark_inactive), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onSetListingStatus(product.id, ProductStatus.ACTIVE) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.profile_relist), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                IconButton(
                                    onClick = { onEditListing(product.id) },
                                    modifier = Modifier.testTag("activity_edit_${product.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.common_edit),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { deleteCandidateId = product.id },
                                    modifier = Modifier.testTag("activity_delete_${product.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.profile_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        } else if (selectedTab == 4) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onToggleWishlist(product) }) {
                                    Text(stringResource(R.string.cd_wishlist_remove))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val targetDeleteId = deleteCandidateId
    if (targetDeleteId != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidateId = null },
            title = { Text(stringResource(R.string.profile_delete_confirm_title)) },
            text = { Text(stringResource(R.string.profile_delete_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidateId = null
                        onDeleteListing(targetDeleteId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.common_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidateId = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

// ==================== SECTION 12: SEARCH HISTORY ====================

@Composable
fun SearchHistoryScreen(
    recentSearches: List<String>,
    onBack: () -> Unit,
    onSearchQueryTap: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    var showClearDialog by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(R.string.settings_search_history_title),
        onBack = onBack,
        actions = {
            if (recentSearches.isNotEmpty()) {
                TextButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("history_clear_all_button"),
                ) {
                    Text(stringResource(R.string.common_clear_all), color = MaterialTheme.colorScheme.error)
                }
            }
        },
    ) {
        if (recentSearches.isEmpty()) {
            SettingsInfoBanner(
                icon = Icons.Outlined.History,
                text = "${stringResource(R.string.history_empty_title)}\n${stringResource(R.string.history_empty_subtitle)}",
            )
        } else {
            Text(
                text = stringResource(R.string.history_tap_to_search),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SettingsGroupCard {
                recentSearches.forEachIndexed { idx, query ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSearchQueryTap(query) }
                            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = query,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onDeleteItem(query) },
                            modifier = Modifier.testTag("history_delete_$idx"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (idx < recentSearches.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.history_clear_confirm_title)) },
            text = { Text(stringResource(R.string.history_clear_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("history_confirm_clear_all_button"),
                ) {
                    Text(stringResource(R.string.common_clear_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

// ==================== SECTION 13: BLOCKED USERS ====================

@Composable
fun BlockedUsersScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onUnblock: (userId: String) -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_blocked_users_title),
        onBack = onBack,
    ) {
        if (uiState.blockedUsers.isEmpty()) {
            SettingsInfoBanner(
                icon = Icons.Outlined.Block,
                text = "${stringResource(R.string.blocked_empty_title)}\n${stringResource(R.string.blocked_empty_subtitle)}",
            )
        } else {
            SettingsGroupCard {
                uiState.blockedUsers.forEachIndexed { idx, blocked ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = blocked.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (blocked.blockedAtLabel.isNotBlank()) {
                                Text(
                                    text = stringResource(R.string.blocked_since, blocked.blockedAtLabel),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onUnblock(blocked.userId) },
                            modifier = Modifier.testTag("unblock_user_${blocked.userId}"),
                        ) {
                            Text(stringResource(R.string.blocked_unblock))
                        }
                    }
                    if (idx < uiState.blockedUsers.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}
