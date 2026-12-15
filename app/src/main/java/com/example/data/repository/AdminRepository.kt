package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AbuseReport
import com.example.data.model.AdminAuditLog
import com.example.data.model.Listing
import com.example.data.model.MechanicProfile
import com.example.data.model.VerificationRequest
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

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireAdminUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Admin authentication required.")

    fun observeAllUsers(): Flow<List<MechanicProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MechanicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users")
                throw error
            }

    fun observeAllListings(): Flow<List<Listing>> =
        db.collection("listings")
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
                if (auth.currentUser != null) handleFirestoreError(firestoreError ?: error, OperationType.LIST, "listings")
                throw error
            }

    fun observeAllReports(): Flow<List<AbuseReport>> =
        db.collection("reports")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AbuseReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(firestoreError ?: error, OperationType.LIST, "reports")
                throw error
            }

    fun observeAllVerificationRequests(): Flow<List<VerificationRequest>> =
        db.collection("verificationRequests")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "verificationRequests")
                }
                throw error
            }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> =
        db.collection("adminLogs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(firestoreError ?: error, OperationType.LIST, "adminLogs")
                throw error
            }

    suspend fun decideVerification(
        request: VerificationRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        return try {
            val adminUid = requireAdminUid()
            val status = if (approve) "APPROVED" else "REJECTED"
            val batch = db.batch()
            batch.update(
                db.collection("verificationRequests").document(request.id),
                mapOf(
                    "status" to status,
                    "adminNote" to adminNote.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                batch.update(
                    db.collection("users").document(request.userId),
                    mapOf(
                        "role" to "VERIFIED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("adminLogs").document(),
                mapOf(
                    "adminId" to adminUid,
                    "action" to if (approve) "APPROVE_VERIFICATION" else "REJECT_VERIFICATION",
                    "targetType" to "USER",
                    "targetId" to request.userId,
                    "summary" to "${if (approve) "Verified" else "Rejected"} ${request.shopName} (${request.fullName}): ${adminNote.trim().take(200)}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to request.userId,
                    "actorId" to adminUid,
                    "type" to "VERIFICATION",
                    "title" to if (approve) "Account Verified!" else "Verification Update",
                    "body" to if (approve) "Your shop ${request.shopName} is now a Verified Mechanic on MECHBAZAAR." else "Verification request not approved: ${adminNote.ifBlank { "Please re-submit shop details." }}",
                    "targetId" to request.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "verificationRequests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun setUserSuspension(user: MechanicProfile, suspend: Boolean): Result<Unit> {
        return try {
            val adminUid = requireAdminUid()
            val newStatus = if (suspend) "SUSPENDED" else "ACTIVE"
            val batch = db.batch()
            batch.update(
                db.collection("users").document(user.userId),
                mapOf(
                    "accountStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document(),
                mapOf(
                    "adminId" to adminUid,
                    "action" to if (suspend) "SUSPEND_USER" else "REINSTATE_USER",
                    "targetType" to "USER",
                    "targetId" to user.userId,
                    "summary" to "Set accountStatus=$newStatus for ${user.fullName} (${user.shopName})",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to user.userId,
                    "actorId" to adminUid,
                    "type" to "SECURITY",
                    "title" to if (suspend) "Account Suspended" else "Account Reinstated",
                    "body" to if (suspend) "Your account has been suspended by moderation." else "Your account is active again.",
                    "targetId" to user.userId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${user.userId}")
            Result.failure(e)
        }
    }

    suspend fun moderateListing(listing: Listing, newStatus: String, reason: String): Result<Unit> {
        return try {
            val adminUid = requireAdminUid()
            val batch = db.batch()
            batch.update(
                db.collection("listings").document(listing.id),
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document(),
                mapOf(
                    "adminId" to adminUid,
                    "action" to "MODERATE_LISTING_$newStatus",
                    "targetType" to "LISTING",
                    "targetId" to listing.id,
                    "summary" to "Listing '${listing.title}' set to $newStatus: ${reason.take(200)}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to listing.sellerId,
                    "actorId" to adminUid,
                    "type" to "MODERATION",
                    "title" to "Listing Moderation Update",
                    "body" to "Your listing '${listing.title}' status changed to $newStatus. ${reason.take(160)}",
                    "targetId" to listing.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "listings/${listing.id}")
            Result.failure(e)
        }
    }

    suspend fun resolveReport(report: AbuseReport, newStatus: String): Result<Unit> {
        return try {
            val adminUid = requireAdminUid()
            val batch = db.batch()
            batch.update(
                db.collection("reports").document(report.id),
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document(),
                mapOf(
                    "adminId" to adminUid,
                    "action" to "RESOLVE_REPORT_$newStatus",
                    "targetType" to report.targetType,
                    "targetId" to report.targetId,
                    "summary" to "Report ${report.id} marked $newStatus (${report.reason})",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/${report.id}")
            Result.failure(e)
        }
    }

    suspend fun addCategory(
        name: String,
        subcategoriesCsv: String,
        iconKey: String = "parts"
    ): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.length !in 2..80) return Result.failure(IllegalArgumentException("Category name must be 2–80 characters."))
        val code = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
        val subs = subcategoriesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(30)
        return try {
            val adminUid = requireAdminUid()
            val docRef = db.collection("categories").document(code)
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "code" to code,
                    "name" to cleanName,
                    "iconKey" to iconKey,
                    "subcategories" to subs,
                    "sortOrder" to 50,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document(),
                mapOf(
                    "adminId" to adminUid,
                    "action" to "ADD_CATEGORY",
                    "targetType" to "CATEGORY",
                    "targetId" to code,
                    "summary" to "Added category '$cleanName' with ${subs.size} subcategories",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "categories/$code")
            Result.failure(e)
        }
    }
}
