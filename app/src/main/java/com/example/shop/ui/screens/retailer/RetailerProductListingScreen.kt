package com.example.shop.ui.screens.retailer

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.shop.model.FootwearProduct
import com.example.shop.model.Order
import com.example.shop.model.ShopProfile
import com.example.shop.ui.components.ProductCardShimmer
import com.example.shop.ui.viewmodel.RetailerViewModel
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RetailerProductListingScreen(
    modifier: Modifier = Modifier,
    shopProfile: ShopProfile,
    mobile: String,
    themePreference: String,
    onThemeChange: (String) -> Unit,
    onLogout: () -> Unit,
    retailerViewModel: RetailerViewModel = viewModel()
) {
    val context = LocalContext.current
    var isAddingProduct by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    
    // High-performance background data streams
    val orders by retailerViewModel.orders.collectAsState()
    val products by retailerViewModel.products.collectAsState()
    val isLoading by retailerViewModel.loading.collectAsState()

    // Professional scroll state management like Amazon
    val productsListState = rememberLazyListState()
    val ordersListState = rememberLazyListState()

    BackHandler(enabled = isAddingProduct) {
        isAddingProduct = false
    }

    // Initialize high-speed parallel data observation
    LaunchedEffect(mobile) {
        retailerViewModel.startObservingData(mobile)
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("App Theme") },
            text = {
                Column {
                    ThemeOptionRow("Light Mode", "light", themePreference == "light", onThemeChange)
                    ThemeOptionRow("Dark Mode", "dark", themePreference == "dark", onThemeChange)
                    ThemeOptionRow("System Default", "system", themePreference == "system", onThemeChange)
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Close") }
            }
        )
    }

    if (isAddingProduct) {
        AddProductScreen(
            shopProfile = shopProfile,
            retailerMobile = mobile,
            onBack = { isAddingProduct = false }
        )
    } else {
        Scaffold(
            modifier = modifier,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(shopProfile.shopName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Retailer Dashboard", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showThemeDialog = true }) { Icon(Icons.Default.Palette, null) }
                        IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.ShoppingCart, null) },
                        label = { Text("Products") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { 
                            BadgedBox(badge = { if (orders.isNotEmpty()) Badge { Text(orders.size.toString()) } }) {
                                Icon(Icons.Outlined.ShoppingBag, null)
                            }
                        },
                        label = { Text("Orders") }
                    )
                }
            },
            floatingActionButton = {
                if (selectedTab == 0) {
                    FloatingActionButton(
                        onClick = { isAddingProduct = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) { Icon(Icons.Default.Add, null) }
                }
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding)) {
                if (selectedTab == 0) {
                    ProductsTab(products, isLoading, productsListState)
                } else {
                    OrdersTab(orders, isLoading, retailerViewModel, mobile, ordersListState)
                }
            }
        }
    }
}

@Composable
fun ProductsTab(products: List<FootwearProduct>, loading: Boolean, listState: LazyListState) {
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()

    if (loading && products.isEmpty()) {
        LazyColumn(contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(5) { ProductCardShimmer() }
        }
    } else if (products.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No products added yet. Tap + to add.")
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "business_overview") {
                BusinessOverviewCard(products)
            }

            items(products, key = { it.id }) { product ->
                RetailerProductCard(product, context, db)
            }
        }
    }
}

@Composable
fun BusinessOverviewCard(products: List<FootwearProduct>) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.width(12.dp))
                Text("Business Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatSummaryItem("Views", products.sumOf { it.viewCount }, Icons.Outlined.RemoveRedEye)
                StatSummaryItem("In Cart", products.sumOf { it.cartCount }, Icons.Default.ShoppingCart)
                StatSummaryItem("Wishlist", products.sumOf { it.wishlistCount }, Icons.Outlined.FavoriteBorder)
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatSummaryItem("Saved", products.sumOf { it.saveCount }, Icons.Outlined.BookmarkAdd)
                StatSummaryItem("Orders", products.sumOf { it.orderCount }, Icons.Outlined.ShoppingBag)
                Box(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun RetailerProductCard(product: FootwearProduct, context: android.content.Context, db: FirebaseFirestore) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (product.imageUrls.isNotEmpty()) {
                    AsyncImage(
                        model = product.imageUrls.first(),
                        contentDescription = product.name,
                        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(product.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(product.brand, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    Text("₹${product.price}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
                IconButton(onClick = { shareProduct(product, context) }) {
                    Icon(Icons.Default.Share, null, tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { deleteProduct(product, db, context) }) {
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ProductStatItem("Views", product.viewCount, Icons.Outlined.RemoveRedEye)
                ProductStatItem("Cart", product.cartCount, Icons.Default.ShoppingCart)
                ProductStatItem("Wishlist", product.wishlistCount, Icons.Outlined.FavoriteBorder)
                ProductStatItem("Saved", product.saveCount, Icons.Outlined.BookmarkAdd)
                ProductStatItem("Orders", product.orderCount, Icons.Outlined.ShoppingBag)
            }
        }
    }
}

private fun shareProduct(product: FootwearProduct, context: android.content.Context) {
    val shareText = "Check out my product: ${product.name}\nPrice: ₹${product.price}\n\nImages:\n${product.imageUrls.joinToString("\n")}"
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Product"))
}

private fun deleteProduct(product: FootwearProduct, db: FirebaseFirestore, context: android.content.Context) {
    db.collection("products").document(product.id).delete()
        .addOnSuccessListener { Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show() }
}

@Composable
fun OrdersTab(orders: List<Order>, loading: Boolean, viewModel: RetailerViewModel, retailerMobile: String, listState: LazyListState) {
    if (loading && orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No orders received yet.")
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(orders, key = { it.id }) { order ->
                RetailerOrderCard(order, retailerMobile) { newStatus, trackingId ->
                    viewModel.updateOrderStatus(order.id, newStatus, trackingId)
                }
            }
        }
    }
}

@Composable
fun RetailerOrderCard(order: Order, retailerMobile: String, onStatusUpdate: (String, String?) -> Unit) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    val retailerItems = order.items.filter { it.retailerMobile == retailerMobile }
    val orderTotalForRetailer = retailerItems.sumOf { ((it.discountPriceAtPurchase as? Number)?.toDouble() ?: 0.0) * it.quantity }
    
    var showTrackingDialog by remember { mutableStateOf(false) }
    var trackingIdInput by remember { mutableStateOf("") }

    if (showTrackingDialog) {
        AlertDialog(
            onDismissRequest = { showTrackingDialog = false },
            title = { Text("Ship Order") },
            text = {
                Column {
                    Text("Enter tracking ID/Information for this shipment:")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = trackingIdInput,
                        onValueChange = { trackingIdInput = it },
                        placeholder = { Text("Tracking ID or Shipping Details") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onStatusUpdate("Shipped", trackingIdInput)
                    showTrackingDialog = false
                }) { Text("Ship Now") }
            },
            dismissButton = { TextButton(onClick = { showTrackingDialog = false }) { Text("Cancel") } }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Order #${order.id.takeLast(8).uppercase()}", fontWeight = FontWeight.Bold)
                    Text(dateFormat.format(Date(order.orderDate)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    color = when (order.orderStatus) {
                        "Pending" -> Color(0xFFFBC02D)
                        "Confirmed" -> Color(0xFF1976D2)
                        "Shipped" -> Color(0xFFFFA000)
                        "Delivered" -> Color(0xFF388E3C)
                        "Cancelled" -> Color(0xFFD32F2F)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        order.orderStatus,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            retailerItems.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    AsyncImage(
                        model = item.productImage,
                        contentDescription = null,
                        modifier = Modifier.size(50.dp).clip(RoundedCornerShape(4.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.productName, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text("Size: ${item.selectedSize} | Qty: ${item.quantity}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("₹${item.discountPriceAtPurchase}", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            order.deliveryAddress?.let { address ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Deliver to:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(address.fullName, fontSize = 13.sp)
                        Text("${address.addressLine1}, ${address.addressLine2 ?: ""}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${address.locality}, ${address.district}, ${address.state} - ${address.pincode}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Phone: ${address.phoneNumber}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
            }

            if (!order.trackingId.isNullOrBlank()) {
                Text("Tracking ID: ${order.trackingId}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Payment Method:", style = MaterialTheme.typography.bodySmall)
                Text(order.paymentMethod, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Your Total:", fontWeight = FontWeight.Bold)
                Text("₹${"%.2f".format(orderTotalForRetailer)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }

            Spacer(Modifier.height(16.dp))

            if (order.orderStatus != "Delivered" && order.orderStatus != "Cancelled") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val nextStatus = when (order.orderStatus) {
                        "Pending" -> "Confirmed"
                        "Confirmed" -> "Shipped"
                        "Shipped" -> "Delivered"
                        else -> null
                    }
                    
                    if (nextStatus != null) {
                        Button(onClick = { if (nextStatus == "Shipped") showTrackingDialog = true else onStatusUpdate(nextStatus, null) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                            Text("Mark as $nextStatus")
                        }
                    }
                    
                    if (order.orderStatus == "Pending" || order.orderStatus == "Confirmed") {
                        OutlinedButton(onClick = { onStatusUpdate("Cancelled", null) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeOptionRow(label: String, value: String, isSelected: Boolean, onSelect: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onSelect(value) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = isSelected, onClick = { onSelect(value) })
        Spacer(Modifier.width(8.dp))
        Text(label, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun StatSummaryItem(label: String, count: Long, icon: ImageVector) {
    Column(modifier = Modifier.padding(4.dp), horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
        }
        Text(count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
fun ProductStatItem(label: String, count: Long, icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
        Icon(icon, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(count.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
    }
}
