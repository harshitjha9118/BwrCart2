package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CartItem
import com.example.data.model.Product
import com.example.data.model.Store
import com.example.ui.components.AddOrQuantityStepper
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FloatingCartSummaryBar
import com.example.ui.components.VegNonVegIndicator
import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrBorder
import com.example.ui.theme.BwrCanvas
import com.example.ui.theme.BwrCharcoal
import com.example.ui.theme.BwrHint
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrWhite
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.VegGreen
import com.example.ui.theme.VegGreenSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreDetailScreen(
    store: Store,
    products: List<Product>,
    cartItems: List<CartItem>,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddProduct: (Product) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onViewCart: () -> Unit
) {
    var cheapest by remember { mutableStateOf(false) }
    var menuSearch by remember { mutableStateOf("") }
    var vegOnly by remember { mutableStateOf(false) }
    var selectedProductForSheet by remember { mutableStateOf<Product?>(null) }
    val collapsedSections = remember { mutableStateMapOf<String, Boolean>() }

    val cartQtyMap = remember(cartItems) { cartItems.associate { it.productId to it.quantity } }
    val totalCartItems = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val cartSubtotal = remember(cartItems) { cartItems.sumOf { it.lineTotalInr } }

    val groupedMenu = remember(products, menuSearch, vegOnly, cheapest) {
        val q = menuSearch.trim().lowercase()
        products
            .filter { p ->
                val vegOk = !vegOnly || p.isVeg == true
                val queryOk = q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.description.lowercase().contains(q) ||
                    p.menuSection.lowercase().contains(q)
                vegOk && queryOk
            }
            .sortedBy { if (cheapest) it.priceInr else 0 }
            .groupBy { it.menuSection }
    }

    Box(modifier = Modifier.fillMaxSize().background(BwrCanvas)) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = if (totalCartItems > 0) 104.dp else 28.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "store_hero") {
                Box(modifier = Modifier.fillMaxWidth().height(216.dp)) {
                    AsyncImage(
                        model = store.remoteCoverUrl ?: store.coverImageRes,
                        placeholder = painterResource(id = store.coverImageRes),
                        error = painterResource(id = store.coverImageRes),
                        contentDescription = store.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent, Color.Black.copy(alpha = 0.72f)))
                        )
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = BwrWhite.copy(alpha = 0.94f),
                            modifier = Modifier.size(40.dp).testTag("store_back_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = BwrBlack, modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(
                            onClick = onToggleFavorite,
                            shape = CircleShape,
                            color = BwrWhite.copy(alpha = 0.94f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite store",
                                    tint = if (isFavorite) BwrRed else BwrBlack,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Surface(color = if (store.isOpen) VegGreen else NonVegRed, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = if (store.isOpen) "OPEN FOR DELIVERY" else "CURRENTLY CLOSED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BwrWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(store.name, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), color = BwrWhite)
                        Text(store.tags.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = BwrWhite.copy(alpha = 0.9f))
                    }
                }
            }

            item(key = "store_info_and_search") {
                Surface(color = BwrWhite, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Menu  ·  ${products.size} items", fontWeight = FontWeight.Bold, color = BwrBlack,
                                style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            FilterChip(cheapest, { cheapest = !cheapest }, { Text("Lowest price") })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = BwrRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(store.address.ifBlank { store.locality }, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = BwrCharcoal)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = BwrCanvas,
                                border = BorderStroke(1.dp, BwrBorder),
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Search menu", tint = BwrMuted, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.weight(1f)) {
                                        if (menuSearch.isEmpty()) Text("Search in menu…", style = MaterialTheme.typography.bodySmall, color = BwrHint)
                                        BasicTextField(
                                            value = menuSearch,
                                            onValueChange = { menuSearch = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = BwrBlack),
                                            cursorBrush = SolidColor(BwrRed),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (menuSearch.isNotEmpty()) {
                                        IconButton(onClick = { menuSearch = "" }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = BwrMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            if (!store.isPureVeg && products.any { it.isVeg == true }) {
                                FilterChip(
                                    selected = vegOnly,
                                    onClick = { vegOnly = !vegOnly },
                                    label = { Text("Veg Only", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VegGreenSoft, selectedLabelColor = VegGreen),
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (groupedMenu.isEmpty()) {
                item(key = "menu_empty") {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "No items available",
                        subtitle = "Products added to this shop in BwrCart Admin will appear here automatically."
                    )
                }
            } else {
                groupedMenu.forEach { (sectionTitle, sectionProducts) ->
                    val isCollapsed = collapsedSections[sectionTitle] == true
                    item(key = "section_$sectionTitle") {
                        Surface(
                            color = BwrWhite,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).clickable { collapsedSections[sectionTitle] = !isCollapsed }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text("$sectionTitle (${sectionProducts.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = BwrBlack)
                                Icon(if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess, contentDescription = "Toggle", tint = BwrCharcoal)
                            }
                        }
                    }
                    if (!isCollapsed) {
                        items(sectionProducts, key = { it.id }) { product ->
                            Surface(color = BwrWhite) {
                                Column {
                                    LiveProductMenuRow(
                                        product = product,
                                        storeOpen = store.isOpen,
                                        quantity = cartQtyMap[product.id] ?: 0,
                                        onOpenDetails = { selectedProductForSheet = product },
                                        onAdd = { onAddProduct(product) },
                                        onIncrement = { onUpdateCartQty(product.id, +1) },
                                        onDecrement = { onUpdateCartQty(product.id, -1) }
                                    )
                                    HorizontalDivider(color = BwrBorder, thickness = 0.7.dp, modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (totalCartItems > 0) {
            FloatingCartSummaryBar(
                itemCount = totalCartItems,
                subtotalInr = cartSubtotal,
                storeName = cartItems.firstOrNull()?.storeName ?: store.name,
                onViewCart = onViewCart,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            )
        }
    }

    val detailProduct = selectedProductForSheet
    if (detailProduct != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val qtyInCart = cartQtyMap[detailProduct.id] ?: 0
        ModalBottomSheet(
            onDismissRequest = { selectedProductForSheet = null },
            sheetState = sheetState,
            containerColor = BwrWhite,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp).padding(bottom = 20.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(16.dp))) {
                    AsyncImage(
                        model = detailProduct.remoteImageUrl ?: detailProduct.fallbackImageRes,
                        placeholder = painterResource(id = detailProduct.fallbackImageRes),
                        error = painterResource(id = detailProduct.fallbackImageRes),
                        contentDescription = detailProduct.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VegNonVegIndicator(isVeg = detailProduct.isVeg, size = 15.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(detailProduct.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = BwrBlack)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("${detailProduct.packInfo.ifBlank { detailProduct.menuSection }}", style = MaterialTheme.typography.labelMedium, color = BwrMuted)
                Spacer(modifier = Modifier.height(10.dp))
                Text(detailProduct.description.ifBlank { "Freshly fulfilled from ${store.name}." }, style = MaterialTheme.typography.bodyMedium, color = BwrCharcoal)
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("₹${detailProduct.priceInr}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = BwrBlack)
                    if (!store.isOpen || !detailProduct.isAvailable) {
                        Text("Unavailable", color = NonVegRed, style = MaterialTheme.typography.labelLarge)
                    } else if (qtyInCart > 0) {
                        AddOrQuantityStepper(
                            quantity = qtyInCart,
                            onAdd = { onAddProduct(detailProduct) },
                            onIncrement = { onUpdateCartQty(detailProduct.id, +1) },
                            onDecrement = { onUpdateCartQty(detailProduct.id, -1) }
                        )
                    } else {
                        Button(
                            onClick = {
                                onAddProduct(detailProduct)
                                selectedProductForSheet = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Add Item • ₹${detailProduct.priceInr}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveProductMenuRow(
    product: Product,
    storeOpen: Boolean,
    quantity: Int,
    onOpenDetails: () -> Unit,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDetails).padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
            VegNonVegIndicator(isVeg = product.isVeg, size = 15.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(product.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BwrBlack)
            Spacer(modifier = Modifier.height(3.dp))
            Text("₹${product.priceInr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = BwrBlack)
            if (product.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(product.description, style = MaterialTheme.typography.bodySmall, color = BwrMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!product.isAvailable) {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Out of stock", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NonVegRed)
            }
        }
        Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.width(114.dp).height(114.dp)) {
            AsyncImage(
                model = product.remoteImageUrl ?: product.fallbackImageRes,
                placeholder = painterResource(id = product.fallbackImageRes),
                error = painterResource(id = product.fallbackImageRes),
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.align(Alignment.TopCenter).size(102.dp).clip(RoundedCornerShape(14.dp))
            )
            if (storeOpen && product.isAvailable) {
                AddOrQuantityStepper(
                    quantity = quantity,
                    onAdd = onAdd,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    testTagPrefix = "menu_${product.id}",
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
