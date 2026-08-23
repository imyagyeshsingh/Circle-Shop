package com.example.shop.ui.screens.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.shop.model.CartItem
import com.example.shop.util.calculateDeliveryCharge
import com.example.shop.util.calculateOrderTotal
import com.example.shop.util.calculateOriginalSubtotal
import com.example.shop.util.calculateSubtotal
import com.example.shop.util.parsePrice

@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    savedItems: List<CartItem> = emptyList(),
    onIncreaseQty: (CartItem) -> Unit,
    onDecreaseQty: (CartItem) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onSaveForLater: (CartItem) -> Unit,
    onMoveToCart: (CartItem) -> Unit,
    onRemoveSavedItem: (CartItem) -> Unit,
    onCheckout: () -> Unit,
    onShopNow: () -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    if (cartItems.isEmpty() && savedItems.isEmpty()) {
        EmptyCartView(onShopNow = onShopNow)
    } else {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                if (cartItems.isNotEmpty()) {
                    items(cartItems) { item ->
                        CartProductItem(
                            item = item,
                            onIncreaseQty = { onIncreaseQty(item) },
                            onDecreaseQty = { onDecreaseQty(item) },
                            onRemoveItem = { onRemoveItem(item) },
                            onSaveForLater = { onSaveForLater(item) }
                        )
                    }
                    
                    item {
                        CartPriceSummary(cartItems = cartItems)
                    }
                } else if (savedItems.isNotEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Your cart is empty", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                if (savedItems.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Text(
                                "Saved for Later (${savedItems.size})",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    items(savedItems) { item ->
                        SavedProductItem(
                            item = item,
                            onMoveToCart = { onMoveToCart(item) },
                            onRemove = { onRemoveSavedItem(item) }
                        )
                    }
                }
            }
            
            if (cartItems.isNotEmpty()) {
                // Bottom Checkout Bar
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val total = calculateOrderTotal(cartItems)
                            Text(
                                text = "₹${"%.2f".format(total)}", 
                                fontWeight = FontWeight.Bold, 
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "View Price Details", 
                                color = MaterialTheme.colorScheme.primary, 
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = onCheckout,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFB641B)) // Flipkart Orange
                        ) {
                            Text("Proceed to Checkout", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CartProductItem(
    item: CartItem,
    onIncreaseQty: () -> Unit,
    onDecreaseQty: () -> Unit,
    onRemoveItem: () -> Unit,
    onSaveForLater: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Product Image
                AsyncImage(
                    model = item.product.imageUrls.firstOrNull(),
                    contentDescription = null,
                    modifier = Modifier.size(80.dp).background(Color.White, RoundedCornerShape(4.dp)),
                    contentScale = ContentScale.Crop
                )
                
                Spacer(Modifier.width(16.dp))
                
                // Product Info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.product.name, 
                        maxLines = 2, 
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Size: ${item.selectedSize}", 
                        color = MaterialTheme.colorScheme.onSurfaceVariant, 
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Seller: Local Retailer", 
                        color = MaterialTheme.colorScheme.onSurfaceVariant, 
                        fontSize = 12.sp
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "₹${item.product.discountPrice}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "₹${item.product.originalPrice}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            textDecoration = TextDecoration.LineThrough
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${item.product.discountPercentage}% Off",
                            color = Color(0xFF388E3C),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Spacer(Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Quantity Selector
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDecreaseQty,
                        enabled = item.quantity > 1,
                        modifier = Modifier
                            .size(28.dp)
                            .border(
                                width = 1.dp, 
                                color = if (item.quantity > 1) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), 
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove, 
                            contentDescription = null, 
                            modifier = Modifier.size(16.dp),
                            tint = if (item.quantity > 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = item.quantity.toString(),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onIncreaseQty,
                        modifier = Modifier.size(28.dp).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Add, 
                            null, 
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                
                Row {
                    // Save for later
                    TextButton(onClick = onSaveForLater) {
                        Icon(
                            Icons.Outlined.BookmarkAdd, 
                            null, 
                            modifier = Modifier.size(18.dp), 
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "SAVE FOR LATER", 
                            color = MaterialTheme.colorScheme.onSurface, 
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    // Remove Button
                    TextButton(onClick = onRemoveItem) {
                        Icon(
                            Icons.Default.Delete, 
                            null, 
                            modifier = Modifier.size(18.dp), 
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "REMOVE", 
                            color = MaterialTheme.colorScheme.onSurface, 
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SavedProductItem(
    item: CartItem,
    onMoveToCart: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 1.dp),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = item.product.imageUrls.firstOrNull(),
                    contentDescription = null,
                    modifier = Modifier.size(80.dp).background(Color.White, RoundedCornerShape(4.dp)),
                    contentScale = ContentScale.Crop
                )
                
                Spacer(Modifier.width(16.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.product.name, 
                        maxLines = 2, 
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Size: ${item.selectedSize}", 
                        color = MaterialTheme.colorScheme.onSurfaceVariant, 
                        fontSize = 12.sp
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    Text(
                        text = "₹${item.product.discountPrice}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            
            Spacer(Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Button(
                    onClick = onMoveToCart,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("Move to Cart")
                }
                Spacer(Modifier.width(16.dp))
                OutlinedButton(
                    onClick = onRemove,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("Remove")
                }
            }
        }
    }
}

@Composable
fun CartPriceSummary(cartItems: List<CartItem>) {
    val totalOriginal = calculateOriginalSubtotal(cartItems)
    val totalDiscounted = calculateSubtotal(cartItems)
    val discountAmount = totalOriginal - totalDiscounted
    val deliveryCharges = calculateDeliveryCharge(totalDiscounted)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "PRICE DETAILS", 
                fontWeight = FontWeight.Bold, 
                color = MaterialTheme.colorScheme.onSurfaceVariant, 
                fontSize = 14.sp
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
            
            PriceRow("Price (${cartItems.size} items)", "₹${"%.2f".format(totalOriginal)}")
            PriceRow("Discount", "-₹${"%.2f".format(discountAmount)}", textColor = Color(0xFF388E3C))
            PriceRow("Delivery Charges", if (deliveryCharges == 0.0) "FREE" else "₹${"%.2f".format(deliveryCharges)}", 
                textColor = if (deliveryCharges == 0.0) Color(0xFF388E3C) else MaterialTheme.colorScheme.onSurface)
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Total Amount", 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "₹${"%.2f".format(totalDiscounted + deliveryCharges)}", 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            
            Spacer(Modifier.height(8.dp))
            Text(
                text = "You will save ₹${"%.2f".format(discountAmount)} on this order",
                color = Color(0xFF388E3C),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun PriceRow(label: String, value: String, textColor: Color? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(text = value, fontSize = 14.sp, color = textColor ?: MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun EmptyCartView(onShopNow: () -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.ShoppingCart, 
                null, 
                modifier = Modifier.size(100.dp), 
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Your cart is empty!", 
                fontWeight = FontWeight.Bold, 
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Add items to it now.", 
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onShopNow) {
                Text("Shop Now")
            }
        }
    }
}
