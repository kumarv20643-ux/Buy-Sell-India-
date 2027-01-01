package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppPreferencesStore
import com.example.data.LocationHelper
import com.example.data.MonetizationRepository
import com.example.data.NotificationsRepository
import com.example.data.SettingsRepository
import com.example.data.SupabaseAuthClient
import com.example.data.SupabaseRepository
import com.example.model.AppLanguage
import com.example.model.AppNotification
import com.example.model.AppUpdateInfo
import com.example.model.AuthSession
import com.example.model.BlockedUser
import com.example.model.CategoryCatalog
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.NotificationFeedHelper
import com.example.model.FeatureFlags
import com.example.model.FeaturedPlan
import com.example.model.ItemCondition
import com.example.model.LocalBusinessAd
import com.example.model.MarketplaceCategory
import com.example.model.MembershipPlan
import com.example.model.MonetizationOrderRecord
import com.example.model.NearbyRadiusOption
import com.example.model.OfferRecord
import com.example.model.OfferType
import com.example.model.ProblemReportCategory
import com.example.model.ProblemReportRecord
import com.example.model.Product
import com.example.model.ProductStatus
import com.example.model.SortOption
import com.example.model.SubcategoryOption
import com.example.model.SupportConfig
import com.example.model.ThemeMode
import com.example.model.UserLocation
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.VerificationRequestRecord
import com.example.model.formatDisplayDate
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MarketplaceUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val bannerMessage: String? = null,
    val isSubmitting: Boolean = false,
    val isUploadingPhoto: Boolean = false,
    val isFetchingLocation: Boolean = false,
    val products: List<Product> = emptyList(),
    val myListings: List<Product> = emptyList(),
    val savedIds: Set<String> = emptySet(),
    val recentlyViewedIds: List<String> = emptyList(),
    val offers: List<OfferRecord> = emptyList(),
    val conversations: List<Conversation> = emptyList(),
    val activeMessages: List<ChatMessage> = emptyList(),
    val activeConversation: Conversation? = null,
    val isSendingMessage: Boolean = false,
    val selectedCity: String = "All India",
    val userLocation: UserLocation? = null,
    val nearbyRadius: NearbyRadiusOption = NearbyRadiusOption.ALL,
    val selectedHomeCategory: MarketplaceCategory = MarketplaceCategory.ALL,
    val searchQuery: String = "",
    val searchCategory: MarketplaceCategory = MarketplaceCategory.ALL,
    val searchSubcategoryId: String = "",
    val searchCondition: ItemCondition? = null,
    val sortOption: SortOption = SortOption.NEWEST,
    val recentSearches: List<String> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val blockedUsers: List<BlockedUser> = emptyList(),
    val problemReports: List<ProblemReportRecord> = emptyList(),
    val supportConfig: SupportConfig = SupportConfig(),
    val appUpdateInfo: AppUpdateInfo = AppUpdateInfo(),
    val isCheckingUpdate: Boolean = false,
    val hasCheckedUpdate: Boolean = false,
    val sessionExpiresAtEpochSec: Long = 0L,
    val dynamicSubcategories: List<SubcategoryOption> = emptyList(),
    val localAds: List<LocalBusinessAd> = emptyList(),
    val featureFlags: FeatureFlags = FeatureFlags(),
    val myOrders: List<MonetizationOrderRecord> = emptyList(),
    val myVerifications: List<VerificationRequestRecord> = emptyList(),
    val myLocalAds: List<LocalBusinessAd> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val lastSeenNotificationMs: Long = 0L,
    val isOnline: Boolean = true,
    val currentUser: UserProfile,
) {
    val wishlistIds: Set<String> get() = savedIds
    val blockedUserIds: Set<String> get() = blockedUsers.map { it.userId }.toSet()
    val unreadNotificationCount: Int
        get() = NotificationFeedHelper.countUnread(notifications, lastSeenNotificationMs)

    val featuredProducts: List<Product>
        get() = products
            .filter { it.isFeatured && it.isActive }
            .filter { selectedCity == "All India" || it.city == selectedCity }
            .ifEmpty { products.filter { it.isFeatured && it.isActive } }

    val latestProducts: List<Product>
        get() = products
            .filter { it.isActive }
            .filter { selectedCity == "All India" || it.city == selectedCity }
            .filter { selectedHomeCategory == MarketplaceCategory.ALL || it.category == selectedHomeCategory }
            .sortedByDescending { it.postedTimestamp }

    val searchResults: List<Product>
        get() {
            val q = searchQuery.trim().lowercase()
            val maxKm = nearbyRadius.maxKm
            return products
                .filter { it.isActive }
                .filter { selectedCity == "All India" || it.city == selectedCity }
                .filter { searchCategory == MarketplaceCategory.ALL || it.category == searchCategory }
                .filter { searchSubcategoryId.isBlank() || it.subcategoryId == searchSubcategoryId }
                .filter { searchCondition == null || it.condition == searchCondition }
                .filter {
                    if (maxKm == null || userLocation == null) true
                    else it.distanceKm != null && it.distanceKm <= maxKm
                }
                .filter {
                    if (q.isEmpty()) true else {
                        val subEn = CategoryCatalog.findSubcategoryLabel(it.subcategoryId, AppLanguage.ENGLISH, dynamicSubcategories).lowercase()
                        val subHi = CategoryCatalog.findSubcategoryLabel(it.subcategoryId, AppLanguage.HINDI, dynamicSubcategories).lowercase()
                        it.title.lowercase().contains(q) ||
                            it.brand.lowercase().contains(q) ||
                            it.model.lowercase().contains(q) ||
                            it.category.label.lowercase().contains(q) ||
                            subEn.contains(q) ||
                            subHi.contains(q) ||
                            it.city.lowercase().contains(q) ||
                            it.locality.lowercase().contains(q) ||
                            it.state.lowercase().contains(q) ||
                            it.district.lowercase().contains(q) ||
                            it.village.lowercase().contains(q) ||
                            it.pinCode.contains(q) ||
                            it.description.lowercase().contains(q)
                    }
                }
                .let { list ->
                    when (sortOption) {
                        SortOption.NEWEST -> list.sortedByDescending { it.postedTimestamp }
                        SortOption.NEAREST -> list.sortedWith(compareBy(nullsLast()) { it.distanceKm })
                        SortOption.PRICE_LOW -> list.sortedBy { it.priceInr }
                        SortOption.PRICE_HIGH -> list.sortedByDescending { it.priceInr }
                    }
                }
        }

    val ownerListings: List<Product>
        get() = myListings.sortedByDescending { it.postedTimestamp }

    val activeOwnerListings: List<Product>
        get() = ownerListings.filter { it.isActive }

    val soldOwnerListings: List<Product>
        get() = ownerListings.filter { it.isSold }

    val inactiveOwnerListings: List<Product>
        get() = ownerListings.filter { it.isInactive }

    val savedProducts: List<Product>
        get() {
            val byId = (products + myListings).associateBy { it.id }
            return savedIds.mapNotNull { byId[it] }.sortedByDescending { it.postedTimestamp }
        }

    val recentlyViewedProducts: List<Product>
        get() {
            val byId = (products + myListings).associateBy { it.id }
            return recentlyViewedIds.mapNotNull { byId[it] }
        }

    fun isUserBlocked(userId: String): Boolean = blockedUserIds.contains(userId)

    val hasUpdateAvailable: Boolean
        get() {
            val code = appUpdateInfo.latestVersionCode ?: return false
            return code > BuildConfig.VERSION_CODE
        }
}

class MarketplaceViewModel(
    private val repository: SupabaseRepository,
    private val settingsRepository: SettingsRepository,
    private val preferencesStore: AppPreferencesStore,
    private val authClient: SupabaseAuthClient,
    initialSession: AuthSession,
    initialSettings: UserSettings,
    private val onSessionUpdated: (AuthSession) -> Unit,
    private val onAccountDeleted: () -> Unit,
    private val onNewNotificationAlert: (AppNotification) -> Unit = {},
) : ViewModel() {

    val mainRepository: SupabaseRepository get() = repository
    private val monetizationRepository = MonetizationRepository(repository)
    private val notificationsRepository = NotificationsRepository(repository)
    @Volatile
    private var lastAlertedNotificationId: String = ""
    @Volatile
    private var hasSeededAlertCursor: Boolean = false

    private val _uiState = MutableStateFlow(
        MarketplaceUiState(
            isLoading = true,
            settings = initialSettings,
            sessionExpiresAtEpochSec = initialSession.expiresAtEpochSec,
            currentUser = UserProfile(
                userId = initialSession.userId,
                name = initialSession.displayName,
                phone = initialSession.phone,
                city = initialSession.city,
                email = initialSession.email,
                createdAt = initialSession.createdAt,
                avatarUrl = initialSession.avatarUrl,
                isVerified = true,
            ),
        ),
    )
    val uiState: StateFlow<MarketplaceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val cachedSearches = preferencesStore.loadSearchHistory()
            val cachedRecentIds = preferencesStore.loadRecentlyViewedIds()
            val lastSeenMs = preferencesStore.loadLastSeenNotificationMs()
            lastAlertedNotificationId = preferencesStore.loadLastAlertedNotificationId()
            _uiState.update {
                it.copy(
                    recentSearches = cachedSearches,
                    recentlyViewedIds = cachedRecentIds,
                    lastSeenNotificationMs = lastSeenMs,
                )
            }
            refreshAll(initial = true)
        }
    }

    fun refreshAll(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (initial) it.copy(isLoading = true, errorMessage = null)
                else it.copy(isRefreshing = true, errorMessage = null)
            }

            coroutineScope {
                val profileDef = async { repository.fetchProfile() }
                val activeDef = async { repository.fetchActiveListings() }
                val mineDef = async { repository.fetchMyListings() }
                val savedDef = async { repository.fetchSavedIds() }
                val offersDef = async { repository.fetchOffers() }
                val chatsDef = async { repository.fetchConversations() }
                val settingsDef = async { settingsRepository.fetchUserSettings() }
                val blockedDef = async { settingsRepository.fetchBlockedUsers() }
                val historyDef = async { settingsRepository.fetchSearchHistory() }
                val viewedDef = async { settingsRepository.fetchRecentlyViewedIds() }
                val configDef = async { settingsRepository.fetchAppConfigMap() }
                val subcatsDef = async { repository.fetchDynamicSubcategories() }
                val adsDef = async { repository.fetchActiveLocalAds() }
                val notifsDef = async { notificationsRepository.fetchNotifications() }

                val profileRes = profileDef.await()
                val activeRes = activeDef.await()
                val mineRes = mineDef.await()
                val savedRes = savedDef.await()
                val offersRes = offersDef.await()
                val chatsRes = chatsDef.await()
                val settingsRes = settingsDef.await()
                val blockedRes = blockedDef.await()
                val historyRes = historyDef.await()
                val viewedRes = viewedDef.await()
                val configRes = configDef.await()
                val subcatsRes = subcatsDef.await()
                val adsRes = adsDef.await()
                val notifsRes = notifsDef.await()

                val firstError = listOf(activeRes, mineRes, savedRes, offersRes, chatsRes)
                    .firstOrNull { it.isFailure }
                    ?.exceptionOrNull()
                    ?.localizedMessage

                val remoteSettings = settingsRes.getOrNull()
                if (remoteSettings != null) {
                    preferencesStore.saveSettings(remoteSettings)
                }

                val remoteHistory = historyRes.getOrNull()?.map { it.query }
                if (remoteHistory != null) {
                    preferencesStore.saveSearchHistory(remoteHistory)
                }

                val remoteViewed = viewedRes.getOrNull()
                if (remoteViewed != null) {
                    preferencesStore.saveRecentlyViewedIds(remoteViewed)
                }

                val cfg = configRes.getOrDefault(emptyMap())
                val supportCfg = SupportConfig(
                    email = cfg["support_email"]?.takeIf { it.contains("@") },
                    phone = cfg["support_phone"]?.takeIf { it.isNotBlank() },
                    hours = cfg["support_hours"]?.takeIf { it.isNotBlank() },
                )
                val updateInfo = AppUpdateInfo(
                    latestVersionName = cfg["latest_version_name"]?.takeIf { it.isNotBlank() },
                    latestVersionCode = cfg["latest_version_code"]?.toIntOrNull(),
                    updateUrl = cfg["update_url"]?.takeIf { it.startsWith("https://") },
                )
                val flags = FeatureFlags(
                    adsEnabled = cfg["ads_enabled"]?.equals("false", ignoreCase = true) != true,
                    transactionCommissionEnabled = cfg["transaction_commission_enabled"]?.equals("true", ignoreCase = true) == true,
                    paymentGatewayConfigured = cfg["payment_gateway_configured"]?.equals("true", ignoreCase = true) == true,
                )

                val latestActiveProducts = activeRes.getOrDefault(_uiState.value.products)
                val resolvedNotifications = notifsRes.getOrNull()?.takeIf { it.isNotEmpty() }
                    ?: NotificationFeedHelper.buildFromProducts(latestActiveProducts)

                _uiState.update { state ->
                    val loc = state.userLocation
                    val productsWithDistance = attachDistances(latestActiveProducts, loc)
                    val mineWithDistance = attachDistances(mineRes.getOrDefault(state.myListings), loc)
                    state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        currentUser = profileRes.getOrDefault(state.currentUser),
                        products = productsWithDistance,
                        myListings = mineWithDistance,
                        savedIds = savedRes.getOrDefault(state.savedIds),
                        offers = offersRes.getOrDefault(state.offers),
                        conversations = chatsRes.getOrDefault(state.conversations),
                        settings = remoteSettings ?: state.settings,
                        blockedUsers = blockedRes.getOrDefault(state.blockedUsers),
                        recentSearches = remoteHistory ?: state.recentSearches,
                        recentlyViewedIds = remoteViewed ?: state.recentlyViewedIds,
                        supportConfig = supportCfg,
                        appUpdateInfo = updateInfo,
                        featureFlags = flags,
                        dynamicSubcategories = subcatsRes.getOrDefault(state.dynamicSubcategories),
                        localAds = adsRes.getOrDefault(state.localAds),
                        notifications = resolvedNotifications,
                        sessionExpiresAtEpochSec = repository.currentSession.expiresAtEpochSec,
                        errorMessage = firstError,
                    )
                }
                dispatchAlertForNewestIfNeeded(resolvedNotifications)
            }
        }
    }

    fun setOnlineStatus(online: Boolean) {
        val wasOffline = !_uiState.value.isOnline
        _uiState.update { it.copy(isOnline = online) }
        if (wasOffline && online) {
            refreshAll(initial = false)
        }
    }

    private fun attachDistances(list: List<Product>, userLocation: UserLocation?): List<Product> {
        if (userLocation == null) return list.map { it.copy(distanceKm = null) }
        return list.map { product ->
            val km = if (product.latitude != null && product.longitude != null) {
                LocationHelper.distanceKm(
                    userLocation.latitude,
                    userLocation.longitude,
                    product.latitude,
                    product.longitude,
                )
            } else {
                null
            }
            product.copy(distanceKm = km)
        }
    }

    // --- Location & Nearby ---

    fun updateUserLocation(context: Context, enableNearbySort: Boolean = true, apply10Km: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingLocation = true) }
            val result = LocationHelper.fetchCurrentLocation(context)
            result
                .onSuccess { loc ->
                    _uiState.update { state ->
                        val updatedSettings = state.settings.copy(
                            locationPermissionPref = true,
                            nearbyRadiusKm = if (apply10Km) 10 else state.settings.nearbyRadiusKm,
                        )
                        state.copy(
                            isFetchingLocation = false,
                            userLocation = loc,
                            selectedCity = if (enableNearbySort || apply10Km) "All India" else state.selectedCity,
                            sortOption = if (enableNearbySort || apply10Km) SortOption.NEAREST else state.sortOption,
                            nearbyRadius = if (apply10Km) NearbyRadiusOption.KM_10 else state.nearbyRadius,
                            products = attachDistances(state.products, loc),
                            myListings = attachDistances(state.myListings, loc),
                            settings = updatedSettings,
                            bannerMessage = "Showing nearest products from your location.",
                        )
                    }
                    persistSettings(_uiState.value.settings)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isFetchingLocation = false,
                            bannerMessage = err.localizedMessage ?: "Unable to fetch GPS location.",
                        )
                    }
                }
        }
    }

    fun disableGpsUsage() {
        val next = _uiState.value.settings.copy(locationPermissionPref = false)
        _uiState.update {
            it.copy(
                userLocation = null,
                nearbyRadius = NearbyRadiusOption.ALL,
                sortOption = SortOption.NEWEST,
                products = attachDistances(it.products, null),
                myListings = attachDistances(it.myListings, null),
                settings = next,
            )
        }
        viewModelScope.launch { persistSettings(next) }
    }

    fun saveLocationSettings(stateName: String, district: String, cityVillage: String, radiusKm: Int, onDone: () -> Unit = {}) {
        val next = _uiState.value.settings.copy(
            locationState = stateName.trim(),
            locationDistrict = district.trim(),
            locationCityVillage = cityVillage.trim(),
            nearbyRadiusKm = radiusKm,
        )
        _uiState.update {
            it.copy(
                settings = next,
                nearbyRadius = NearbyRadiusOption.fromWireKm(radiusKm),
                currentUser = it.currentUser.copy(
                    state = stateName.trim(),
                    district = district.trim(),
                    village = cityVillage.trim(),
                ),
            )
        }
        viewModelScope.launch {
            persistSettings(next)
            val user = _uiState.value.currentUser
            repository.updateProfile(
                displayName = user.name,
                phone = user.phone,
                city = user.city,
                state = stateName.trim(),
                district = district.trim(),
                village = cityVillage.trim(),
            )
            onDone()
        }
    }

    fun selectNearbyRadius(radius: NearbyRadiusOption) {
        _uiState.update { it.copy(nearbyRadius = radius) }
    }

    fun selectCity(city: String) {
        _uiState.update { it.copy(selectedCity = city) }
    }

    fun selectHomeCategory(category: MarketplaceCategory) {
        _uiState.update { it.copy(selectedHomeCategory = category) }
    }

    // --- Search & History ---

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun submitSearchQuery(query: String) {
        val trimmed = query.trim()
        val updatedRecent = if (trimmed.isNotEmpty()) {
            (listOf(trimmed) + _uiState.value.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(30)
        } else {
            _uiState.value.recentSearches
        }
        _uiState.update { it.copy(searchQuery = query, recentSearches = updatedRecent) }
        if (trimmed.isNotEmpty()) {
            viewModelScope.launch {
                preferencesStore.saveSearchHistory(updatedRecent)
                settingsRepository.addSearchQuery(trimmed)
            }
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        val updated = _uiState.value.recentSearches.filterNot { it.equals(query, ignoreCase = true) }
        _uiState.update { it.copy(recentSearches = updated) }
        viewModelScope.launch {
            preferencesStore.saveSearchHistory(updated)
            settingsRepository.deleteSearchQuery(query)
        }
    }

    fun clearAllSearchHistory(onDone: () -> Unit = {}) {
        _uiState.update { it.copy(recentSearches = emptyList()) }
        viewModelScope.launch {
            preferencesStore.saveSearchHistory(emptyList())
            settingsRepository.clearAllSearchHistory()
            onDone()
        }
    }

    fun selectSearchCategory(category: MarketplaceCategory) {
        _uiState.update { it.copy(searchCategory = category, searchSubcategoryId = "") }
    }

    fun selectSearchSubcategory(subcategoryId: String) {
        _uiState.update {
            it.copy(searchSubcategoryId = if (it.searchSubcategoryId == subcategoryId) "" else subcategoryId)
        }
    }

    fun selectSearchCondition(condition: ItemCondition?) {
        _uiState.update { state ->
            state.copy(searchCondition = if (state.searchCondition == condition) null else condition)
        }
    }

    fun selectSortOption(sortOption: SortOption) {
        _uiState.update { it.copy(sortOption = sortOption) }
    }

    fun resetSearchFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchCategory = MarketplaceCategory.ALL,
                searchSubcategoryId = "",
                searchCondition = null,
                nearbyRadius = NearbyRadiusOption.ALL,
                sortOption = SortOption.NEWEST,
                selectedCity = "All India",
            )
        }
    }

    fun openCategoryInSearch(category: MarketplaceCategory) {
        _uiState.update {
            it.copy(
                searchCategory = category,
                searchSubcategoryId = "",
                searchQuery = "",
                searchCondition = null,
            )
        }
    }

    // --- Recently Viewed ---

    fun recordProductViewed(productId: String) {
        if (productId.isBlank()) return
        val updated = (listOf(productId) + _uiState.value.recentlyViewedIds.filterNot { it == productId }).take(40)
        _uiState.update { it.copy(recentlyViewedIds = updated) }
        viewModelScope.launch {
            preferencesStore.saveRecentlyViewedIds(updated)
            settingsRepository.recordRecentlyViewed(productId)
        }
    }

    // --- Wishlist ---

    fun toggleWishlist(product: Product) {
        val currentlySaved = _uiState.value.savedIds.contains(product.id)
        _uiState.update { state ->
            val next = if (currentlySaved) state.savedIds - product.id else state.savedIds + product.id
            state.copy(savedIds = next)
        }
        viewModelScope.launch {
            val result = repository.toggleSaved(product.id, currentlySaved)
            result.onFailure { err ->
                _uiState.update { state ->
                    val rollback = if (currentlySaved) state.savedIds + product.id else state.savedIds - product.id
                    state.copy(
                        savedIds = rollback,
                        bannerMessage = err.localizedMessage ?: "Could not save item.",
                    )
                }
            }
        }
    }

    // --- Listings ---

    fun publishListing(
        context: Context,
        selectedImageUri: Uri?,
        title: String,
        priceInr: Long,
        category: MarketplaceCategory,
        subcategoryId: String = "",
        condition: ItemCondition,
        city: String,
        locality: String,
        state: String = "",
        district: String = "",
        village: String = "",
        pinCode: String = "",
        fullAddress: String = "",
        location: UserLocation?,
        brand: String,
        model: String = "",
        warrantyInfo: String,
        description: String,
        sellerName: String = _uiState.value.currentUser.name,
        sellerPhone: String?,
        allowCalls: Boolean,
        allowWhatsapp: Boolean,
        showPhone: Boolean,
        negotiable: Boolean,
        featured: Boolean,
        onCreated: (String) -> Unit,
    ) {
        if (_uiState.value.isSubmitting) return
        val user = _uiState.value.currentUser
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, isUploadingPhoto = selectedImageUri != null) }

            var uploadedImageUrl: String? = null
            if (selectedImageUri != null) {
                val uploadRes = repository.uploadProductPhoto(context, selectedImageUri)
                if (uploadRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isUploadingPhoto = false,
                            bannerMessage = uploadRes.exceptionOrNull()?.localizedMessage
                                ?: "Photo upload failed. Check Supabase storage bucket.",
                        )
                    }
                    return@launch
                }
                uploadedImageUrl = uploadRes.getOrNull()
            }

            _uiState.update { it.copy(isUploadingPhoto = false) }
            val result = repository.createListing(
                sellerName = sellerName.ifBlank { user.name },
                sellerCity = user.city,
                sellerPhone = sellerPhone ?: user.phone,
                allowCalls = allowCalls,
                allowWhatsapp = allowWhatsapp,
                showPhone = showPhone,
                sellerAvatarUrl = user.avatarUrl,
                title = title,
                brand = brand,
                model = model,
                category = category,
                subcategoryId = subcategoryId,
                condition = condition,
                priceInr = priceInr,
                city = city,
                locality = locality,
                state = state,
                district = district,
                village = village,
                pinCode = pinCode,
                fullAddress = fullAddress,
                location = location,
                description = description,
                warrantyInfo = warrantyInfo,
                imageUrl = uploadedImageUrl,
                negotiable = negotiable,
                featured = featured,
            )
            _uiState.update { it.copy(isSubmitting = false) }
            result
                .onSuccess { newId ->
                    _uiState.update { it.copy(bannerMessage = "Product published live!") }
                    refreshAll(initial = false)
                    if (newId.isNotBlank()) onCreated(newId)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(bannerMessage = err.localizedMessage ?: "Could not publish listing.")
                    }
                }
        }
    }

    fun updateExistingListing(
        context: Context,
        listingId: String,
        selectedImageUri: Uri?,
        existingImageUrl: String?,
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
        onUpdated: () -> Unit,
    ) {
        if (_uiState.value.isSubmitting) return
        val user = _uiState.value.currentUser
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, isUploadingPhoto = selectedImageUri != null) }
            var finalImageUrl = existingImageUrl
            if (selectedImageUri != null) {
                val uploadRes = repository.uploadProductPhoto(context, selectedImageUri)
                if (uploadRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isUploadingPhoto = false,
                            bannerMessage = uploadRes.exceptionOrNull()?.localizedMessage ?: "Photo upload failed.",
                        )
                    }
                    return@launch
                }
                finalImageUrl = uploadRes.getOrNull()
            }
            _uiState.update { it.copy(isUploadingPhoto = false) }
            val res = repository.updateListing(
                listingId = listingId,
                sellerName = sellerName.ifBlank { user.name },
                sellerPhone = sellerPhone ?: user.phone,
                allowCalls = allowCalls,
                allowWhatsapp = allowWhatsapp,
                showPhone = showPhone,
                title = title,
                brand = brand,
                model = model,
                category = category,
                subcategoryId = subcategoryId,
                condition = condition,
                priceInr = priceInr,
                city = city,
                locality = locality,
                state = state,
                district = district,
                village = village,
                pinCode = pinCode,
                fullAddress = fullAddress,
                location = location,
                description = description,
                warrantyInfo = warrantyInfo,
                imageUrl = finalImageUrl,
                negotiable = negotiable,
            )
            _uiState.update { it.copy(isSubmitting = false) }
            res
                .onSuccess {
                    _uiState.update { it.copy(bannerMessage = "Listing updated!") }
                    refreshAll(initial = false)
                    onUpdated()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not update listing.") }
                }
        }
    }

    fun toggleListingSold(product: Product) {
        setListingStatus(product.id, if (product.isSold) ProductStatus.ACTIVE else ProductStatus.SOLD)
    }

    fun setListingStatus(listingId: String, status: ProductStatus) {
        viewModelScope.launch {
            val result = repository.updateListingState(listingId, status)
            result
                .onSuccess {
                    val msg = when (status) {
                        ProductStatus.ACTIVE -> "Listing is active again."
                        ProductStatus.SOLD -> "Marked as sold."
                        ProductStatus.INACTIVE -> "Listing set to inactive."
                    }
                    _uiState.update { it.copy(bannerMessage = msg) }
                    refreshAll(initial = false)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not update listing.") }
                }
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            val result = repository.deleteListing(listingId)
            result
                .onSuccess {
                    _uiState.update { it.copy(bannerMessage = "Listing deleted.") }
                    refreshAll(initial = false)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not delete listing.") }
                }
        }
    }

    // --- Offers ---

    fun submitOffer(
        product: Product,
        offeredPriceInr: Long,
        message: String,
        type: OfferType,
    ) {
        if (_uiState.value.isUserBlocked(product.seller.id)) {
            showMessage("You have blocked this user. Unblock to send offers.")
            return
        }
        val buyerName = _uiState.value.currentUser.name
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = repository.submitOffer(product, buyerName, offeredPriceInr, message, type)
            _uiState.update { it.copy(isSubmitting = false) }
            result
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            bannerMessage = if (type == OfferType.BUY_REQUEST) {
                                "Buy request sent to ${product.seller.name}"
                            } else {
                                "Offer sent to ${product.seller.name}"
                            },
                        )
                    }
                    refreshAll(initial = false)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not send offer.") }
                }
        }
    }

    fun respondToOffer(offerId: String, accept: Boolean) {
        viewModelScope.launch {
            val result = repository.respondToOffer(offerId, accept)
            result
                .onSuccess {
                    _uiState.update { it.copy(bannerMessage = if (accept) "Offer accepted!" else "Offer declined.") }
                    refreshAll(initial = false)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not update offer.") }
                }
        }
    }

    // --- Account & Settings ---

    fun updateProfile(
        displayName: String,
        phone: String,
        city: String,
        stateName: String = _uiState.value.currentUser.state,
        district: String = _uiState.value.currentUser.district,
        village: String = _uiState.value.currentUser.village,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = repository.updateProfile(displayName, phone, city, stateName, district, village)
            _uiState.update { it.copy(isSubmitting = false) }
            result
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            currentUser = it.currentUser.copy(
                                name = displayName.trim(),
                                phone = phone.filter { c -> c.isDigit() }.takeLast(10),
                                city = city,
                                state = stateName.trim(),
                                district = district.trim(),
                                village = village.trim(),
                            ),
                            bannerMessage = "Profile updated.",
                        )
                    }
                    onSessionUpdated(repository.currentSession)
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not update profile.") }
                }
        }
    }

    fun uploadProfilePhoto(context: Context, imageUri: Uri, onSuccessMessage: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingPhoto = true) }
            val uploadRes = settingsRepository.uploadAvatar(context, imageUri)
            if (uploadRes.isFailure) {
                _uiState.update {
                    it.copy(
                        isUploadingPhoto = false,
                        bannerMessage = uploadRes.exceptionOrNull()?.localizedMessage ?: "Could not upload profile photo.",
                    )
                }
                return@launch
            }
            val avatarUrl = uploadRes.getOrThrow()
            val user = _uiState.value.currentUser
            val profileRes = repository.updateProfile(
                displayName = user.name,
                phone = user.phone,
                city = user.city,
                state = user.state,
                district = user.district,
                village = user.village,
                avatarUrl = avatarUrl,
            )
            _uiState.update { it.copy(isUploadingPhoto = false) }
            profileRes
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            currentUser = it.currentUser.copy(avatarUrl = avatarUrl),
                            bannerMessage = onSuccessMessage,
                        )
                    }
                    onSessionUpdated(repository.currentSession)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not save profile photo.") }
                }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        successMessage: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val res = authClient.changePassword(repository.currentSession, currentPassword, newPassword)
            _uiState.update { it.copy(isSubmitting = false) }
            res
                .onSuccess { updatedSession ->
                    repository.updateSession(updatedSession)
                    onSessionUpdated(updatedSession)
                    _uiState.update {
                        it.copy(
                            sessionExpiresAtEpochSec = updatedSession.expiresAtEpochSec,
                            bannerMessage = successMessage,
                        )
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not change password.") }
                }
        }
    }

    fun deleteAccountPermanently() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val token = repository.getValidAccessToken()
            val res = authClient.deleteAccount(token)
            _uiState.update { it.copy(isSubmitting = false) }
            res
                .onSuccess { onAccountDeleted() }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not delete account.") }
                }
        }
    }

    fun setLanguage(language: AppLanguage, toast: String? = null) {
        val next = _uiState.value.settings.copy(language = language)
        _uiState.update { it.copy(settings = next, bannerMessage = toast ?: it.bannerMessage) }
        viewModelScope.launch { persistSettings(next) }
    }

    fun setThemeMode(themeMode: ThemeMode, toast: String? = null) {
        val next = _uiState.value.settings.copy(themeMode = themeMode)
        _uiState.update { it.copy(settings = next, bannerMessage = toast ?: it.bannerMessage) }
        viewModelScope.launch { persistSettings(next) }
    }

    fun updateNotificationSettings(transform: (UserSettings) -> UserSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = next) }
        viewModelScope.launch { persistSettings(next) }
    }

    fun saveContactPreferences(
        allowCalls: Boolean,
        allowWhatsapp: Boolean,
        showPhoneNumber: Boolean,
        preferredContact: com.example.model.PreferredContact,
        toast: String,
    ) {
        val next = _uiState.value.settings.copy(
            allowCalls = allowCalls,
            allowWhatsapp = allowWhatsapp,
            showPhoneNumber = showPhoneNumber,
            preferredContact = preferredContact,
        )
        _uiState.update { it.copy(settings = next, bannerMessage = toast) }
        viewModelScope.launch { persistSettings(next) }
    }

    private suspend fun persistSettings(settings: UserSettings) {
        preferencesStore.saveSettings(settings)
        // Best-effort cloud sync; local DataStore already holds the preference immediately
        settingsRepository.saveUserSettings(settings)
    }

    // --- Blocked Users ---

    fun blockUser(targetUserId: String, targetName: String, toast: String) {
        if (targetUserId == _uiState.value.currentUser.userId || targetUserId.isBlank()) return
        viewModelScope.launch {
            val res = settingsRepository.blockUser(targetUserId, targetName)
            res
                .onSuccess {
                    val newEntry = BlockedUser(
                        userId = targetUserId,
                        name = targetName.ifBlank { "User" },
                        blockedAtLabel = formatDisplayDate(null).ifBlank { "Today" },
                        createdTimestamp = System.currentTimeMillis(),
                    )
                    _uiState.update { state ->
                        val updated = listOf(newEntry) + state.blockedUsers.filterNot { it.userId == targetUserId }
                        state.copy(blockedUsers = updated, bannerMessage = toast)
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not block user.") }
                }
        }
    }

    fun unblockUser(targetUserId: String, toast: String) {
        viewModelScope.launch {
            val res = settingsRepository.unblockUser(targetUserId)
            res
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            blockedUsers = state.blockedUsers.filterNot { it.userId == targetUserId },
                            bannerMessage = toast,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not unblock user.") }
                }
        }
    }

    // --- Problem Reports & App Update Check ---

    fun loadProblemReports() {
        viewModelScope.launch {
            settingsRepository.fetchMyProblemReports().onSuccess { reports ->
                _uiState.update { it.copy(problemReports = reports) }
            }
        }
    }

    fun submitProblemReport(
        context: Context,
        category: ProblemReportCategory,
        description: String,
        screenshotUri: Uri?,
        successMessage: String,
        listingId: String? = null,
        onSubmitted: () -> Unit,
    ) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, isUploadingPhoto = screenshotUri != null) }
            var screenshotUrl: String? = null
            if (screenshotUri != null) {
                val up = settingsRepository.uploadSupportScreenshot(context, screenshotUri)
                if (up.isFailure) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isUploadingPhoto = false,
                            bannerMessage = up.exceptionOrNull()?.localizedMessage ?: "Screenshot upload failed.",
                        )
                    }
                    return@launch
                }
                screenshotUrl = up.getOrNull()
            }
            _uiState.update { it.copy(isUploadingPhoto = false) }
            val res = settingsRepository.submitProblemReport(category, description, screenshotUrl, listingId)
            _uiState.update { it.copy(isSubmitting = false) }
            res
                .onSuccess {
                    _uiState.update { it.copy(bannerMessage = successMessage) }
                    loadProblemReports()
                    onSubmitted()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not submit report.") }
                }
        }
    }

    // --- Monetization Hub (Honest PENDING_GATEWAY intents, zero fake payments) ---

    fun loadMonetizationData() {
        viewModelScope.launch {
            coroutineScope {
                val ordersDef = async { monetizationRepository.fetchMyOrders() }
                val verDef = async { monetizationRepository.fetchMyVerificationRequests() }
                val adsDef = async { monetizationRepository.fetchMyLocalAds() }
                _uiState.update {
                    it.copy(
                        myOrders = ordersDef.await().getOrDefault(it.myOrders),
                        myVerifications = verDef.await().getOrDefault(it.myVerifications),
                        myLocalAds = adsDef.await().getOrDefault(it.myLocalAds),
                    )
                }
            }
        }
    }

    fun requestFeaturedPlan(listingId: String, plan: FeaturedPlan, successMsg: String) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val res = monetizationRepository.createFeaturedOrder(listingId, plan)
            _uiState.update { it.copy(isSubmitting = false) }
            res.onSuccess {
                _uiState.update { it.copy(bannerMessage = successMsg) }
                loadMonetizationData()
            }.onFailure { err ->
                _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not save request.") }
            }
        }
    }

    fun requestMembershipPlan(plan: MembershipPlan, successMsg: String) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val res = monetizationRepository.createMembershipOrder(plan)
            _uiState.update { it.copy(isSubmitting = false) }
            res.onSuccess {
                _uiState.update { it.copy(bannerMessage = successMsg) }
                loadMonetizationData()
            }.onFailure { err ->
                _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not save request.") }
            }
        }
    }

    fun submitVerification(businessName: String, note: String, successMsg: String, onDone: () -> Unit) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val res = monetizationRepository.submitVerificationRequest(businessName, note)
            _uiState.update { it.copy(isSubmitting = false) }
            res.onSuccess {
                _uiState.update { it.copy(bannerMessage = successMsg) }
                loadMonetizationData()
                onDone()
            }.onFailure { err ->
                _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not submit request.") }
            }
        }
    }

    fun submitLocalAd(
        businessName: String,
        headline: String,
        description: String,
        city: String,
        phone: String,
        targetUrl: String,
        placement: String,
        successMsg: String,
        onDone: () -> Unit,
    ) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val res = monetizationRepository.submitLocalBusinessAd(
                businessName = businessName,
                headline = headline,
                description = description,
                city = city,
                contactPhone = phone,
                targetUrl = targetUrl,
                placement = placement,
            )
            _uiState.update { it.copy(isSubmitting = false) }
            res.onSuccess {
                _uiState.update { it.copy(bannerMessage = successMsg) }
                loadMonetizationData()
                onDone()
            }.onFailure { err ->
                _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not submit ad.") }
            }
        }
    }

    fun checkForAppUpdates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true) }
            val res = settingsRepository.fetchAppUpdateInfo()
            _uiState.update {
                it.copy(
                    isCheckingUpdate = false,
                    hasCheckedUpdate = true,
                    appUpdateInfo = res.getOrDefault(AppUpdateInfo()),
                )
            }
        }
    }

    // --- Chat ---

    fun startOrOpenChat(product: Product, onOpened: (String) -> Unit) {
        if (_uiState.value.isUserBlocked(product.seller.id)) {
            showMessage("You have blocked this user. Unblock to chat.")
            return
        }
        viewModelScope.launch {
            val buyerName = _uiState.value.currentUser.name
            val result = repository.getOrCreateConversation(product, buyerName)
            result
                .onSuccess { conversation ->
                    _uiState.update { state ->
                        val updated = (listOf(conversation) + state.conversations.filterNot { it.id == conversation.id })
                            .sortedByDescending { it.lastMessageTimestamp }
                        state.copy(conversations = updated, activeConversation = conversation)
                    }
                    loadMessages(conversation.id)
                    onOpened(conversation.id)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not open chat.") }
                }
        }
    }

    fun openConversationById(conversationId: String) {
        val conv = _uiState.value.conversations.find { it.id == conversationId }
        if (conv != null) {
            _uiState.update { it.copy(activeConversation = conv) }
        }
        loadMessages(conversationId)
    }

    fun loadMessages(conversationId: String) {
        viewModelScope.launch {
            val result = repository.fetchMessages(conversationId)
            result.onSuccess { messages ->
                _uiState.update { it.copy(activeMessages = messages) }
            }
        }
    }

    fun refreshConversations() {
        viewModelScope.launch {
            val result = repository.fetchConversations()
            result.onSuccess { list ->
                _uiState.update { it.copy(conversations = list) }
            }
        }
    }

    fun sendChatMessage(conversationId: String, body: String) {
        val conv = _uiState.value.conversations.find { it.id == conversationId }
            ?: _uiState.value.activeConversation
        if (conv != null && _uiState.value.isUserBlocked(conv.counterpartId)) {
            showMessage("Messaging is disabled because this user is blocked.")
            return
        }
        val senderName = _uiState.value.currentUser.name
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingMessage = true) }
            val result = repository.sendMessage(conversationId, senderName, body)
            _uiState.update { it.copy(isSendingMessage = false) }
            result
                .onSuccess { msg ->
                    _uiState.update { state ->
                        state.copy(activeMessages = state.activeMessages + msg)
                    }
                    refreshConversations()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Message failed to send.") }
                }
        }
    }

    fun pollNotifications() {
        val state = _uiState.value
        if (!state.isOnline || state.isLoading) return
        viewModelScope.launch {
            coroutineScope {
                val notifsDef = async { notificationsRepository.fetchNotifications() }
                val activeDef = async { repository.fetchActiveListings() }
                val notifsRes = notifsDef.await()
                val activeRes = activeDef.await()

                val updatedProducts = activeRes.getOrNull()
                val remoteNotifs = notifsRes.getOrNull()
                val resolved = when {
                    !remoteNotifs.isNullOrEmpty() -> remoteNotifs
                    updatedProducts != null -> NotificationFeedHelper.buildFromProducts(updatedProducts)
                    else -> _uiState.value.notifications
                }

                _uiState.update { current ->
                    current.copy(
                        products = if (updatedProducts != null) attachDistances(updatedProducts, current.userLocation) else current.products,
                        notifications = resolved,
                    )
                }
                dispatchAlertForNewestIfNeeded(resolved)
            }
        }
    }

    fun markAllNotificationsRead() {
        val latestMs = maxOf(
            NotificationFeedHelper.latestTimestamp(_uiState.value.notifications),
            System.currentTimeMillis(),
        )
        _uiState.update { it.copy(lastSeenNotificationMs = latestMs) }
        viewModelScope.launch {
            preferencesStore.saveLastSeenNotificationMs(latestMs)
        }
    }

    private suspend fun dispatchAlertForNewestIfNeeded(items: List<AppNotification>) {
        val newest = items.maxByOrNull { it.createdTimestamp } ?: return
        val previousId = lastAlertedNotificationId
        if (!hasSeededAlertCursor && previousId.isBlank()) {
            // Seed silently on very first install so old products never spam system alerts.
            lastAlertedNotificationId = newest.id
            hasSeededAlertCursor = true
            preferencesStore.saveLastAlertedNotificationId(newest.id)
            return
        }
        hasSeededAlertCursor = true
        if (newest.id != previousId) {
            lastAlertedNotificationId = newest.id
            preferencesStore.saveLastAlertedNotificationId(newest.id)
            val s = _uiState.value.settings
            if (s.notificationsEnabled && s.notifProductUpdates) {
                onNewNotificationAlert(newest)
            }
        }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(bannerMessage = msg) }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
