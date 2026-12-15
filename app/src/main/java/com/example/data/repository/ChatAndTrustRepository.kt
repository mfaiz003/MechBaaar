package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Listing
import com.example.data.model.MechNotification
import com.example.data.model.MechanicProfile
import com.example.data.model.MechanicReview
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

class ChatAndTrustRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "conversations")
                }
                throw error
            }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId)
            .collection("messages")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(
                        firestoreError ?: error,
                        OperationType.LIST,
                        "conversations/$conversationId/messages"
                    )
                }
                throw error
            }

    fun observeNotifications(userId: String): Flow<List<MechNotification>> =
        db.collection("notifications")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MechNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "notifications")
                }
                throw error
            }

    fun observeReviewsForMechanic(mechanicId: String): Flow<List<MechanicReview>> =
        db.collection("reviews")
            .whereEqualTo("revieweeId", mechanicId)
            .whereEqualTo("publicVisible", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MechanicReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "reviews")
                }
                throw error
            }

    suspend fun startOrGetConversation(
        buyer: MechanicProfile,
        sellerId: String,
        sellerName: String,
        listing: Listing? = null,
        initialText: String = ""
    ): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            require(sellerId.isNotBlank() && sellerId != uid) { "Cannot start conversation with yourself." }
            val safeListingKey = listing?.id?.take(24) ?: "direct"
            val sortedPair = listOf(uid, sellerId).sorted()
            val convId = "${sortedPair[0].take(20)}_${sortedPair[1].take(20)}_${safeListingKey}"
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "")
                .take(120)

            val docRef = db.collection("conversations").document(convId)
            path = docRef.path
            val myConvs = db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val alreadyExists = myConvs.documents.any { it.id == convId }
            if (!alreadyExists) {
                val preview = initialText.trim().ifBlank {
                    if (listing != null) "Interested in ${listing.title}" else "Started a conversation"
                }.take(500)
                val payload = mapOf<String, Any?>(
                    "participantUids" to listOf(uid, sellerId),
                    "buyerId" to uid,
                    "sellerId" to sellerId,
                    "buyerName" to buyer.fullName,
                    "sellerName" to sellerName.ifBlank { "Mechanic" },
                    "listingId" to listing?.id?.takeIf { it.isNotBlank() },
                    "listingTitle" to listing?.title?.take(140)?.takeIf { it.isNotBlank() },
                    "listingPriceInr" to listing?.priceInr,
                    "lastMessageText" to preview,
                    "lastSenderId" to uid,
                    "unreadByBuyer" to 0,
                    "unreadBySeller" to 1,
                    "buyerConfirmedDeal" to false,
                    "sellerConfirmedDeal" to false,
                    "dealConfirmed" to false,
                    "blockedByUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        imageData: String? = null,
        sharedListing: Listing? = null
    ): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isBlank() && imageData.isNullOrBlank() && sharedListing == null) {
            return Result.failure(IllegalArgumentException("Enter a message or attach a photo/product."))
        }
        if (conversation.blockedByUid.isNotBlank()) {
            return Result.failure(IllegalStateException("This conversation is blocked."))
        }

        val convId = conversation.id
        var path = "conversations/$convId/messages"
        return try {
            val uid = requireUserId()
            require(uid in conversation.participantUids) { "You are not a participant in this conversation." }
            val receiverId = conversation.participantUids.firstOrNull { it != uid }
                ?: error("Receiver missing in conversation.")

            val msgRef = db.collection("conversations").document(convId)
                .collection("messages").document()
            path = msgRef.path

            val msgPayload = mapOf<String, Any?>(
                "conversationId" to convId,
                "participantUids" to conversation.participantUids,
                "senderId" to uid,
                "senderName" to senderName,
                "text" to cleanText.take(1500),
                "imageData" to imageData?.takeIf { it.isNotBlank() },
                "sharedListingId" to sharedListing?.id?.takeIf { it.isNotBlank() },
                "sharedListingTitle" to sharedListing?.title?.take(140)?.takeIf { it.isNotBlank() },
                "readByReceiver" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val previewText = when {
                cleanText.isNotBlank() -> cleanText.take(200)
                sharedListing != null -> "Shared part: ${sharedListing.title}"
                else -> "Sent a photo"
            }

            val isSenderBuyer = uid == conversation.buyerId
            val convUpdate = mapOf(
                "lastMessageText" to previewText,
                "lastSenderId" to uid,
                "unreadByBuyer" to if (isSenderBuyer) 0 else FieldValue.increment(1L),
                "unreadBySeller" to if (isSenderBuyer) FieldValue.increment(1L) else 0,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(db.collection("conversations").document(convId), convUpdate)
            batch.commit().await()

            // Best-effort notification to receiver
            try {
                db.collection("notifications").document().set(
                    mapOf(
                        "userId" to receiverId,
                        "actorId" to uid,
                        "type" to "NEW_MESSAGE",
                        "title" to "New message from $senderName",
                        "body" to previewText.take(200),
                        "targetId" to convId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMessagesRead(conversation: Conversation, messages: List<ChatMessage>): Result<Unit> {
        val convId = conversation.id
        return try {
            val uid = requireUserId()
            if (conversation.blockedByUid.isNotBlank()) return Result.success(Unit)
            val unreadFromOther = messages.filter { it.senderId != uid && !it.readByReceiver }
            if (unreadFromOther.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unreadFromOther.take(25).forEach { msg ->
                val ref = db.collection("conversations").document(convId)
                    .collection("messages").document(msg.id)
                batch.update(ref, mapOf("readByReceiver" to true))
            }
            val isBuyer = uid == conversation.buyerId
            batch.update(
                db.collection("conversations").document(convId),
                mapOf(
                    if (isBuyer) "unreadByBuyer" to 0 else "unreadBySeller" to 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId/messages")
            Result.failure(e)
        }
    }

    suspend fun confirmOfflineTransaction(conversation: Conversation): Result<Unit> {
        val convId = conversation.id
        return try {
            val uid = requireUserId()
            val isBuyer = uid == conversation.buyerId
            val isSeller = uid == conversation.sellerId
            require(isBuyer || isSeller) { "Only conversation participants can confirm a deal." }

            val updates = if (isBuyer) {
                mapOf(
                    "buyerConfirmedDeal" to true,
                    "dealConfirmed" to conversation.sellerConfirmedDeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "sellerConfirmedDeal" to true,
                    "dealConfirmed" to conversation.buyerConfirmedDeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("conversations").document(convId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun toggleBlockConversation(conversation: Conversation, block: Boolean): Result<Unit> {
        val convId = conversation.id
        return try {
            val uid = requireUserId()
            db.collection("conversations").document(convId).update(
                mapOf(
                    "blockedByUid" to if (block) uid else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun submitReview(
        conversation: Conversation,
        reviewerName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val cleanComment = comment.trim()
        if (rating !in 1..5) return Result.failure(IllegalArgumentException("Rating must be 1–5 stars."))
        if (cleanComment.length !in 2..600) return Result.failure(IllegalArgumentException("Review comment must be 2–600 characters."))
        if (!conversation.dealConfirmed) {
            return Result.failure(IllegalStateException("Both buyer and seller must confirm the deal before submitting reviews."))
        }

        var path = "reviews"
        return try {
            val uid = requireUserId()
            val isBuyer = uid == conversation.buyerId
            val revieweeId = if (isBuyer) conversation.sellerId else conversation.buyerId
            val reviewRole = if (isBuyer) "BUYER_TO_SELLER" else "SELLER_TO_BUYER"

            // Deterministic review ID prevents duplicate reviews for the same deal/reviewer
            val reviewId = "${conversation.id.take(60)}_${uid.take(40)}".replace(Regex("[^a-zA-Z0-9_\\-]"), "")
            val docRef = db.collection("reviews").document(reviewId)
            path = docRef.path

            val payload = mapOf<String, Any?>(
                "conversationId" to conversation.id,
                "listingId" to conversation.listingId?.takeIf { it.isNotBlank() },
                "reviewerId" to uid,
                "reviewerName" to reviewerName,
                "revieweeId" to revieweeId,
                "reviewRole" to reviewRole,
                "rating" to rating,
                "comment" to cleanComment,
                "publicVisible" to true,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetOwnerId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val cleanReason = reason.trim()
        if (cleanReason.length !in 3..120) return Result.failure(IllegalArgumentException("Select a valid report reason."))
        var path = "reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("reports").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "targetOwnerId" to targetOwnerId,
                    "reason" to cleanReason,
                    "details" to details.trim().take(1000),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf("read" to true)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
