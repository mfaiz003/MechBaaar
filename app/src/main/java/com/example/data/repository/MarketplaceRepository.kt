package com.example.data.repository

import com.example.core.GeoLocationUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.CategoryDoc
import com.example.data.model.CategoryTaxonomy
import com.example.data.model.Listing
import com.example.data.model.MechanicProfile
import com.example.data.model.PartRequest
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val MAX_DAILY_LISTINGS = 15
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeActiveListings(limitCount: Long = 100L): Flow<List<Listing>> =
        db.collection("listings")
            .whereEqualTo("status", "ACTIVE")
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "listings")
                }
                throw error
            }

    fun observeMyListings(sellerId: String): Flow<List<Listing>> =
        db.collection("listings")
            .whereEqualTo("sellerId", sellerId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == sellerId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "listings")
                }
                throw error
            }

    fun observeCategories(): Flow<List<CategoryDoc>> =
        db.collection("categories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(CategoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val mergedByCode = LinkedHashMap<String, CategoryDoc>()
                CategoryTaxonomy.defaultCategories.forEach { mergedByCode[it.code] = it }
                remote.forEach { mergedByCode[it.code] = it }
                mergedByCode.values.sortedBy { it.sortOrder }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(CategoryTaxonomy.defaultCategories)
            }

    fun observeOpenPartRequests(limitCount: Long = 60L): Flow<List<PartRequest>> =
        db.collection("partRequests")
            .whereEqualTo("status", "OPEN")
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PartRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "partRequests")
                }
                throw error
            }

    suspend fun createListing(
        seller: MechanicProfile,
        title: String,
        brand: String,
        phoneModel: String,
        categoryId: String,
        subcategory: String,
        partCondition: String,
        qualityGrade: String,
        workingStatus: String,
        testingDetails: String,
        checklist: List<String>,
        priceInr: Long,
        negotiable: Boolean,
        quantity: Long,
        deliveryMode: String,
        description: String,
        photoUrls: List<String>,
        videoNote: String?,
        city: String,
        district: String,
        state: String,
        pincode: String,
        openRequests: List<PartRequest>
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanBrand = brand.trim()
        val cleanModel = phoneModel.trim()
        val cleanPin = pincode.filter { it.isDigit() }.trim()

        if (cleanTitle.length !in 4..140) return Result.failure(IllegalArgumentException("Title must be 4–140 characters."))
        if (cleanBrand.length !in 2..50) return Result.failure(IllegalArgumentException("Brand must be 2–50 characters."))
        if (cleanModel.length !in 1..80) return Result.failure(IllegalArgumentException("Phone model is required."))
        if (priceInr !in 1L..5_000_000L) return Result.failure(IllegalArgumentException("Enter a valid price in INR."))
        if (quantity !in 1L..10_000L) return Result.failure(IllegalArgumentException("Quantity must be 1–10,000."))
        if (!Regex("^[0-9]{6}$").matches(cleanPin)) return Result.failure(IllegalArgumentException("Enter a valid 6-digit PIN code."))
        if (photoUrls.size > 4) return Result.failure(IllegalArgumentException("Maximum 4 photos allowed per listing."))

        var docPath = "listings"
        return try {
            val uid = requireUserId()
            check(seller.userId == uid) { "Profile mismatch; refusing cross-user listing." }

            // Upload rate-limit guard (max 15 listings per 24h)
            val recentMine = db.collection("listings")
                .whereEqualTo("sellerId", uid)
                .get()
                .await()
                .toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val cutoffSeconds = (System.currentTimeMillis() / 1000L) - 86_400L
            val createdLast24h = recentMine.count { (it.createdAt?.seconds ?: 0L) >= cutoffSeconds }
            if (createdLast24h >= MAX_DAILY_LISTINGS) {
                return Result.failure(IllegalStateException("Daily listing limit ($MAX_DAILY_LISTINGS/day) reached. Try again tomorrow."))
            }

            val (approxLat, approxLng) = GeoLocationUtils.resolveApproxLocation(city.trim(), state.trim(), cleanPin)
            val geohash = GeoLocationUtils.encodeGeohash(approxLat, approxLng, 5)
            val keywords = CategoryTaxonomy.buildSearchKeywords(
                cleanTitle, cleanBrand, cleanModel, subcategory, categoryId, city, district
            )

            val docRef = db.collection("listings").document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "sellerId" to uid,
                "sellerName" to seller.fullName,
                "sellerShopName" to seller.shopName,
                "sellerVerified" to (seller.role == "VERIFIED"),
                "title" to cleanTitle,
                "brand" to cleanBrand,
                "phoneModel" to cleanModel,
                "categoryId" to categoryId,
                "subcategory" to subcategory,
                "partCondition" to partCondition,
                "qualityGrade" to qualityGrade,
                "workingStatus" to workingStatus,
                "testingDetails" to testingDetails.trim().take(400),
                "checklist" to checklist.take(10),
                "priceInr" to priceInr,
                "negotiable" to negotiable,
                "quantity" to quantity,
                "deliveryMode" to deliveryMode,
                "description" to description.trim().take(1500),
                "photoUrls" to photoUrls.take(4),
                "videoNote" to videoNote?.trim()?.take(300)?.takeIf { it.isNotBlank() },
                "city" to city.trim(),
                "district" to district.trim(),
                "state" to state.trim(),
                "pincode" to cleanPin,
                "approxLat" to approxLat,
                "approxLng" to approxLng,
                "geohash" to geohash,
                "searchKeywords" to keywords,
                "status" to "ACTIVE",
                "reportCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(docRef, payload)
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "listedCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            // Notify mechanics whose open Need-a-Part requests match this brand & model
            notifyMatchingRequesters(
                sellerId = uid,
                listingId = docRef.id,
                title = cleanTitle,
                brand = cleanBrand,
                phoneModel = cleanModel,
                priceInr = priceInr,
                openRequests = openRequests
            )

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun notifyMatchingRequesters(
        sellerId: String,
        listingId: String,
        title: String,
        brand: String,
        phoneModel: String,
        priceInr: Long,
        openRequests: List<PartRequest>
    ) {
        val matches = openRequests.filter { req ->
            req.requesterId != sellerId &&
                req.status == "OPEN" &&
                (req.brand.equals(brand, ignoreCase = true) ||
                    req.phoneModel.contains(phoneModel, ignoreCase = true) ||
                    phoneModel.contains(req.phoneModel, ignoreCase = true)) &&
                (req.maxBudgetInr <= 0L || priceInr <= req.maxBudgetInr * 1.2)
        }.take(5)

        for (req in matches) {
            try {
                db.collection("notifications").document().set(
                    mapOf(
                        "userId" to req.requesterId,
                        "actorId" to sellerId,
                        "type" to "MATCHING_PART",
                        "title" to "Matching Part Available!",
                        "body" to "$title ($brand $phoneModel) listed for ₹$priceInr matching your request.",
                        "targetId" to listingId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal best-effort notification
            }
        }
    }

    suspend fun updateListing(
        listingId: String,
        title: String,
        priceInr: Long,
        negotiable: Boolean,
        quantity: Long,
        testingDetails: String,
        description: String
    ): Result<Unit> {
        var docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID required." }
            val docRef = db.collection("listings").document(listingId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().take(140),
                    "priceInr" to priceInr.coerceIn(1L, 5_000_000L),
                    "negotiable" to negotiable,
                    "quantity" to quantity.coerceIn(1L, 10_000L),
                    "testingDetails" to testingDetails.trim().take(400),
                    "description" to description.trim().take(1500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markListingAsSold(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).update(
                mapOf(
                    "status" to "SOLD",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createPartRequest(
        requester: MechanicProfile,
        brand: String,
        phoneModel: String,
        requiredPart: String,
        categoryId: String,
        preferredQuality: String,
        maxBudgetInr: Long,
        city: String,
        district: String,
        state: String,
        pincode: String,
        radiusKm: Int,
        description: String
    ): Result<String> {
        val cleanPin = pincode.filter { it.isDigit() }.trim()
        if (brand.trim().length !in 2..50) return Result.failure(IllegalArgumentException("Enter phone brand."))
        if (phoneModel.trim().length !in 1..80) return Result.failure(IllegalArgumentException("Enter exact phone model."))
        if (requiredPart.trim().length !in 2..100) return Result.failure(IllegalArgumentException("Describe required part."))
        if (maxBudgetInr !in 1L..5_000_000L) return Result.failure(IllegalArgumentException("Enter a valid maximum budget."))
        if (!Regex("^[0-9]{6}$").matches(cleanPin)) return Result.failure(IllegalArgumentException("Enter a valid 6-digit PIN code."))

        var docPath = "partRequests"
        return try {
            val uid = requireUserId()
            val (approxLat, approxLng) = GeoLocationUtils.resolveApproxLocation(city.trim(), state.trim(), cleanPin)
            val geohash = GeoLocationUtils.encodeGeohash(approxLat, approxLng, 5)
            val docRef = db.collection("partRequests").document()
            docPath = docRef.path
            val payload = mapOf(
                "requesterId" to uid,
                "requesterName" to requester.fullName,
                "requesterShopName" to requester.shopName,
                "brand" to brand.trim(),
                "phoneModel" to phoneModel.trim(),
                "requiredPart" to requiredPart.trim(),
                "categoryId" to categoryId,
                "preferredQuality" to preferredQuality,
                "maxBudgetInr" to maxBudgetInr,
                "city" to city.trim(),
                "district" to district.trim(),
                "state" to state.trim(),
                "pincode" to cleanPin,
                "approxLat" to approxLat,
                "approxLng" to approxLng,
                "geohash" to geohash,
                "radiusKm" to radiusKm,
                "description" to description.trim().take(1000),
                "status" to "OPEN",
                "replyCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun closePartRequest(requestId: String, status: String = "FULFILLED"): Result<Unit> {
        val docPath = "partRequests/$requestId"
        return try {
            requireUserId()
            db.collection("partRequests").document(requestId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
