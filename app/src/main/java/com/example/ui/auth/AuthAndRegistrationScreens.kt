package com.example.ui.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.GeoLocationUtils
import com.example.core.ImageUploadValidator
import com.example.core.LocalMechStrings
import com.example.core.SupportedIndianLanguages
import com.example.data.auth.GoogleAuthHelper
import com.example.ui.components.MechImage
import com.example.ui.components.NoOnlinePaymentPolicyBanner
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SafetyOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AuthScreen(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalMechStrings.current

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(NavyDeep, NavyPrimary, Color(0xFF0A192F)))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Language selector strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SupportedIndianLanguages) { lang ->
                    val selected = lang.code == selectedLanguage
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) SafetyOrange else Color.White.copy(alpha = 0.1f),
                        modifier = Modifier
                            .testTag("auth_lang_${lang.code}")
                            .clickable { onLanguageSelected(lang.code) }
                    ) {
                        Text(
                            text = lang.nativeName,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Brand header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_mechbazaar_logo_1797314224246),
                    contentDescription = "MECHBAZAAR Logo",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Column {
                    Text(
                        text = strings.brandName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SafetyOrange
                    )
                }
            }

            // Hero industrial artwork card
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                color = NavyDeep
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_mechbazaar_hero_1797314224822),
                    contentDescription = "Mobile repair parts workbench illustration",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp),
                    contentScale = ContentScale.Crop
                )
            }

            // Value propositions for Indian mobile mechanics
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "India's Exclusive Mobile Repair Parts Exchange",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "Source original pull-out displays, working & repairable motherboards, flex cables, dead phones, and bench tools from verified technicians near your shop.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            NoOnlinePaymentPolicyBanner()

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    isLoading = true
                    errorMessage = null
                    GoogleAuthHelper.onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false }
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.signInWithGoogle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Secure Google Sign-In powered by Firebase Auth. Phone numbers and exact GPS coordinates are never publicly exposed.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
fun MechanicRegistrationScreen(
    initialEmail: String?,
    initialName: String?,
    selectedLanguage: String,
    isSubmitting: Boolean,
    onSignOut: () -> Unit,
    onSubmit: (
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
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf(initialName.orEmpty()) }
    var mobileNumber by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("Delhi") }
    var district by remember { mutableStateOf("Central Delhi") }
    var city by remember { mutableStateOf("New Delhi") }
    var pincode by remember { mutableStateOf("110005") }
    var shopAddress by remember { mutableStateOf("") }
    var preferredLanguage by remember { mutableStateOf(selectedLanguage) }
    var experienceText by remember { mutableStateOf("") }
    var photoData by remember { mutableStateOf<String?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var acceptedPolicy by remember { mutableStateOf(true) }
    var formError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                photoError = null
                val res = withContext(Dispatchers.IO) {
                    ImageUploadValidator.validateAndCompressToDataUri(context, uri)
                }
                res.onSuccess { photoData = it }
                    .onFailure { photoError = it.localizedMessage }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mechanic Shop Registration",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Signed in as ${initialEmail ?: "Google Account"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onSignOut) {
                    Text("Switch Account")
                }
            }

            // Optional Profile Photo Picker (zero-permission Android Photo Picker)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("reg_profile_photo_button")
                ) {
                    MechImage(
                        source = photoData,
                        contentDescription = "Profile photo",
                        modifier = Modifier.fillMaxSize(),
                        fallbackIcon = Icons.Filled.AddAPhoto
                    )
                }
                Column {
                    Text("Profile / Shop Photo (Optional)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "JPEG/PNG/WebP auto-compressed. Never exposes private EXIF GPS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!photoError.isNullOrBlank()) {
                        Text(
                            text = photoError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name *") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_full_name")
            )

            OutlinedTextField(
                value = mobileNumber,
                onValueChange = { mobileNumber = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                label = { Text("Mobile Number (Kept Private) *") },
                supportingText = { Text("Stored in your private account only; never shown publicly.") },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_mobile_number")
            )

            OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = { Text("Mobile Repair Shop Name *") },
                leadingIcon = { Icon(Icons.Filled.Store, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_shop_name")
            )

            // Quick Indian Repair Hub autofill chips
            Text("Quick Select Major Repair Hub", style = MaterialTheme.typography.labelLarge)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(GeoLocationUtils.indianCityHubs.take(12)) { hub ->
                    OutlinedButton(
                        onClick = {
                            city = hub.city
                            district = hub.district
                            state = hub.state
                            pincode = hub.pincode
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(hub.city, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state,
                    onValueChange = { state = it },
                    label = { Text("State *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_state")
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text("District *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_district")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City *") },
                    leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_city")
                )
                OutlinedTextField(
                    value = pincode,
                    onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("PIN Code *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f).testTag("reg_pincode")
                )
            }

            OutlinedTextField(
                value = shopAddress,
                onValueChange = { shopAddress = it },
                label = { Text("Private Shop Address (Optional — never public)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = experienceText,
                onValueChange = { experienceText = it.filter { ch -> ch.isDigit() }.take(2) },
                label = { Text("Mechanic Experience in Years (Optional)") },
                leadingIcon = { Icon(Icons.Filled.Build, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Preferred Language selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Translate, contentDescription = null, tint = SafetyOrange)
                Text("Preferred Language", style = MaterialTheme.typography.titleSmall)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SupportedIndianLanguages) { lang ->
                    val selected = lang.code == preferredLanguage
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { preferredLanguage = lang.code }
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

            NoOnlinePaymentPolicyBanner()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { acceptedPolicy = !acceptedPolicy }
            ) {
                Checkbox(checked = acceptedPolicy, onCheckedChange = { acceptedPolicy = it })
                Text(
                    text = "I am a mobile repair technician/shop owner and understand MECHBAZAAR has no online payments and deals are settled directly.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (!formError.isNullOrBlank()) {
                Text(
                    text = formError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val cleanPin = pincode.trim()
                    when {
                        fullName.trim().length < 2 -> formError = "Enter your full name."
                        mobileNumber.filter { it.isDigit() }.length < 10 -> formError = "Enter a valid 10-digit mobile number."
                        shopName.trim().length < 2 -> formError = "Enter your repair shop name."
                        !Regex("^[0-9]{6}$").matches(cleanPin) -> formError = "Enter a valid 6-digit Indian PIN code."
                        !acceptedPolicy -> formError = "Please confirm the marketplace policy."
                        else -> {
                            formError = null
                            onSubmit(
                                fullName,
                                mobileNumber,
                                shopName,
                                state,
                                district,
                                city,
                                cleanPin,
                                preferredLanguage,
                                experienceText.toIntOrNull(),
                                photoData,
                                shopAddress.takeIf { it.isNotBlank() }
                            )
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("reg_submit_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = "Complete Mechanic Registration",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
