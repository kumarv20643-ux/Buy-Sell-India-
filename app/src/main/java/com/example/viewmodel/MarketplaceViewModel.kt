package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.example.data.MarketplaceData
import com.example.model.ItemCondition
import com.example.model.MarketplaceCategory
import com.example.model.OfferRecord
import com.example.model.OfferType
import com.example.model.Product
import com.example.model.Seller
import com.example.model.SortOption
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class MarketplaceUiState(
    val products: List<Product> = MarketplaceData.initialProducts(),
    val wishlistIds: Set<String> = setOf("p_1", "p_3"),
    val offers: List<OfferRecord> = emptyList(),
    val selectedCity: String = "All India",
    val selectedHomeCategory: MarketplaceCategory = MarketplaceCategory.ALL,
    val searchQuery: String = "",
    val searchCategory: MarketplaceCategory = MarketplaceCategory.ALL,
    val searchCondition: ItemCondition? = null,
    val sortOption: SortOption = SortOption.NEWEST,
    val recentSearches: List<String> = listOf("iPhone 15", "Electric scooter", "Laptop", "Office chair"),
    val currentUser: UserProfile? = null,
    val bannerMessage: String? = null,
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
        get() = products.filter { it.isOwnerListing }.sortedByDescending { it.postedTimestamp }

    val savedProducts: List<Product>
        get() = products.filter { wishlistIds.contains(it.id) }
}

class MarketplaceViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MarketplaceUiState())
    val uiState: StateFlow<MarketplaceUiState> = _uiState.asStateFlow()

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

    fun toggleWishlist(productId: String) {
        _uiState.update { state ->
            val updated = if (state.wishlistIds.contains(productId)) {
                state.wishlistIds - productId
            } else {
                state.wishlistIds + productId
            }
            state.copy(wishlistIds = updated)
        }
    }

    fun getProductById(productId: String): Product? {
        return _uiState.value.products.find { it.id == productId }
    }

    fun submitOffer(
        product: Product,
        offeredPriceInr: Long,
        message: String,
        type: OfferType,
    ) {
        val record = OfferRecord(
            id = "off_${UUID.randomUUID()}",
            productId = product.id,
            productTitle = product.title,
            offeredPriceInr = offeredPriceInr,
            askingPriceInr = product.priceInr,
            message = message.trim().ifEmpty {
                if (type == OfferType.BUY_REQUEST) "Interested to buy right away." else "Please let me know if this works."
            },
            type = type,
            timestampLabel = "Just now",
        )
        _uiState.update { state ->
            state.copy(
                offers = listOf(record) + state.offers,
                bannerMessage = if (type == OfferType.BUY_REQUEST) {
                    "Buy request sent to ${product.seller.name}"
                } else {
                    "Offer sent to ${product.seller.name}"
                },
            )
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
        description: String,
        isNegotiable: Boolean,
        isFeatured: Boolean,
        imageUri: Uri?,
    ): Product {
        val user = _uiState.value.currentUser
        val seller = Seller(
            id = "s_owner",
            name = user?.name ?: "You (Guest Seller)",
            memberSince = user?.memberSince ?: "Just joined",
            rating = 5.0f,
            listingsCount = _uiState.value.ownerListings.size + 1,
            city = city,
            isVerified = user?.isVerified ?: true,
            phoneMasked = user?.phone?.takeIf { it.length >= 4 }?.let { "+91 ${it.take(2)}••• ••${it.takeLast(2)}" }
                ?: "+91 98••• ••000",
        )
        val newProduct = Product(
            id = "p_${UUID.randomUUID()}",
            title = title.trim(),
            priceInr = priceInr,
            category = category,
            condition = condition,
            city = city,
            locality = locality.trim().ifEmpty { city },
            postedLabel = "Just now",
            postedTimestamp = System.currentTimeMillis(),
            description = description.trim(),
            brand = brand.trim().ifEmpty { "Independent" },
            warrantyInfo = "Contact seller for details",
            isFeatured = isFeatured,
            isNegotiable = isNegotiable,
            isOwnerListing = true,
            imageUri = imageUri,
            seller = seller,
        )
        _uiState.update { state ->
            state.copy(
                products = listOf(newProduct) + state.products,
                bannerMessage = "Listing published successfully!",
            )
        }
        return newProduct
    }

    fun toggleListingSold(productId: String) {
        _uiState.update { state ->
            state.copy(
                products = state.products.map {
                    if (it.id == productId) it.copy(isSold = !it.isSold) else it
                },
            )
        }
    }

    fun deleteListing(productId: String) {
        _uiState.update { state ->
            state.copy(
                products = state.products.filterNot { it.id == productId },
                wishlistIds = state.wishlistIds - productId,
                bannerMessage = "Listing removed",
            )
        }
    }

    fun login(identifier: String) {
        val cleaned = identifier.trim()
        val displayName = if (cleaned.contains("@")) {
            cleaned.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercaseChar() }
        } else {
            "Buyer $cleaned".take(18)
        }
        val email = if (cleaned.contains("@")) cleaned else "member@buysellindia.in"
        val phone = if (cleaned.contains("@")) "9876543210" else cleaned.filter { it.isDigit() }.takeLast(10)
        _uiState.update { state ->
            state.copy(
                currentUser = UserProfile(
                    name = displayName,
                    email = email,
                    phone = phone,
                    city = state.selectedCity.takeIf { it != "All India" } ?: "Mumbai",
                ),
                bannerMessage = "Signed in as $displayName",
            )
        }
    }

    fun signUp(name: String, email: String, phone: String, city: String) {
        _uiState.update { state ->
            state.copy(
                selectedCity = state.selectedCity,
                currentUser = UserProfile(
                    name = name.trim(),
                    email = email.trim(),
                    phone = phone.filter { it.isDigit() }.takeLast(10),
                    city = city,
                ),
                bannerMessage = "Welcome to Buy Sell India, ${name.trim()}!",
            )
        }
    }

    fun signOut() {
        _uiState.update { it.copy(currentUser = null, bannerMessage = "Signed out") }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(bannerMessage = null) }
    }
}
