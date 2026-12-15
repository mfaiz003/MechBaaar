package com.example.ui.listing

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.core.LocalMechStrings
import com.example.data.model.CategoryTaxonomy
import com.example.ui.components.MechImage
import com.example.ui.components.NoOnlinePaymentPolicyBanner
import com.example.ui.components.SafetyReminderCard
import com.example.ui.components.VerifiedBadgeChip
import com.example.ui.components.formatInr
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SafetyOrangeContainer
import com.example.ui.theme.VerifiedGreen
import com.example.ui.viewmodel.ListingWithDistance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    item: ListingWithDistance,
    currentUserId: String,
    onBack: () -> Unit,
    onChatWithSeller: () -> Unit,
    onViewSellerProfile: (String) -> Unit,
    onMarkAsSold: (String) -> Unit,
    onDeleteListing: (String) -> Unit,
    onReportListing: (reason: String, details: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val listing = item.listing
    val isOwner = listing.sellerId == currentUserId
    val strings = LocalMechStrings.current

    var showContactSafetyDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedReportReason by remember { mutableStateOf(CategoryTaxonomy.reportReasons.first()) }
    var reportDetails by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(listing.brand + " " + listing.phoneModel, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    if (!isOwner) {
                        IconButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.testTag("detail_report_button")
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = strings.reportListing, tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyDeep,
                    titleContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo Gallery
            if (listing.photoUrls.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(listing.photoUrls) { img ->
                        MechImage(
                            source = img,
                            contentDescription = listing.title,
                            modifier = Modifier
                                .width(280.dp)
                                .height(210.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                }
            } else {
                MechImage(
                    source = null,
                    contentDescription = listing.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            // Title & Price Header
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (listing.status == "SOLD") MaterialTheme.colorScheme.errorContainer else SafetyOrangeContainer
                    ) {
                        Text(
                            text = if (listing.status == "SOLD") "SOLD" else listing.subcategory,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (listing.status == "SOLD") MaterialTheme.colorScheme.onErrorContainer else Color(0xFF9A3412),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SafetyOrange, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${listing.city}, ${listing.district} (${item.approxDistanceLabel})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formatInr(listing.priceInr),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (listing.negotiable) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SafetyOrangeContainer
                        ) {
                            Text(
                                text = "Negotiable",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF9A3412),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Separate Seller Claims from Verified Platform Information
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.sellerClaimsNotice,
                        style = MaterialTheme.typography.labelMedium,
                        color = SafetyOrange,
                        fontWeight = FontWeight.Bold
                    )
                    SpecRow("Brand & Model", "${listing.brand} • ${listing.phoneModel}")
                    SpecRow("Quality Claim", CategoryTaxonomy.qualityLabel(listing.qualityGrade))
                    SpecRow("Condition", CategoryTaxonomy.conditionLabel(listing.partCondition))
                    SpecRow("Working Status", CategoryTaxonomy.workingStatusLabel(listing.workingStatus))
                    SpecRow("Available Quantity", "${listing.quantity} unit(s)")
                    SpecRow("Delivery / Pickup", CategoryTaxonomy.deliveryLabel(listing.deliveryMode))

                    if (listing.testingDetails.isNotBlank()) {
                        HorizontalDivider()
                        Text("Seller Testing Notes", style = MaterialTheme.typography.labelLarge)
                        Text(listing.testingDetails, style = MaterialTheme.typography.bodyMedium)
                    }

                    if (listing.checklist.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Seller Condition Checklist", style = MaterialTheme.typography.labelLarge)
                        listing.checklist.forEach { check ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                                Text(check, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    if (!listing.videoNote.isNullOrBlank()) {
                        HorizontalDivider()
                        Text("Video Note: ${listing.videoNote}", style = MaterialTheme.typography.bodySmall)
                    }

                    if (listing.description.isNotBlank()) {
                        HorizontalDivider()
                        Text("Description", style = MaterialTheme.typography.labelLarge)
                        Text(listing.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Seller Trust Card (NO public phone number or exact GPS)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onViewSellerProfile(listing.sellerId) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyDeep,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Store, contentDescription = null, tint = SafetyOrange)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(listing.sellerShopName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${listing.sellerName} • ${listing.city}, ${listing.state}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            VerifiedBadgeChip(verified = listing.sellerVerified)
                        }
                    }
                    Text("View Shop", style = MaterialTheme.typography.labelLarge, color = SafetyOrange)
                }
            }

            // Required Action Buttons
            if (isOwner) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (listing.status == "ACTIVE") {
                        Button(
                            onClick = { onMarkAsSold(listing.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mark_as_sold_button")
                        ) {
                            Text(strings.markAsSold, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { onDeleteListing(listing.id) },
                        modifier = Modifier
                            .weight(0.8f)
                            .height(48.dp)
                            .testTag("delete_listing_button")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete")
                    }
                }
            } else if (listing.status == "ACTIVE") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onChatWithSeller,
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("chat_with_seller_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.chatWithSeller, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showContactSafetyDialog = true },
                        border = BorderStroke(1.5.dp, NavyDeep),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(50.dp)
                            .testTag("contact_seller_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.contactSeller, color = NavyDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            SafetyReminderCard()
            NoOnlinePaymentPolicyBanner()
            Spacer(Modifier.height(16.dp))
        }
    }

    // Contact Seller Safety & Privacy Dialog (No public phone leaks, No online payments)
    if (showContactSafetyDialog) {
        AlertDialog(
            onDismissRequest = { showContactSafetyDialog = false },
            title = { Text("Contact ${listing.sellerShopName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "To protect mechanic privacy, phone numbers are not publicly displayed on listings. Use MECHBAZAAR secure chat to negotiate price, request live testing clips, and arrange an in-person shop pickup or independent courier.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    SafetyReminderCard()
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                    onClick = {
                        showContactSafetyDialog = false
                        onChatWithSeller()
                    }
                ) {
                    Text("Start Secure Chat", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showContactSafetyDialog = false }) { Text("Close") }
            }
        )
    }

    // Report Incorrect Product Description Dialog
    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Listing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryTaxonomy.reportReasons.forEach { reason ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedReportReason = reason }
                        ) {
                            RadioButton(
                                selected = selectedReportReason == reason,
                                onClick = { selectedReportReason = reason }
                            )
                            Text(reason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it },
                        label = { Text("Details (Optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onReportListing(selectedReportReason, reportDetails)
                        showReportDialog = false
                        reportDetails = ""
                    }
                ) {
                    Text("Submit Report", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
