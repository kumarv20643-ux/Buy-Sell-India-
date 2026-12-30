package com.example.data

import android.content.Context
import com.example.R
import com.example.model.FirestoreListing
import com.example.model.FirestoreOffer
import com.example.model.FirestoreUserProfile
import com.example.model.FirestoreWishlistItem
import com.example.model.ItemCondition
import com.example.model.MarketplaceCategory
import com.example.model.OfferStatus
import com.example.model.OfferType
import com.example.model.Product
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before performing this action.")
    }

    // --- Real-time Streams ---

    fun observeUserProfile(userId: String): Flow<FirestoreUserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            FirestoreUserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamFailure(error, userId, OperationType.GET, path)
                    throw error
                },
        )
    }

    fun observeActiveListings(userId: String): Flow<List<FirestoreListing>> = flow {
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamFailure(error, userId, OperationType.LIST, path)
                    throw error
                },
        )
    }

    fun observeMyListings(userId: String): Flow<List<FirestoreListing>> = flow {
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamFailure(error, userId, OperationType.LIST, path)
                    throw error
                },
        )
    }

    fun observeWishlist(userId: String): Flow<List<FirestoreWishlistItem>> = flow {
        val path = "users/$userId/wishlist"
        emitAll(
            db.collection("users").document(userId).collection("wishlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreWishlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamFailure(error, userId, OperationType.LIST, path)
                    throw error
                },
        )
    }

    fun observeSentOffers(userId: String): Flow<List<FirestoreOffer>> = flow {
        val path = "offers"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreOffer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamFailure(error, userId, OperationType.LIST, path)
                    throw error
                },
        )
    }

    fun observeReceivedOffers(userId: String): Flow<List<FirestoreOffer>> = flow {
        val path = "offers"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreOffer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamFailure(error, userId, OperationType.LIST, path)
                    throw error
                },
        )
    }

    private fun logStreamFailure(
        error: Throwable,
        expectedUid: String,
        op: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, op, path)
        }
    }

    // --- Mutations (all validated against firestore.rules & returning Result<T>) ---

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        photoUrl: String?,
        defaultCity: String = "Mumbai",
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Marketplace User" }.take(80)
                val safeCity = defaultCity.trim().ifBlank { "Mumbai" }.take(40)
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "city" to safeCity,
                    "photoUrl" to photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        phone: String,
        city: String,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim()
            val safeCity = city.trim()
            val safePhone = phone.filter { it.isDigit() }.take(15)
            require(safeName.length in 1..80) { "Enter a valid name (1-80 characters)." }
            require(safeCity.length in 1..40) { "Select a valid city." }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val updates = mapOf<String, Any>(
                "displayName" to safeName,
                "phone" to safePhone,
                "city" to safeCity,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createListing(
        sellerName: String,
        sellerCity: String,
        title: String,
        brand: String,
        category: MarketplaceCategory,
        condition: ItemCondition,
        priceInr: Long,
        city: String,
        locality: String,
        description: String,
        warrantyInfo: String,
        negotiable: Boolean,
        featured: Boolean,
    ): Result<String> {
        var path = "listings"
        return try {
            val uid = requireUserId()
            val trimmedTitle = title.trim()
            val trimmedBrand = brand.trim().take(60)
            val trimmedCity = city.trim()
            val trimmedLocality = locality.trim().take(80)
            val trimmedDesc = description.trim()
            val trimmedWarranty = warrantyInfo.trim().take(120)

            require(category != MarketplaceCategory.ALL) { "Choose a product category." }
            require(trimmedTitle.length in 3..100) { "Title must be 3-100 characters." }
            require(priceInr in 1..100_000_000L) { "Enter a valid price in ₹." }
            require(trimmedCity.length in 1..40) { "Choose a valid city." }
            require(trimmedDesc.length in 10..2000) { "Description must be 10-2000 characters." }

            val docRef = db.collection("listings").document()
            path = docRef.path
            val emailVerified = auth.currentUser?.isEmailVerified == true
            val payload = mapOf<String, Any?>(
                "sellerId" to uid,
                "sellerName" to sellerName.trim().ifBlank { "Marketplace Seller" }.take(80),
                "sellerCity" to sellerCity.trim().ifBlank { trimmedCity }.take(40),
                "sellerEmailVerified" to emailVerified,
                "title" to trimmedTitle,
                "brand" to trimmedBrand,
                "category" to category.name,
                "condition" to condition.name,
                "priceInr" to priceInr,
                "city" to trimmedCity,
                "locality" to trimmedLocality,
                "description" to trimmedDesc,
                "warrantyInfo" to trimmedWarranty.takeIf { it.isNotEmpty() },
                "negotiable" to negotiable,
                "featured" to featured,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(listingId: String, sold: Boolean): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID missing." }
            db.collection("listings").document(listingId)
                .update(
                    mapOf(
                        "status" to if (sold) "SOLD" else "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID missing." }
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(product: Product, currentlySaved: Boolean): Result<Unit> {
        var path = "users/wishlist/${product.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("wishlist").document(product.id)
            path = docRef.path
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf<String, Any>(
                    "listingId" to product.id,
                    "title" to product.title.take(100),
                    "priceInr" to product.priceInr.coerceIn(1L, 100_000_000L),
                    "city" to product.city.take(40),
                    "category" to product.category.name,
                    "condition" to product.condition.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitOffer(
        product: Product,
        buyerName: String,
        offeredPriceInr: Long,
        message: String,
        type: OfferType,
    ): Result<Unit> {
        var path = "offers"
        return try {
            val uid = requireUserId()
            require(!product.isSold) { "This listing has already been marked sold." }
            require(product.seller.id != uid) { "You cannot make an offer on your own listing." }
            require(offeredPriceInr in 1..100_000_000L) { "Enter a valid offer amount in ₹." }

            val safeMessage = message.trim()
                .ifEmpty {
                    if (type == OfferType.BUY_REQUEST) "Interested to buy at this price." else "Let me know if this works."
                }
                .take(500)

            val docRef = db.collection("offers").document()
            path = docRef.path
            val payload = mapOf<String, Any>(
                "listingId" to product.id,
                "listingTitle" to product.title.take(100),
                "buyerId" to uid,
                "buyerName" to buyerName.trim().ifBlank { "Buyer" }.take(80),
                "sellerId" to product.seller.id,
                "sellerName" to product.seller.name.trim().ifBlank { "Seller" }.take(80),
                "offeredPriceInr" to offeredPriceInr,
                "askingPriceInr" to product.priceInr.coerceIn(1L, 100_000_000L),
                "message" to safeMessage,
                "offerType" to type.name,
                "status" to OfferStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToOffer(offerId: String, accept: Boolean): Result<Unit> {
        val path = "offers/$offerId"
        return try {
            requireUserId()
            require(offerId.isNotBlank()) { "Offer ID missing." }
            db.collection("offers").document(offerId)
                .update(
                    mapOf(
                        "status" to if (accept) OfferStatus.ACCEPTED.name else OfferStatus.DECLINED.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
