package com.example.ui.explore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.LocalMechStrings
import com.example.core.SearchLocation
import com.example.data.model.CategoryDoc
import com.example.data.model.CategoryTaxonomy
import com.example.data.model.PartRequest
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ListingCard
import com.example.ui.components.RadiusSelectorRow
import com.example.ui.components.formatInr
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.VerifiedGreen
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.ListingWithDistance
import com.example.ui.viewmodel.PartRequestWithDistance
import com.example.ui.viewmodel.SortOption

@Composable
fun ExploreScreen(
    currentUserId: String,
    initialTab: Int,
    filterState: ExploreFilterState,
    filteredListings: List<ListingWithDistance>,
    nearbyPartRequests: List<PartRequestWithDistance>,
    categories: List<CategoryDoc>,
    searchLocation: SearchLocation,
    radiusKm: Int,
    onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectRadius: (Int) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onOpenListing: (ListingWithDistance) -> Unit,
    onOpenPostPartRequest: () -> Unit,
    onReplyToPartRequest: (PartRequest) -> Unit,
    onClosePartRequest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalMechStrings.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var minPriceInput by remember(filterState.minPriceInr) { mutableStateOf(filterState.minPriceInr?.toString().orEmpty()) }
    var maxPriceInput by remember(filterState.maxPriceInr) { mutableStateOf(filterState.maxPriceInr?.toString().orEmpty()) }

    val quickExamples = listOf(
        "Samsung A52 Original Display",
        "Redmi Note 10 Pro Motherboard",
        "iPhone 11 Back Camera",
        "Vivo Y20 Charging Board"
    )

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Parts (${filteredListings.size})") },
                modifier = Modifier.testTag("explore_tab_parts")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("${strings.needAPart} (${nearbyPartRequests.size})") },
                modifier = Modifier.testTag("explore_tab_requests")
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = filterState.query,
                            onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                            placeholder = { Text("Brand, model, part (e.g. Samsung A52 Display)") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                Row {
                                    if (filterState.query.isNotBlank()) {
                                        IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                    IconButton(
                                        onClick = { showAdvancedFilters = !showAdvancedFilters },
                                        modifier = Modifier.testTag("explore_filter_toggle")
                                    ) {
                                        Icon(
                                            Icons.Filled.FilterList,
                                            contentDescription = "Filters",
                                            tint = if (showAdvancedFilters) SafetyOrange else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explore_search_input")
                        )

                        // Quick search chips
                        if (filterState.query.isBlank()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickExamples) { example ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable {
                                            onUpdateFilter { it.copy(query = example) }
                                        }
                                    ) {
                                        Text(
                                            text = example,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Location chip + sort row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable(onClick = onOpenLocationPicker)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SafetyOrange, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${searchLocation.city} (${if (radiusKm >= 9999) strings.allIndia else "$radiusKm KM"})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            TextButton(onClick = onClearFilters) { Text("Reset Filters") }
                        }

                        // Sort chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SortOption.entries) { sort ->
                                FilterChip(
                                    selected = filterState.sortOption == sort,
                                    onClick = { onUpdateFilter { it.copy(sortOption = sort) } },
                                    label = { Text(sort.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyDeep,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        // Collapsible Advanced Filters
                        AnimatedVisibility(visible = showAdvancedFilters) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Search Radius", style = MaterialTheme.typography.labelLarge)
                                    RadiusSelectorRow(selectedRadiusKm = radiusKm, onSelectRadius = onSelectRadius)

                                    Text("Category", style = MaterialTheme.typography.labelLarge)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            FilterChip(
                                                selected = filterState.categoryId.isBlank(),
                                                onClick = { onUpdateFilter { it.copy(categoryId = "", subcategory = "") } },
                                                label = { Text("All") }
                                            )
                                        }
                                        items(categories) { cat ->
                                            FilterChip(
                                                selected = filterState.categoryId == cat.code,
                                                onClick = { onUpdateFilter { it.copy(categoryId = cat.code, subcategory = "") } },
                                                label = { Text(cat.name) }
                                            )
                                        }
                                    }

                                    Text("Quality Classification", style = MaterialTheme.typography.labelLarge)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            FilterChip(
                                                selected = filterState.qualityGrade.isBlank(),
                                                onClick = { onUpdateFilter { it.copy(qualityGrade = "") } },
                                                label = { Text("Any") }
                                            )
                                        }
                                        items(CategoryTaxonomy.qualityGrades) { (code, label) ->
                                            FilterChip(
                                                selected = filterState.qualityGrade == code,
                                                onClick = { onUpdateFilter { it.copy(qualityGrade = code) } },
                                                label = { Text(label) }
                                            )
                                        }
                                    }

                                    Text("Condition", style = MaterialTheme.typography.labelLarge)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            FilterChip(
                                                selected = filterState.partCondition.isBlank(),
                                                onClick = { onUpdateFilter { it.copy(partCondition = "") } },
                                                label = { Text("Any") }
                                            )
                                        }
                                        items(CategoryTaxonomy.partConditions) { (code, label) ->
                                            FilterChip(
                                                selected = filterState.partCondition == code,
                                                onClick = { onUpdateFilter { it.copy(partCondition = code) } },
                                                label = { Text(label) }
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = minPriceInput,
                                            onValueChange = { v ->
                                                minPriceInput = v.filter { it.isDigit() }
                                                onUpdateFilter { it.copy(minPriceInr = minPriceInput.toLongOrNull()) }
                                            },
                                            label = { Text("Min ₹") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = maxPriceInput,
                                            onValueChange = { v ->
                                                maxPriceInput = v.filter { it.isDigit() }
                                                onUpdateFilter { it.copy(maxPriceInr = maxPriceInput.toLongOrNull()) }
                                            },
                                            label = { Text("Max ₹") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            onUpdateFilter { it.copy(verifiedSellersOnly = !it.verifiedSellersOnly) }
                                        }
                                    ) {
                                        Checkbox(
                                            checked = filterState.verifiedSellersOnly,
                                            onCheckedChange = { checked ->
                                                onUpdateFilter { it.copy(verifiedSellersOnly = checked) }
                                            }
                                        )
                                        Icon(Icons.Filled.Verified, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Verified Mechanics Only", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredListings.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Filled.Search,
                            title = strings.emptyListingsTitle,
                            subtitle = strings.emptyListingsHint,
                            action = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onSelectRadius(9999) }) {
                                        Text(strings.allIndia)
                                    }
                                    Button(
                                        onClick = onOpenPostPartRequest,
                                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                                    ) {
                                        Text(strings.postPartRequest, color = Color.White)
                                    }
                                }
                            }
                        )
                    }
                } else {
                    val visible = filteredListings.take(filterState.visibleLimit)
                    items(visible, key = { it.listing.id }) { item ->
                        ListingCard(
                            item = item,
                            onClick = { onOpenListing(item) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    if (filteredListings.size > visible.size) {
                        item {
                            OutlinedButton(
                                onClick = onLoadMore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text("Load More (${filteredListings.size - visible.size} remaining)")
                            }
                        }
                    }
                }
            }
        } else {
            // Need a Part Requests Feed
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(
                        onClick = onOpenPostPartRequest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("explore_post_part_request_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.postPartRequest, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (nearbyPartRequests.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Filled.Campaign,
                            title = "No open part requests in this radius",
                            subtitle = "Post a Need a Part request when you urgently require a display, IC, motherboard, or tool."
                        )
                    }
                } else {
                    items(nearbyPartRequests, key = { it.request.id }) { reqItem ->
                        val req = reqItem.request
                        val isMine = req.requesterId == currentUserId
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${req.brand} ${req.phoneModel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = reqItem.approxDistanceLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Required: ${req.requiredPart}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SafetyOrange
                                )
                                Text(
                                    text = "Preferred Quality: ${req.preferredQuality} • Max Budget: ${formatInr(req.maxBudgetInr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (req.description.isNotBlank()) {
                                    Text(
                                        text = req.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${req.requesterShopName} (${req.requesterName}) • ${req.city}, ${req.district}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                if (isMine) {
                                    OutlinedButton(
                                        onClick = { onClosePartRequest(req.id) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Mark Request Fulfilled")
                                    }
                                } else {
                                    Button(
                                        onClick = { onReplyToPartRequest(req) },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("I Have This Part — Chat Mechanic", color = Color.White)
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
fun CreatePartRequestDialog(
    defaultCity: String,
    defaultDistrict: String,
    defaultState: String,
    defaultPincode: String,
    categories: List<CategoryDoc>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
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
    ) -> Unit
) {
    var brand by remember { mutableStateOf("Samsung") }
    var phoneModel by remember { mutableStateOf("") }
    var requiredPart by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(categories.firstOrNull()?.code ?: "mobile_displays") }
    var preferredQuality by remember { mutableStateOf("ORIGINAL") }
    var maxBudgetText by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(defaultCity) }
    var district by remember { mutableStateOf(defaultDistrict) }
    var state by remember { mutableStateOf(defaultState) }
    var pincode by remember { mutableStateOf(defaultPincode) }
    var radiusKm by remember { mutableIntStateOf(25) }
    var description by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Need a Part Request", style = MaterialTheme.typography.titleLarge) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Phone Brand *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("req_brand_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = phoneModel,
                        onValueChange = { phoneModel = it },
                        label = { Text("Exact Phone Model * (e.g. A52 5G)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("req_model_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = requiredPart,
                        onValueChange = { requiredPart = it },
                        label = { Text("Required Part * (e.g. Original OLED Combo)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("req_part_input")
                    )
                }
                item {
                    Text("Preferred Quality", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("ORIGINAL", "REFURBISHED", "COMPATIBLE", "COPY", "ANY")) { q ->
                            FilterChip(
                                selected = preferredQuality == q,
                                onClick = { preferredQuality = q },
                                label = { Text(q) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = maxBudgetText,
                        onValueChange = { maxBudgetText = it.filter { ch -> ch.isDigit() }.take(7) },
                        label = { Text("Maximum Budget (₹ INR) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("req_budget_input")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pincode,
                            onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("PIN *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }
                item {
                    Text("Search Radius", style = MaterialTheme.typography.labelMedium)
                    RadiusSelectorRow(selectedRadiusKm = radiusKm, onSelectRadius = { radiusKm = it })
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Additional Requirement Notes") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    item {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                onClick = {
                    val budget = maxBudgetText.toLongOrNull() ?: 0L
                    when {
                        brand.trim().length < 2 -> errorMsg = "Enter phone brand."
                        phoneModel.trim().isBlank() -> errorMsg = "Enter phone model."
                        requiredPart.trim().length < 2 -> errorMsg = "Enter required part."
                        budget <= 0L -> errorMsg = "Enter maximum budget."
                        pincode.length != 6 -> errorMsg = "Enter valid 6-digit PIN."
                        else -> {
                            errorMsg = null
                            onSubmit(
                                brand, phoneModel, requiredPart, categoryId, preferredQuality,
                                budget, city, district, state, pincode, radiusKm, description
                            )
                        }
                    }
                }
            ) {
                Text("Post Request", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
