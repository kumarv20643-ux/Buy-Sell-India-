package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MarketplaceRepository
import com.example.data.extractFirestoreRootError
import com.example.model.FirestoreListing
import com.example.model.FirestoreOffer
import com.example.model.FirestoreUserProfile
import com.example.model.FirestoreWishlistItem
import com.example.model.ItemCondition
import com.example.model.MarketplaceCategory
import com.example.model.OfferRecord
import com.example.model.OfferType
import com.example.model.Product
import com.example.model.SortOption
import com.example.model.UserProfile
import com.example.model.toDomain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MarketplaceFilters(
    val selectedCity: String = "All India",
    val selectedHomeCategory: MarketplaceCategory = MarketplaceCategory.ALL,
    val searchQuery: String = "",
    val searchCategory: MarketplaceCategory = MarketplaceCategory.ALL,
    val searchCondition: ItemCondition? = null,
    val sortOption: SortOption = SortOption.NEWEST,
    val recentSearches: List<String> = emptyList(),
)

data class MarketplaceUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val products: List<Product> = emptyList(),
    val myListings: List<Product> = emptyList(),
    val wishlistItems: List<FirestoreWishlistItem> = emptyList(),
    val wishlistIds: Set<String> = emptySet(),
    val sentOffers: List<OfferRecord> = emptyList(),
    val receivedOffers: List<OfferRecord> = emptyList(),
    val selectedCity: String = "All India",
    val selectedHomeCategory: MarketplaceCategory = MarketplaceCategory.ALL,
    val searchQuery: String = "",
    val searchCategory: MarketplaceCategory = MarketplaceCategory.ALL,
    val searchCondition: ItemCondition? = null,
    val sortOption: SortOption = SortOption.NEWEST,
    val recentSearches: List<String> = emptyList(),
    val currentUser: UserProfile? = null,
    val bannerMessage: String? = null,
    val isSubmitting: Boolean = false,
) {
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
            return products
                .filter { selectedCity == "All India" || it.city == selectedCity }
                .filter { searchCategory == MarketplaceCategory.ALL || it.category == searchCategory }
                .filter { searchCondition == null || it.condition == searchCondition }
                .filter {
                    q.isEmpty() ||
                        it.title.lowercase().contains(q) ||
                        it.brand.lowercase().contains(q) ||
                        it.category.label.lowercase().contains(q) ||
                        it.city.lowercase().contains(q) ||
                        it.description.lowercase().contains(q)
                }
                .let { list ->
                    when (sortOption) {
                        SortOption.NEWEST -> list.sortedByDescending { it.postedTimestamp }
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
            return wishlistItems.mapNotNull { item -> byId[item.listingId] }
        }

    val offers: List<OfferRecord>
        get() = (receivedOffers + sentOffers).sortedByDescending { it.createdTimestamp }
}

private data class StreamBundle(
    val active: List<FirestoreListing>,
    val mine: List<FirestoreListing>,
    val wishlist: List<FirestoreWishlistItem>,
    val sentOffers: List<FirestoreOffer>,
    val receivedOffers: List<FirestoreOffer>,
    val profile: FirestoreUserProfile?,
)

class MarketplaceViewModel(
    private val repository: MarketplaceRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String,
    private val initialPhotoUrl: String?,
    private val initialEmailVerified: Boolean,
) : ViewModel() {

    private val filters = MutableStateFlow(MarketplaceFilters())
    private val bannerMessage = MutableStateFlow<String?>(null)
    private val isSubmitting = MutableStateFlow(false)
    private val streamError = MutableStateFlow<String?>(null)

    private val activeListingsFlow = repository.observeActiveListings(currentUserId)
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            streamError.value = root.localizedMessage ?: "Failed to load listings."
            emit(emptyList())
        }

    private val myListingsFlow = repository.observeMyListings(currentUserId)
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            streamError.value = root.localizedMessage ?: "Failed to load your listings."
            emit(emptyList())
        }

    private val wishlistFlow = repository.observeWishlist(currentUserId)
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            streamError.value = root.localizedMessage ?: "Failed to load saved items."
            emit(emptyList())
        }

    private val sentOffersFlow = repository.observeSentOffers(currentUserId)
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            streamError.value = root.localizedMessage ?: "Failed to load sent offers."
            emit(emptyList())
        }

    private val receivedOffersFlow = repository.observeReceivedOffers(currentUserId)
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            streamError.value = root.localizedMessage ?: "Failed to load incoming offers."
            emit(emptyList())
        }

    private val profileFlow = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            streamError.value = root.localizedMessage ?: "Failed to load profile."
            emit(null)
        }

    private val dataBundle = combine(
        combine(activeListingsFlow, myListingsFlow, wishlistFlow) { a, m, w -> Triple(a, m, w) },
        combine(sentOffersFlow, receivedOffersFlow, profileFlow) { s, r, p -> Triple(s, r, p) },
    ) { first, second ->
        StreamBundle(
            active = first.first,
            mine = first.second,
            wishlist = first.third,
            sentOffers = second.first,
            receivedOffers = second.second,
            profile = second.third,
        )
    }

    val uiState: StateFlow<MarketplaceUiState> = combine(
        dataBundle,
        filters,
        bannerMessage,
        isSubmitting,
        streamError,
    ) { bundle, f, banner, submitting, error ->
        val profile = UserProfile(
            userId = currentUserId,
            name = bundle.profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName,
            email = bundle.profile?.email ?: initialEmail,
            phone = bundle.profile?.phone.orEmpty(),
            city = bundle.profile?.city?.ifBlank { "Mumbai" } ?: "Mumbai",
            photoUrl = bundle.profile?.photoUrl ?: initialPhotoUrl,
            isVerified = initialEmailVerified,
        )
        val activeProducts = bundle.active.map { it.toDomain(currentUserId) }
        val mineProducts = bundle.mine.map { it.toDomain(currentUserId) }
        val sent = bundle.sentOffers.map { it.toDomain(currentUserId) }
        val received = bundle.receivedOffers.map { it.toDomain(currentUserId) }

        MarketplaceUiState(
            isLoading = false,
            errorMessage = error,
            products = activeProducts,
            myListings = mineProducts,
            wishlistItems = bundle.wishlist,
            wishlistIds = bundle.wishlist.map { it.listingId }.toSet(),
            sentOffers = sent,
            receivedOffers = received,
            selectedCity = f.selectedCity,
            selectedHomeCategory = f.selectedHomeCategory,
            searchQuery = f.searchQuery,
            searchCategory = f.searchCategory,
            searchCondition = f.searchCondition,
            sortOption = f.sortOption,
            recentSearches = f.recentSearches,
            currentUser = profile,
            bannerMessage = banner,
            isSubmitting = submitting,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MarketplaceUiState(
            isLoading = true,
            currentUser = UserProfile(
                userId = currentUserId,
                name = initialDisplayName,
                email = initialEmail,
                phone = "",
                city = "Mumbai",
                photoUrl = initialPhotoUrl,
                isVerified = initialEmailVerified,
            ),
        ),
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = initialDisplayName,
                email = initialEmail.takeIf { it.isNotBlank() },
                photoUrl = initialPhotoUrl,
            )
        }
    }

    fun selectCity(city: String) {
        filters.update { it.copy(selectedCity = city) }
    }

    fun selectHomeCategory(category: MarketplaceCategory) {
        filters.update { it.copy(selectedHomeCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        filters.update { it.copy(searchQuery = query) }
    }

    fun submitSearchQuery(query: String) {
        val trimmed = query.trim()
        filters.update { state ->
            val updatedRecent = if (trimmed.isNotEmpty()) {
                (listOf(trimmed) + state.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(6)
            } else {
                state.recentSearches
            }
            state.copy(searchQuery = query, recentSearches = updatedRecent)
        }
    }

    fun selectSearchCategory(category: MarketplaceCategory) {
        filters.update { it.copy(searchCategory = category) }
    }

    fun selectSearchCondition(condition: ItemCondition?) {
        filters.update { state ->
            state.copy(searchCondition = if (state.searchCondition == condition) null else condition)
        }
    }

    fun selectSortOption(sortOption: SortOption) {
        filters.update { it.copy(sortOption = sortOption) }
    }

    fun resetSearchFilters() {
        filters.update {
            it.copy(
                searchQuery = "",
                searchCategory = MarketplaceCategory.ALL,
                searchCondition = null,
                sortOption = SortOption.NEWEST,
                selectedCity = "All India",
            )
        }
    }

    fun openCategoryInSearch(category: MarketplaceCategory) {
        filters.update {
            it.copy(
                searchCategory = category,
                searchQuery = "",
                searchCondition = null,
            )
        }
    }

    fun findProduct(productId: String): Product? {
        val state = uiState.value
        return state.products.find { it.id == productId }
            ?: state.myListings.find { it.id == productId }
    }

    fun toggleWishlist(product: Product) {
        val currentlySaved = uiState.value.wishlistIds.contains(product.id)
        viewModelScope.launch {
            val result = repository.toggleWishlist(product, currentlySaved)
            result.onFailure { err ->
                bannerMessage.value = err.localizedMessage ?: "Unable to update wishlist."
            }
        }
    }

    fun submitOffer(
        product: Product,
        offeredPriceInr: Long,
        message: String,
        type: OfferType,
    ) {
        val buyerName = uiState.value.currentUser?.name ?: initialDisplayName
        viewModelScope.launch {
            isSubmitting.value = true
            val result = repository.submitOffer(
                product = product,
                buyerName = buyerName,
                offeredPriceInr = offeredPriceInr,
                message = message,
                type = type,
            )
            isSubmitting.value = false
            result
                .onSuccess {
                    bannerMessage.value = if (type == OfferType.BUY_REQUEST) {
                        "Buy request sent to ${product.seller.name}"
                    } else {
                        "Offer sent to ${product.seller.name}"
                    }
                }
                .onFailure { err ->
                    bannerMessage.value = err.localizedMessage ?: "Could not send offer."
                }
        }
    }

    fun respondToOffer(offerId: String, accept: Boolean) {
        viewModelScope.launch {
            val result = repository.respondToOffer(offerId, accept)
            result
                .onSuccess {
                    bannerMessage.value = if (accept) "Offer accepted!" else "Offer declined."
                }
                .onFailure { err ->
                    bannerMessage.value = err.localizedMessage ?: "Could not update offer."
                }
        }
    }

    fun publishListing(
        title: String,
        priceInr: Long,
        category: MarketplaceCategory,
        condition: ItemCondition,
        city: String,
        locality: String,
        brand: String,
        warrantyInfo: String,
        description: String,
        negotiable: Boolean,
        featured: Boolean,
        onCreated: (String) -> Unit,
    ) {
        val profile = uiState.value.currentUser
        val sellerName = profile?.name ?: initialDisplayName
        val sellerCity = profile?.city ?: city

        viewModelScope.launch {
            isSubmitting.value = true
            val result = repository.createListing(
                sellerName = sellerName,
                sellerCity = sellerCity,
                title = title,
                brand = brand,
                category = category,
                condition = condition,
                priceInr = priceInr,
                city = city,
                locality = locality,
                description = description,
                warrantyInfo = warrantyInfo,
                negotiable = negotiable,
                featured = featured,
            )
            isSubmitting.value = false
            result
                .onSuccess { newId ->
                    bannerMessage.value = "Listing published live!"
                    onCreated(newId)
                }
                .onFailure { err ->
                    bannerMessage.value = err.localizedMessage ?: "Could not publish listing."
                }
        }
    }

    fun toggleListingSold(product: Product) {
        viewModelScope.launch {
            val result = repository.updateListingStatus(product.id, sold = !product.isSold)
            result
                .onSuccess {
                    bannerMessage.value = if (product.isSold) "Listing is active again." else "Marked as sold."
                }
                .onFailure { err ->
                    bannerMessage.value = err.localizedMessage ?: "Could not update listing."
                }
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            val result = repository.deleteListing(listingId)
            result
                .onSuccess {
                    bannerMessage.value = "Listing deleted."
                }
                .onFailure { err ->
                    bannerMessage.value = err.localizedMessage ?: "Could not delete listing."
                }
        }
    }

    fun updateProfile(displayName: String, phone: String, city: String, onDone: () -> Unit) {
        viewModelScope.launch {
            isSubmitting.value = true
            val result = repository.updateUserProfile(displayName, phone, city)
            isSubmitting.value = false
            result
                .onSuccess {
                    bannerMessage.value = "Profile updated."
                    onDone()
                }
                .onFailure { err ->
                    bannerMessage.value = err.localizedMessage ?: "Could not update profile."
                }
        }
    }

    fun clearBannerMessage() {
        bannerMessage.value = null
    }

    fun clearErrorMessage() {
        streamError.value = null
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
