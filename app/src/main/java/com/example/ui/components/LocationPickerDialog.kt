package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.GeoLocationUtils
import com.example.core.SearchLocation
import com.example.ui.theme.SafetyOrange
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

@SuppressLint("MissingPermission")
fun fetchOneShotApproxLocation(
    context: Context,
    onResult: (Double, Double) -> Unit,
    onError: (String) -> Unit
) {
    val hasCoarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val hasFine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasCoarse && !hasFine) {
        onError("Location permission not granted. Select your city or PIN code manually.")
        return
    }
    try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val token = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, token.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    onResult(location.latitude, location.longitude)
                } else {
                    client.lastLocation.addOnSuccessListener { last ->
                        if (last != null) onResult(last.latitude, last.longitude)
                        else onError("Could not acquire GPS fix. Choose your city/PIN manually.")
                    }.addOnFailureListener {
                        onError("Location unavailable. Choose your city/PIN manually.")
                    }
                }
            }
            .addOnFailureListener {
                onError("Unable to fetch location. Choose your city/PIN manually.")
            }
    } catch (_: Exception) {
        onError("Location service unavailable on this device.")
    }
}

@Composable
fun LocationPickerDialog(
    currentLocation: SearchLocation,
    selectedRadiusKm: Int,
    locationDisabled: Boolean,
    onDismiss: () -> Unit,
    onSelectRadius: (Int) -> Unit,
    onToggleLocationDisabled: (Boolean) -> Unit,
    onManualLocationSelected: (city: String, district: String, state: String, pincode: String) -> Unit,
    onGpsCoordsAcquired: (Double, Double) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var searchHubQuery by remember { mutableStateOf("") }
    var manualCity by remember { mutableStateOf(currentLocation.city) }
    var manualState by remember { mutableStateOf(currentLocation.state) }
    var manualPin by remember { mutableStateOf(currentLocation.pincode) }
    var fetchingGps by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            fetchingGps = true
            fetchOneShotApproxLocation(
                context = context,
                onResult = { lat, lng ->
                    fetchingGps = false
                    onGpsCoordsAcquired(lat, lng)
                    onDismiss()
                },
                onError = { msg ->
                    fetchingGps = false
                    onStatusMessage(msg)
                }
            )
        } else {
            onStatusMessage("Location permission denied. You can search by City or PIN code anytime.")
        }
    }

    val filteredHubs = remember(searchHubQuery) {
        val q = searchHubQuery.trim().lowercase()
        if (q.isBlank()) GeoLocationUtils.indianCityHubs
        else GeoLocationUtils.indianCityHubs.filter {
            it.city.lowercase().contains(q) ||
                it.state.lowercase().contains(q) ||
                it.pincode.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SafetyOrange)
                Text("Search Location & Radius", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Privacy explanation
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Why location? MECHBAZAAR finds nearby spare parts using approximate area (~1 KM) only. Your exact GPS is never shared or tracked in the background.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                // Disable GPS toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (locationDisabled) Icons.Filled.LocationOff else Icons.Filled.GpsFixed,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Disable GPS access (Manual only)", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = locationDisabled,
                        onCheckedChange = onToggleLocationDisabled
                    )
                }

                if (!locationDisabled) {
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        },
                        enabled = !fetchingGps,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("use_approx_gps_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                    ) {
                        if (fetchingGps) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Detecting approximate area...")
                        } else {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Use Approximate Device Location", color = Color.White)
                        }
                    }
                }

                Text("Radius (Default 25 KM)", style = MaterialTheme.typography.labelLarge)
                RadiusSelectorRow(
                    selectedRadiusKm = selectedRadiusKm,
                    onSelectRadius = onSelectRadius
                )

                HorizontalDivider()

                // Manual city / PIN entry
                Text("Manual City & PIN Code", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualCity,
                        onValueChange = { manualCity = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = manualPin,
                        onValueChange = { manualPin = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (manualCity.isNotBlank() && manualPin.length == 6) {
                            onManualLocationSelected(manualCity, manualCity, manualState, manualPin)
                            onDismiss()
                        } else {
                            onStatusMessage("Enter city name and 6-digit PIN code.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply City & PIN")
                }

                OutlinedTextField(
                    value = searchHubQuery,
                    onValueChange = { searchHubQuery = it },
                    placeholder = { Text("Search Indian city or PIN...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(filteredHubs) { hub ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onManualLocationSelected(hub.city, hub.district, hub.state, hub.pincode)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(hub.city, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${hub.district}, ${hub.state}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    hub.pincode,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SafetyOrange,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
