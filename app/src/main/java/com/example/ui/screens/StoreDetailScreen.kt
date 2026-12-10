package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AccessTime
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
import com.example.ui.theme.BwrRedSoft
import com.example.ui.theme.BwrWhite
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
    var menuSearch by remember { mutableStateOf("") }
    var vegOnly by remember { mutableStateOf(false) }
    var selectedProductForSheet by remember { mutableStateOf<Product?>(null) }
    val collapsedSections = remember { mutableStateMapOf<String, Boolean>() }

    val cartQtyMap = remember(cartItems) { cartItems.associate { it.productId to it.quantity } }
    val totalCartItems = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val cartSubtotal = remember(cartItems) { cartItems.sumOf { it.lineTotalInr } }

    val groupedMenu = remember(products, menuSearch, vegOnly) {
        val q = menuSearch.trim().lowercase()
        products
            .filter { p ->
                val vegOk = !vegOnly || p.isVeg
                val queryOk = q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.description.lowercase().contains(q) ||
                    p.menuSection.lowercase().contains(q)
                vegOk && queryOk
            }
            .groupBy { it.menuSection }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrCanvas)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                bottom = if (totalCartItems > 0) 104.dp else 28.dp
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero Cover Header
            item(key = "store_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                ) {
                    Image(
                        painter = painterResource(id = store.coverImageRes),
                        contentDescription = store.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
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
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("store_back_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = BwrBlack,
                                    modifier = Modifier.size(20.dp)
                                )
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

                    // Bottom Title Overlay
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Surface(
                            color = BwrRed,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "SAMPLE PREVIEW CATALOG",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BwrWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = store.name,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = BwrWhite
                        )
                        Text(
                            text = store.tags.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = BwrWhite.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // Store Info Card + Menu Search
            item(key = "store_info_and_search") {
                Surface(
                    color = BwrWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = BwrRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = store.locality,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = BwrCharcoal
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessTime,
                                    contentDescription = null,
                                    tint = VegGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = store.deliveryEstimateText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = VegGreen
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Search within menu + Veg toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = BwrCanvas,
                                border = BorderStroke(1.dp, BwrBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search menu",
                                        tint = BwrMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (menuSearch.isEmpty()) {
                                            Text(
                                                text = "Search in menu…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = BwrHint
                                            )
                                        }
                                        BasicTextField(
                                            value = menuSearch,
                                            onValueChange = { menuSearch = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = BwrBlack),
                                            cursorBrush = SolidColor(BwrRed),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("store_menu_search_input")
                                        )
                                    }
                                    if (menuSearch.isNotEmpty()) {
                                        IconButton(
                                            onClick = { menuSearch = "" },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear menu search",
                                                tint = BwrMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (!store.isPureVeg) {
                                FilterChip(
                                    selected = vegOnly,
                                    onClick = { vegOnly = !vegOnly },
                                    label = { Text("Veg Only", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VegGreenSoft,
                                        selectedLabelColor = VegGreen
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = vegOnly,
                                        borderColor = BwrBorder,
                                        selectedBorderColor = VegGreen
                                    ),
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
                        title = "No matching items",
                        subtitle = "No items matched \"$menuSearch\" in this store.",
                        ctaLabel = "Clear Search",
                        onCtaClick = {
                            menuSearch = ""
                            vegOnly = false
                        }
                    )
                }
            } else {
                groupedMenu.forEach { (sectionTitle, sectionProducts) ->
                    val isCollapsed = collapsedSections[sectionTitle] == true
                    item(key = "section_$sectionTitle") {
                        Surface(
                            color = BwrWhite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .clickable { collapsedSections[sectionTitle] = !isCollapsed }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "$sectionTitle (${sectionProducts.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BwrBlack
                                )
                                Icon(
                                    imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                    contentDescription = "Toggle section",
                                    tint = BwrCharcoal
                                )
                            }
                        }
                    }

                    if (!isCollapsed) {
                        items(sectionProducts, key = { it.id }) { product ->
                            Surface(color = BwrWhite) {
                                Column {
                                    ProductMenuRow(
                                        product = product,
                                        quantity = cartQtyMap[product.id] ?: 0,
                                        onOpenDetails = { selectedProductForSheet = product },
                                        onAdd = { onAddProduct(product) },
                                        onIncrement = { onUpdateCartQty(product.id, +1) },
                                        onDecrement = { onUpdateCartQty(product.id, -1) }
                                    )
                                    HorizontalDivider(
                                        color = BwrBorder,
                                        thickness = 0.7.dp,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Cart Summary Bar
        if (totalCartItems > 0) {
            FloatingCartSummaryBar(
                itemCount = totalCartItems,
                subtotalInr = cartSubtotal,
                storeName = cartItems.firstOrNull()?.storeName ?: store.name,
                onViewCart = onViewCart,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        }
    }

    // Product Details Bottom Sheet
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
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = detailProduct.imageRes),
                        contentDescription = detailProduct.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = BwrWhite.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            VegNonVegIndicator(isVeg = detailProduct.isVeg, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (detailProduct.isVeg) "Vegetarian • Sample Preview" else "Non-Veg • Sample Preview",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BwrBlack
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = detailProduct.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = BwrBlack
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${detailProduct.packInfo}  •  ${detailProduct.menuSection}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BwrMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = detailProduct.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BwrCharcoal
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "₹${detailProduct.samplePriceInr}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = BwrBlack
                        )
                        Text(
                            text = "Sample preview price • COD",
                            style = MaterialTheme.typography.labelSmall,
                            color = BwrMuted
                        )
                    }
                    if (qtyInCart > 0) {
                        AddOrQuantityStepper(
                            quantity = qtyInCart,
                            onAdd = { onAddProduct(detailProduct) },
                            onIncrement = { onUpdateCartQty(detailProduct.id, +1) },
                            onDecrement = { onUpdateCartQty(detailProduct.id, -1) },
                            testTagPrefix = "sheet_${detailProduct.id}"
                        )
                    } else {
                        Button(
                            onClick = {
                                onAddProduct(detailProduct)
                                selectedProductForSheet = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("sheet_add_to_cart_btn")
                        ) {
                            Text(
                                text = "Add Item • ₹${detailProduct.samplePriceInr}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductMenuRow(
    product: Product,
    quantity: Int,
    onOpenDetails: () -> Unit,
    onAdd: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("product_row_${product.id}")
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VegNonVegIndicator(isVeg = product.isVeg, size = 15.dp)
                if (product.isRecommended) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = BwrRedSoft,
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = "Popular",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BwrRed,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = BwrBlack
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "₹${product.samplePriceInr}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = BwrBlack
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "• ${product.packInfo}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BwrMuted
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = product.description,
                style = MaterialTheme.typography.bodySmall,
                color = BwrMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .width(114.dp)
                .height(114.dp)
        ) {
            Image(
                painter = painterResource(id = product.imageRes),
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(102.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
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
