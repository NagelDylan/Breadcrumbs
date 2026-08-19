package com.example.breadcrumbs.ui.screens.journey

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.generated.CircleAnnotation
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

@Composable
fun PhotoMetadataEditorDialog(
    takenAtMillis: Long,
    location: Pair<Double, Double>?,
    onDateTimeChange: (Long) -> Unit,
    onLocationChange: (Pair<Double, Double>?) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val context = LocalContext.current
    var showLocationPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            showLocationPicker = false
            onDismiss()
        },
        shape = RoundedCornerShape(12.dp),
        title = { Text("Edit photo metadata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = formatForDisplay(takenAtMillis),
                        onValueChange = {},
                        label = { Text("Date / time") },
                        readOnly = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable {
                                openDateAndTimePicker(
                                    context = context,
                                    initialMillis = takenAtMillis,
                                    onPicked = onDateTimeChange,
                                )
                            },
                    )
                }

                val locationLabel = location?.let {
                    "Lat ${"%.6f".format(Locale.US, it.first)}, Lng ${"%.6f".format(Locale.US, it.second)}"
                } ?: "Tap to choose on map"

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = locationLabel,
                        onValueChange = {},
                        label = { Text("Location") },
                        readOnly = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable { showLocationPicker = true },
                    )
                }

                TextButton(onClick = { onLocationChange(null) }) {
                    Text("Clear location")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )

    if (showLocationPicker) {
        LocationPickerDialog(
            initialLocation = location,
            onDismiss = { showLocationPicker = false },
            onConfirm = { latitude, longitude ->
                onLocationChange(latitude to longitude)
                showLocationPicker = false
            },
        )
    }
}

@Composable
private fun LocationPickerDialog(
    initialLocation: Pair<Double, Double>?,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double) -> Unit,
) {
    val context = LocalContext.current
    var selectedLocation by remember(initialLocation) { mutableStateOf(initialLocation) }
    var locationName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedLocation) {
        locationName = selectedLocation?.let { reverseGeocodeLabel(context, it.first, it.second) }
    }

    val viewportState = rememberMapViewportState {
        setCameraOptions {
            center(
                initialLocation?.let { Point.fromLngLat(it.second, it.first) }
                    ?: Point.fromLngLat(-98.0, 39.5),
            )
            zoom(if (initialLocation != null) 12.0 else 2.0)
        }
    }

    fun focusOnSelection(latitude: Double, longitude: Double) {
        viewportState.flyTo(
            cameraOptions = CameraOptions.Builder()
                .center(Point.fromLngLat(longitude, latitude))
                .zoom(12.0)
                .build(),
            animationOptions = MapAnimationOptions.Builder().duration(700L).build(),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Choose location on map",
                    style = MaterialTheme.typography.titleMedium,
                )

                MapboxMap(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.72f),
                    mapViewportState = viewportState,
                    onMapClickListener = { point ->
                        val latitude = point.latitude()
                        val longitude = point.longitude()
                        selectedLocation = latitude to longitude
                        focusOnSelection(latitude, longitude)
                        true
                    },
                    style = {
                        // Streets style includes country/region/city symbol labels.
                        MapStyle(style = "mapbox://styles/mapbox/streets-v12")
                    },
                    logo = { },
                    attribution = { },
                    compass = { },
                    scaleBar = { },
                ) {
                    selectedLocation?.let { location ->
                        CircleAnnotation(point = Point.fromLngLat(location.second, location.first)) {
                            circleRadius = 8.0
                            circleColor = Color(0xFFEF5350)
                            circleStrokeWidth = 3.0
                            circleStrokeColor = Color.White
                        }
                    }
                }

                val selectedText = selectedLocation?.let {
                    val coords = "${"%.6f".format(Locale.US, it.first)}, ${"%.6f".format(Locale.US, it.second)}"
                    val place = locationName?.takeIf { name -> name.isNotBlank() } ?: "Resolving city/country..."
                    "Selected: $coords\n$place"
                } ?: "Tap anywhere on the map to select a location"

                Text(
                    text = selectedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = {
                            val location = selectedLocation ?: return@TextButton
                            onConfirm(location.first, location.second)
                        },
                        enabled = selectedLocation != null,
                    ) {
                        Text("Use location")
                    }
                }
            }
        }
    }
}

private fun openDateAndTimePicker(
    context: Context,
    initialMillis: Long,
    onPicked: (Long) -> Unit,
) {
    val initial = Calendar.getInstance().apply { timeInMillis = initialMillis }

    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    val picked = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                        set(Calendar.HOUR_OF_DAY, hourOfDay)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onPicked(picked.timeInMillis)
                },
                initial.get(Calendar.HOUR_OF_DAY),
                initial.get(Calendar.MINUTE),
                true,
            ).show()
        },
        initial.get(Calendar.YEAR),
        initial.get(Calendar.MONTH),
        initial.get(Calendar.DAY_OF_MONTH),
    ).show()
}

private fun formatForDisplay(millis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return formatter.format(Date(millis))
}

fun formatForSupabaseTimestamp(millis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    return "${formatter.format(Date(millis))}+00"
}

fun parseMetadataTimeOrNow(rawValue: String): Long {
    val value = rawValue.trim()
    if (value.isEmpty()) return System.currentTimeMillis()

    val patterns = listOf(
        "yyyy-MM-dd HH:mm:ssX",
        "yyyy-MM-dd HH:mm:ssXXX",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd",
    )

    for (pattern in patterns) {
        try {
            val parser = SimpleDateFormat(pattern, Locale.US)
            parser.timeZone = TimeZone.getTimeZone("UTC")
            val parsed = parser.parse(value)
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
            // Try next supported legacy pattern.
        }
    }

    return System.currentTimeMillis()
}

@Suppress("DEPRECATION")
private suspend fun reverseGeocodeLabel(
    context: Context,
    latitude: Double,
    longitude: Double,
): String = withContext(Dispatchers.IO) {
    val geocoder = Geocoder(context, Locale.getDefault())
    return@withContext try {
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendGeocode(geocoder, latitude, longitude)
        } else {
            geocoder.getFromLocation(latitude, longitude, 1)
        }
        formatAddress(addresses?.firstOrNull())
    } catch (_: Exception) {
        ""
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private suspend fun suspendGeocode(
    geocoder: Geocoder,
    latitude: Double,
    longitude: Double,
): List<Address>? = suspendCancellableCoroutine { continuation ->
    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
        if (continuation.isActive) {
            continuation.resume(addresses)
        }
    }
}

private fun formatAddress(address: Address?): String {
    if (address == null) return ""
    val city = address.locality ?: address.subAdminArea
    val country = address.countryName

    return when {
        !city.isNullOrBlank() && !country.isNullOrBlank() -> "$city, $country"
        !country.isNullOrBlank() -> country
        else -> ""
    }
}
