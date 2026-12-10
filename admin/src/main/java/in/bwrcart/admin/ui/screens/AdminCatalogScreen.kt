package `in`.bwrcart.admin.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import `in`.bwrcart.admin.ui.AdminUiState
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.ProductDto
import `in`.bwrcart.core.model.ShopDto
import `in`.bwrcart.core.ui.CoreColors
import `in`.bwrcart.core.ui.CoreEmptyState
import `in`.bwrcart.core.ui.CoreStatusBadge
import `in`.bwrcart.core.ui.OsmMapMarker
import `in`.bwrcart.core.ui.OsmMapView
import `in`.bwrcart.core.ui.OsmPinStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCatalogScreen(
    uiState: AdminUiState,
    onSaveShop: (
        shopId: String?, name: String, serviceTab: String, category: String, description: String,
        phone: String, address: String, locality: String, lat: Double, lng: Double,
        isPureVeg: Boolean, isOpen: Boolean, isActive: Boolean, logoBytes: ByteArray?, coverBytes: ByteArray?,
        existingLogoUrl: String?, existingCoverUrl: String?, onSaved: () -> Unit
    ) -> Unit,
    onToggleShopOpen: (ShopDto) -> Unit,
    onToggleShopActive: (ShopDto) -> Unit,
    onSaveProduct: (
        productId: String?, shopId: String, name: String, category: String, description: String,
        packInfo: String, priceInr: Int, isVeg: Boolean, isAvailable: Boolean, isActive: Boolean,
        imageBytes: ByteArray?, existingImageUrl: String?, onSaved: () -> Unit
    ) -> Unit,
    onToggleProductStock: (ProductDto) -> Unit,
    onBulkStockUpdate: (String, Boolean) -> Unit,
    bottomContentPadding: Dp
) {
    var tab by remember { mutableStateOf("SHOPS") }
    var editingShop by remember { mutableStateOf<ShopDto?>(null) }
    var creatingShop by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductDto?>(null) }
    var creatingProduct by remember { mutableStateOf(false) }
    var selectedShopFilterId by remember { mutableStateOf<String?>(null) }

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
                        Text("Shops & Products", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                        Text("Live Barua Sagar catalog • Photo Picker uploads to Supabase", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { if (tab == "SHOPS") creatingShop = true else creatingProduct = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("admin_catalog_add_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (tab == "SHOPS") "Add Shop" else "Add Item", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tab == "SHOPS", onClick = { tab = "SHOPS" }, label = { Text("Shops (${uiState.shops.size})") })
                    FilterChip(selected = tab == "PRODUCTS", onClick = { tab = "PRODUCTS" }, label = { Text("Products (${uiState.products.size})") })
                }
            }
        }

        if (tab == "SHOPS") {
            if (uiState.shops.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(bottom = bottomContentPadding)) {
                    CoreEmptyState(
                        icon = Icons.Rounded.Storefront,
                        title = "No shops added yet",
                        subtitle = "Create restaurants, sweets shops, grocery stores, and stationery shops for Barua Sagar.",
                        actionLabel = "Add First Shop",
                        onAction = { creatingShop = true }
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding + 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(uiState.shops, key = { it.id }) { shop ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!shop.coverUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = shop.coverUrl,
                                            contentDescription = shop.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(shop.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                        Text("${shop.serviceTab} • ${shop.category} • ${shop.locality}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingShop = shop }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit shop", tint = CoreColors.Red)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CoreStatusBadge(
                                        text = if (shop.isOpen) "OPEN" else "CLOSED",
                                        background = if (shop.isOpen) CoreColors.GreenSoft else CoreColors.RedSoft,
                                        foreground = if (shop.isOpen) CoreColors.Green else CoreColors.Red
                                    )
                                    CoreStatusBadge(
                                        text = if (shop.isActive) "ACTIVE" else "DEACTIVATED",
                                        background = MaterialTheme.colorScheme.surfaceVariant,
                                        foreground = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    TextButton(onClick = { onToggleShopOpen(shop) }) {
                                        Text(if (shop.isOpen) "Close" else "Open", color = CoreColors.Red)
                                    }
                                    TextButton(onClick = { onToggleShopActive(shop) }) {
                                        Text(if (shop.isActive) "Deactivate" else "Activate")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filteredProducts = remember(uiState.products, selectedShopFilterId) {
                if (selectedShopFilterId == null) uiState.products
                else uiState.products.filter { it.shopId == selectedShopFilterId }
            }
            val shopNames = remember(uiState.shops) { uiState.shops.associate { it.id to it.name } }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (selectedShopFilterId != null) {
                    item(key = "bulk_stock_row") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { onBulkStockUpdate(selectedShopFilterId!!, true) }, modifier = Modifier.weight(1f)) {
                                Text("All In Stock")
                            }
                            OutlinedButton(onClick = { onBulkStockUpdate(selectedShopFilterId!!, false) }, modifier = Modifier.weight(1f)) {
                                Text("All Out of Stock", color = CoreColors.Red)
                            }
                        }
                    }
                }
                if (filteredProducts.isEmpty()) {
                    item(key = "empty_products") {
                        CoreEmptyState(
                            icon = Icons.Rounded.Inventory2,
                            title = "No products yet",
                            subtitle = "Add food items, sweets, groceries, or stationery items to your Barua Sagar shops.",
                            actionLabel = "Add Product",
                            onAction = { creatingProduct = true }
                        )
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { prod ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                if (!prod.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = prod.imageUrl,
                                        contentDescription = prod.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                    Text("${shopNames[prod.shopId] ?: "Shop"} • ₹${prod.priceInr} • ${prod.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = prod.isAvailable, onCheckedChange = { onToggleProductStock(prod) })
                                IconButton(onClick = { editingProduct = prod }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit product", tint = CoreColors.Red)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Shop Create / Edit Bottom Sheet with Android Photo Picker + OSM Pin Picker
    if (creatingShop || editingShop != null) {
        val target = editingShop
        val context = LocalContext.current
        var name by remember(target?.id) { mutableStateOf(target?.name ?: "") }
        var serviceTab by remember(target?.id) { mutableStateOf(target?.serviceTab ?: "FOOD") }
        var category by remember(target?.id) { mutableStateOf(target?.category ?: "restaurants") }
        var description by remember(target?.id) { mutableStateOf(target?.description ?: "") }
        var phone by remember(target?.id) { mutableStateOf(target?.contactPhone ?: "") }
        var address by remember(target?.id) { mutableStateOf(target?.address ?: "") }
        var locality by remember(target?.id) { mutableStateOf(target?.locality ?: "Barua Sagar") }
        var lat by remember(target?.id) { mutableDoubleStateOf(target?.latitude ?: GeoUtils.BARUA_SAGAR_LAT) }
        var lng by remember(target?.id) { mutableDoubleStateOf(target?.longitude ?: GeoUtils.BARUA_SAGAR_LNG) }
        var isPureVeg by remember(target?.id) { mutableStateOf(target?.isPureVeg ?: true) }
        var coverBytes by remember(target?.id) { mutableStateOf<ByteArray?>(null) }

        val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                coverBytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
        }

        ModalBottomSheet(onDismissRequest = { creatingShop = false; editingShop = null }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(if (target == null) "Add Shop" else "Edit Shop", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Shop Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = serviceTab == "FOOD", onClick = { serviceTab = "FOOD"; category = "restaurants" }, label = { Text("Food") })
                    FilterChip(selected = serviceTab == "GROCERY", onClick = { serviceTab = "GROCERY"; category = "grocery" }, label = { Text("Grocery") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val cats = if (serviceTab == "FOOD") listOf("restaurants", "sweets", "snacks") else listOf("grocery", "stationery", "daily_needs")
                    cats.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                }
                OutlinedTextField(value = phone, onValueChange = { phone = it.filter(Char::isDigit).take(10) }, label = { Text("Shop Contact Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Shop Pickup Address *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())

                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (coverBytes != null) "Cover Photo Ready for Upload" else "Pick Shop Cover Photo")
                }

                Text("Tap map to set exact shop pickup pin", style = MaterialTheme.typography.labelMedium)
                OsmMapView(
                    centerLat = lat,
                    centerLng = lng,
                    zoomLevel = 15.0,
                    markers = listOf(OsmMapMarker("shop_pin", lat, lng, name.ifBlank { "Shop Pin" }, style = OsmPinStyle.SHOP)),
                    onMapTap = { tappedLat, tappedLng -> lat = tappedLat; lng = tappedLng },
                    modifier = Modifier.fillMaxWidth().height(170.dp)
                )

                Button(
                    enabled = !uiState.isBusyAction && name.isNotBlank() && address.isNotBlank(),
                    onClick = {
                        onSaveShop(
                            target?.id, name, serviceTab, category, description, phone, address, locality,
                            lat, lng, isPureVeg, target?.isOpen ?: true, target?.isActive ?: true,
                            null, coverBytes, target?.logoUrl, target?.coverUrl
                        ) {
                            creatingShop = false
                            editingShop = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Shop")
                }
            }
        }
    }

    // Product Create / Edit Bottom Sheet with Android Photo Picker
    if (creatingProduct || editingProduct != null) {
        val target = editingProduct
        val context = LocalContext.current
        var shopId by remember(target?.id) { mutableStateOf(target?.shopId ?: uiState.shops.firstOrNull()?.id.orEmpty()) }
        var name by remember(target?.id) { mutableStateOf(target?.name ?: "") }
        var category by remember(target?.id) { mutableStateOf(target?.category ?: "Main Menu") }
        var description by remember(target?.id) { mutableStateOf(target?.description ?: "") }
        var packInfo by remember(target?.id) { mutableStateOf(target?.packInfo ?: "") }
        var priceText by remember(target?.id) { mutableStateOf(target?.priceInr?.toString() ?: "") }
        var isVeg by remember(target?.id) { mutableStateOf(target?.isVeg ?: true) }
        var imageBytes by remember(target?.id) { mutableStateOf<ByteArray?>(null) }

        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                imageBytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
        }

        ModalBottomSheet(onDismissRequest = { creatingProduct = false; editingProduct = null }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(if (target == null) "Add Product" else "Edit Product", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                if (uiState.shops.isNotEmpty()) {
                    Text("Assign Shop", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        uiState.shops.take(4).forEach { s ->
                            FilterChip(selected = shopId == s.id, onClick = { shopId = s.id }, label = { Text(s.name.take(14)) })
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter(Char::isDigit) }, label = { Text("Price (INR) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Menu Section / Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = packInfo, onValueChange = { packInfo = it }, label = { Text("Pack Size (e.g. 500g, 1 plate)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())

                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (imageBytes != null) "Product Photo Ready for Upload" else "Pick Product Photo")
                }

                Button(
                    enabled = !uiState.isBusyAction && shopId.isNotBlank() && name.isNotBlank() && (priceText.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        onSaveProduct(
                            target?.id, shopId, name, category, description, packInfo,
                            priceText.toIntOrNull() ?: 1, isVeg, target?.isAvailable ?: true, target?.isActive ?: true,
                            imageBytes, target?.imageUrl
                        ) {
                            creatingProduct = false
                            editingProduct = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoreColors.Red),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Product")
                }
            }
        }
    }
}
