package `in`.bwrcart.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.bwrcart.admin.ui.AdminUiState
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.core.ui.CoreEmptyState
import `in`.bwrcart.core.ui.CoreStatusBadge
import `in`.bwrcart.core.ui.OsmMapMarker
import `in`.bwrcart.core.ui.OsmMapView
import `in`.bwrcart.core.ui.OsmPinStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminRidersScreen(
    uiState: AdminUiState,
    onRefresh: () -> Unit,
    onCreateRider: (String, String, String, String, String, () -> Unit) -> Unit,
    onSetRiderActive: (String, Boolean) -> Unit,
    onRemoveRiderAccess: (String) -> Unit,
    bottomContentPadding: Dp
) {
    var tab by remember { mutableStateOf("LIST") }
    var showCreateSheet by remember { mutableStateOf(false) }

    val summaries = uiState.riderFinanceSummaries

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Riders & Live Fleet", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                        Text("Managed via server-side Edge Function • Real GPS status", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh fleet")
                        }
                        Button(
                            onClick = { showCreateSheet = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("admin_add_rider_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Rider", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tab == "LIST", onClick = { tab = "LIST" }, label = { Text("Riders (${summaries.size})") })
                    FilterChip(selected = tab == "MAP", onClick = { tab = "MAP" }, label = { Text("Live Rider Map") })
                }
            }
        }

        if (tab == "MAP") {
            val markers = remember(summaries, uiState.shops) {
                buildList {
                    uiState.shops.forEach { s ->
                        add(OsmMapMarker("shop_${s.id}", s.latitude, s.longitude, s.name, "Shop", OsmPinStyle.SHOP))
                    }
                    summaries.forEach { rf ->
                        val live = rf.live
                        if (live?.latitude != null && live.longitude != null) {
                            val stale = GeoUtils.isLocationStale(live.updatedAt)
                            val label = if (live.isOnline && !stale) "Online (Fresh GPS)" else "Stale / Offline"
                            add(
                                OsmMapMarker(
                                    id = "rider_${rf.profile.id}",
                                    lat = live.latitude!!,
                                    lng = live.longitude!!,
                                    title = rf.profile.fullName,
                                    snippet = "$label • ${GeoUtils.formatLocalTimestamp(live.updatedAt)}",
                                    style = if (live.isOnline && !stale) OsmPinStyle.RIDER_LIVE else OsmPinStyle.RIDER_STALE
                                )
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
                    .padding(bottom = bottomContentPadding)
            ) {
                Surface(color = CoreColors.GreenSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Green = Fresh Online Rider GPS • Grey = Stale/Offline (>5 min) • Black = Shops",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CoreColors.Green,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OsmMapView(
                    centerLat = GeoUtils.BARUA_SAGAR_LAT,
                    centerLng = GeoUtils.BARUA_SAGAR_LNG,
                    zoomLevel = 14.2,
                    markers = markers,
                    polygonPoints = uiState.boundaryPolygon,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            }
        } else {
            if (summaries.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(bottom = bottomContentPadding)) {
                    CoreEmptyState(
                        icon = Icons.Rounded.DeliveryDining,
                        title = "No delivery partners yet",
                        subtitle = "Create authorized Barua Sagar rider accounts securely via the admin Edge Function.",
                        actionLabel = "Add First Rider",
                        onAction = { showCreateSheet = true }
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding + 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(summaries, key = { it.profile.id }) { rf ->
                        val isFreshOnline = rf.live?.isOnline == true && !GeoUtils.isLocationStale(rf.live.updatedAt)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rf.profile.fullName.ifBlank { "Unnamed Rider" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                        Text("${rf.profile.email.orEmpty()} • +91 ${rf.profile.phone.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    CoreStatusBadge(
                                        text = when {
                                            !rf.profile.isActive -> "DEACTIVATED"
                                            isFreshOnline -> "ONLINE"
                                            else -> "OFFLINE"
                                        },
                                        background = if (isFreshOnline) CoreColors.GreenSoft else CoreColors.RedSoft,
                                        foreground = if (isFreshOnline) CoreColors.Green else CoreColors.Red
                                    )
                                }
                                Text(
                                    text = "Deliveries: ${rf.completedDeliveries} • Pending Payout: ₹${rf.pendingPayoutInr} • Outstanding COD: ₹${rf.outstandingCodInr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { onSetRiderActive(rf.profile.id, !rf.profile.isActive) }) {
                                        Text(if (rf.profile.isActive) "Deactivate" else "Activate", color = CoreColors.Red)
                                    }
                                    TextButton(onClick = { onRemoveRiderAccess(rf.profile.id) }) {
                                        Text("Revoke Access", color = CoreColors.RedDark)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var vehicle by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { showCreateSheet = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Create Delivery Partner Account", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                Text("Provisioned server-side via Supabase Edge Function `manage-rider`.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Rider Email *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Initial Password (min 8) *") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it.filter(Char::isDigit).take(10) }, label = { Text("10-Digit Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("Vehicle Info (e.g. Bike UP-93)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Button(
                    enabled = !uiState.isBusyAction && name.isNotBlank() && email.contains("@") && password.length >= 8 && phone.matches(Regex("[0-9]{10}")),
                    onClick = {
                        onCreateRider(name, email, password, phone, vehicle) {
                            showCreateSheet = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Create Rider Account")
                }
            }
        }
    }
}
