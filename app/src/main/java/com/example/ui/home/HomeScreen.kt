package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalMechStrings
import com.example.core.SearchLocation
import com.example.data.model.CategoryDoc
import com.example.data.model.Listing
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ListingCard
import com.example.ui.components.NoOnlinePaymentPolicyBanner
import com.example.ui.components.RadiusSelectorRow
import com.example.ui.components.categoryIconFor
import com.example.ui.components.formatInr
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SafetyOrangeContainer
import com.example.ui.viewmodel.ListingWithDistance
import com.example.ui.viewmodel.PartRequestWithDistance
import com.example.ui.viewmodel.UiState

@Composable
fun HomeScreen(
    listingsUiState: UiState<List<Listing>>,
    nearbyListings: List<ListingWithDistance>,
    categories: List<CategoryDoc>,
    nearbyPartRequests: List<PartRequestWithDistance>,
    searchLocation: SearchLocation,
    radiusKm: Int,
    unreadNotificationCount: Int,
    onOpenLocationPicker: () -> Unit,
    onRefreshLocation: () -> Unit,
    onSelectRadius: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenListing: (ListingWithDistance) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenNeedAPartTab: () -> Unit,
    onOpenCreateListing: () -> Unit,
    onOpenPostPartRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalMechStrings.current

    val recentParts = nearbyListings.sortedByDescending { it.listing.createdAt?.seconds ?: 0L }.take(10)
    val originalDisplays = nearbyListings.filter {
        it.listing.categoryId == "mobile_displays" && it.listing.qualityGrade == "ORIGINAL"
    }.take(10)
    val motherboards = nearbyListings.filter { it.listing.categoryId == "motherboards" }.take(10)
    val deadPhones = nearbyListings.filter { it.listing.categoryId == "dead_used_phones" }.take(10)
    val repairTools = nearbyListings.filter { it.listing.categoryId == "repair_tools" }.take(10)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Industrial Navy Header with MECHBAZAAR Logo, Location Selector & Search Bar
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(NavyDeep, NavyPrimary))
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_mechbazaar_logo_1797314224246),
                            contentDescription = "MECHBAZAAR Logo",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column {
                            Text(
                                text = strings.brandName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = SafetyOrange,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenLanguagePicker,
                            modifier = Modifier.testTag("home_language_button")
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = "Select Language", tint = Color.White)
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge(containerColor = SafetyOrange) {
                                            Text(
                                                text = unreadNotificationCount.coerceAtMost(99).toString(),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = Color.White)
                            }
                        }
                    }
                }

                // Location selector bar
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_location_selector")
                        .clickable(onClick = onOpenLocationPicker)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = SafetyOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = searchLocation.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "PIN ${searchLocation.pincode} • ${if (radiusKm >= 9999) strings.allIndia else "Within $radiusKm KM"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefreshLocation,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = strings.refreshLocation,
                                tint = SafetyOrange
                            )
                        }
                    }
                }

                // Search Bar entry
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("home_search_bar")
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = NavyPrimary)
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Quick Radius Selector (5, 10, 15, 20, 25 KM, All India)
        item {
            RadiusSelectorRow(
                selectedRadiusKm = radiusKm,
                onSelectRadius = onSelectRadius
            )
        }

        // 3. Popular Repair Categories
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.popularCategories, onSeeAll = onOpenSearch)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(categories, key = { it.code }) { category ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .width(126.dp)
                                .testTag("category_card_${category.code}")
                                .clickable { onSelectCategory(category.code) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = NavyDeep,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = categoryIconFor(category.iconKey),
                                            contentDescription = category.name,
                                            tint = SafetyOrange,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${category.subcategories.size} types",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Need a Part Banner + Live Requests
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SafetyOrangeContainer),
                    border = BorderStroke(1.dp, SafetyOrange.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SafetyOrange,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = Color.White)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.needAPart,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )
                                Text(
                                    text = "Can't find an exact display or IC? Broadcast your part requirement to nearby mechanics.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NavyPrimary
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenPostPartRequest,
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_post_part_request_button")
                            ) {
                                Text(strings.postPartRequest, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = onOpenNeedAPartTab,
                                border = BorderStroke(1.dp, NavyDeep),
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Text("View (${nearbyPartRequests.size})", color = NavyDeep)
                            }
                        }
                    }
                }
            }
        }

        // 5. Loading / Error / Empty or Nearby Marketplace Sections
        when (listingsUiState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = SafetyOrange)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Inventory2,
                        title = "Unable to sync listings",
                        subtitle = listingsUiState.message
                    )
                }
            }
            is UiState.Success -> {
                if (nearbyListings.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Filled.Inventory2,
                            title = strings.emptyListingsTitle,
                            subtitle = strings.emptyListingsHint,
                            action = {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(onClick = { onSelectRadius(9999) }) {
                                        Text(strings.allIndia)
                                    }
                                    Button(
                                        onClick = onOpenCreateListing,
                                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                                    ) {
                                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, tint = Color.White)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.navAdd, color = Color.White)
                                    }
                                }
                            }
                        )
                    }
                } else {
                    item {
                        HorizontalListingSection(
                            title = "${strings.nearbyProducts} (${nearbyListings.size})",
                            items = nearbyListings.take(12),
                            onSeeAll = onOpenSearch,
                            onItemClick = onOpenListing
                        )
                    }
                    if (recentParts.isNotEmpty()) {
                        item {
                            HorizontalListingSection(
                                title = strings.recentlyUploaded,
                                items = recentParts,
                                onSeeAll = onOpenSearch,
                                onItemClick = onOpenListing
                            )
                        }
                    }
                    if (originalDisplays.isNotEmpty()) {
                        item {
                            HorizontalListingSection(
                                title = strings.originalDisplays,
                                items = originalDisplays,
                                onSeeAll = { onSelectCategory("mobile_displays") },
                                onItemClick = onOpenListing
                            )
                        }
                    }
                    if (motherboards.isNotEmpty()) {
                        item {
                            HorizontalListingSection(
                                title = strings.motherboards,
                                items = motherboards,
                                onSeeAll = { onSelectCategory("motherboards") },
                                onItemClick = onOpenListing
                            )
                        }
                    }
                    if (deadPhones.isNotEmpty()) {
                        item {
                            HorizontalListingSection(
                                title = strings.deadPhones,
                                items = deadPhones,
                                onSeeAll = { onSelectCategory("dead_used_phones") },
                                onItemClick = onOpenListing
                            )
                        }
                    }
                    if (repairTools.isNotEmpty()) {
                        item {
                            HorizontalListingSection(
                                title = strings.repairingTools,
                                items = repairTools,
                                onSeeAll = { onSelectCategory("repair_tools") },
                                onItemClick = onOpenListing
                            )
                        }
                    }
                }
            }
        }

        // 6. Live Open Part Requests preview
        if (nearbyPartRequests.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Mechanics Looking for Parts", onSeeAll = onOpenNeedAPartTab)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(nearbyPartRequests.take(8), key = { it.request.id }) { reqItem ->
                            val req = reqItem.request
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .width(240.dp)
                                    .clickable(onClick = onOpenNeedAPartTab)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${req.brand} ${req.phoneModel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Need: ${req.requiredPart}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SafetyOrange,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Budget ≤ ${formatInr(req.maxBudgetInr)} • ${req.preferredQuality}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${req.city} (${reqItem.approxDistanceLabel}) • ${req.requesterShopName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. No-Online-Payment Policy Transparency Footer
        item {
            NoOnlinePaymentPolicyBanner(
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    onSeeAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        TextButton(onClick = onSeeAll) {
            Text("See all")
            Spacer(Modifier.width(2.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun HorizontalListingSection(
    title: String,
    items: List<ListingWithDistance>,
    onSeeAll: () -> Unit,
    onItemClick: (ListingWithDistance) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = title, onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.listing.id }) { item ->
                ListingCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    compactWidth = 196.dp
                )
            }
        }
    }
}
