package com.example.zalogovnik.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.zalogovnik.R
import com.example.zalogovnik.model.MarkItemData
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

@Composable
fun MarkItemDialog(
    initialId: String = "",
    onDismiss: () -> Unit,
    onSave: (MarkItemData) -> Unit
) {
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var id by remember { mutableStateOf(initialId) }
    var longitude by remember { mutableDoubleStateOf(0.0) }
    var altitude by remember { mutableDoubleStateOf(0.0) }
    var comments by remember { mutableStateOf("") }

    var longitudeText by remember { mutableStateOf("0.0") }
    var altitudeText by remember { mutableStateOf("0.0") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var idError by remember { mutableStateOf<String?>(null) }

    var showMapDialog by remember { mutableStateOf(false) }

    // Helper to fetch current location
    fun updateToCurrentLocation() {
        fetchDeviceLocation(context) { lon, alt ->
            longitude = lon
            altitude = alt
            longitudeText = "%.5f".format(lon)
            altitudeText = "%.2f".format(alt)
        }
    }

    // Permission launcher for location
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
                updateToCurrentLocation()
            }
        }
    )

    // Request location on initial open if permissions granted or request permission
    LaunchedEffect(Unit) {
        val hasFinePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarsePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFinePermission || hasCoarsePermission) {
            updateToCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Mark item",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Name Field (Mandatory)
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) nameError = null
                    },
                    label = { Text("Name *") },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. ID Field (Mandatory)
                OutlinedTextField(
                    value = id,
                    onValueChange = {
                        id = it
                        if (it.isNotBlank()) idError = null
                    },
                    label = { Text("ID *") },
                    isError = idError != null,
                    supportingText = idError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. Location Section (Longitude & Altitude)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Location (Longitude & Altitude)",
                            style = MaterialTheme.typography.titleSmall
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = longitudeText,
                                onValueChange = { input ->
                                    longitudeText = input
                                    input.toDoubleOrNull()?.let { longitude = it }
                                },
                                label = { Text("Longitude") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = altitudeText,
                                onValueChange = { input ->
                                    altitudeText = input
                                    input.toDoubleOrNull()?.let { altitude = it }
                                },
                                label = { Text("Altitude (m)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { updateToCurrentLocation() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Current Position")
                            }
                            Button(
                                onClick = { showMapDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Select on Map")
                            }
                        }
                    }
                }

                // 4. Comments Field (Optional)
                OutlinedTextField(
                    value = comments,
                    onValueChange = { comments = it },
                    label = { Text("Comments (Optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    var isValid = true
                    if (name.isBlank()) {
                        nameError = "Name cannot be empty"
                        isValid = false
                    }
                    if (id.isBlank()) {
                        idError = "ID cannot be empty"
                        isValid = false
                    }
                    if (isValid) {
                        onSave(
                            MarkItemData(
                                name = name.trim(),
                                id = id.trim(),
                                longitude = longitude,
                                altitude = altitude,
                                comments = comments.trim()
                            )
                        )
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showMapDialog) {
        MapSelectionDialog(
            initialLongitude = longitude,
            initialAltitude = altitude,
            onDismiss = { showMapDialog = false },
            onLocationSelected = { lon, alt ->
                longitude = lon
                altitude = alt
                longitudeText = "%.5f".format(lon)
                altitudeText = "%.2f".format(alt)
                showMapDialog = false
            }
        )
    }
}

@SuppressLint("MissingPermission")
private fun fetchDeviceLocation(
    context: Context,
    onResult: (longitude: Double, altitude: Double) -> Unit
) {
    try {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                onResult(location.longitude, location.altitude)
            } else {
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    null
                ).addOnSuccessListener { currentLocation ->
                    if (currentLocation != null) {
                        onResult(currentLocation.longitude, currentLocation.altitude)
                    }
                }
            }
        }
    } catch (_: Exception) {
        // Fallback if location services unavailable
    }
}
