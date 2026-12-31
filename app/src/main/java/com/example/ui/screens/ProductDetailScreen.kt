package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppLanguage
import com.example.model.CategoryCatalog
import com.example.model.OfferType
import com.example.model.Product
import com.example.model.Seller
import com.example.model.SubcategoryOption
import com.example.model.formatDistanceKm
import com.example.model.formatInr
import com.example.ui.components.FeaturedProductCard
import com.example.ui.components.ProductVisual
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.FeaturedAmber
import com.example.ui.theme.FeaturedAmberBg
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.util.ContactActions

@Composable
fun ProductDetailScreen(
    product: Product,
    isWishlisted: Boolean,
    similarProducts: List<Product>,
    wishlistIds: Set<String>,
    onBack: () -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onProductClick: (String) -> Unit,
    onChatClick: (Product) -> Unit,
    onActionMessage: (String) -> Unit,
    onSubmitOffer: (Long, String, OfferType) -> Unit,
    isSellerBlocked: Boolean = false,
    onBlockSeller: (Seller) -> Unit = {},
    onUnblockSeller: (Seller) -> Unit = {},
    onReportClick: () -> Unit = {},
    onEditClick: (String) -> Unit = {},
    language: AppLanguage = AppLanguage.ENGLISH,
    dynamicSubcategories: List<SubcategoryOption> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showOfferSheet by remember { mutableStateOf(false) }
    var showBuySheet by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }

    val hasPhone = !product.seller.phone.isNullOrBlank()
    val canCall = !isSellerBlocked && product.seller.allowCalls && hasPhone
    val canWhatsApp = !isSellerBlocked && product.seller.allowWhatsapp && hasPhone
    val showPhoneNumber = product.seller.showPhone && hasPhone

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (product.isOwnerListing) {
                        val badgeText = when {
                            product.isSold -> "${stringResource(R.string.details_owner_listing_badge)} • ${stringResource(R.string.status_sold)}"
                            product.isInactive -> "${stringResource(R.string.details_owner_listing_badge)} • ${stringResource(R.string.status_inactive)}"
                            else -> "${stringResource(R.string.details_owner_listing_badge)} • ${stringResource(R.string.status_active)}"
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                        Button(
                            onClick = { onEditClick(product.id) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("detail_edit_listing_button"),
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.common_edit))
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onChatClick(product) },
                            enabled = !isSellerBlocked,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("detail_chat_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(stringResource(R.string.details_chat), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { showOfferSheet = true },
                            enabled = !product.isSold && !product.isInactive && !isSellerBlocked,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("detail_make_offer_button"),
                        ) {
                            Icon(Icons.Outlined.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(stringResource(R.string.details_make_offer), style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { showBuySheet = true },
                            enabled = !product.isSold && !product.isInactive && !isSellerBlocked,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("detail_buy_now_button"),
                        ) {
                            Icon(Icons.Outlined.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(
                                    when {
                                        product.isSold -> R.string.badge_sold
                                        product.isInactive -> R.string.badge_inactive
                                        else -> R.string.details_contact_seller
                                    },
                                ),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Product Photo Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.18f),
                ) {
                    ProductVisual(product = product, modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                            .background(Brush.verticalGradient(listOf(Color(0x66072B73), Color.Transparent))),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                            }
                        }

                        Row {
                            IconButton(
                                onClick = { ContactActions.shareListing(context, product) },
                                modifier = Modifier.testTag("detail_share_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.cd_share), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
                                }
                            }
                            IconButton(
                                onClick = { onToggleWishlist(product) },
                                modifier = Modifier.testTag("detail_wishlist_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = stringResource(if (isWishlisted) R.string.cd_wishlist_remove else R.string.cd_wishlist_add),
                                        tint = if (isWishlisted) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (product.isFeatured && !product.isSold) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FeaturedAmberBg,
                            border = BorderStroke(1.dp, FeaturedAmber.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = FeaturedAmber, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.badge_featured), style = MaterialTheme.typography.labelSmall, color = FeaturedAmber)
                            }
                        }
                    }
                }
            }

            // Title & Price Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = formatInr(product.priceInr),
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (product.originalPriceInr != null && product.originalPriceInr > product.priceInr) {
                                Text(
                                    text = formatInr(product.originalPriceInr),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textDecoration = TextDecoration.LineThrough,
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(stringResource(product.condition.labelRes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            if (product.isNegotiable) {
                                Surface(shape = RoundedCornerShape(8.dp), color = VerifiedEmeraldBg) {
                                    Text(stringResource(R.string.badge_negotiable), style = MaterialTheme.typography.labelMedium, color = VerifiedEmerald, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(stringResource(product.category.labelRes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }

                        Text(product.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = buildString {
                                        append("${product.locality}, ${product.city}")
                                        product.distanceKm?.let { append(" • ${formatDistanceKm(it)}") }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(product.postedLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Blocked Banner
            if (!product.isOwnerListing && isSellerBlocked) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Block, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(20.dp))
                            Text(
                                text = stringResource(R.string.details_seller_blocked_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Direct Contact Actions Card (Call, WhatsApp)
            if (!product.isOwnerListing) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        ContactActions.openDialer(context, product.seller.phone)
                                            .onFailure { onActionMessage(it.localizedMessage ?: "Call unavailable.") }
                                    },
                                    enabled = canCall,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_call_button"),
                                ) {
                                    Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(stringResource(R.string.details_call))
                                }

                                Button(
                                    onClick = {
                                        ContactActions.openWhatsApp(context, product.seller.phone, product.title, product.priceInr)
                                            .onFailure { onActionMessage(it.localizedMessage ?: "WhatsApp unavailable.") }
                                    },
                                    enabled = canWhatsApp,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VerifiedEmerald,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("detail_whatsapp_button"),
                                ) {
                                    Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(stringResource(R.string.details_whatsapp))
                                }
                            }
                            if (!showPhoneNumber && !isSellerBlocked) {
                                Text(
                                    text = stringResource(R.string.details_phone_hidden),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Key Specs Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.details_specs_title), style = MaterialTheme.typography.titleMedium)
                        SpecRow(label = stringResource(R.string.details_spec_brand), value = product.brand)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SpecRow(label = stringResource(R.string.details_spec_condition), value = stringResource(product.condition.labelRes))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SpecRow(label = stringResource(R.string.details_spec_warranty), value = product.warrantyInfo)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SpecRow(label = stringResource(R.string.details_spec_category), value = stringResource(product.category.labelRes))
                        if (product.subcategoryId.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SpecRow(
                                label = stringResource(R.string.sell_subcategory_label),
                                value = CategoryCatalog.findSubcategoryLabel(
                                    product.subcategoryId,
                                    language,
                                    dynamicSubcategories,
                                ),
                            )
                        }
                        if (product.model.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SpecRow(label = stringResource(R.string.sell_model_label), value = product.model)
                        }
                        val fullLoc = listOf(product.village, product.district, product.state, product.pinCode)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                        if (fullLoc.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SpecRow(label = stringResource(R.string.sell_location_label), value = fullLoc)
                        }
                        if (product.fullAddress.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SpecRow(label = stringResource(R.string.sell_address_label), value = product.fullAddress)
                        }
                    }
                }
            }

            // Description Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.details_description_title), style = MaterialTheme.typography.titleMedium)
                        Text(product.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Seller Card
            item {
                val seller = product.seller
                val initials = seller.name.split(" ")
                    .filter { it.isNotEmpty() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifEmpty { "S" }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.details_seller_title), style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!seller.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = seller.avatarUrl,
                                    contentDescription = seller.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(initials, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(seller.name, style = MaterialTheme.typography.titleMedium)
                                    if (seller.isVerified) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.Outlined.Verified, contentDescription = stringResource(R.string.cd_verified_seller), tint = VerifiedEmerald, modifier = Modifier.size(18.dp))
                                    }
                                }
                                val sellerMeta = if (showPhoneNumber && !seller.phone.isNullOrBlank()) {
                                    "${seller.city} • +91 ${seller.phone}"
                                } else {
                                    seller.city
                                }
                                Text(
                                    text = sellerMeta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.details_safety_tip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }

                        if (!product.isOwnerListing) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (isSellerBlocked) onUnblockSeller(seller) else showBlockDialog = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_block_seller_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Block,
                                        contentDescription = null,
                                        tint = if (isSellerBlocked) MaterialTheme.colorScheme.primary else AlertCrimson,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(if (isSellerBlocked) R.string.details_unblock_seller else R.string.details_block_seller),
                                        color = if (isSellerBlocked) MaterialTheme.colorScheme.primary else AlertCrimson,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onReportClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_report_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.details_report_listing),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Similar Listings
            if (similarProducts.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.details_similar_title),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(similarProducts, key = { it.id }) { item ->
                                FeaturedProductCard(
                                    product = item,
                                    isWishlisted = wishlistIds.contains(item.id),
                                    onClick = { onProductClick(item.id) },
                                    onToggleWishlist = { onToggleWishlist(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOfferSheet) {
        OfferActionSheet(
            product = product,
            type = OfferType.OFFER,
            onDismiss = { showOfferSheet = false },
            onSubmit = { amount, note ->
                onSubmitOffer(amount, note, OfferType.OFFER)
                showOfferSheet = false
            },
        )
    }

    if (showBuySheet) {
        OfferActionSheet(
            product = product,
            type = OfferType.BUY_REQUEST,
            onDismiss = { showBuySheet = false },
            onSubmit = { amount, note ->
                onSubmitOffer(amount, note, OfferType.BUY_REQUEST)
                showBuySheet = false
            },
        )
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text(stringResource(R.string.chat_block_confirm_title, product.seller.name)) },
            text = { Text(stringResource(R.string.chat_block_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockDialog = false
                        onBlockSeller(product.seller)
                    },
                    modifier = Modifier.testTag("confirm_block_seller_button"),
                ) {
                    Text(stringResource(R.string.details_block_seller), color = AlertCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfferActionSheet(
    product: Product,
    type: OfferType,
    onDismiss: () -> Unit,
    onSubmit: (Long, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultOffer = if (type == OfferType.BUY_REQUEST) product.priceInr.toString() else (product.priceInr * 9 / 10).toString()
    var priceText by remember { mutableStateOf(defaultOffer) }
    var noteText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(if (type == OfferType.BUY_REQUEST) R.string.details_buy_title else R.string.details_offer_title), style = MaterialTheme.typography.headlineSmall)
            Text("${product.title} • Asking ${formatInr(product.priceInr)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            OutlinedTextField(
                value = priceText,
                onValueChange = {
                    priceText = it.filter { ch -> ch.isDigit() }
                    errorText = null
                },
                label = { Text(stringResource(R.string.details_offer_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = errorText != null,
                supportingText = errorText?.let { err -> { Text(err) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offer_price_input"),
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(stringResource(R.string.details_offer_note_hint)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offer_note_input"),
                shape = RoundedCornerShape(14.dp),
            )

            Button(
                onClick = {
                    val amount = priceText.toLongOrNull()
                    if (amount == null || amount <= 0L) {
                        errorText = "Enter a valid amount in rupees"
                    } else {
                        onSubmit(amount, noteText)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("offer_submit_button"),
            ) {
                Text(stringResource(if (type == OfferType.BUY_REQUEST) R.string.details_buy_confirm else R.string.details_offer_submit))
            }
        }
    }
}
