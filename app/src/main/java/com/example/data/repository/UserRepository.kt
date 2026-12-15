package com.example.data.repository

import com.example.core.GeoLocationUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.MechanicProfile
import com.example.data.model.PrivateAccount
import com.example.data.model.VerificationRequest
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "mfaiz8681@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observePublicProfile(userId: String): Flow<MechanicProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        MechanicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observePrivateAccount(userId: String): Flow<PrivateAccount?> =
        db.collection("users").document(userId)
            .collection("private").document("account")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        PrivateAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(
                        firestoreError ?: error,
                        OperationType.GET,
                        "users/$userId/private/account"
                    )
                }
                throw error
            }

    suspend fun getPublicProfileOnce(userId: String): Result<MechanicProfile?> {
        val path = "users/$userId"
        return try {
            requireUserId()
            val snap = db.collection("users").document(userId).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(MechanicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        val current = auth.currentUser ?: return false
        if (current.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && current.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun registerMechanicProfile(
        fullName: String,
        mobileNumber: String,
        shopName: String,
        state: String,
        district: String,
        city: String,
        pincode: String,
        preferredLanguage: String,
        experienceYears: Int?,
        photoData: String?,
        shopAddress: String?
    ): Result<Unit> {
        val cleanName = fullName.trim()
        val cleanPhone = mobileNumber.filter { it.isDigit() || it == '+' }.trim()
        val cleanShop = shopName.trim()
        val cleanState = state.trim()
        val cleanDistrict = district.trim()
        val cleanCity = city.trim()
        val cleanPin = pincode.filter { it.isDigit() }.trim()

        if (cleanName.length !in 2..80) return Result.failure(IllegalArgumentException("Full name must be 2–80 characters."))
        if (cleanPhone.length !in 10..15) return Result.failure(IllegalArgumentException("Enter a valid 10–15 digit mobile number."))
        if (cleanShop.length !in 2..100) return Result.failure(IllegalArgumentException("Shop name must be 2–100 characters."))
        if (cleanState.length !in 2..60 || cleanDistrict.length !in 2..60 || cleanCity.length !in 2..60) {
            return Result.failure(IllegalArgumentException("State, district, and city are required."))
        }
        if (!Regex("^[0-9]{6}$").matches(cleanPin)) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-digit Indian PIN code."))
        }
        if (experienceYears != null && experienceYears !in 0..60) {
            return Result.failure(IllegalArgumentException("Experience must be between 0 and 60 years."))
        }

        var path = "users"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email
            val (approxLat, approxLng) = GeoLocationUtils.resolveApproxLocation(cleanCity, cleanState, cleanPin)
            val geohash = GeoLocationUtils.encodeGeohash(approxLat, approxLng, 5)

            val publicDocRef = db.collection("users").document(uid)
            val privateDocRef = publicDocRef.collection("private").document("account")
            path = publicDocRef.path

            val publicPayload = mapOf<String, Any?>(
                "userId" to uid,
                "fullName" to cleanName,
                "shopName" to cleanShop,
                "state" to cleanState,
                "district" to cleanDistrict,
                "city" to cleanCity,
                "pincode" to cleanPin,
                "preferredLanguage" to preferredLanguage,
                "experienceYears" to experienceYears,
                "photoData" to photoData?.takeIf { it.isNotBlank() },
                "role" to "REGULAR",
                "accountStatus" to "ACTIVE",
                "approxLat" to approxLat,
                "approxLng" to approxLng,
                "geohash" to geohash,
                "listedCount" to 0,
                "completedDealsCount" to 0,
                "buyerRatingSum" to 0.0,
                "buyerRatingCount" to 0,
                "sellerRatingSum" to 0.0,
                "sellerRatingCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val privatePayload = mapOf<String, Any?>(
                "userId" to uid,
                "mobileNumber" to cleanPhone,
                "email" to email?.takeIf { it.isNotBlank() },
                "shopAddress" to shopAddress?.trim()?.takeIf { it.isNotBlank() },
                "shareContactWithBuyers" to false,
                "blockedUids" to emptyList<String>(),
                "notifyMatchingParts" to true,
                "notifyPartRequestReplies" to true,
                "notifyMessages" to true,
                "notifyModeration" to true,
                "notifyVerification" to true,
                "notifySecurity" to true,
                "deletionRequested" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(publicDocRef, publicPayload)
            batch.set(privateDocRef, privatePayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMechanicProfile(
        fullName: String,
        shopName: String,
        state: String,
        district: String,
        city: String,
        pincode: String,
        preferredLanguage: String,
        experienceYears: Int?,
        photoData: String?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanPin = pincode.filter { it.isDigit() }.trim()
            require(Regex("^[0-9]{6}$").matches(cleanPin)) { "Enter a valid 6-digit PIN code." }
            val (approxLat, approxLng) = GeoLocationUtils.resolveApproxLocation(city.trim(), state.trim(), cleanPin)
            val geohash = GeoLocationUtils.encodeGeohash(approxLat, approxLng, 5)

            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "fullName" to fullName.trim(),
                "shopName" to shopName.trim(),
                "state" to state.trim(),
                "district" to district.trim(),
                "city" to city.trim(),
                "pincode" to cleanPin,
                "preferredLanguage" to preferredLanguage,
                "approxLat" to approxLat,
                "approxLng" to approxLng,
                "geohash" to geohash,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (experienceYears != null) updates["experienceYears"] = experienceYears.coerceIn(0, 60)
            if (!photoData.isNullOrBlank()) updates["photoData"] = photoData
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(languageCode: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "preferredLanguage" to languageCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivatePreferences(
        shareContactWithBuyers: Boolean,
        notifyMatchingParts: Boolean,
        notifyPartRequestReplies: Boolean,
        notifyMessages: Boolean,
        notifyModeration: Boolean,
        notifyVerification: Boolean,
        notifySecurity: Boolean
    ): Result<Unit> {
        var path = "users/private/account"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("private").document("account")
            path = docRef.path
            docRef.update(
                mapOf(
                    "shareContactWithBuyers" to shareContactWithBuyers,
                    "notifyMatchingParts" to notifyMatchingParts,
                    "notifyPartRequestReplies" to notifyPartRequestReplies,
                    "notifyMessages" to notifyMessages,
                    "notifyModeration" to notifyModeration,
                    "notifyVerification" to notifyVerification,
                    "notifySecurity" to notifySecurity,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestAccountDeletion(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val publicRef = db.collection("users").document(uid)
            val privateRef = publicRef.collection("private").document("account")
            path = publicRef.path
            val batch = db.batch()
            batch.update(
                publicRef,
                mapOf(
                    "accountStatus" to "DELETION_REQUESTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                privateRef,
                mapOf(
                    "deletionRequested" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUid: String): Result<Unit> {
        var path = "users/private/account"
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != uid) { "Invalid user to block." }
            val privateRef = db.collection("users").document(uid).collection("private").document("account")
            path = privateRef.path
            privateRef.update(
                mapOf(
                    "blockedUids" to FieldValue.arrayUnion(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyVerificationRequests(userId: String): Flow<List<VerificationRequest>> =
        db.collection("verificationRequests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VerificationRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "verificationRequests")
                }
                throw error
            }

    suspend fun submitVerificationRequest(
        profile: MechanicProfile,
        businessRegNumber: String,
        shopProofNote: String
    ): Result<Unit> {
        val cleanReg = businessRegNumber.trim()
        val cleanNote = shopProofNote.trim()
        if (cleanReg.length !in 3..60) {
            return Result.failure(IllegalArgumentException("Enter GST / Udyam / Shop Registration ID (3–60 chars)."))
        }
        if (cleanNote.length !in 5..500) {
            return Result.failure(IllegalArgumentException("Provide shop verification notes (5–500 chars)."))
        }
        var path = "verificationRequests"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("verificationRequests").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "fullName" to profile.fullName,
                "shopName" to profile.shopName,
                "city" to profile.city,
                "district" to profile.district,
                "state" to profile.state,
                "businessRegNumber" to cleanReg,
                "shopProofNote" to cleanNote,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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
}
