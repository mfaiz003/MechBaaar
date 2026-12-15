package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.GeoLocationUtils
import com.example.core.SearchLocation
import com.example.core.friendlyFirestoreErrorMessage
import com.example.data.model.AbuseReport
import com.example.data.model.AdminAuditLog
import com.example.data.model.CategoryDoc
import com.example.data.model.CategoryTaxonomy
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Listing
import com.example.data.model.MechNotification
import com.example.data.model.MechanicProfile
import com.example.data.model.MechanicReview
import com.example.data.model.PartRequest
import com.example.data.model.PrivateAccount
import com.example.data.model.VerificationRequest
import com.example.data.prefs.LanguagePrefsStore
import com.example.data.repository.AdminRepository
import com.example.data.repository.ChatAndTrustRepository
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.UserRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SortOption(val label: String) {
    NEAREST("Nearest First"),
    LOWEST_PRICE("Lowest Price"),
    HIGHEST_PRICE("Highest Price"),
    RECENT("Recently Uploaded")
}

data class ExploreFilterState(
    val query: String = "",
    val brand: String = "",
    val categoryId: String = "",
    val subcategory: String = "",
    val partCondition: String = "",
    val qualityGrade: String = "",
    val minPriceInr: Long? = null,
    val maxPriceInr: Long? = null,
    val verifiedSellersOnly: Boolean = false,
    val sortOption: SortOption = SortOption.NEAREST,
    val visibleLimit: Int = 20
)

data class ListingWithDistance(
    val listing: Listing,
    val distanceKm: Double
) {
    val approxDistanceLabel: String
        get() = GeoLocationUtils.formatApproxDistance(distanceKm)
}

data class PartRequestWithDistance(
    val request: PartRequest,
    val distanceKm: Double
) {
    val approxDistanceLabel: String
        get() = GeoLocationUtils.formatApproxDistance(distanceKm)
}

@OptIn(ExperimentalCoroutinesApi::class)
class MechBazaarViewModel(
    val currentUserId: String,
    private val userRepository: UserRepository,
    private val marketplaceRepository: MarketplaceRepository,
    private val chatRepository: ChatAndTrustRepository,
    private val adminRepository: AdminRepository,
    private val prefsStore: LanguagePrefsStore
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _searchLocation = MutableStateFlow(
        GeoLocationUtils.buildSearchLocation(GeoLocationUtils.indianCityHubs.first())
    )
    val searchLocation: StateFlow<SearchLocation> = _searchLocation.asStateFlow()

    private val _radiusKm = MutableStateFlow(25)
    val radiusKm: StateFlow<Int> = _radiusKm.asStateFlow()

    private val _locationDisabled = MutableStateFlow(false)
    val locationDisabled: StateFlow<Boolean> = _locationDisabled.asStateFlow()

    private val _filterState = MutableStateFlow(ExploreFilterState())
    val filterState: StateFlow<ExploreFilterState> = _filterState.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    private val _viewedMechanicId = MutableStateFlow<String?>(null)

    private var hasSyncedProfileLocation = false

    val preferredLanguage: StateFlow<String> = prefsStore.preferredLanguageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "en")

    val profileState: StateFlow<UiState<MechanicProfile?>> =
        userRepository.observePublicProfile(currentUserId)
            .toUiStateFlow("Failed to load mechanic profile")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val privateAccount: StateFlow<PrivateAccount?> =
        userRepository.observePrivateAccount(currentUserId)
            .catch { error ->
                val fe = unwrapFirestoreError(error)
                if (fe == null && error is CancellationException) throw error
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val categories: StateFlow<List<CategoryDoc>> =
        marketplaceRepository.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CategoryTaxonomy.defaultCategories)

    val activeListingsState: StateFlow<UiState<List<Listing>>> =
        marketplaceRepository.observeActiveListings(120L)
            .toUiStateFlow("Unable to load marketplace listings")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myListings: StateFlow<List<Listing>> =
        marketplaceRepository.observeMyListings(currentUserId)
            .catch { error ->
                val fe = unwrapFirestoreError(error)
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val openPartRequests: StateFlow<List<PartRequest>> =
        marketplaceRepository.observeOpenPartRequests(80L)
            .catch { error ->
                val fe = unwrapFirestoreError(error)
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val conversations: StateFlow<List<Conversation>> =
        chatRepository.observeConversations(currentUserId)
            .catch { error ->
                val fe = unwrapFirestoreError(error)
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else chatRepository.observeMessages(convId, currentUserId)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<MechNotification>> =
        chatRepository.observeNotifications(currentUserId)
            .catch { error ->
                val fe = unwrapFirestoreError(error)
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myVerificationRequests: StateFlow<List<VerificationRequest>> =
        userRepository.observeMyVerificationRequests(currentUserId)
            .catch { error ->
                val fe = unwrapFirestoreError(error)
                if (fe == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val viewedMechanicReviews: StateFlow<List<MechanicReview>> = _viewedMechanicId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else chatRepository.observeReviewsForMechanic(uid)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin streams — strictly gated by _isAdmin so non-admins never invoke admin queries
    val adminUsers: StateFlow<List<MechanicProfile>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else adminRepository.observeAllUsers().catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminListings: StateFlow<List<Listing>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else adminRepository.observeAllListings().catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminReports: StateFlow<List<AbuseReport>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else adminRepository.observeAllReports().catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminVerificationRequests: StateFlow<List<VerificationRequest>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else adminRepository.observeAllVerificationRequests().catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAuditLogs: StateFlow<List<AdminAuditLog>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else adminRepository.observeAuditLogs().catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Nearby + filtered marketplace listings computed with geohash prefix + exact Haversine distance
    val nearbyListings: StateFlow<List<ListingWithDistance>> = combine(
        activeListingsState,
        searchLocation,
        radiusKm,
        privateAccount
    ) { listingsUi, loc, radius, priv ->
        val raw = (listingsUi as? UiState.Success)?.data ?: emptyList()
        val blocked = priv?.blockedUids?.toSet() ?: emptySet()
        filterAndDistanceRankListings(raw, loc, radius, blocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredExploreListings: StateFlow<List<ListingWithDistance>> = combine(
        nearbyListings,
        filterState
    ) { nearby, filter ->
        applyExploreFilters(nearby, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val nearbyPartRequests: StateFlow<List<PartRequestWithDistance>> = combine(
        openPartRequests,
        searchLocation,
        radiusKm
    ) { requests, loc, radius ->
        requests.map { req ->
            val dist = GeoLocationUtils.distanceKm(
                loc.approxLat, loc.approxLng,
                req.approxLat, req.approxLng
            )
            PartRequestWithDistance(req, dist)
        }.filter { item ->
            radius >= 9999 || item.distanceKm <= radius.toDouble()
        }.sortedBy { it.distanceKm }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            _isAdmin.value = userRepository.checkIsAdmin(currentUserId)
        }
        viewModelScope.launch {
            prefsStore.radiusKmFlow.collect { savedRadius -> _radiusKm.value = savedRadius }
        }
        viewModelScope.launch {
            prefsStore.locationDisabledFlow.collect { disabled -> _locationDisabled.value = disabled }
        }
        viewModelScope.launch {
            profileState.collect { state ->
                val profile = (state as? UiState.Success)?.data ?: return@collect
                if (profile.preferredLanguage.isNotBlank()) {
                    prefsStore.setPreferredLanguage(profile.preferredLanguage)
                }
                if (!hasSyncedProfileLocation) {
                    hasSyncedProfileLocation = true
                    _searchLocation.value = SearchLocation(
                        label = "${profile.city}, ${profile.state}",
                        city = profile.city,
                        district = profile.district,
                        state = profile.state,
                        pincode = profile.pincode,
                        approxLat = profile.approxLat,
                        approxLng = profile.approxLng,
                        geohash = profile.geohash,
                        fromGps = false
                    )
                }
            }
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setActiveConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun setViewedMechanic(mechanicId: String?) {
        _viewedMechanicId.value = mechanicId
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            prefsStore.setPreferredLanguage(code)
            val profile = (profileState.value as? UiState.Success)?.data
            if (profile != null) {
                userRepository.updatePreferredLanguage(code)
            }
        }
    }

    fun setRadiusKm(km: Int) {
        _radiusKm.value = km
        viewModelScope.launch { prefsStore.setRadiusKm(km) }
    }

    fun setLocationDisabled(disabled: Boolean) {
        _locationDisabled.value = disabled
        viewModelScope.launch { prefsStore.setLocationDisabled(disabled) }
    }

    fun setManualLocation(city: String, district: String, state: String, pincode: String) {
        val cleanPin = pincode.filter { it.isDigit() }
        val (lat, lng) = GeoLocationUtils.resolveApproxLocation(city, state, cleanPin)
        _searchLocation.value = SearchLocation(
            label = "${city.trim()}, ${state.trim()}",
            city = city.trim(),
            district = district.trim().ifBlank { city.trim() },
            state = state.trim(),
            pincode = cleanPin.ifBlank { "110005" },
            approxLat = lat,
            approxLng = lng,
            geohash = GeoLocationUtils.encodeGeohash(lat, lng, 5),
            fromGps = false
        )
        showMessage("Search location updated to ${city.trim()}")
    }

    fun setGpsCoordinates(rawLat: Double, rawLng: Double) {
        if (_locationDisabled.value) return
        val loc = GeoLocationUtils.buildSearchLocationFromCoords(rawLat, rawLng)
        _searchLocation.value = loc
        showMessage("Nearby area updated: ${loc.label}")
    }

    fun updateFilter(transform: (ExploreFilterState) -> ExploreFilterState) {
        _filterState.update { transform(it) }
    }

    fun clearFilters() {
        _filterState.value = ExploreFilterState()
    }

    fun loadMoreListings() {
        _filterState.update { it.copy(visibleLimit = it.visibleLimit + 20) }
    }

    fun registerMechanic(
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
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = userRepository.registerMechanicProfile(
                fullName, mobileNumber, shopName, state, district, city, pincode,
                preferredLanguage, experienceYears, photoData, shopAddress
            )
            _isSubmitting.value = false
            result.onSuccess {
                prefsStore.setPreferredLanguage(preferredLanguage)
                showMessage("Welcome to MECHBAZAAR!")
            }.onFailure { err ->
                showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Registration failed"))
            }
        }
    }

    fun updateProfile(
        fullName: String,
        shopName: String,
        state: String,
        district: String,
        city: String,
        pincode: String,
        preferredLanguage: String,
        experienceYears: Int?,
        photoData: String?
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = userRepository.updateMechanicProfile(
                fullName, shopName, state, district, city, pincode, preferredLanguage, experienceYears, photoData
            )
            _isSubmitting.value = false
            result.onSuccess {
                prefsStore.setPreferredLanguage(preferredLanguage)
                showMessage("Profile saved")
            }.onFailure { err ->
                showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Update failed"))
            }
        }
    }

    fun updateNotificationPrefs(
        shareContact: Boolean,
        matchingParts: Boolean,
        requestReplies: Boolean,
        messages: Boolean,
        moderation: Boolean,
        verification: Boolean,
        security: Boolean
    ) {
        viewModelScope.launch {
            userRepository.updatePrivatePreferences(
                shareContact, matchingParts, requestReplies, messages, moderation, verification, security
            ).onSuccess {
                showMessage("Preferences updated")
            }.onFailure { err ->
                showMessage(friendlyFirestoreErrorMessage(err, "Could not update preferences"))
            }
        }
    }

    fun submitVerification(businessRegNumber: String, shopProofNote: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = userRepository.submitVerificationRequest(profile, businessRegNumber, shopProofNote)
            _isSubmitting.value = false
            res.onSuccess {
                showMessage("Verification request submitted for admin review")
            }.onFailure { err ->
                showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Failed to submit"))
            }
        }
    }

    fun requestAccountDeletion() {
        viewModelScope.launch {
            userRepository.requestAccountDeletion()
                .onSuccess { showMessage("Account deletion request submitted") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Failed to submit request")) }
        }
    }

    fun createListing(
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
        onCreated: (String) -> Unit
    ) {
        val seller = (profileState.value as? UiState.Success)?.data ?: return
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = marketplaceRepository.createListing(
                seller = seller,
                title = title,
                brand = brand,
                phoneModel = phoneModel,
                categoryId = categoryId,
                subcategory = subcategory,
                partCondition = partCondition,
                qualityGrade = qualityGrade,
                workingStatus = workingStatus,
                testingDetails = testingDetails,
                checklist = checklist,
                priceInr = priceInr,
                negotiable = negotiable,
                quantity = quantity,
                deliveryMode = deliveryMode,
                description = description,
                photoUrls = photoUrls,
                videoNote = videoNote,
                city = city,
                district = district,
                state = state,
                pincode = pincode,
                openRequests = openPartRequests.value
            )
            _isSubmitting.value = false
            res.onSuccess { id ->
                showMessage("Part listed on MECHBAZAAR!")
                onCreated(id)
            }.onFailure { err ->
                showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Could not publish listing"))
            }
        }
    }

    fun markListingAsSold(listingId: String) {
        viewModelScope.launch {
            marketplaceRepository.markListingAsSold(listingId)
                .onSuccess { showMessage("Listing marked as Sold") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Failed to update listing")) }
        }
    }

    fun deleteListing(listingId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            marketplaceRepository.deleteListing(listingId)
                .onSuccess {
                    showMessage("Listing deleted")
                    onDeleted()
                }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Failed to delete listing")) }
        }
    }

    fun createPartRequest(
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
        description: String,
        onCreated: () -> Unit
    ) {
        val requester = (profileState.value as? UiState.Success)?.data ?: return
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = marketplaceRepository.createPartRequest(
                requester, brand, phoneModel, requiredPart, categoryId, preferredQuality,
                maxBudgetInr, city, district, state, pincode, radiusKm, description
            )
            _isSubmitting.value = false
            res.onSuccess {
                showMessage("Need-a-Part request posted!")
                onCreated()
            }.onFailure { err ->
                showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Could not post request"))
            }
        }
    }

    fun closePartRequest(requestId: String) {
        viewModelScope.launch {
            marketplaceRepository.closePartRequest(requestId)
                .onSuccess { showMessage("Part request marked fulfilled") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Could not close request")) }
        }
    }

    fun startChatWithSeller(
        sellerId: String,
        sellerName: String,
        listing: Listing? = null,
        initialText: String = "",
        onOpenChat: (String) -> Unit
    ) {
        val buyer = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = chatRepository.startOrGetConversation(buyer, sellerId, sellerName, listing, initialText)
            res.onSuccess { convId ->
                setActiveConversation(convId)
                onOpenChat(convId)
            }.onFailure { err ->
                showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Unable to start chat"))
            }
        }
    }

    fun sendChatMessage(
        conversation: Conversation,
        text: String,
        imageData: String? = null,
        sharedListing: Listing? = null,
        onSent: () -> Unit = {}
    ) {
        val me = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            chatRepository.sendMessage(conversation, me.fullName, text, imageData, sharedListing)
                .onSuccess { onSent() }
                .onFailure { err ->
                    showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Failed to send message"))
                }
        }
    }

    fun markConversationRead(conversation: Conversation, messages: List<ChatMessage>) {
        viewModelScope.launch {
            chatRepository.markMessagesRead(conversation, messages)
        }
    }

    fun confirmOfflineDeal(conversation: Conversation) {
        viewModelScope.launch {
            chatRepository.confirmOfflineTransaction(conversation)
                .onSuccess { showMessage("Offline transaction confirmed on your side") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Could not confirm deal")) }
        }
    }

    fun blockConversationAndUser(conversation: Conversation, otherUid: String, block: Boolean) {
        viewModelScope.launch {
            chatRepository.toggleBlockConversation(conversation, block)
            if (block) userRepository.blockUser(otherUid)
            showMessage(if (block) "User blocked in this chat" else "Conversation unblocked")
        }
    }

    fun submitReview(conversation: Conversation, rating: Int, comment: String, onDone: () -> Unit) {
        val me = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            chatRepository.submitReview(conversation, me.fullName, rating, comment)
                .onSuccess {
                    showMessage("Review submitted")
                    onDone()
                }
                .onFailure { err ->
                    showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Could not submit review"))
                }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        targetOwnerId: String,
        reason: String,
        details: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            chatRepository.submitReport(targetType, targetId, targetOwnerId, reason, details)
                .onSuccess {
                    showMessage("Report submitted to MECHBAZAAR moderation")
                    onDone()
                }
                .onFailure { err ->
                    showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Failed to submit report"))
                }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { chatRepository.markNotificationRead(id) }
    }

    suspend fun loadPublicMechanic(userId: String): MechanicProfile? =
        userRepository.getPublicProfileOnce(userId).getOrNull()

    // Admin actions
    fun adminDecideVerification(req: VerificationRequest, approve: Boolean, note: String) {
        viewModelScope.launch {
            adminRepository.decideVerification(req, approve, note)
                .onSuccess { showMessage(if (approve) "Mechanic verified" else "Verification rejected") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Admin action failed")) }
        }
    }

    fun adminToggleUserSuspension(user: MechanicProfile, suspend: Boolean) {
        viewModelScope.launch {
            adminRepository.setUserSuspension(user, suspend)
                .onSuccess { showMessage(if (suspend) "User suspended" else "User reinstated") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Admin action failed")) }
        }
    }

    fun adminModerateListing(listing: Listing, newStatus: String, reason: String) {
        viewModelScope.launch {
            adminRepository.moderateListing(listing, newStatus, reason)
                .onSuccess { showMessage("Listing updated to $newStatus") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Moderation failed")) }
        }
    }

    fun adminResolveReport(report: AbuseReport, newStatus: String) {
        viewModelScope.launch {
            adminRepository.resolveReport(report, newStatus)
                .onSuccess { showMessage("Report marked $newStatus") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, "Failed to update report")) }
        }
    }

    fun adminAddCategory(name: String, subcategoriesCsv: String, iconKey: String) {
        viewModelScope.launch {
            adminRepository.addCategory(name, subcategoriesCsv, iconKey)
                .onSuccess { showMessage("New category '$name' added") }
                .onFailure { err -> showMessage(friendlyFirestoreErrorMessage(err, err.localizedMessage ?: "Failed")) }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreErrorMessage(firestoreError ?: error, fallbackError)))
            }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        fun filterAndDistanceRankListings(
            listings: List<Listing>,
            location: SearchLocation,
            radiusKm: Int,
            blockedUids: Set<String> = emptySet()
        ): List<ListingWithDistance> {
            val prefixes = GeoLocationUtils.geohashSearchPrefixes(
                location.approxLat, location.approxLng, radiusKm
            )
            return listings
                .asSequence()
                .filter { it.status == "ACTIVE" && it.sellerId !in blockedUids }
                .map { listing ->
                    val dist = GeoLocationUtils.distanceKm(
                        location.approxLat, location.approxLng,
                        listing.approxLat, listing.approxLng
                    )
                    ListingWithDistance(listing, dist)
                }
                .filter { item ->
                    if (radiusKm >= 9999) {
                        true
                    } else {
                        val coarseOk = prefixes.isEmpty() ||
                            prefixes.any { prefix -> item.listing.geohash.startsWith(prefix) } ||
                            item.distanceKm <= radiusKm.toDouble()
                        coarseOk && item.distanceKm <= radiusKm.toDouble()
                    }
                }
                .sortedBy { it.distanceKm }
                .toList()
        }

        fun applyExploreFilters(
            items: List<ListingWithDistance>,
            filter: ExploreFilterState
        ): List<ListingWithDistance> {
            val q = filter.query.trim().lowercase()
            val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }

            val filtered = items.filter { item ->
                val l = item.listing
                val queryOk = tokens.isEmpty() || tokens.all { tok ->
                    l.title.lowercase().contains(tok) ||
                        l.brand.lowercase().contains(tok) ||
                        l.phoneModel.lowercase().contains(tok) ||
                        l.subcategory.lowercase().contains(tok) ||
                        l.city.lowercase().contains(tok) ||
                        l.district.lowercase().contains(tok) ||
                        l.searchKeywords.any { it.contains(tok) }
                }
                val brandOk = filter.brand.isBlank() || l.brand.equals(filter.brand, ignoreCase = true)
                val catOk = filter.categoryId.isBlank() || l.categoryId == filter.categoryId
                val subOk = filter.subcategory.isBlank() || l.subcategory.equals(filter.subcategory, ignoreCase = true)
                val condOk = filter.partCondition.isBlank() || l.partCondition == filter.partCondition
                val qualOk = filter.qualityGrade.isBlank() || l.qualityGrade == filter.qualityGrade
                val minOk = filter.minPriceInr == null || l.priceInr >= filter.minPriceInr
                val maxOk = filter.maxPriceInr == null || l.priceInr <= filter.maxPriceInr
                val verifiedOk = !filter.verifiedSellersOnly || l.sellerVerified

                queryOk && brandOk && catOk && subOk && condOk && qualOk && minOk && maxOk && verifiedOk
            }

            return when (filter.sortOption) {
                SortOption.NEAREST -> filtered.sortedBy { it.distanceKm }
                SortOption.LOWEST_PRICE -> filtered.sortedBy { it.listing.priceInr }
                SortOption.HIGHEST_PRICE -> filtered.sortedByDescending { it.listing.priceInr }
                SortOption.RECENT -> filtered.sortedByDescending { it.listing.createdAt ?: Timestamp(0, 0) }
            }
        }
    }
}
