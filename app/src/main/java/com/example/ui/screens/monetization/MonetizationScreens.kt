package com.example.ui.screens.monetization

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FeaturedPlan
import com.example.model.MembershipPlan
import com.example.ui.screens.settings.SettingsCategoryHeader
import com.example.ui.screens.settings.SettingsGroupCard
import com.example.ui.screens.settings.SettingsInfoBanner
import com.example.ui.screens.settings.SettingsScaffold
import com.example.viewmodel.MarketplaceUiState

@Composable
fun MonetizationHubScreen(
    uiState: MarketplaceUiState,
    onBack: () -> Unit,
    onLoadData: () -> Unit,
    onRequestFeatured: (listingId: String, plan: FeaturedPlan) -> Unit,
    onRequestMembership: (plan: MembershipPlan) -> Unit,
    onSubmitVerification: (businessName: String, note: String, onDone: () -> Unit) -> Unit,
    onSubmitLocalAd: (
        businessName: String,
        headline: String,
        description: String,
        city: String,
        phone: String,
        targetUrl: String,
        placement: String,
        onDone: () -> Unit,
    ) -> Unit,
) {
    LaunchedEffect(Unit) { onLoadData() }

    val activeListings = uiState.activeOwnerListings
    var selectedListingId by remember(activeListings) { mutableStateOf(activeListings.firstOrNull()?.id.orEmpty()) }
    var showListingMenu by remember { mutableStateOf(false) }

    var verifyBiz by remember { mutableStateOf("") }
    var verifyNote by remember { mutableStateOf("") }

    var adBiz by remember { mutableStateOf("") }
    var adHeadline by remember { mutableStateOf("") }
    var adDesc by remember { mutableStateOf("") }
    var adCity by remember { mutableStateOf(uiState.currentUser.city) }
    var adPhone by remember { mutableStateOf(uiState.currentUser.phone) }
    var adUrl by remember { mutableStateOf("") }
    var adPlacement by remember { mutableStateOf("HOME_FEED") }

    val lang = uiState.settings.language

    SettingsScaffold(
        title = stringResource(R.string.monetize_title),
        onBack = onBack,
    ) {
        SettingsInfoBanner(
            icon = Icons.Outlined.CheckCircle,
            text = stringResource(R.string.monetize_free_uploads_banner),
        )

        if (!uiState.featureFlags.paymentGatewayConfigured) {
            SettingsInfoBanner(
                icon = Icons.Outlined.Info,
                text = stringResource(R.string.monetize_gateway_notice),
            )
        }

        // Featured Product Plans
        SettingsCategoryHeader(stringResource(R.string.monetize_featured_header))
        SettingsGroupCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (activeListings.isEmpty()) {
                    Text(
                        text = stringResource(R.string.monetize_no_active_listings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val chosen = activeListings.firstOrNull { it.id == selectedListingId } ?: activeListings.first()
                    OutlinedButton(
                        onClick = { showListingMenu = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(chosen.title, maxLines = 1, modifier = Modifier.weight(1f))
                    }
                    DropdownMenu(expanded = showListingMenu, onDismissRequest = { showListingMenu = false }) {
                        activeListings.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.title) },
                                onClick = {
                                    selectedListingId = item.id
                                    showListingMenu = false
                                },
                            )
                        }
                    }
                }
                FeaturedPlan.entries.forEach { plan ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.label(lang), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("₹${plan.priceInr}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Button(
                                onClick = { if (selectedListingId.isNotBlank()) onRequestFeatured(selectedListingId, plan) },
                                enabled = selectedListingId.isNotBlank() && !uiState.isSubmitting,
                                modifier = Modifier.testTag("featured_plan_${plan.code}"),
                            ) {
                                Text(stringResource(R.string.monetize_request_btn))
                            }
                        }
                    }
                }
            }
        }

        // Premium Seller Membership
        SettingsCategoryHeader(stringResource(R.string.monetize_membership_header))
        SettingsGroupCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.monetize_current_tier, uiState.currentUser.membershipTier),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                MembershipPlan.entries.forEach { plan ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.label(lang), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("₹${plan.priceInr}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Button(
                                onClick = { onRequestMembership(plan) },
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier.testTag("membership_plan_${plan.code}"),
                            ) {
                                Text(stringResource(R.string.monetize_request_btn))
                            }
                        }
                    }
                }
            }
        }

        // Verified Seller Request
        SettingsCategoryHeader(stringResource(R.string.monetize_verified_header))
        SettingsGroupCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(
                            if (uiState.currentUser.isVerifiedSeller) R.string.monetize_verified_active
                            else R.string.monetize_verified_status,
                            uiState.currentUser.verificationStatus,
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                if (!uiState.currentUser.isVerifiedSeller) {
                    OutlinedTextField(
                        value = verifyBiz,
                        onValueChange = { verifyBiz = it.take(100) },
                        label = { Text(stringResource(R.string.monetize_biz_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = verifyNote,
                        onValueChange = { verifyNote = it.take(400) },
                        label = { Text(stringResource(R.string.monetize_verify_note)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onSubmitVerification(verifyBiz, verifyNote) {
                                verifyBiz = ""
                                verifyNote = ""
                            }
                        },
                        enabled = !uiState.isSubmitting && verifyNote.trim().length >= 10,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_verification_button"),
                    ) {
                        Text(stringResource(R.string.monetize_apply_verified))
                    }
                }
            }
        }

        // Local Business Advertisement
        SettingsCategoryHeader(stringResource(R.string.monetize_local_ad_header))
        SettingsGroupCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Text(stringResource(R.string.monetize_local_ad_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(value = adBiz, onValueChange = { adBiz = it.take(100) }, label = { Text(stringResource(R.string.monetize_biz_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = adHeadline, onValueChange = { adHeadline = it.take(120) }, label = { Text(stringResource(R.string.monetize_ad_headline)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = adDesc, onValueChange = { adDesc = it.take(400) }, label = { Text(stringResource(R.string.monetize_ad_desc)) }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = adCity, onValueChange = { adCity = it.take(60) }, label = { Text(stringResource(R.string.auth_city_label)) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = adPhone, onValueChange = { adPhone = it.take(15) }, label = { Text(stringResource(R.string.sell_seller_mobile_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = adUrl, onValueChange = { adUrl = it.take(200) }, label = { Text(stringResource(R.string.monetize_ad_url)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = adPlacement == "HOME_FEED", onClick = { adPlacement = "HOME_FEED" }, label = { Text(stringResource(R.string.nav_home)) })
                    FilterChip(selected = adPlacement == "SEARCH_FEED", onClick = { adPlacement = "SEARCH_FEED" }, label = { Text(stringResource(R.string.nav_search)) })
                }
                Button(
                    onClick = {
                        onSubmitLocalAd(adBiz, adHeadline, adDesc, adCity, adPhone, adUrl, adPlacement) {
                            adBiz = ""
                            adHeadline = ""
                            adDesc = ""
                            adUrl = ""
                        }
                    },
                    enabled = !uiState.isSubmitting && adBiz.trim().length >= 2 && adHeadline.trim().length >= 4,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_local_ad_button"),
                ) {
                    Text(stringResource(R.string.monetize_submit_ad))
                }
            }
        }

        // My Pending / Past Requests
        if (uiState.myOrders.isNotEmpty()) {
            SettingsCategoryHeader(stringResource(R.string.monetize_orders_header))
            SettingsGroupCard {
                uiState.myOrders.forEachIndexed { i, order ->
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("${order.orderType} • ${order.planCode}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Text("₹${order.amountInr}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${order.status} • ${order.createdLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (i < uiState.myOrders.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }

        SettingsInfoBanner(
            icon = Icons.Outlined.Info,
            text = stringResource(
                if (uiState.featureFlags.transactionCommissionEnabled) R.string.monetize_commission_enabled
                else R.string.monetize_commission_disabled,
            ),
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}
