package com.resqlink.app.presentation.map

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.resqlink.app.domain.model.HazardZone
import com.resqlink.app.domain.model.SosAlert
import com.resqlink.app.domain.model.SosStatus
import com.resqlink.app.presentation.theme.Amber
import com.resqlink.app.presentation.theme.Ember
import com.resqlink.app.presentation.theme.DataReadoutStyle
import com.resqlink.app.presentation.theme.EyebrowStyle
import com.resqlink.app.presentation.theme.Moss
import com.resqlink.app.presentation.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.engine.LocationEngineCallback
import org.maplibre.android.location.engine.LocationEngineRequest
import org.maplibre.android.location.engine.LocationEngineResult
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.io.File

// Delhi NCR Geographic Center & Default Initial View Coordinates
private const val DELHI_NCR_LATITUDE = 28.6139
private const val DELHI_NCR_LONGITUDE = 77.2090
private const val DELHI_NCR_INITIAL_ZOOM = 10.5

/**
 * 100% Offline Map Screen for ResQLink:
 * Powered by MapLibre Native SDK with locally bundled OpenStreetMap PMTiles for Delhi NCR.
 * Features:
 * - Completely offline vector rendering with local styles, glyphs, and sprites.
 * - Live GPS location tracking with a prominent blue pulsing dot.
 * - Automatic camera tracking following the user's movement while preserving their chosen zoom level.
 * - Initial Delhi NCR framing until the first valid satellite/network GPS fix is locked.
 * - Proper runtime permissions handling and GPS availability checks.
 * - Clean Android and MapLibre lifecycle management.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MapScreen(viewModel: MapViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsState()

    var maplibreMapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var isMapStyleLoaded by remember { mutableStateOf(false) }
    var hasAcquiredFirstGpsFix by remember { mutableStateOf(false) }

    // Runtime location permissions check
    val locationPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    // Request permissions on screen launch if not yet granted
    LaunchedEffect(Unit) {
        if (!locationPermissionsState.allPermissionsGranted) {
            locationPermissionsState.launchMultiplePermissionRequest()
        }
    }

    // Check GPS provider availability
    val isGpsHardwareEnabled = remember(locationPermissionsState.allPermissionsGranted) {
        checkGpsEnabled(context)
    }

    LaunchedEffect(isGpsHardwareEnabled) {
        viewModel.setGpsEnabled(isGpsHardwareEnabled)
    }

    // Manage MapView with Android lifecycle
    val mapView = rememberMapViewWithLifecycle()

    val currentDisplayLat = state.userLatitude ?: DELHI_NCR_LATITUDE
    val currentDisplayLng = state.userLongitude ?: DELHI_NCR_LONGITUDE
    val hasGpsFix = state.hasGpsFix && state.userLatitude != null

    // Prepare offline style and initialize MapLibre
    LaunchedEffect(mapView) {
        coroutineScope.launch(Dispatchers.IO) {
            val styleJson = ensureOfflineAssetsAndGetStyleJson(context)
            withContext(Dispatchers.Main) {
                mapView.getMapAsync { map ->
                    maplibreMapInstance = map
                    // Set initial Delhi NCR frame before any style or GPS lock
                    map.setMinZoomPreference(0.0)
                    map.setMaxZoomPreference(22.0)
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(DELHI_NCR_LATITUDE, DELHI_NCR_LONGITUDE))
                        .zoom(DELHI_NCR_INITIAL_ZOOM)
                        .build()

                    map.uiSettings.apply {
                        isAttributionEnabled = false
                        isLogoEnabled = false
                        isCompassEnabled = true
                        isRotateGesturesEnabled = true
                        isTiltGesturesEnabled = false
                    }

                    // Listen for user manual pan gestures to handle auto-following state
                    map.addOnMoveListener(object : MapLibreMap.OnMoveListener {
                        override fun onMoveBegin(detector: org.maplibre.android.gestures.MoveGestureDetector) {
                            // User interacted with the map manually
                            viewModel.setAutoFollowing(false)
                        }
                        override fun onMove(detector: org.maplibre.android.gestures.MoveGestureDetector) = Unit
                        override fun onMoveEnd(detector: org.maplibre.android.gestures.MoveGestureDetector) = Unit
                    })

                    // Apply the completely offline MapLibre style
                    map.setStyle(Style.Builder().fromJson(styleJson)) { style ->
                        isMapStyleLoaded = true
                    }
                }
            }
        }
    }

    // Setup LocationComponent and continuous tracking once style is loaded & permission granted
    LaunchedEffect(isMapStyleLoaded, locationPermissionsState.allPermissionsGranted) {
        val map = maplibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect

        if (locationPermissionsState.allPermissionsGranted) {
            try {
                val locationComponent = map.locationComponent

                // High-visibility blue location marker with pulsing accuracy circle
                val locationComponentOptions = LocationComponentOptions.builder(context)
                    .pulseEnabled(true)
                    .pulseColor(android.graphics.Color.parseColor("#3B82F6"))
                    .accuracyColor(android.graphics.Color.parseColor("#263B82F6"))
                    .foregroundTintColor(android.graphics.Color.parseColor("#2563EB"))
                    .backgroundTintColor(android.graphics.Color.WHITE)
                    .trackingGesturesManagement(true)
                    .build()

                val locationEngineRequest = LocationEngineRequest.Builder(1000L)
                    .setFastestInterval(500L)
                    .setPriority(LocationEngineRequest.PRIORITY_HIGH_ACCURACY)
                    .build()

                val activationOptions = LocationComponentActivationOptions.builder(context, style)
                    .locationEngineRequest(locationEngineRequest)
                    .useDefaultLocationEngine(true)
                    .locationComponentOptions(locationComponentOptions)
                    .build()

                locationComponent.activateLocationComponent(activationOptions)
                locationComponent.isLocationComponentEnabled = true
                locationComponent.renderMode = RenderMode.NORMAL
                locationComponent.cameraMode = CameraMode.TRACKING

                // Register continuous location engine listener
                val engine = locationComponent.locationEngine
                val callback = object : LocationEngineCallback<LocationEngineResult> {
                    override fun onSuccess(result: LocationEngineResult?) {
                        val loc = result?.lastLocation ?: return
                        val latLng = LatLng(loc.latitude, loc.longitude)
                        viewModel.onLocationUpdated(loc.latitude, loc.longitude)

                        if (!hasAcquiredFirstGpsFix) {
                            hasAcquiredFirstGpsFix = true
                            // First valid GPS location acquired: animate smoothly to user location
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15.0), 1200)
                        } else if (state.isAutoFollowing) {
                            // Continuously follow user while strictly preserving their selected zoom level
                            map.animateCamera(CameraUpdateFactory.newLatLng(latLng), 600)
                        }
                    }

                    override fun onFailure(exception: Exception) {
                        // Keep Delhi NCR overview if GPS fix fails or times out
                    }
                }

                engine?.requestLocationUpdates(locationEngineRequest, callback, context.mainLooper)
            } catch (e: SecurityException) {
                // Handled gracefully via permission state
            } catch (e: Exception) {
                // Defensive catch to guarantee no crashes
            }
        }
    }

    // Render real active Hazards and SOS Alerts from Room DB (no dummy/fallback markers)
    LaunchedEffect(isMapStyleLoaded, state.hazards, state.activeSosAlerts) {
        val map = maplibreMapInstance ?: return@LaunchedEffect
        if (!isMapStyleLoaded) return@LaunchedEffect

        map.clear()

        // 1. Real Hazard Zones from Room DB (if any)
        state.hazards.forEach { h ->
            map.addMarker(
                MarkerOptions()
                    .position(LatLng(h.latitude, h.longitude))
                    .title("⚠️ " + h.title)
                    .snippet(h.description)
            )
        }

        // 2. Real Active SOS Distress Beacons from Room DB (if any)
        state.activeSosAlerts.forEach { a ->
            map.addMarker(
                MarkerOptions()
                    .position(LatLng(a.latitude, a.longitude))
                    .title("🚨 SOS: " + (if (a.message.isBlank()) "Emergency Distress" else a.message))
                    .snippet("Status: ${a.status} • Hop Count: ${a.hopCount}")
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Native MapLibre View
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView }
        )

        // Top Status Card & Alerts Header
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Main Offline Status Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xF00F1726))
                    .border(1.dp, Color(0xFF233148), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (hasGpsFix) Moss else Amber)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (hasGpsFix) "OFFLINE MAP • LIVE GPS LOCKED" else "OFFLINE MAP • DELHI NCR VIEW",
                            style = EyebrowStyle.copy(letterSpacing = 0.8.sp),
                            color = if (hasGpsFix) Moss else Amber
                        )
                        Text(
                            text = "%.4f° N, %.4f° E %s".format(
                                currentDisplayLat,
                                currentDisplayLng,
                                if (state.isAutoFollowing) "(Auto-Following)" else "(Free Cam)"
                            ),
                            style = DataReadoutStyle.copy(fontSize = 11.sp),
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }

            // Permission Request Banner (if permission is missing)
            if (!locationPermissionsState.allPermissionsGranted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Ember.copy(alpha = 0.92f))
                        .clickable { locationPermissionsState.launchMultiplePermissionRequest() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "📍 Location Permission Needed for Live Tracking. Tap to Grant.",
                        style = EyebrowStyle.copy(color = Color.White, fontSize = 11.sp)
                    )
                }
            } else if (!isGpsHardwareEnabled) {
                // GPS Hardware Disabled Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Amber.copy(alpha = 0.92f))
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "⚠️ Device GPS is Turned Off. Tap to Open Location Settings.",
                        style = EyebrowStyle.copy(color = Color(0xFF1E293B), fontSize = 11.sp)
                    )
                }
            }
        }

        // On-Screen Controls (Zoom +, Zoom -, Center on Me / Auto-Follow, Refresh)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SmallFloatingActionButton(
                onClick = {
                    maplibreMapInstance?.animateCamera(CameraUpdateFactory.zoomIn())
                },
                containerColor = Color(0xF00F1726),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In")
            }

            SmallFloatingActionButton(
                onClick = {
                    maplibreMapInstance?.animateCamera(CameraUpdateFactory.zoomOut())
                },
                containerColor = Color(0xF00F1726),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out")
            }

            SmallFloatingActionButton(
                onClick = {
                    viewModel.refresh()
                    viewModel.locateUser()
                },
                containerColor = Color(0xF00F1726),
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh Data")
            }

            // Follow User / Re-center Location Button
            FloatingActionButton(
                onClick = {
                    viewModel.setAutoFollowing(true)
                    val map = maplibreMapInstance ?: return@FloatingActionButton
                    val targetLat = state.userLatitude ?: DELHI_NCR_LATITUDE
                    val targetLng = state.userLongitude ?: DELHI_NCR_LONGITUDE
                    val targetLatLng = LatLng(targetLat, targetLng)

                    // Re-enable tracking on the location component
                    if (locationPermissionsState.allPermissionsGranted) {
                        runCatching {
                            map.locationComponent.cameraMode = CameraMode.TRACKING
                        }
                    }

                    // Animate camera to the user while preserving their currently chosen zoom
                    map.animateCamera(CameraUpdateFactory.newLatLng(targetLatLng), 750)
                },
                containerColor = if (state.isAutoFollowing) MaterialTheme.colorScheme.primary else Color(0xF00F1726),
                contentColor = if (state.isAutoFollowing) Color(0xFF070B12) else MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = if (state.isAutoFollowing) Icons.Default.GpsFixed else Icons.Default.GpsNotFixed,
                    contentDescription = "Center & Follow GPS"
                )
            }
        }
    }
}

/**
 * Handles Android lifecycle events for MapView, preventing leaks and crashes.
 */
@Composable
fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val mapView = remember { MapView(context) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            runCatching { mapView.onDestroy() }
        }
    }

    return mapView
}

/**
 * Checks if device location services (GPS or Network) are currently enabled.
 */
private fun checkGpsEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
}

private const val OFFLINE_MAP_VERSION = 4

/**
 * Ensures the PMTiles file is unpacked to local internal storage for fast seek/range access,
 * and constructs the MapLibre style JSON pointing to the local PMTiles file, fonts, and sprites.
 */
private fun ensureOfflineAssetsAndGetStyleJson(context: Context): String {
    val tilesDir = File(context.filesDir, "tiles").apply { mkdirs() }
    val pmtilesFile = File(tilesDir, "delhi_ncr.pmtiles")

    val prefs = context.getSharedPreferences("resqlink_offline_map", Context.MODE_PRIVATE)
    val unpackedVersion = prefs.getInt("unpacked_version", 0)

    val assetLength = runCatching {
        context.assets.openFd("tiles/delhi_ncr.pmtiles").use { it.length }
    }.getOrDefault(-1L)

    // Unpack or overwrite PMTiles archive if missing, empty, size mismatch, or new version
    if (!pmtilesFile.exists() ||
        pmtilesFile.length() < 1000L ||
        unpackedVersion < OFFLINE_MAP_VERSION ||
        (assetLength > 0L && pmtilesFile.length() != assetLength)
    ) {
        context.assets.open("tiles/delhi_ncr.pmtiles").use { input ->
            pmtilesFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        prefs.edit().putInt("unpacked_version", OFFLINE_MAP_VERSION).apply()
    }

    // Read bundled style.json and replace the asset PMTiles url with the direct local file path
    val rawStyleJson = context.assets.open("map/style.json").bufferedReader().use { it.readText() }
    val localPmtilesUrl = "pmtiles://file://" + pmtilesFile.absolutePath

    return rawStyleJson.replace("pmtiles://asset://tiles/delhi_ncr.pmtiles", localPmtilesUrl)
}
