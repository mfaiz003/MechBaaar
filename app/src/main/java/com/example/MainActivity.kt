package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.LocalMechStrings
import com.example.core.MechLocalization
import com.example.core.SupportedIndianLanguages
import com.example.data.auth.GoogleAuthHelper
import com.example.data.auth.authStateFlow
import com.example.data.model.MechanicProfile
import com.example.data.prefs.LanguagePrefsStore
import com.example.data.repository.AdminRepository
import com.example.data.repository.ChatAndTrustRepository
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.UserRepository
import com.example.ui.account.AdminDashboardScreen
import com.example.ui.account.MyAccountScreen
import com.example.ui.account.NotificationsScreen
import com.example.ui.account.PublicMechanicProfileScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.MechanicRegistrationScreen
import com.example.ui.chat.ChatThreadScreen
import com.example.ui.chat.ConversationListScreen
import com.example.ui.components.LocationPickerDialog
import com.example.ui.components.fetchOneShotApproxLocation
import com.example.ui.explore.CreatePartRequestDialog
import com.example.ui.explore.ExploreScreen
import com.example.ui.home.HomeScreen
import com.example.ui.listing.CreateListingScreen
import com.example.ui.listing.ListingDetailScreen
import com.example.ui.theme.MechBazaarTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SafetyOrange
import com.example.ui.viewmodel.ListingWithDistance
import com.example.ui.viewmodel.MechBazaarViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MechBazaarTheme {
                MechBazaarRoot()
            }
        }
    }
}

private enum class BottomTab { HOME, EXPLORE, ADD, MESSAGES, ACCOUNT }

private sealed interface SubScreen {
    data object None : SubScreen
    data class ListingDetail(val item: ListingWithDistance) : SubScreen
    data class ChatThread(val conversationId: String) : SubScreen
    data class PublicMechanic(val profile: MechanicProfile) : SubScreen
    data object Notifications : SubScreen
    data object AdminDashboard : SubScreen
}

@Composable
fun MechBazaarRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { LanguagePrefsStore(context.applicationContext) }
    val selectedLanguage by prefsStore.preferredLanguageFlow.collectAsStateWithLifecycle(initialValue = "en")
    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val mechStrings = remember(selectedLanguage) { MechLocalization.forLanguage(selectedLanguage) }

    CompositionLocalProvider(LocalMechStrings provides mechStrings) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                selectedLanguage = selectedLanguage,
                onLanguageSelected = { code ->
                    scope.launch { prefsStore.setPreferredLanguage(code) }
                },
                onAuthSuccess = { /* AuthStateListener updates currentUser automatically */ }
            )
        } else {
            val uid = user.uid
            key(uid) {
                val vm: MechBazaarViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            MechBazaarViewModel(
                                currentUserId = uid,
                                userRepository = UserRepository(db),
                                marketplaceRepository = MarketplaceRepository(db),
                                chatRepository = ChatAndTrustRepository(db),
                                adminRepository = AdminRepository(db),
                                prefsStore = LanguagePrefsStore(app)
                            )
                        }
                    }
                )
                AuthenticatedMarketplaceApp(
                    viewModel = vm,
                    userEmail = user.email,
                    userDisplayName = user.displayName
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedMarketplaceApp(
    viewModel: MechBazaarViewModel,
    userEmail: String?,
    userDisplayName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalMechStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val privateAccount by viewModel.privateAccount.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val preferredLanguage by viewModel.preferredLanguage.collectAsStateWithLifecycle()

    val listingsUiState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val nearbyListings by viewModel.nearbyListings.collectAsStateWithLifecycle()
    val filteredListings by viewModel.filteredExploreListings.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val myListings by viewModel.myListings.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val nearbyPartRequests by viewModel.nearbyPartRequests.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val myVerifications by viewModel.myVerificationRequests.collectAsStateWithLifecycle()
    val viewedReviews by viewModel.viewedMechanicReviews.collectAsStateWithLifecycle()

    val searchLocation by viewModel.searchLocation.collectAsStateWithLifecycle()
    val radiusKm by viewModel.radiusKm.collectAsStateWithLifecycle()
    val locationDisabled by viewModel.locationDisabled.collectAsStateWithLifecycle()

    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminListings by viewModel.adminListings.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val adminVerifications by viewModel.adminVerificationRequests.collectAsStateWithLifecycle()
    val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(BottomTab.HOME) }
    var exploreInitialTab by remember { mutableIntStateOf(0) }
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showPostRequestDialog by remember { mutableStateOf(false) }

    val performSignOut: () -> Unit = {
        GoogleAuthHelper.signOut(credentialManager, scope)
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    // Profile loading / registration gate
    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = SafetyOrange)
                    Text("Loading your MECHBAZAAR shop profile...")
                }
            }
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(pState.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = performSignOut) { Text("Sign Out") }
                }
            }
            return
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                MechanicRegistrationScreen(
                    initialEmail = userEmail,
                    initialName = userDisplayName,
                    selectedLanguage = preferredLanguage,
                    isSubmitting = isSubmitting,
                    onSignOut = performSignOut,
                    onSubmit = { fullName, mobile, shop, state, district, city, pin, lang, exp, photo, addr ->
                        viewModel.registerMechanic(
                            fullName, mobile, shop, state, district, city, pin, lang, exp, photo, addr
                        )
                    }
                )
                return
            }
            if (profile.accountStatus == "SUSPENDED") {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Account Suspended", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.error)
                        Text("Your MECHBAZAAR mechanic account has been suspended by moderation.")
                        Button(onClick = performSignOut) { Text("Sign Out") }
                    }
                }
                return
            }

            // Active sub-screens take precedence with BackHandler
            when (val sub = subScreen) {
                is SubScreen.ListingDetail -> {
                    val liveListing = nearbyListings.firstOrNull { it.listing.id == sub.item.listing.id }
                        ?: myListings.firstOrNull { it.id == sub.item.listing.id }?.let { ListingWithDistance(it, sub.item.distanceKm) }
                        ?: sub.item
                    ListingDetailScreen(
                        item = liveListing,
                        currentUserId = viewModel.currentUserId,
                        onBack = { subScreen = SubScreen.None },
                        onChatWithSeller = {
                            viewModel.startChatWithSeller(
                                sellerId = liveListing.listing.sellerId,
                                sellerName = liveListing.listing.sellerName,
                                listing = liveListing.listing
                            ) { convId ->
                                subScreen = SubScreen.ChatThread(convId)
                            }
                        },
                        onViewSellerProfile = { sellerId ->
                            scope.launch {
                                val loaded = viewModel.loadPublicMechanic(sellerId)
                                if (loaded != null) {
                                    viewModel.setViewedMechanic(sellerId)
                                    subScreen = SubScreen.PublicMechanic(loaded)
                                } else {
                                    viewModel.showMessage("Seller profile unavailable")
                                }
                            }
                        },
                        onMarkAsSold = { id -> viewModel.markListingAsSold(id) },
                        onDeleteListing = { id ->
                            viewModel.deleteListing(id) { subScreen = SubScreen.None }
                        },
                        onReportListing = { reason, details ->
                            viewModel.submitReport(
                                targetType = "LISTING",
                                targetId = liveListing.listing.id,
                                targetOwnerId = liveListing.listing.sellerId,
                                reason = reason,
                                details = details
                            )
                        }
                    )
                    return
                }

                is SubScreen.ChatThread -> {
                    val conv = conversations.firstOrNull { it.id == sub.conversationId }
                    if (conv != null) {
                        ChatThreadScreen(
                            currentUserId = viewModel.currentUserId,
                            conversation = conv,
                            messages = activeMessages,
                            myActiveListings = myListings.filter { it.status == "ACTIVE" },
                            onBack = {
                                viewModel.setActiveConversation(null)
                                subScreen = SubScreen.None
                            },
                            onMarkRead = { viewModel.markConversationRead(conv, activeMessages) },
                            onSendMessage = { text, img, shared ->
                                viewModel.sendChatMessage(conv, text, img, shared)
                            },
                            onConfirmDeal = { viewModel.confirmOfflineDeal(conv) },
                            onSubmitReview = { stars, comment ->
                                viewModel.submitReview(conv, stars, comment) {}
                            },
                            onBlockToggle = { otherUid, block ->
                                viewModel.blockConversationAndUser(conv, otherUid, block)
                            },
                            onReportUser = { otherUid, reason ->
                                viewModel.submitReport("USER", otherUid, otherUid, reason, "Reported via chat ${conv.id}")
                            }
                        )
                        return
                    } else {
                        subScreen = SubScreen.None
                    }
                }

                is SubScreen.PublicMechanic -> {
                    PublicMechanicProfileScreen(
                        mechanic = sub.profile,
                        reviews = viewedReviews,
                        onBack = {
                            viewModel.setViewedMechanic(null)
                            subScreen = SubScreen.None
                        },
                        onStartChat = {
                            viewModel.startChatWithSeller(
                                sellerId = sub.profile.userId,
                                sellerName = sub.profile.fullName
                            ) { convId ->
                                subScreen = SubScreen.ChatThread(convId)
                            }
                        }
                    )
                    return
                }

                is SubScreen.Notifications -> {
                    NotificationsScreen(
                        notifications = notifications,
                        onBack = { subScreen = SubScreen.None },
                        onMarkRead = { viewModel.markNotificationRead(it) }
                    )
                    return
                }

                is SubScreen.AdminDashboard -> {
                    if (isAdmin) {
                        AdminDashboardScreen(
                            users = adminUsers,
                            listings = adminListings,
                            reports = adminReports,
                            verificationRequests = adminVerifications,
                            auditLogs = adminAuditLogs,
                            onBack = { subScreen = SubScreen.None },
                            onDecideVerification = { req, approve, note ->
                                viewModel.adminDecideVerification(req, approve, note)
                            },
                            onToggleSuspension = { u, susp ->
                                viewModel.adminToggleUserSuspension(u, susp)
                            },
                            onModerateListing = { l, status, reason ->
                                viewModel.adminModerateListing(l, status, reason)
                            },
                            onResolveReport = { rep, status ->
                                viewModel.adminResolveReport(rep, status)
                            },
                            onAddCategory = { name, subs, icon ->
                                viewModel.adminAddCategory(name, subs, icon)
                            }
                        )
                        return
                    } else {
                        subScreen = SubScreen.None
                    }
                }

                SubScreen.None -> Unit
            }

            // Main 5-Tab Adaptive Marketplace Shell
            val unreadNotifs = notifications.count { !it.read }
            val unreadChats = conversations.sumOf { conv ->
                if (conv.buyerId == viewModel.currentUserId) conv.unreadByBuyer.toInt()
                else conv.unreadBySeller.toInt()
            }

            val navItems = listOf(
                Triple(BottomTab.HOME, strings.navHome, Icons.Filled.Home to Icons.Outlined.Home),
                Triple(BottomTab.EXPLORE, strings.navExplore, Icons.Filled.Explore to Icons.Outlined.Explore),
                Triple(BottomTab.ADD, strings.navAdd, Icons.Filled.AddCircle to Icons.Outlined.AddCircleOutline),
                Triple(BottomTab.MESSAGES, strings.navMessages, Icons.Filled.Forum to Icons.Outlined.Forum),
                Triple(BottomTab.ACCOUNT, strings.navAccount, Icons.Filled.Person to Icons.Outlined.Person)
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 720.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                navItems.forEach { (tab, label, icons) ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            NavTabIcon(
                                                icon = if (selected) icons.first else icons.second,
                                                label = label,
                                                badgeCount = if (tab == BottomTab.MESSAGES) unreadChats else 0
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = NavyDeep,
                                contentColor = Color.White,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.height(12.dp))
                                navItems.forEach { (tab, label, icons) ->
                                    val selected = activeTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            NavTabIcon(
                                                icon = if (selected) icons.first else icons.second,
                                                label = label,
                                                badgeCount = if (tab == BottomTab.MESSAGES) unreadChats else 0
                                            )
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (activeTab) {
                                BottomTab.HOME -> HomeScreen(
                                    listingsUiState = listingsUiState,
                                    nearbyListings = nearbyListings,
                                    categories = categories,
                                    nearbyPartRequests = nearbyPartRequests,
                                    searchLocation = searchLocation,
                                    radiusKm = radiusKm,
                                    unreadNotificationCount = unreadNotifs,
                                    onOpenLocationPicker = { showLocationDialog = true },
                                    onRefreshLocation = {
                                        if (locationDisabled) {
                                            showLocationDialog = true
                                        } else {
                                            fetchOneShotApproxLocation(
                                                context = context,
                                                onResult = { lat, lng -> viewModel.setGpsCoordinates(lat, lng) },
                                                onError = { msg ->
                                                    viewModel.showMessage(msg)
                                                    showLocationDialog = true
                                                }
                                            )
                                        }
                                    },
                                    onSelectRadius = { viewModel.setRadiusKm(it) },
                                    onOpenSearch = {
                                        exploreInitialTab = 0
                                        activeTab = BottomTab.EXPLORE
                                    },
                                    onSelectCategory = { catCode ->
                                        viewModel.updateFilter { it.copy(categoryId = catCode, subcategory = "") }
                                        exploreInitialTab = 0
                                        activeTab = BottomTab.EXPLORE
                                    },
                                    onOpenListing = { item -> subScreen = SubScreen.ListingDetail(item) },
                                    onOpenNotifications = { subScreen = SubScreen.Notifications },
                                    onOpenLanguagePicker = { showLanguageDialog = true },
                                    onOpenNeedAPartTab = {
                                        exploreInitialTab = 1
                                        activeTab = BottomTab.EXPLORE
                                    },
                                    onOpenCreateListing = { activeTab = BottomTab.ADD },
                                    onOpenPostPartRequest = { showPostRequestDialog = true }
                                )

                                BottomTab.EXPLORE -> ExploreScreen(
                                    currentUserId = viewModel.currentUserId,
                                    initialTab = exploreInitialTab,
                                    filterState = filterState,
                                    filteredListings = filteredListings,
                                    nearbyPartRequests = nearbyPartRequests,
                                    categories = categories,
                                    searchLocation = searchLocation,
                                    radiusKm = radiusKm,
                                    onUpdateFilter = { viewModel.updateFilter(it) },
                                    onClearFilters = { viewModel.clearFilters() },
                                    onLoadMore = { viewModel.loadMoreListings() },
                                    onSelectRadius = { viewModel.setRadiusKm(it) },
                                    onOpenLocationPicker = { showLocationDialog = true },
                                    onOpenListing = { item -> subScreen = SubScreen.ListingDetail(item) },
                                    onOpenPostPartRequest = { showPostRequestDialog = true },
                                    onReplyToPartRequest = { req ->
                                        viewModel.startChatWithSeller(
                                            sellerId = req.requesterId,
                                            sellerName = req.requesterName,
                                            initialText = "I have ${req.requiredPart} for ${req.brand} ${req.phoneModel}!"
                                        ) { convId ->
                                            subScreen = SubScreen.ChatThread(convId)
                                        }
                                    },
                                    onClosePartRequest = { reqId -> viewModel.closePartRequest(reqId) }
                                )

                                BottomTab.ADD -> CreateListingScreen(
                                    sellerProfile = profile,
                                    categories = categories,
                                    isSubmitting = isSubmitting,
                                    onSubmitListing = { title, brand, model, cat, sub, cond, qual, work, test, checks, price, neg, qty, deliv, desc, photos, vid, city, dist, st, pin ->
                                        viewModel.createListing(
                                            title, brand, model, cat, sub, cond, qual, work, test,
                                            checks, price, neg, qty, deliv, desc, photos, vid,
                                            city, dist, st, pin
                                        ) {
                                            activeTab = BottomTab.HOME
                                        }
                                    }
                                )

                                BottomTab.MESSAGES -> ConversationListScreen(
                                    currentUserId = viewModel.currentUserId,
                                    conversations = conversations,
                                    onOpenConversation = { conv ->
                                        viewModel.setActiveConversation(conv.id)
                                        subScreen = SubScreen.ChatThread(conv.id)
                                    }
                                )

                                BottomTab.ACCOUNT -> MyAccountScreen(
                                    profile = profile,
                                    privateAccount = privateAccount,
                                    myListings = myListings,
                                    myVerificationRequests = myVerifications,
                                    isAdmin = isAdmin,
                                    selectedLanguage = preferredLanguage,
                                    isSubmitting = isSubmitting,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onSubmitVerification = { reg, note -> viewModel.submitVerification(reg, note) },
                                    onUpdatePrefs = { share, match, rep, msg, mod, ver, sec ->
                                        viewModel.updateNotificationPrefs(share, match, rep, msg, mod, ver, sec)
                                    },
                                    onMarkListingSold = { viewModel.markListingAsSold(it) },
                                    onDeleteListing = { viewModel.deleteListing(it) },
                                    onOpenAdminDashboard = { subScreen = SubScreen.AdminDashboard },
                                    onRequestDeletion = { viewModel.requestAccountDeletion() },
                                    onSignOut = performSignOut
                                )
                            }
                        }
                    }
                }
            }

            // Global Dialogs
            if (showLocationDialog) {
                LocationPickerDialog(
                    currentLocation = searchLocation,
                    selectedRadiusKm = radiusKm,
                    locationDisabled = locationDisabled,
                    onDismiss = { showLocationDialog = false },
                    onSelectRadius = { viewModel.setRadiusKm(it) },
                    onToggleLocationDisabled = { viewModel.setLocationDisabled(it) },
                    onManualLocationSelected = { c, d, s, p -> viewModel.setManualLocation(c, d, s, p) },
                    onGpsCoordsAcquired = { lat, lng -> viewModel.setGpsCoordinates(lat, lng) },
                    onStatusMessage = { viewModel.showMessage(it) }
                )
            }

            if (showPostRequestDialog) {
                CreatePartRequestDialog(
                    defaultCity = searchLocation.city,
                    defaultDistrict = searchLocation.district,
                    defaultState = searchLocation.state,
                    defaultPincode = searchLocation.pincode,
                    categories = categories,
                    isSubmitting = isSubmitting,
                    onDismiss = { showPostRequestDialog = false },
                    onSubmit = { brand, model, part, cat, qual, budget, city, dist, st, pin, rad, desc ->
                        viewModel.createPartRequest(
                            brand, model, part, cat, qual, budget, city, dist, st, pin, rad, desc
                        ) {
                            showPostRequestDialog = false
                            exploreInitialTab = 1
                            activeTab = BottomTab.EXPLORE
                        }
                    }
                )
            }

            if (showLanguageDialog) {
                AlertDialog(
                    onDismissRequest = { showLanguageDialog = false },
                    title = { Text("Select Language") },
                    text = {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SupportedIndianLanguages) { lang ->
                                val selected = lang.code == preferredLanguage
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) NavyDeep else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.setLanguage(lang.code)
                                            showLanguageDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            lang.nativeName,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            lang.englishName,
                                            color = if (selected) SafetyOrange else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text("Close") } }
                )
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    icon: ImageVector,
    label: String,
    badgeCount: Int
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = SafetyOrange) {
                    Text(badgeCount.coerceAtMost(99).toString(), color = Color.White)
                }
            }
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
        }
    } else {
        Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
    }
}
