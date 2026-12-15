package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MechanicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val shopName: String = "",
    val state: String = "",
    val district: String = "",
    val city: String = "",
    val pincode: String = "",
    val preferredLanguage: String = "en",
    val experienceYears: Int? = null,
    val photoData: String? = null,
    val role: String = "REGULAR", // REGULAR | VERIFIED | ADMIN
    val accountStatus: String = "ACTIVE", // ACTIVE | SUSPENDED | DELETION_REQUESTED
    val approxLat: Double = 28.65,
    val approxLng: Double = 77.19,
    val geohash: String = "ttnfv",
    val listedCount: Long = 0L,
    val completedDealsCount: Long = 0L,
    val buyerRatingSum: Double = 0.0,
    val buyerRatingCount: Long = 0L,
    val sellerRatingSum: Double = 0.0,
    val sellerRatingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sellerAverageRating: Double
        get() = if (sellerRatingCount > 0L) sellerRatingSum / sellerRatingCount else 0.0
    val buyerAverageRating: Double
        get() = if (buyerRatingCount > 0L) buyerRatingSum / buyerRatingCount else 0.0
    val verifiedBadge: Boolean
        get() = role == "VERIFIED" || role == "ADMIN"
}

@Keep
@IgnoreExtraProperties
data class PrivateAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mobileNumber: String = "",
    val email: String? = null,
    val shopAddress: String? = null,
    val shareContactWithBuyers: Boolean = false,
    val blockedUids: List<String> = emptyList(),
    val notifyMatchingParts: Boolean = true,
    val notifyPartRequestReplies: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyModeration: Boolean = true,
    val notifyVerification: Boolean = true,
    val notifySecurity: Boolean = true,
    val deletionRequested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val iconKey: String = "parts",
    val subcategories: List<String> = emptyList(),
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Listing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerShopName: String = "",
    val sellerVerified: Boolean = false,
    val title: String = "",
    val brand: String = "",
    val phoneModel: String = "",
    val categoryId: String = "",
    val subcategory: String = "",
    val partCondition: String = "USED", // NEW | USED | PULL_OUT | FOR_PARTS | FAULTY
    val qualityGrade: String = "ORIGINAL", // ORIGINAL | REFURBISHED | COMPATIBLE | COPY
    val workingStatus: String = "TESTED_BY_SELLER", // WORKING | TESTED_BY_SELLER | UNTESTED | DEAD | WATER_DAMAGED | SHORT | REPAIRABLE
    val testingDetails: String = "",
    val checklist: List<String> = emptyList(),
    val priceInr: Long = 0L,
    val negotiable: Boolean = true,
    val quantity: Long = 1L,
    val deliveryMode: String = "BOTH", // PICKUP | SHIPPING | BOTH
    val description: String = "",
    val photoUrls: List<String> = emptyList(),
    val videoNote: String? = null,
    val city: String = "",
    val district: String = "",
    val state: String = "",
    val pincode: String = "",
    val approxLat: Double = 28.65,
    val approxLng: Double = 77.19,
    val geohash: String = "ttnfv",
    val searchKeywords: List<String> = emptyList(),
    val status: String = "ACTIVE", // ACTIVE | SOLD | PENDING_MODERATION | REJECTED | REMOVED
    val reportCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PartRequest(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterShopName: String = "",
    val brand: String = "",
    val phoneModel: String = "",
    val requiredPart: String = "",
    val categoryId: String = "",
    val preferredQuality: String = "ANY", // ORIGINAL | REFURBISHED | COMPATIBLE | COPY | ANY
    val maxBudgetInr: Long = 0L,
    val city: String = "",
    val district: String = "",
    val state: String = "",
    val pincode: String = "",
    val approxLat: Double = 28.65,
    val approxLng: Double = 77.19,
    val geohash: String = "ttnfv",
    val radiusKm: Long = 25L,
    val description: String = "",
    val status: String = "OPEN", // OPEN | FULFILLED | CLOSED
    val replyCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val buyerId: String = "",
    val sellerId: String = "",
    val buyerName: String = "",
    val sellerName: String = "",
    val listingId: String? = null,
    val listingTitle: String? = null,
    val listingPriceInr: Long? = null,
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    val unreadByBuyer: Long = 0L,
    val unreadBySeller: Long = 0L,
    val buyerConfirmedDeal: Boolean = false,
    val sellerConfirmedDeal: Boolean = false,
    val dealConfirmed: Boolean = false,
    val blockedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participantUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val imageData: String? = null,
    val sharedListingId: String? = null,
    val sharedListingTitle: String? = null,
    val readByReceiver: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MechNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorId: String = "",
    val type: String = "NEW_MESSAGE",
    val title: String = "",
    val body: String = "",
    val targetId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AbuseReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "LISTING",
    val targetId: String = "",
    val targetOwnerId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MechanicReview(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val listingId: String? = null,
    val reviewerId: String = "",
    val reviewerName: String = "",
    val revieweeId: String = "",
    val reviewRole: String = "BUYER_TO_SELLER",
    val rating: Long = 5L,
    val comment: String = "",
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val shopName: String = "",
    val city: String = "",
    val district: String = "",
    val state: String = "",
    val businessRegNumber: String = "",
    val shopProofNote: String = "",
    val status: String = "PENDING", // PENDING | APPROVED | REJECTED
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
