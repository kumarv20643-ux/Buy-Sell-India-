package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocationHelper
import com.example.data.SupabaseRepository
import com.example.model.AuthSession
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.ItemCondition
import com.example.model.MarketplaceCategory
import com.example.model.NearbyRadiusOption
import com.example.model.OfferRecord
import com.example.model.OfferType
import com.example.model.Product
import com.example.model.SortOption
import com.example.model.UserLocation
import com.example.model.UserProfile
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
    val searchCondition: ItemCondition? = null,
    val sortOption: SortOption = SortOption.NEWEST,
    val recentSearches: List<String> = emptyList(),
    val currentUser: UserProfile,
) {
    val wishlistIds: Set<String> get() = savedIds

    val featuredProducts: List<Product>
        get() = products
            .filter { it.isFeatured && !it.isSold }
            .filter { selectedCity == "All India" || it.city == selectedCity }
            .ifEmpty { products.filter { it.isFeatured && !it.isSold } }

    val latestProducts: List<Product>
        get() = products
            .filter { selectedCity == "All India" || it.city == selectedCity }
            .filter { selectedHomeCategory == MarketplaceCategory.ALL || it.category == selectedHomeCategory }
            .sortedByDescending { it.postedTimestamp }

    val searchResults: List<Product>
        get() {
            val q = searchQuery.trim().lowercase()
            val maxKm = nearbyRadius.maxKm
            return products
                .filter { selectedCity == "All India" || it.city == selectedCity }
                .filter { searchCategory == MarketplaceCategory.ALL || it.category == searchCategory }
                .filter { searchCondition == null || it.condition == searchCondition }
                .filter {
                    if (maxKm == null || userLocation == null) true
                    else it.distanceKm != null && it.distanceKm <= maxKm
                }
                .filter {
                    q.isEmpty() ||
                        it.title.lowercase().contains(q) ||
                        it.brand.lowercase().contains(q) ||
                        it.category.label.lowercase().contains(q) ||
                        it.city.lowercase().contains(q) ||
                        it.locality.lowercase().contains(q) ||
                        it.description.lowercase().contains(q)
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

    val savedProducts: List<Product>
        get() {
            val byId = (products + myListings).associateBy { it.id }
            return savedIds.mapNotNull { byId[it] }.sortedByDescending { it.postedTimestamp }
        }
}

class MarketplaceViewModel(
    private val repository: SupabaseRepository,
    initialSession: AuthSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MarketplaceUiState(
            isLoading = true,
            currentUser = UserProfile(
                userId = initialSession.userId,
                name = initialSession.displayName,
                phone = initialSession.phone,
                city = initialSession.city,
                isVerified = true,
            ),
        ),
    )
    val uiState: StateFlow<MarketplaceUiState> = _uiState.asStateFlow()

    init {
        refreshAll(initial = true)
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

                val profileRes = profileDef.await()
                val activeRes = activeDef.await()
                val mineRes = mineDef.await()
                val savedRes = savedDef.await()
                val offersRes = offersDef.await()
                val chatsRes = chatsDef.await()

                val firstError = listOf(activeRes, mineRes, savedRes, offersRes, chatsRes)
                    .firstOrNull { it.isFailure }
                    ?.exceptionOrNull()
                    ?.localizedMessage

                _uiState.update { state ->
                    val loc = state.userLocation
                    val productsWithDistance = attachDistances(activeRes.getOrDefault(state.products), loc)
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
                        errorMessage = firstError,
                    )
                }
            }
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

    fun updateUserLocation(context: Context, enableNearbySort: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingLocation = true) }
            val result = LocationHelper.fetchCurrentLocation(context)
            result
                .onSuccess { loc ->
                    _uiState.update { state ->
                        state.copy(
                            isFetchingLocation = false,
                            userLocation = loc,
                            selectedCity = if (enableNearbySort) "All India" else state.selectedCity,
                            sortOption = if (enableNearbySort) SortOption.NEAREST else state.sortOption,
                            products = attachDistances(state.products, loc),
                            myListings = attachDistances(state.myListings, loc),
                            bannerMessage = "Showing distance from your current location.",
                        )
                    }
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

    fun clearNearbyFilter() {
        _uiState.update {
            it.copy(
                nearbyRadius = NearbyRadiusOption.ALL,
                sortOption = SortOption.NEWEST,
            )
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

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun submitSearchQuery(query: String) {
        val trimmed = query.trim()
        _uiState.update { state ->
            val updatedRecent = if (trimmed.isNotEmpty()) {
                (listOf(trimmed) + state.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(6)
            } else {
                state.recentSearches
            }
            state.copy(searchQuery = query, recentSearches = updatedRecent)
        }
    }

    fun selectSearchCategory(category: MarketplaceCategory) {
        _uiState.update { it.copy(searchCategory = category) }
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
                searchQuery = "",
                searchCondition = null,
            )
        }
    }

    fun toggleWishlist(product: Product) {
        val currentlySaved = _uiState.value.savedIds.contains(product.id)
        // Optimistic update for snappy UI
        _uiState.update { state ->
            val next = if (currentlySaved) state.savedIds - product.id else state.savedIds + product.id
            state.copy(savedIds = next)
        }
        viewModelScope.launch {
            val result = repository.toggleSaved(product.id, currentlySaved)
            result.onFailure { err ->
                // Roll back on failure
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

    fun publishListing(
        context: Context,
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
        negotiable: Boolean,
        featured: Boolean,
        onCreated: (String) -> Unit,
    ) {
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
                sellerName = user.name,
                sellerCity = user.city,
                sellerPhone = sellerPhone ?: user.phone,
                allowCalls = allowCalls,
                title = title,
                brand = brand,
                category = category,
                condition = condition,
                priceInr = priceInr,
                city = city,
                locality = locality,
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

    fun toggleListingSold(product: Product) {
        viewModelScope.launch {
            val result = repository.updateListingStatus(product.id, sold = !product.isSold)
            result
                .onSuccess {
                    _uiState.update {
                        it.copy(bannerMessage = if (product.isSold) "Listing is active again." else "Marked as sold.")
                    }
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

    fun submitOffer(
        product: Product,
        offeredPriceInr: Long,
        message: String,
        type: OfferType,
    ) {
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

    fun updateProfile(displayName: String, phone: String, city: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = repository.updateProfile(displayName, phone, city)
            _uiState.update { it.copy(isSubmitting = false) }
            result
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            currentUser = it.currentUser.copy(name = displayName.trim(), phone = phone.filter { c -> c.isDigit() }, city = city),
                            bannerMessage = "Profile updated.",
                        )
                    }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Could not update profile.") }
                }
        }
    }

    // --- Chat ---

    fun startOrOpenChat(product: Product, onOpened: (String) -> Unit) {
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
        val senderName = _uiState.value.currentUser.name
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingMessage = true) }
            val result = repository.sendMessage(conversationId, senderName, body)
            _uiState.update { it.copy(isSendingMessage = false) }
            result
                .onSuccess { msg ->
                    _uiState.update { state ->
                        state.copy(
                            activeMessages = state.activeMessages + msg,
                        )
                    }
                    refreshConversations()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.localizedMessage ?: "Message failed to send.") }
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
