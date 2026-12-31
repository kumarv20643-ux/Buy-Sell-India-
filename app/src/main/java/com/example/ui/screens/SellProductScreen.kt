package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.IndianCities
import com.example.model.ItemCondition
import com.example.model.MarketplaceCategory
import com.example.model.UserLocation
import com.example.model.formatInr
import com.example.ui.components.CityPickerSheet
import com.example.ui.theme.VerifiedEmerald

@Composable
fun SellProductScreen(
    defaultCity: String,
    defaultPhone: String,
    currentLocation: UserLocation?,
    isFetchingLocation: Boolean,
    isSubmitting: Boolean,
    isUploadingPhoto: Boolean,
    onRequestLocation: () -> Unit,
    onLocationDenied: () -> Unit,
    onPublish: (
        selectedImageUri: Uri?,
        title: String,
        priceInr: Long,
        category: MarketplaceCategory,
        condition: ItemCondition,
        city: String,
        locality: String,
        location: UserLocation?,
        brand: String,
        warrantyInfo: String,
        description: String,
        sellerPhone: String?,
        allowCalls: Boolean,
        allowWhatsapp: Boolean,
        showPhone: Boolean,
        negotiable: Boolean,
        featured: Boolean,
    ) -> Unit,
    defaultAllowCalls: Boolean = true,
    defaultAllowWhatsapp: Boolean = true,
    defaultShowPhone: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val listingCities = remember { IndianCities.filterNot { it == "All India" } }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var warrantyInfo by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var locality by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var sellerPhone by remember(defaultPhone) { mutableStateOf(defaultPhone.filter { it.isDigit() }.take(10)) }
    var allowCalls by remember(defaultAllowCalls) { mutableStateOf(defaultAllowCalls) }
    var allowWhatsapp by remember(defaultAllowWhatsapp) { mutableStateOf(defaultAllowWhatsapp) }
    var showPhone by remember(defaultShowPhone) { mutableStateOf(defaultShowPhone) }
    var tagGpsLocation by remember { mutableStateOf(currentLocation != null) }
    var category by remember { mutableStateOf(MarketplaceCategory.MOBILES) }
    var condition by remember { mutableStateOf(ItemCondition.LIKE_NEW) }
    var city by remember { mutableStateOf(defaultCity.takeIf { it != "All India" } ?: "Mumbai") }
    var isNegotiable by remember { mutableStateOf(true) }
    var isFeatured by remember { mutableStateOf(false) }
    var showCitySheet by remember { mutableStateOf(false) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) selectedImageUri = uri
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.sell_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.sell_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Product Photo Upload Card (Supabase Storage)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.sell_photo_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (selectedImageUri != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                            ) {
                                AsyncImage(
                                    model = selectedImageUri,
                                    contentDescription = stringResource(R.string.cd_product_image),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                IconButton(
                                    onClick = { selectedImageUri = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.cd_remove_photo),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .testTag("sell_pick_photo_button")
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddAPhoto,
                                        contentDescription = stringResource(R.string.cd_pick_photo),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.sell_photo_hint),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Photo is compressed automatically and uploaded securely to Supabase Storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Item Basics Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it.take(100)
                                titleError = null
                            },
                            label = { Text(stringResource(R.string.sell_field_title)) },
                            placeholder = { Text(stringResource(R.string.sell_field_title_hint)) },
                            singleLine = true,
                            isError = titleError != null,
                            supportingText = titleError?.let { err -> { Text(err) } },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sell_title_input"),
                        )

                        OutlinedTextField(
                            value = brand,
                            onValueChange = { brand = it.take(60) },
                            label = { Text(stringResource(R.string.sell_field_brand)) },
                            placeholder = { Text(stringResource(R.string.sell_field_brand_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sell_brand_input"),
                        )

                        OutlinedTextField(
                            value = warrantyInfo,
                            onValueChange = { warrantyInfo = it.take(120) },
                            label = { Text(stringResource(R.string.sell_field_warranty)) },
                            placeholder = { Text(stringResource(R.string.sell_field_warranty_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Text(text = stringResource(R.string.sell_field_category), style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MarketplaceCategory.listingCategories) { item ->
                                val selected = category == item
                                FilterChip(
                                    selected = selected,
                                    onClick = { category = item },
                                    label = { Text(stringResource(item.labelRes)) },
                                    leadingIcon = {
                                        Icon(item.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.height(48.dp),
                                )
                            }
                        }

                        Text(text = stringResource(R.string.sell_field_condition), style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ItemCondition.entries) { item ->
                                FilterChip(
                                    selected = condition == item,
                                    onClick = { condition = item },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.height(48.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Pricing, Location & Contact Card
            item {
                val parsedPrice = priceText.toLongOrNull()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = {
                                priceText = it.filter { ch -> ch.isDigit() }.take(8)
                                priceError = null
                            },
                            label = { Text(stringResource(R.string.sell_field_price)) },
                            placeholder = { Text(stringResource(R.string.sell_field_price_hint)) },
                            prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = priceError != null,
                            supportingText = {
                                if (priceError != null) Text(priceError!!)
                                else if (parsedPrice != null && parsedPrice > 0L) Text("Listed at ${formatInr(parsedPrice)}")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sell_price_input"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = stringResource(R.string.sell_field_negotiable), style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = isNegotiable,
                                onCheckedChange = { isNegotiable = it },
                                modifier = Modifier.testTag("sell_negotiable_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                onClick = { showCitySheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("sell_city_selector"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(city, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                    }
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            OutlinedTextField(
                                value = locality,
                                onValueChange = { locality = it.take(80) },
                                label = { Text(stringResource(R.string.sell_field_locality)) },
                                placeholder = { Text(stringResource(R.string.sell_field_locality_hint)) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sell_locality_input"),
                            )
                        }

                        // GPS Nearby Tagging Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isFetchingLocation) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.MyLocation,
                                        contentDescription = null,
                                        tint = if (tagGpsLocation && currentLocation != null) VerifiedEmerald else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column {
                                    Text(stringResource(R.string.sell_use_location), style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = if (tagGpsLocation && currentLocation != null) "GPS tagged for nearby buyers" else "Optional — helps local buyers find it",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (tagGpsLocation && currentLocation != null) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = tagGpsLocation,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        locationLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                            ),
                                        )
                                    } else {
                                        tagGpsLocation = false
                                    }
                                },
                                modifier = Modifier.testTag("sell_gps_switch"),
                            )
                        }

                        // Call, WhatsApp & Phone Visibility
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.sell_allow_calls),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = allowCalls,
                                onCheckedChange = {
                                    allowCalls = it
                                    phoneError = null
                                },
                                modifier = Modifier.testTag("sell_allow_calls_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.sell_allow_whatsapp),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = allowWhatsapp,
                                onCheckedChange = {
                                    allowWhatsapp = it
                                    phoneError = null
                                },
                                modifier = Modifier.testTag("sell_allow_whatsapp_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.sell_show_phone),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = showPhone,
                                onCheckedChange = {
                                    showPhone = it
                                    phoneError = null
                                },
                                modifier = Modifier.testTag("sell_show_phone_switch"),
                            )
                        }

                        if (allowCalls || allowWhatsapp || showPhone) {
                            OutlinedTextField(
                                value = sellerPhone,
                                onValueChange = {
                                    sellerPhone = it.filter { ch -> ch.isDigit() }.take(10)
                                    phoneError = null
                                },
                                label = { Text(stringResource(R.string.auth_phone)) },
                                prefix = { Text("+91 ", fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
                                singleLine = true,
                                isError = phoneError != null,
                                supportingText = phoneError?.let { err -> { Text(err) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sell_phone_input"),
                            )
                        }
                    }
                }
            }

            // Description & Featured
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it.take(2000)
                                descriptionError = null
                            },
                            label = { Text(stringResource(R.string.sell_field_description)) },
                            placeholder = { Text(stringResource(R.string.sell_field_description_hint)) },
                            minLines = 3,
                            maxLines = 6,
                            isError = descriptionError != null,
                            supportingText = descriptionError?.let { err -> { Text(err) } },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sell_description_input"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.sell_field_featured), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "Highlight in the home Featured carousel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = isFeatured,
                                onCheckedChange = { isFeatured = it },
                                modifier = Modifier.testTag("sell_featured_switch"),
                            )
                        }
                    }
                }
            }

            // Submit Button
            item {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val trimmedTitle = title.trim()
                        val amount = priceText.toLongOrNull()
                        val trimmedDesc = description.trim()
                        var valid = true
                        if (trimmedTitle.length < 3) {
                            titleError = "Enter a product title (3-100 characters)."
                            valid = false
                        }
                        if (amount == null || amount <= 0L) {
                            priceError = "Enter a valid asking price in ₹."
                            valid = false
                        }
                        if (trimmedDesc.length < 10) {
                            descriptionError = "Add a description (at least 10 characters)."
                            valid = false
                        }
                        val needsPhone = allowCalls || allowWhatsapp || showPhone
                        if (needsPhone && (sellerPhone.length != 10 || sellerPhone.first() !in '6'..'9')) {
                            phoneError = "Enter a valid 10-digit mobile number or disable phone contact options."
                            valid = false
                        }
                        if (valid && amount != null) {
                            onPublish(
                                selectedImageUri,
                                trimmedTitle,
                                amount,
                                category,
                                condition,
                                city,
                                locality,
                                if (tagGpsLocation) currentLocation else null,
                                brand,
                                warrantyInfo,
                                trimmedDesc,
                                if (needsPhone) sellerPhone else null,
                                allowCalls,
                                allowWhatsapp,
                                showPhone,
                                isNegotiable,
                                isFeatured,
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("sell_publish_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(if (isUploadingPhoto) R.string.sell_uploading_photo else R.string.common_loading),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    } else {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.sell_submit), style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showCitySheet) {
        CityPickerSheet(
            selectedCity = city,
            cities = listingCities,
            onCitySelected = { city = it },
            onDismiss = { showCitySheet = false },
        )
    }
}
