package com.example.zalogovnik.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun MapSelectionDialog(
    initialLongitude: Double,
    initialAltitude: Double,
    onDismiss: () -> Unit,
    onLocationSelected: (longitude: Double, altitude: Double) -> Unit
) {
    var longitude by remember { mutableDoubleStateOf(initialLongitude) }
    var altitude by remember { mutableDoubleStateOf(initialAltitude) }

    var longitudeText by remember { mutableStateOf(initialLongitude.toString()) }
    var altitudeText by remember { mutableStateOf(initialAltitude.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Location on Map",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tap on the map grid to adjust coordinates, or edit values directly below.",
                    style = MaterialTheme.typography.bodyMedium
                )

                // Interactive Map Canvas representation
                Card(
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .background(Color(0xFFE8F1F5))
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        // Map tap offset to relative coordinate change
                                        val normalizedX = (offset.x / size.width) - 0.5f
                                        val normalizedY = 0.5f - (offset.y / size.height)

                                        longitude = (initialLongitude + normalizedX * 0.1)
                                            .let { (it * 10000).roundToInt() / 10000.0 }
                                        altitude = (initialAltitude + normalizedY * 50.0)
                                            .let { (it * 10).roundToInt() / 10.0 }

                                        longitudeText = longitude.toString()
                                        altitudeText = altitude.toString()
                                    }
                                }
                        ) {
                            val width = size.width
                            val height = size.height

                            // Draw grid lines
                            val gridCount = 6
                            for (i in 1 until gridCount) {
                                val x = width * i / gridCount
                                drawLine(
                                    color = Color(0xFFD0DCE5),
                                    start = Offset(x, 0f),
                                    end = Offset(x, height),
                                    strokeWidth = 1f
                                )
                                val y = height * i / gridCount
                                drawLine(
                                    color = Color(0xFFD0DCE5),
                                    start = Offset(0f, y),
                                    end = Offset(width, y),
                                    strokeWidth = 1f
                                )
                            }

                            // Draw stylized roads / terrain contour lines
                            val path = Path().apply {
                                moveTo(0f, height * 0.4f)
                                quadraticTo(width * 0.3f, height * 0.2f, width * 0.6f, height * 0.5f)
                                quadraticTo(width * 0.8f, height * 0.7f, width, height * 0.6f)
                            }
                            drawPath(
                                path = path,
                                color = Color(0xFFB0C4DE),
                                style = Stroke(width = 4f)
                            )

                            // Pin position mapped to canvas center
                            val pinX = width / 2f
                            val pinY = height / 2f

                            // Draw Map Pin Icon
                            drawCircle(
                                color = Color(0xFFD32F2F),
                                radius = 12f,
                                center = Offset(pinX, pinY - 16f)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 5f,
                                center = Offset(pinX, pinY - 16f)
                            )

                            val pinPath = Path().apply {
                                moveTo(pinX - 8f, pinY - 10f)
                                lineTo(pinX, pinY)
                                lineTo(pinX + 8f, pinY - 10f)
                                close()
                            }
                            drawPath(
                                path = pinPath,
                                color = Color(0xFFD32F2F)
                            )
                        }

                        // Coordinates overlay badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Lon: %.4f | Alt: %.1f m".format(longitude, altitude),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Numeric input fields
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onLocationSelected(longitude, altitude) }
            ) {
                Text("Confirm Location")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
