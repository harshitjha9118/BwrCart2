package com.example.ui.screens

import android.Manifest
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import org.osmdroid.views.MapView
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.events.MapEventsReceiver
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AddressLabel
import com.example.data.model.BaruaSagarGeo
import com.example.data.model.SavedAddress

import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrBorder
import com.example.ui.theme.BwrCanvas
import com.example.ui.theme.BwrCharcoal
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrRedSoft
import com.example.ui.theme.BwrWhite
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.VegGreen
import com.example.ui.theme.VegGreenSoft
import `in`.bwrcart.core.geo.RealGeocodedAddress
import `in`.bwrcart.core.model.BoundaryPointDto
import java.util.UUID

@Composable
fun LocationAddressScreen(
    autoDetect: Boolean = true,
    savedAddresses: List<SavedAddress>,
    activeAddressId: String?,
    boundaryPolygon: List<BoundaryPointDto>,
    detectingGps: Boolean,
    onBack: () -> Unit,
    onDetectGps: ((RealGeocodedAddress, Boolean?) -> Unit) -> Unit,
    onReverseGeocodePin: (Double, Double, (RealGeocodedAddress, Boolean?) -> Unit) -> Unit,
    onSaveAddress: (SavedAddress) -> Unit,
    onSelectAddress: (String) -> Unit,
    onDeleteAddress: (String) -> Unit
) {
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val fieldColors = OutlinedTextFieldDefaults.colors(focusedTextColor = BwrBlack, unfocusedTextColor = BwrBlack, cursorColor = BwrRed, focusedBorderColor = BwrRed)
    val active = savedAddresses.firstOrNull { it.id == activeAddressId } ?: savedAddresses.firstOrNull()

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var editingId by rememberSaveable { mutableStateOf(active?.id) }
    var hasPin by rememberSaveable { mutableStateOf(active != null) }
    var revision by remember { mutableStateOf(0) }
    var dirty by remember { mutableStateOf(false) }
    var pinLat by rememberSaveable { mutableDoubleStateOf(active?.latitude ?: BaruaSagarGeo.CENTER_LAT) }
    var pinLng by rememberSaveable { mutableDoubleStateOf(active?.longitude ?: BaruaSagarGeo.CENTER_LNG) }
    var houseNumber by rememberSaveable { mutableStateOf(active?.houseNumber ?: "") }
    var street by rememberSaveable { mutableStateOf(active?.street ?: "") }
    var landmark by rememberSaveable { mutableStateOf(active?.landmark ?: "") }
    var pinCode by rememberSaveable { mutableStateOf(active?.pinCode ?: "") }
    var selectedLabel by rememberSaveable { mutableStateOf(active?.label ?: AddressLabel.HOME) }
    var formError by remember { mutableStateOf<String?>(null) }

    var boundaryVerified by remember { mutableStateOf<Boolean?>(null) }
    val withinBoundary = boundaryVerified == true

    // Ignore stale GPS/geocoder callbacks after another pin or a manual edit.
    fun lookup(): (RealGeocodedAddress, Boolean?) -> Unit {
        val request = ++revision
        dirty = false
        boundaryVerified = null
        return { detected, verified ->
            if (request == revision) {
                hasPin = true
                pinLat = detected.latitude
                pinLng = detected.longitude
                boundaryVerified = verified
                if (!dirty) {
                    houseNumber = detected.houseNumber
                    street = detected.street
                    landmark = detected.landmark.takeUnless { it.contains("+") }.orEmpty()
                    pinCode = detected.pinCode
                }
                formError = null
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) onDetectGps(lookup())
        else formError = "Location permission denied. You can select a pin manually."
    }

    LaunchedEffect(Unit) {
        if (!hasPin && autoDetect) permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        else if (hasPin) {
            val request = revision
            onReverseGeocodePin(pinLat, pinLng) { _, verified -> if (request == revision) boundaryVerified = verified }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrCanvas)
            .imePadding()
    ) {
        // Top App Bar
        Surface(color = BwrWhite, shadowElevation = 2.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("location_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = BwrBlack
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Delivery Location",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    Text(
                        text = "Exclusively serving Barua Sagar, Jhansi (284201)",
                        style = MaterialTheme.typography.labelSmall,
                        color = BwrMuted
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding()
        ) {
            if (editingId != null) item(key = "new_address") {
                androidx.compose.material3.TextButton(onClick = {
                    revision++
                    editingId = null
                    hasPin = false
                    boundaryVerified = null
                    houseNumber = ""
                    street = ""
                    landmark = ""
                    pinCode = ""
                    selectedLabel = AddressLabel.OTHER
                    formError = null
                }) { Text("+ Add another delivery address", color = BwrRed) }
            }
            // GPS Auto-Detect Button
            item(key = "gps_button") {
                OutlinedButton(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BwrRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BwrWhite,
                        contentColor = BwrRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("detect_gps_btn")
                ) {
                    if (detectingGps) {
                        CircularProgressIndicator(
                            color = BwrRed,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Detecting GPS & PIN code…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Auto-detect GPS",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use Current GPS Location", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Interactive Barua Sagar Map with Adjustable Pin
            if (!keyboardVisible) item(key = "interactive_map") {
                RealDeliveryMap(
                    pinLat = pinLat,
                    pinLng = pinLng,
                    onPinMoved = { newLat, newLng ->
                        boundaryVerified = null
                        pinLat = newLat
                        pinLng = newLng
                        hasPin = true
                        houseNumber = ""
                        street = ""
                        landmark = ""
                        pinCode = ""
                        onReverseGeocodePin(newLat, newLng, lookup())
                    },
                    onRecenterClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
            }

            // Delivery Boundary Verification Banner
            if (!keyboardVisible) item(key = "boundary_status") {
                Surface(
                    color = if (withinBoundary) VegGreenSoft else BwrRedSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (withinBoundary) VegGreen.copy(alpha = 0.35f) else NonVegRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = if (withinBoundary) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (withinBoundary) VegGreen else NonVegRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when (boundaryVerified) { true -> "Delivery Available Here"; false -> "Outside Barua Sagar Delivery Boundary"; null -> "Delivery area not yet verified" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (withinBoundary) VegGreen else NonVegRed
                            )
                            Text(
                                text = if (withinBoundary) {
                                    "Pin (${String.format("%.4f", pinLat)}, ${String.format("%.4f", pinLng)}) is within the BwrCart delivery area."
                                } else if (boundaryVerified == false) {
                                    "Selected pin is outside the configured delivery area."
                                } else {
                                    "Tap GPS or select a map pin. Saving will retry server verification."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = BwrCharcoal
                            )
                        }
                    }
                }
            }

            // Address Details Editor Form
            item(key = "address_form") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = if (editingId == null) "Add / Confirm Address Details" else "Edit Saved Address",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BwrBlack
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AddressLabel.entries.forEach { label ->
                                val selected = selectedLabel == label
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedLabel = label },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (label) {
                                                AddressLabel.HOME -> Icons.Rounded.Home
                                                AddressLabel.WORK -> Icons.Rounded.Work
                                                AddressLabel.OTHER -> Icons.Rounded.LocationOn
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(label.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BwrRedSoft,
                                        selectedLabelColor = BwrRed,
                                        selectedLeadingIconColor = BwrRed
                                    ),
                                    modifier = Modifier.testTag("label_chip_${label.name.lowercase()}")
                                )
                            }
                        }

                        OutlinedTextField(
                            colors = fieldColors,
                            value = houseNumber,
                            onValueChange = { dirty = true; houseNumber = it; formError = null },
                            label = { Text("House / Flat / Shop Number *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_house_number")
                        )

                        OutlinedTextField(
                            colors = fieldColors,
                            value = street,
                            onValueChange = { dirty = true; street = it; formError = null },
                            label = { Text("Street / Mohalla / Colony *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_street")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                            colors = fieldColors,
                                value = landmark,
                                onValueChange = { dirty = true; landmark = it },
                                label = { Text("Landmark") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("input_landmark")
                            )
                            OutlinedTextField(
                            colors = fieldColors,
                                value = pinCode,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }.take(6)
                                    dirty = true
                                    pinCode = digits
                                    formError = null
                                },
                                label = { Text("PIN Code *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_pincode")
                            )
                        }

                        if (formError != null) {
                            Text(
                                text = formError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = NonVegRed
                            )
                        }

                        Button(
                            onClick = {
                                when {
                                    !hasPin -> formError = "Tap the map or use GPS to set a delivery pin."
                                    houseNumber.isBlank() -> formError = "Enter your house, flat, or shop number."
                                    street.isBlank() -> formError = "Enter your street or locality in Barua Sagar."
                                    !pinCode.matches(Regex("[1-9][0-9]{5}")) -> formError = "Enter a valid six-digit PIN code."
                                    else -> {
                                        val address = SavedAddress(
                                            id = editingId ?: "addr_${UUID.randomUUID()}",
                                            label = selectedLabel,
                                            houseNumber = houseNumber.trim(),
                                            street = street.trim(),
                                            landmark = landmark.trim(),
                                            pinCode = pinCode.trim(),
                                            latitude = pinLat,
                                            longitude = pinLng,
                                            isWithinBoundary = withinBoundary
                                        )
                                        onSaveAddress(address)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_address_btn")
                        ) {
                            Text(
                                text = if (editingId == null) "Save & Deliver Here" else "Update Saved Address",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Saved Addresses List
            if (savedAddresses.isNotEmpty()) {
                item(key = "saved_header") {
                    Text(
                        text = "Saved Addresses (${savedAddresses.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BwrBlack
                    )
                }

                items(savedAddresses, key = { it.id }) { addr ->
                    val isSelected = addr.id == activeAddressId
                    Surface(
                        color = BwrWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) BwrRed else BwrBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectAddress(addr.id)
                                onBack()
                            }
                            .testTag("saved_addr_${addr.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = when (addr.label) {
                                    AddressLabel.HOME -> Icons.Rounded.Home
                                    AddressLabel.WORK -> Icons.Rounded.Work
                                    AddressLabel.OTHER -> Icons.Rounded.LocationOn
                                },
                                contentDescription = addr.label.displayName,
                                tint = if (isSelected) BwrRed else BwrCharcoal,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = addr.label.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = BwrBlack
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = BwrRedSoft,
                                            shape = RoundedCornerShape(5.dp)
                                        ) {
                                            Text(
                                                text = "SELECTED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = BwrRed,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = addr.fullAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BwrMuted
                                )
                            }
                            IconButton(
                                onClick = {
                                    boundaryVerified = null
                                    revision++
                                    hasPin = true
                                    formError = null
                                    scope.launch { listState.animateScrollToItem(0) }
                                    editingId = addr.id
                                    houseNumber = addr.houseNumber
                                    street = addr.street
                                    landmark = addr.landmark
                                    pinCode = addr.pinCode
                                    selectedLabel = addr.label
                                    pinLat = addr.latitude
                                    pinLng = addr.longitude
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit address",
                                    tint = BwrCharcoal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (savedAddresses.size > 1) {
                                IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete address",
                                        tint = BwrMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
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
private fun RealDeliveryMap(pinLat: Double, pinLng: Double, onPinMoved: (Double,Double)->Unit, onRecenterClick: ()->Unit, modifier: Modifier = Modifier) {
 val context = LocalContext.current
 val callback by rememberUpdatedState(onPinMoved)
 val map = remember {
   org.osmdroid.config.Configuration.getInstance().userAgentValue = context.packageName
   MapView(context).apply {
     setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK)
     setMultiTouchControls(true)
     controller.setZoom(17.0)
     overlays.add(MapEventsOverlay(object: MapEventsReceiver {
       override fun singleTapConfirmedHelper(p:GeoPoint):Boolean { callback(p.latitude,p.longitude); return true }
       override fun longPressHelper(p:GeoPoint):Boolean = singleTapConfirmedHelper(p)
     }))
   }
 }
 val marker = remember { Marker(map).apply { setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM); isDraggable=true; setOnMarkerDragListener(object:Marker.OnMarkerDragListener {
 override fun onMarkerDrag(marker:Marker) {}
 override fun onMarkerDragStart(marker:Marker) {}
 override fun onMarkerDragEnd(marker:Marker) { callback(marker.position.latitude,marker.position.longitude) }
 }); map.overlays.add(this) } }
 LaunchedEffect(pinLat,pinLng) { val point=GeoPoint(pinLat,pinLng); marker.position=point; map.controller.setCenter(point); map.invalidate() }
 DisposableEffect(map) { map.onResume(); onDispose { map.onPause(); map.onDetach() } }
 Box(modifier.clipToBounds()) {
 AndroidView(factory={map},modifier=Modifier.fillMaxSize().clipToBounds())
 Text("© OpenStreetMap contributors",modifier=Modifier.align(Alignment.BottomStart).background(BwrWhite).padding(3.dp),style=MaterialTheme.typography.labelSmall)
 Surface(modifier=Modifier.align(Alignment.TopEnd).padding(8.dp),shape=RoundedCornerShape(24.dp),color=BwrWhite) { IconButton(onClick=onRecenterClick){Icon(Icons.Rounded.MyLocation,"Current location",tint=BwrRed)} }
 }
}
