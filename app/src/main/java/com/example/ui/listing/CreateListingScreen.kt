package com.example.ui.listing

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.ImageUploadValidator
import com.example.core.LocalMechStrings
import com.example.data.model.CategoryDoc
import com.example.data.model.CategoryTaxonomy
import com.example.data.model.MechanicProfile
import com.example.ui.components.MechImage
import com.example.ui.components.NoOnlinePaymentPolicyBanner
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SafetyOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CreateListingScreen(
    sellerProfile: MechanicProfile?,
    categories: List<CategoryDoc>,
    isSubmitting: Boolean,
    onSubmitListing: (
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
        pincode: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalMechStrings.current

    var title by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("Samsung") }
    var phoneModel by remember { mutableStateOf("") }
    var selectedCategoryCode by remember { mutableStateOf(categories.firstOrNull()?.code ?: "mobile_displays") }
    val activeCategory = categories.firstOrNull { it.code == selectedCategoryCode } ?: categories.firstOrNull()
    var selectedSubcategory by remember(selectedCategoryCode) {
        mutableStateOf(activeCategory?.subcategories?.firstOrNull() ?: "Original Display")
    }
    var partCondition by remember { mutableStateOf("USED") }
    var qualityGrade by remember { mutableStateOf("ORIGINAL") }
    var workingStatus by remember { mutableStateOf("TESTED_BY_SELLER") }
    var testingDetails by remember { mutableStateOf("") }
    val selectedChecklist = remember { mutableStateListOf<String>() }
    var priceText by remember { mutableStateOf("") }
    var negotiable by remember { mutableStateOf(true) }
    var quantityText by remember { mutableStateOf("1") }
    var deliveryMode by remember { mutableStateOf("BOTH") }
    var description by remember { mutableStateOf("") }
    var videoNote by remember { mutableStateOf("") }
    var city by remember(sellerProfile) { mutableStateOf(sellerProfile?.city ?: "New Delhi") }
    var district by remember(sellerProfile) { mutableStateOf(sellerProfile?.district ?: "Central Delhi") }
    var state by remember(sellerProfile) { mutableStateOf(sellerProfile?.state ?: "Delhi") }
    var pincode by remember(sellerProfile) { mutableStateOf(sellerProfile?.pincode ?: "110005") }

    val photos = remember { mutableStateListOf<String>() }
    var mediaError by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                mediaError = null
                for (uri in uris) {
                    if (photos.size >= 4) break
                    val result = withContext(Dispatchers.IO) {
                        ImageUploadValidator.validateAndCompressToDataUri(context, uri)
                    }
                    result.onSuccess { encoded -> photos.add(encoded) }
                        .onFailure { err -> mediaError = err.localizedMessage }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "List Mobile Spare Part or Tool",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Only mobile phone repair parts, displays, boards, dead/used phones, and bench tools are allowed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Multi-photo uploader (up to 4 validated & compressed photos)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Product Photos (${photos.size}/4)", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "JPEG/PNG/WebP • Auto-compressed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (photos.size < 4) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SafetyOrange),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(92.dp)
                                .testTag("listing_add_photos_button")
                                .clickable {
                                    multiPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Add photos", tint = SafetyOrange)
                                Text("Add Photos", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                itemsIndexed(photos) { idx, encoded ->
                    Box(modifier = Modifier.size(92.dp)) {
                        MechImage(
                            source = encoded,
                            contentDescription = "Selected photo ${idx + 1}",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Surface(
                            shape = CircleShape,
                            color = NavyDeep.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(24.dp)
                        ) {
                            IconButton(
                                onClick = { photos.removeAt(idx) },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (!mediaError.isNullOrBlank()) {
                Text(mediaError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Product Title * (e.g. Samsung A52 Original AMOLED Combo)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_listing_title")
        )

        // Brand selector chips + text field
        Text("Phone / Tool Brand *", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CategoryTaxonomy.popularBrands) { b ->
                FilterChip(
                    selected = brand.equals(b, ignoreCase = true),
                    onClick = { brand = b },
                    label = { Text(b) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text("Brand *") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("create_listing_brand")
            )
            OutlinedTextField(
                value = phoneModel,
                onValueChange = { phoneModel = it },
                label = { Text("Exact Phone Model *") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("create_listing_model")
            )
        }

        // Category & Subcategory
        Text("Part Category *", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategoryCode == cat.code,
                    onClick = { selectedCategoryCode = cat.code },
                    label = { Text(cat.name) }
                )
            }
        }
        if (activeCategory != null && activeCategory.subcategories.isNotEmpty()) {
            Text("Subcategory *", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(activeCategory.subcategories) { sub ->
                    FilterChip(
                        selected = selectedSubcategory == sub,
                        onClick = { selectedSubcategory = sub },
                        label = { Text(sub) }
                    )
                }
            }
        }

        // Quality grade (explicit seller claim)
        Text("Quality Classification (Seller Claim) *", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CategoryTaxonomy.qualityGrades) { (code, label) ->
                FilterChip(
                    selected = qualityGrade == code,
                    onClick = { qualityGrade = code },
                    label = { Text(label) }
                )
            }
        }

        // Part Condition
        Text("Part Condition *", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CategoryTaxonomy.partConditions) { (code, label) ->
                FilterChip(
                    selected = partCondition == code,
                    onClick = { partCondition = code },
                    label = { Text(label) }
                )
            }
        }

        // Working Status
        Text("Working Status *", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CategoryTaxonomy.workingStatuses) { (code, label) ->
                FilterChip(
                    selected = workingStatus == code,
                    onClick = { workingStatus = code },
                    label = { Text(label) }
                )
            }
        }

        // Condition Checklist (Seller Claims)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Condition Checklist (Seller Self-Declaration)", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = strings.sellerClaimsNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CategoryTaxonomy.conditionChecklistOptions.forEach { option ->
                    val checked = option in selectedChecklist
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedChecklist.remove(option) else selectedChecklist.add(option)
                            }
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    if (!selectedChecklist.contains(option)) selectedChecklist.add(option)
                                } else {
                                    selectedChecklist.remove(option)
                                }
                            }
                        )
                        Text(option, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        OutlinedTextField(
            value = testingDetails,
            onValueChange = { testingDetails = it },
            label = { Text("Testing Details (e.g. Tested brightness & touch on A52 board)") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { c -> c.isDigit() }.take(7) },
                label = { Text("Price (₹ INR) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("create_listing_price")
            )
            OutlinedTextField(
                value = quantityText,
                onValueChange = { quantityText = it.filter { c -> c.isDigit() }.take(4) },
                label = { Text("Qty *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.6f).testTag("create_listing_qty")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Price Negotiable", style = MaterialTheme.typography.titleSmall)
            Switch(checked = negotiable, onCheckedChange = { negotiable = it })
        }

        Text("Pickup / Delivery Availability", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CategoryTaxonomy.deliveryModes) { (code, label) ->
                FilterChip(
                    selected = deliveryMode == code,
                    onClick = { deliveryMode = code },
                    label = { Text(label) }
                )
            }
        }

        // Approximate Seller Location
        Text("Approximate Part Location (Exact GPS is never published)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("City *") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = pincode,
                onValueChange = { pincode = it.filter { c -> c.isDigit() }.take(6) },
                label = { Text("PIN Code *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.75f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = district,
                onValueChange = { district = it },
                label = { Text("District *") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = state,
                onValueChange = { state = it },
                label = { Text("State *") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = videoNote,
            onValueChange = { videoNote = it },
            label = { Text("Optional Short Testing Video Note (e.g. 15s test clip available on chat)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Additional Description (original language preserved)") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth().testTag("create_listing_description")
        )

        NoOnlinePaymentPolicyBanner()

        if (!validationError.isNullOrBlank()) {
            Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = {
                val price = priceText.toLongOrNull() ?: 0L
                val qty = quantityText.toLongOrNull() ?: 0L
                when {
                    title.trim().length < 4 -> validationError = "Enter a descriptive product title (at least 4 chars)."
                    brand.trim().length < 2 -> validationError = "Enter a valid phone or tool brand."
                    phoneModel.trim().isBlank() -> validationError = "Enter the exact phone model."
                    price <= 0L -> validationError = "Enter a valid price in ₹ INR."
                    qty <= 0L -> validationError = "Quantity must be at least 1."
                    pincode.length != 6 -> validationError = "Enter a valid 6-digit Indian PIN code."
                    else -> {
                        validationError = null
                        onSubmitListing(
                            title, brand, phoneModel, selectedCategoryCode, selectedSubcategory,
                            partCondition, qualityGrade, workingStatus, testingDetails,
                            selectedChecklist.toList(), price, negotiable, qty, deliveryMode,
                            description, photos.toList(), videoNote.takeIf { it.isNotBlank() },
                            city, district, state, pincode
                        )
                    }
                }
            },
            enabled = !isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("publish_listing_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Filled.Publish, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Publish Part Listing", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
