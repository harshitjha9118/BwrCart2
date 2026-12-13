package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CartItem
import com.example.ui.components.AddOrQuantityStepper
import com.example.ui.components.EmptyStateView
import com.example.ui.components.VegNonVegIndicator
import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrBorder
import com.example.ui.theme.BwrCanvas
import com.example.ui.theme.BwrCharcoal
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrWhite
import com.example.ui.theme.VegGreen
import com.example.ui.theme.VegGreenSoft

@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    dietaryLabels: Map<String, Boolean?>,
    deliveryFeeInr: Int,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddMoreFromStore: (String) -> Unit,
    onBrowseExplore: () -> Unit,
    onProceedToCheckout: () -> Unit,
    bottomContentPadding: Dp
) {
    val itemCount = cartItems.sumOf { it.quantity }
    val subtotal = cartItems.sumOf { it.lineTotalInr }
    val deliveryCharge = if (cartItems.isNotEmpty()) deliveryFeeInr else 0
    val finalTotal = subtotal + deliveryCharge

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrCanvas)
    ) {
        Surface(color = BwrWhite, shadowElevation = 2.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column {
                    Text(
                        text = "Your Cart",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    Text(
                        text = when (itemCount) {
                            0 -> "Barua Sagar Express Delivery"
                            1 -> "1 item ready for checkout"
                            else -> "$itemCount items ready for checkout"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = BwrMuted
                    )
                }
            }
        }

        if (cartItems.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomContentPadding)
            ) {
                EmptyStateView(
                    icon = Icons.Rounded.ShoppingBag,
                    title = "Your BwrCart is empty",
                    subtitle = "Add fresh meals, Barua Sagar sweets, groceries, or stationery items to start an order.",
                    ctaLabel = "Explore Stores",
                    onCtaClick = onBrowseExplore
                )
            }
        } else {
            val storeId = cartItems.first().storeId
            val storeName = cartItems.first().storeName

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                item(key = "cart_store_header") {
                    Surface(
                        color = BwrWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BwrBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = BwrRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = storeName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BwrBlack
                                )
                            }
                            TextButton(onClick = { onAddMoreFromStore(storeId) }) {
                                Text(
                                    text = "+ Add More",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BwrRed
                                )
                            }
                        }
                    }
                }

                items(cartItems, key = { it.productId }) { item ->
                    Surface(
                        color = BwrWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BwrBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cart_item_${item.productId}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            AsyncImage(
                                model = item.imageUrl ?: item.fallbackImageRes,
                                placeholder = painterResource(id = item.fallbackImageRes),
                                error = painterResource(id = item.fallbackImageRes),
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    VegNonVegIndicator(isVeg = dietaryLabels[item.productId], size = 13.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = BwrBlack
                                    )
                                }
                                Text(
                                    text = "${item.packInfo}  •  ₹${item.unitPriceInr} each",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BwrMuted
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "₹${item.lineTotalInr}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BwrBlack
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                IconButton(
                                    onClick = { onRemoveItem(item.productId) },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("cart_remove_${item.productId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove item",
                                        tint = BwrMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                AddOrQuantityStepper(
                                    quantity = item.quantity,
                                    onAdd = { onUpdateQuantity(item.productId, +1) },
                                    onIncrement = { onUpdateQuantity(item.productId, +1) },
                                    onDecrement = { onUpdateQuantity(item.productId, -1) },
                                    testTagPrefix = "cart_${item.productId}"
                                )
                            }
                        }
                    }
                }

                item(key = "bill_summary") {
                    Surface(
                        color = BwrWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BwrBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Bill Details",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = BwrBlack
                            )
                            BillRow(label = "Item Subtotal", value = "₹$subtotal")
                            BillRow(label = "Barua Sagar Delivery Charge", value = "₹$deliveryCharge")
                            HorizontalDivider(color = BwrBorder)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "To Pay (Cash on Delivery)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BwrBlack
                                )
                                Text(
                                    text = "₹$finalTotal",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BwrRed
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                color = VegGreenSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = VegGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Pay cash on delivery",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = VegGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = BwrWhite,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomContentPadding)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column {
                        Text(
                            text = "₹$finalTotal",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = BwrBlack
                        )
                        Text(
                            text = "TOTAL • COD",
                            style = MaterialTheme.typography.labelSmall,
                            color = BwrMuted
                        )
                    }
                    Button(
                        onClick = onProceedToCheckout,
                        colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 13.dp),
                        modifier = Modifier.testTag("proceed_checkout_btn")
                    ) {
                        Text(
                            text = "Proceed to Checkout",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BillRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = BwrCharcoal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = BwrBlack
        )
    }
}
