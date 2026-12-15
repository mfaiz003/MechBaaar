package com.example.ui.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SupportedIndianLanguages
import com.example.data.model.AbuseReport
import com.example.data.model.AdminAuditLog
import com.example.data.model.Listing
import com.example.data.model.MechNotification
import com.example.data.model.MechanicProfile
import com.example.data.model.MechanicReview
import com.example.data.model.PrivateAccount
import com.example.data.model.VerificationRequest
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MechImage
import com.example.ui.components.NoOnlinePaymentPolicyBanner
import com.example.ui.components.VerifiedBadgeChip
import com.example.ui.components.formatInr
import com.example.ui.theme.DangerRed
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.VerifiedGreen
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MyAccountScreen(
    profile: MechanicProfile,
    privateAccount: PrivateAccount?,
    myListings: List<Listing>,
    myVerificationRequests: List<VerificationRequest>,
    isAdmin: Boolean,
    selectedLanguage: String,
    isSubmitting: Boolean,
    onSelectLanguage: (String) -> Unit,
    onSubmitVerification: (regNumber: String, proofNote: String) -> Unit,
    onUpdatePrefs: (
        shareContact: Boolean,
        matchingParts: Boolean,
        requestReplies: Boolean,
        messages: Boolean,
        moderation: Boolean,
        verification: Boolean,
        security: Boolean
    ) -> Unit,
    onMarkListingSold: (String) -> Unit,
    onDeleteListing: (String) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onRequestDeletion: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var showVerifyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var businessReg by remember { mutableStateOf("") }
    var proofNote by remember { mutableStateOf("") }

    var shareContact by remember(privateAccount) { mutableStateOf(privateAccount?.shareContactWithBuyers ?: false) }
    var notifyMatching by remember(privateAccount) { mutableStateOf(privateAccount?.notifyMatchingParts ?: true) }
    var notifyReplies by remember(privateAccount) { mutableStateOf(privateAccount?.notifyPartRequestReplies ?: true) }
    var notifyMessages by remember(privateAccount) { mutableStateOf(privateAccount?.notifyMessages ?: true) }
    var notifyModeration by remember(privateAccount) { mutableStateOf(privateAccount?.notifyModeration ?: true) }
    var notifyVerification by remember(privateAccount) { mutableStateOf(privateAccount?.notifyVerification ?: true) }
    var notifySecurity by remember(privateAccount) { mutableStateOf(privateAccount?.notifySecurity ?: true) }

    val latestVerification = myVerificationRequests.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MechImage(
                            source = profile.photoData,
                            contentDescription = profile.fullName,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape),
                            fallbackIcon = Icons.Filled.Person
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = profile.fullName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = profile.shopName,
                                style = MaterialTheme.typography.titleSmall,
                                color = SafetyOrange
                            )
                            Text(
                                text = "${profile.city}, ${profile.district}, ${profile.state} (${profile.pincode})",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VerifiedBadgeChip(verified = profile.verifiedBadge)
                                if (profile.experienceYears != null) {
                                    Text(
                                        text = "• ${profile.experienceYears} yrs exp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProfileStatPill("Listed", myListings.size.toString())
                        ProfileStatPill("Confirmed Deals", profile.completedDealsCount.toString())
                        ProfileStatPill(
                            "Seller ★",
                            if (profile.sellerRatingCount > 0) String.format(Locale.US, "%.1f", profile.sellerAverageRating) else "—"
                        )
                        ProfileStatPill(
                            "Buyer ★",
                            if (profile.buyerRatingCount > 0) String.format(Locale.US, "%.1f", profile.buyerAverageRating) else "—"
                        )
                    }

                    val joinedDate = profile.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Recently"
                    Text(
                        text = "Member since $joinedDate • Private Mobile: ${privateAccount?.mobileNumber ?: "Protected"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }

        // Admin Dashboard Entry (Strictly visible & accessible to verified Admins)
        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdminDashboard,
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_admin_dashboard_button")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Open Admin Moderation Dashboard", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Seller Verification Workflow
        if (!profile.verifiedBadge) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VerifiedGreen)
                            Text("Mechanic Verification", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = when (latestVerification?.status) {
                                "PENDING" -> "Your verification request (${latestVerification.businessRegNumber}) is pending admin review. Verification details remain private."
                                "REJECTED" -> "Previous request rejected: ${latestVerification.adminNote ?: "Please resubmit valid shop proof."}"
                                else -> "Submit your repair shop GST / Udyam / shop registration details for admin verification. Documents are never displayed publicly."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (latestVerification?.status != "PENDING") {
                            OutlinedButton(
                                onClick = { showVerifyDialog = true },
                                modifier = Modifier.testTag("apply_verification_button")
                            ) {
                                Text("Apply for Verified Mechanic Badge")
                            }
                        }
                    }
                }
            }
        }

        // Language Switcher (13 Indian Languages)
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Translate, contentDescription = null, tint = SafetyOrange)
                        Text("App Language (13 Indian Languages)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SupportedIndianLanguages) { lang ->
                            val selected = lang.code == selectedLanguage
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) NavyDeep else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .testTag("account_lang_${lang.code}")
                                    .clickable { onSelectLanguage(lang.code) }
                            ) {
                                Text(
                                    text = "${lang.nativeName} (${lang.englishName})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // My Listings Section
        item {
            Text(
                text = "My Part Listings (${myListings.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (myListings.isEmpty()) {
            item {
                Text(
                    text = "You have not posted any spare parts yet. Use the Sell Part tab to list displays, boards, or tools.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(myListings, key = { it.id }) { listing ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(listing.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(
                                text = listing.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (listing.status == "ACTIVE") VerifiedGreen else SafetyOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${listing.brand} ${listing.phoneModel} • ${formatInr(listing.priceInr)} • Qty ${listing.quantity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (listing.status == "ACTIVE") {
                                OutlinedButton(onClick = { onMarkListingSold(listing.id) }) {
                                    Text("Mark Sold")
                                }
                            }
                            TextButton(onClick = { onDeleteListing(listing.id) }) {
                                Text("Delete", color = DangerRed)
                            }
                        }
                    }
                }
            }
        }

        // Notification & Privacy Preferences
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Notification & Privacy Preferences", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PrefToggleRow("Allow direct contact after chat consent", shareContact) { shareContact = it }
                    PrefToggleRow("New matching parts alerts", notifyMatching) { notifyMatching = it }
                    PrefToggleRow("Replies to my Need-a-Part requests", notifyReplies) { notifyReplies = it }
                    PrefToggleRow("New buyer/seller messages", notifyMessages) { notifyMessages = it }
                    PrefToggleRow("Listing moderation updates", notifyModeration) { notifyModeration = it }
                    PrefToggleRow("Account verification alerts", notifyVerification) { notifyVerification = it }
                    Button(
                        onClick = {
                            onUpdatePrefs(
                                shareContact, notifyMatching, notifyReplies,
                                notifyMessages, notifyModeration, notifyVerification, notifySecurity
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Preferences", color = Color.White)
                    }
                }
            }
        }

        item { NoOnlinePaymentPolicyBanner() }

        // Account Security Actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, DangerRed)
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete Account", color = DangerRed)
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("account_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Logout", color = Color.White)
                }
            }
        }
    }

    if (showVerifyDialog) {
        AlertDialog(
            onDismissRequest = { showVerifyDialog = false },
            title = { Text("Apply for Verified Mechanic") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Only MECHBAZAAR administrators can grant verification. Sensitive registration details are never displayed publicly.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = businessReg,
                        onValueChange = { businessReg = it },
                        label = { Text("GST / Udyam / Shop License Number *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = proofNote,
                        onValueChange = { proofNote = it },
                        label = { Text("Shop landmarks, years active, specialization *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                    onClick = {
                        onSubmitVerification(businessReg, proofNote)
                        showVerifyDialog = false
                    }
                ) { Text("Submit", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showVerifyDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Request Account Deletion?") },
            text = {
                Text("This submits an account deletion request and marks your mechanic profile for removal. Active listings should be deleted first.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    onClick = {
                        onRequestDeletion()
                        showDeleteConfirm = false
                    }
                ) { Text("Confirm Deletion Request", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
    }
}

@Composable
private fun PrefToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicMechanicProfileScreen(
    mechanic: MechanicProfile,
    reviews: List<MechanicReview>,
    onBack: () -> Unit,
    onStartChat: () -> Unit
) {
    BackHandler(onBack = onBack)
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(mechanic.shopName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep, titleContentColor = Color.White)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyDeep)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MechImage(
                                source = mechanic.photoData,
                                contentDescription = mechanic.fullName,
                                modifier = Modifier.size(60.dp).clip(CircleShape),
                                fallbackIcon = Icons.Filled.Person
                            )
                            Column {
                                Text(mechanic.fullName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(mechanic.shopName, style = MaterialTheme.typography.titleSmall, color = SafetyOrange)
                                Text(
                                    "${mechanic.city}, ${mechanic.district}, ${mechanic.state}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        VerifiedBadgeChip(verified = mechanic.verifiedBadge)
                        Text(
                            text = "Listed: ${mechanic.listedCount} • Confirmed Deals: ${mechanic.completedDealsCount} • Joined: ${mechanic.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Recently"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Button(
                            onClick = onStartChat,
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Message Mechanic", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item {
                Text("Confirmed Transaction Reviews (${reviews.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (reviews.isEmpty()) {
                item {
                    Text(
                        "No confirmed transaction reviews yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(reviews, key = { it.id }) { rev ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(rev.reviewerName, style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = SafetyOrange, modifier = Modifier.size(16.dp))
                                    Text("${rev.rating}/5", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<MechNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep, titleContentColor = Color.White)
            )
        }
    ) { innerPadding ->
        if (notifications.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Filled.Notifications,
                title = "No notifications yet",
                subtitle = "Matching spare parts, chat messages, verification decisions, and security notices appear here.",
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (notif.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!notif.read) onMarkRead(notif.id) }
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(notif.type, style = MaterialTheme.typography.labelSmall, color = SafetyOrange)
                            }
                            Text(notif.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    users: List<MechanicProfile>,
    listings: List<Listing>,
    reports: List<AbuseReport>,
    verificationRequests: List<VerificationRequest>,
    auditLogs: List<AdminAuditLog>,
    onBack: () -> Unit,
    onDecideVerification: (VerificationRequest, Boolean, String) -> Unit,
    onToggleSuspension: (MechanicProfile, Boolean) -> Unit,
    onModerateListing: (Listing, String, String) -> Unit,
    onResolveReport: (AbuseReport, String) -> Unit,
    onAddCategory: (name: String, subsCsv: String, iconKey: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategorySubs by remember { mutableStateOf("") }

    val activeUsersCount = users.count { it.accountStatus == "ACTIVE" }
    val verifiedUsersCount = users.count { it.role == "VERIFIED" }
    val suspendedUsersCount = users.count { it.accountStatus == "SUSPENDED" }
    val openReportsCount = reports.count { it.status == "OPEN" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Security & Moderation") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep, titleContentColor = Color.White)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Analytics summary bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { AdminMetricCard("Total Users", users.size.toString()) }
                item { AdminMetricCard("Active", activeUsersCount.toString()) }
                item { AdminMetricCard("Verified", verifiedUsersCount.toString()) }
                item { AdminMetricCard("Listings", listings.size.toString()) }
                item { AdminMetricCard("Open Reports", openReportsCount.toString()) }
                item { AdminMetricCard("Suspended", suspendedUsersCount.toString()) }
            }

            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                listOf("Verifications", "Reports", "Listings", "Mechanics", "Categories", "Audit Logs")
                    .forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title) }
                        )
                    }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> { // Verification Requests
                        if (verificationRequests.isEmpty()) {
                            item { Text("No verification requests submitted yet.") }
                        } else {
                            items(verificationRequests, key = { it.id }) { req ->
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${req.shopName} (${req.fullName})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${req.city}, ${req.district}, ${req.state} • Reg: ${req.businessRegNumber}", style = MaterialTheme.typography.bodySmall)
                                        Text(req.shopProofNote, style = MaterialTheme.typography.bodySmall)
                                        Text("Status: ${req.status}", style = MaterialTheme.typography.labelMedium, color = SafetyOrange)
                                        if (req.status == "PENDING") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onDecideVerification(req, true, "Verified by admin") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedGreen)
                                                ) { Text("Approve", color = Color.White) }
                                                OutlinedButton(
                                                    onClick = { onDecideVerification(req, false, "Insufficient shop proof") }
                                                ) { Text("Reject", color = DangerRed) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> { // Abuse Reports
                        if (reports.isEmpty()) {
                            item { Text("No abuse reports.") }
                        } else {
                            items(reports, key = { it.id }) { rep ->
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${rep.targetType}: ${rep.reason}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodySmall)
                                        Text("Target ID: ${rep.targetId} • Status: ${rep.status}", style = MaterialTheme.typography.labelSmall)
                                        if (rep.status == "OPEN") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = { onResolveReport(rep, "REVIEWED") }) { Text("Mark Reviewed") }
                                                OutlinedButton(onClick = { onResolveReport(rep, "DISMISSED") }) { Text("Dismiss") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> { // Product Moderation
                        items(listings, key = { it.id }) { l ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${l.title} (${formatInr(l.priceInr)})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${l.sellerShopName} • ${l.city} • Status: ${l.status}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (l.status != "REMOVED") {
                                            OutlinedButton(onClick = { onModerateListing(l, "REMOVED", "Policy violation / non-repair item") }) {
                                                Text("Remove", color = DangerRed)
                                            }
                                        }
                                        if (l.status != "ACTIVE") {
                                            Button(onClick = { onModerateListing(l, "ACTIVE", "Approved by moderation") }) {
                                                Text("Approve")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    3 -> { // Mechanics User Management
                        items(users, key = { it.userId }) { user ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${user.fullName} — ${user.shopName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${user.city}, ${user.state} • Role: ${user.role} • Status: ${user.accountStatus}", style = MaterialTheme.typography.bodySmall)
                                    val suspended = user.accountStatus == "SUSPENDED"
                                    OutlinedButton(onClick = { onToggleSuspension(user, !suspended) }) {
                                        Text(if (suspended) "Reinstate Account" else "Suspend Account", color = if (suspended) VerifiedGreen else DangerRed)
                                    }
                                }
                            }
                        }
                    }
                    4 -> { // Extensible Category Management
                        item {
                            Card(shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Add New Mechanic Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "New categories appear across Home, Explore, and Sell Part immediately without app rebuilds.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    OutlinedTextField(
                                        value = newCategoryName,
                                        onValueChange = { newCategoryName = it },
                                        label = { Text("Category Name (e.g. Micro-Soldering ICs & Stencils)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newCategorySubs,
                                        onValueChange = { newCategorySubs = it },
                                        label = { Text("Subcategories (comma-separated)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                                        onClick = {
                                            if (newCategoryName.trim().length >= 2) {
                                                onAddCategory(newCategoryName, newCategorySubs, "parts")
                                                newCategoryName = ""
                                                newCategorySubs = ""
                                            }
                                        }
                                    ) {
                                        Text("Publish Category", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                    5 -> { // Immutable Audit Logs
                        if (auditLogs.isEmpty()) {
                            item { Text("No administrative audit logs recorded yet.") }
                        } else {
                            items(auditLogs, key = { it.id }) { log ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(log.action, style = MaterialTheme.typography.labelMedium, color = SafetyOrange, fontWeight = FontWeight.Bold)
                                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                        Text("Target: ${log.targetType}/${log.targetId}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NavyPrimary,
        modifier = Modifier.width(108.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = SafetyOrange, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}
