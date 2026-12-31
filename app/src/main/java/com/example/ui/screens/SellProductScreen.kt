package com.example.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SubdirectoryArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SupabaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.model.AppLanguage
import com.example.model.CategoryCatalog
import com.example.model.IndianCities
import com.example.model.IndianStates
import com.example.model.ItemCondition
import com.example.model.MarketplaceCategory
import com.example.model.Product
import com.example.model.SubcategoryOption
import com.example.model.UserLocation
import com.example.model.formatInr
import com.example.ui.components.CategoryPickerSheet
import com.example.ui.components.CityPickerSheet
import com.example.ui.components.SubcategoryPickerSheet
import com.example.ui.theme.VerifiedEmerald
import com.example.util.ProhibitedContentFilter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SellProductScreen(
    defaultSellerName: String,
    defaultCity: String,
    defaultPhone: String,
    defaultState: String = "",
    defaultDistrict: String = "",
    defaultVillage: String = "",
    language: AppLanguage = AppLanguage.ENGLISH,
    dynamicSubcategories: List<SubcategoryOption> = emptyList(),
    currentLocation: UserLocation?,
    isFetchingLocation: Boolean,
    isSubmitting: Boolean,
    isUploadingPhoto: Boolean,
    editingProduct: Product? = null,
    onCancelEdit: (() -> Unit)? = null,
    onRequestLocation: () -> Unit,
    onLocationDenied: () -> Unit,
    onSubmitListing: (
        selectedImageUri: Uri?,
        title: String,
        priceInr: Long,
        category: MarketplaceCategory,
        subcategoryId: String,
        condition: ItemCondition,
        city: String,
        locality: String,
        state: String,
        district: String,
        village: String,
        pinCode: String,
        fullAddress: String,
        location: UserLocation?,
        brand: String,
        model: String,
        warrantyInfo: String,
        description: String,
        sellerName: String,
        sellerPhone: String?,
        allowCalls: Boolean,
        allowWhatsapp: Boolean,
        showPhone: Boolean,
        negotiable: Boolean,
    ) -> Unit,
    defaultAllowCalls: Boolean = true,
    defaultAllowWhatsapp: Boolean = true,
    defaultShowPhone: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isEditMode = editingProduct != null
    if (isEditMode && onCancelEdit != null) {
        BackHandler { onCancelEdit() }
    }

    val listingCities = remember { IndianCities.filterNot { it == "All India" } }
    var selectedImageUri by remember(editingProduct?.id) { mutableStateOf<Uri?>(null) }
    var title by remember(editingProduct?.id) { mutableStateOf(editingProduct?.title.orEmpty()) }
    var brand by remember(editingProduct?.id) { mutableStateOf(editingProduct?.brand.orEmpty().takeIf { it != "Independent" }.orEmpty()) }
    var modelName by remember(editingProduct?.id) { mutableStateOf(editingProduct?.model.orEmpty()) }
    var warrantyInfo by remember(editingProduct?.id) {
        mutableStateOf(editingProduct?.warrantyInfo.orEmpty().takeIf { it != "Ask seller for details" }.orEmpty())
    }
    var priceText by remember(editingProduct?.id) { mutableStateOf(editingProduct?.priceInr?.toString().orEmpty()) }
    var category by remember(editingProduct?.id) { mutableStateOf(editingProduct?.category ?: MarketplaceCategory.MOBILE_TABLETS) }
    var subcategoryId by remember(editingProduct?.id) { mutableStateOf(editingProduct?.subcategoryId.orEmpty()) }
    var condition by remember(editingProduct?.id) { mutableStateOf(editingProduct?.condition ?: ItemCondition.GOOD) }
    var city by remember(editingProduct?.id) {
        mutableStateOf(editingProduct?.city?.ifBlank { null } ?: defaultCity.takeIf { it != "All India" } ?: "Mumbai")
    }
    var locality by remember(editingProduct?.id) { mutableStateOf(editingProduct?.locality.orEmpty()) }
    var stateName by remember(editingProduct?.id) { mutableStateOf(editingProduct?.state?.ifBlank { defaultState } ?: defaultState) }
    var district by remember(editingProduct?.id) { mutableStateOf(editingProduct?.district?.ifBlank { defaultDistrict } ?: defaultDistrict) }
    var village by remember(editingProduct?.id) { mutableStateOf(editingProduct?.village?.ifBlank { defaultVillage } ?: defaultVillage) }
    var pinCode by remember(editingProduct?.id) { mutableStateOf(editingProduct?.pinCode.orEmpty()) }
    var fullAddress by remember(editingProduct?.id) { mutableStateOf(editingProduct?.fullAddress.orEmpty()) }
    var description by remember(editingProduct?.id) { mutableStateOf(editingProduct?.description.orEmpty()) }
    var sellerName by remember(editingProduct?.id, defaultSellerName) {
        mutableStateOf(editingProduct?.seller?.name?.ifBlank { defaultSellerName } ?: defaultSellerName)
    }
    var sellerPhone by remember(editingProduct?.id, defaultPhone) {
        mutableStateOf((editingProduct?.seller?.phone ?: defaultPhone).filter { it.isDigit() }.takeLast(10))
    }
    var allowCalls by remember(editingProduct?.id, defaultAllowCalls) { mutableStateOf(editingProduct?.seller?.allowCalls ?: defaultAllowCalls) }
    var allowWhatsapp by remember(editingProduct?.id, defaultAllowWhatsapp) { mutableStateOf(editingProduct?.seller?.allowWhatsapp ?: defaultAllowWhatsapp) }
    var showPhone by remember(editingProduct?.id, defaultShowPhone) { mutableStateOf(editingProduct?.seller?.showPhone ?: defaultShowPhone) }
    var tagGpsLocation by remember(editingProduct?.id) { mutableStateOf(currentLocation != null || editingProduct?.latitude != null) }
    var isNegotiable by remember(editingProduct?.id) { mutableStateOf(editingProduct?.isNegotiable ?: true) }

    var showCategorySheet by remember { mutableStateOf(false) }
    var showSubcategorySheet by remember { mutableStateOf(false) }
    var showCitySheet by remember { mutableStateOf(false) }
    var showStateMenu by remember { mutableStateOf(false) }

    var formError by remember { mutableStateOf<String?>(null) }

    val availableSubcategories = remember(category, dynamicSubcategories) {
        CategoryCatalog.subcategoriesFor(category, dynamicSubcategories)
    }
    val selectedSubLabel = remember(subcategoryId, language, dynamicSubcategories) {
        CategoryCatalog.findSubcategoryLabel(subcategoryId, language, dynamicSubcategories)
    }

    val errTitle = stringResource(R.string.sell_err_title)
    val errPrice = stringResource(R.string.sell_err_price)
    val errDesc = stringResource(R.string.sell_err_desc)
    val errPin = stringResource(R.string.sell_err_pin)
    val errPhone = stringResource(R.string.sell_err_phone)
    val errProhibited = stringResource(R.string.sell_err_prohibited)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val cached = withContext(Dispatchers.IO) {
                    SupabaseRepository.copyUriToTempFile(context, uri, "pending_listing_")
                }
                if (cached != null) {
                    selectedImageUri = Uri.fromFile(cached)
                    formError = null
                } else {
                    // Fallback to direct URI so ImageDecoder/contentResolver still gets a shot at upload time
                    selectedImageUri = uri
                }
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            tagGpsLocation = true
            onRequestLocation()
        } else {
            tagGpsLocation = false
            onLocationDenied()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isEditMode && onCancelEdit != null) {
                    IconButton(onClick = onCancelEdit, modifier = Modifier.testTag("edit_listing_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(if (isEditMode) R.string.sell_edit_title else R.string.sell_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.sell_free_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = VerifiedEmerald,
                        maxLines = 1,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Photo Upload Card
            item {
                val previewModel: Any? = selectedImageUri ?: editingProduct?.imageUrl
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.sell_photo_header),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (previewModel != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            ) {
                                AsyncImage(
                                    model = previewModel,
                                    contentDescription = stringResource(R.string.sell_photo_header),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                IconButton(
                                    onClick = { selectedImageUri = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_remove_photo),
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sell_pick_photo_button"),
                        ) {
                            Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(if (previewModel == null) R.string.sell_add_photo else R.string.sell_change_photo))
                        }
                    }
                }
            }

            // Category & Subcategory Selection (22 Main Categories!)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.sell_category_header),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            onClick = { showCategorySheet = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sell_category_picker"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(category.icon, contentDescription = null, tint = category.tintColor, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.sell_main_category_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(stringResource(category.labelRes), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                                }
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                            }
                        }

                        if (availableSubcategories.isNotEmpty()) {
                            Surface(
                                onClick = { showSubcategorySheet = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sell_subcategory_picker"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.SubdirectoryArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.sell_subcategory_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = selectedSubLabel.ifBlank { stringResource(R.string.sell_choose_subcategory) },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }

            // Product Details Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(100); formError = null },
                            label = { Text(stringResource(R.string.sell_product_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sell_title_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = brand,
                                onValueChange = { brand = it.take(60) },
                                label = { Text(stringResource(R.string.sell_brand_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("sell_brand_input"),
                            )
                            OutlinedTextField(
                                value = modelName,
                                onValueChange = { modelName = it.take(80) },
                                label = { Text(stringResource(R.string.sell_model_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("sell_model_input"),
                            )
                        }
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { c -> c.isDigit() }.take(9); formError = null },
                            label = { Text(stringResource(R.string.sell_price_label)) },
                            supportingText = {
                                val parsed = priceText.toLongOrNull()
                                if (parsed != null && parsed > 0L) Text(formatInr(parsed))
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sell_price_input"),
                        )
                        Text(
                            text = stringResource(R.string.sell_condition_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ItemCondition.entries.forEach { cond ->
                                FilterChip(
                                    selected = condition == cond,
                                    onClick = { condition = cond },
                                    label = { Text(stringResource(cond.labelRes)) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(2000); formError = null },
                            label = { Text(stringResource(R.string.sell_description_label)) },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth().testTag("sell_description_input"),
                        )
                        OutlinedTextField(
                            value = warrantyInfo,
                            onValueChange = { warrantyInfo = it.take(120) },
                            label = { Text(stringResource(R.string.sell_warranty_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(R.string.sell_negotiable), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = isNegotiable, onCheckedChange = { isNegotiable = it })
                        }
                    }
                }
            }

            // Full Location Card (State, District, City, Village, PIN, Address, GPS)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.sell_location_header),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Box {
                            OutlinedTextField(
                                value = stateName,
                                onValueChange = { stateName = it },
                                readOnly = true,
                                label = { Text(stringResource(R.string.loc_state_label)) },
                                trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showStateMenu = true },
                                enabled = false,
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { showStateMenu = true },
                            )
                            DropdownMenu(
                                expanded = showStateMenu,
                                onDismissRequest = { showStateMenu = false },
                            ) {
                                IndianStates.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text(st) },
                                        onClick = {
                                            stateName = st
                                            showStateMenu = false
                                        },
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = district,
                                onValueChange = { district = it.take(60) },
                                label = { Text(stringResource(R.string.loc_district_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = pinCode,
                                onValueChange = { pinCode = it.filter { c -> c.isDigit() }.take(6); formError = null },
                                label = { Text(stringResource(R.string.sell_pin_label)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("sell_pin_input"),
                            )
                        }
                        Surface(
                            onClick = { showCitySheet = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(city, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = village,
                                onValueChange = { village = it.take(80) },
                                label = { Text(stringResource(R.string.loc_city_village_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = locality,
                                onValueChange = { locality = it.take(80) },
                                label = { Text(stringResource(R.string.sell_locality_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = fullAddress,
                            onValueChange = { fullAddress = it.take(240) },
                            label = { Text(stringResource(R.string.sell_full_address_label)) },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            if (isFetchingLocation) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (tagGpsLocation && currentLocation != null) Icons.Outlined.CheckCircle else Icons.Outlined.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    if (tagGpsLocation && currentLocation != null) R.string.sell_gps_tagged else R.string.sell_tag_gps,
                                ),
                            )
                        }
                    }
                }
            }

            // Seller Contact Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.sell_seller_header),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = sellerName,
                            onValueChange = { sellerName = it.take(80) },
                            label = { Text(stringResource(R.string.sell_seller_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = sellerPhone,
                            onValueChange = { sellerPhone = it.filter { c -> c.isDigit() }.take(10); formError = null },
                            label = { Text(stringResource(R.string.sell_seller_mobile_label)) },
                            prefix = { Text("+91 ") },
                            leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sell_phone_input"),
                        )
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(stringResource(R.string.contact_allow_calls), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = allowCalls, onCheckedChange = { allowCalls = it })
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(stringResource(R.string.contact_allow_whatsapp), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = allowWhatsapp, onCheckedChange = { allowWhatsapp = it })
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(stringResource(R.string.contact_show_phone), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = showPhone, onCheckedChange = { showPhone = it })
                        }
                    }
                }
            }

            if (formError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = formError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // Submit Button
            item {
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        val priceVal = priceText.toLongOrNull() ?: 0L
                        val trimmedDesc = description.trim()
                        val cleanPin = pinCode.filter { it.isDigit() }
                        val cleanPhone = sellerPhone.filter { it.isDigit() }
                        when {
                            trimmedTitle.length < 3 -> formError = errTitle
                            priceVal <= 0L -> formError = errPrice
                            trimmedDesc.length < 10 -> formError = errDesc
                            cleanPin.isNotEmpty() && cleanPin.length != 6 -> formError = errPin
                            (allowCalls || allowWhatsapp || showPhone) && cleanPhone.length != 10 -> formError = errPhone
                            !ProhibitedContentFilter.isAllowed(trimmedTitle, trimmedDesc, brand, modelName) ->
                                formError = errProhibited
                            else -> {
                                formError = null
                                onSubmitListing(
                                    selectedImageUri,
                                    trimmedTitle,
                                    priceVal,
                                    category,
                                    subcategoryId,
                                    condition,
                                    city,
                                    locality.trim().ifBlank { village.trim().ifBlank { city } },
                                    stateName.trim(),
                                    district.trim(),
                                    village.trim(),
                                    cleanPin,
                                    fullAddress.trim(),
                                    if (tagGpsLocation) currentLocation else null,
                                    brand.trim(),
                                    modelName.trim(),
                                    warrantyInfo.trim(),
                                    trimmedDesc,
                                    sellerName.trim().ifBlank { defaultSellerName },
                                    cleanPhone.takeIf { it.length == 10 },
                                    allowCalls,
                                    allowWhatsapp,
                                    showPhone,
                                    isNegotiable,
                                )
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sell_publish_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(if (isUploadingPhoto) R.string.sell_uploading_photo else R.string.common_loading))
                    } else {
                        Text(
                            text = stringResource(if (isEditMode) R.string.sell_save_changes else R.string.sell_publish_free),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showCategorySheet) {
        CategoryPickerSheet(
            categories = MarketplaceCategory.listingCategories,
            selectedCategory = category,
            onSelect = { chosen ->
                if (chosen != category) {
                    category = chosen
                    subcategoryId = ""
                }
            },
            onDismiss = { showCategorySheet = false },
        )
    }

    if (showSubcategorySheet) {
        SubcategoryPickerSheet(
            categoryLabel = stringResource(category.labelRes),
            subcategories = availableSubcategories,
            selectedId = subcategoryId,
            language = language,
            onSelect = { sub -> subcategoryId = sub.id },
            onDismiss = { showSubcategorySheet = false },
        )
    }

    if (showCitySheet) {
        CityPickerSheet(
            cities = listingCities,
            selectedCity = city,
            onCitySelected = { city = it },
            onDismiss = { showCitySheet = false },
        )
    }
}
