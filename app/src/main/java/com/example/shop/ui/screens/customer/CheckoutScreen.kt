package com.example.shop.ui.screens.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.shop.model.CartItem
import com.example.shop.model.DeliveryAddress
import com.example.shop.util.calculateDeliveryCharge
import com.example.shop.util.calculateOrderTotal
import com.example.shop.util.calculateSubtotal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cartItems: List<CartItem>,
    addresses: List<DeliveryAddress>,
    onBack: () -> Unit,
    onAddAddress: () -> Unit,
    onPlaceOrder: (DeliveryAddress, String) -> Unit
) {
    var currentStep by rememberSaveable { mutableIntStateOf(1) }
    var selectedAddress by rememberSaveable { mutableStateOf<DeliveryAddress?>(null) }
    var selectedPaymentMethod by rememberSaveable { mutableStateOf("Cash on Delivery") }

    // Hoisted scroll states for each step to preserve position if navigating between steps
    val addressListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val summaryListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val paymentListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    // Handle system back button for internal steps
    BackHandler {
        if (currentStep > 1) {
            currentStep--
        } else {
            onBack()
        }
    }

    LaunchedEffect(addresses) {
        if (selectedAddress == null || addresses.none { it.id == selectedAddress?.id }) {
            selectedAddress = addresses.find { it.isDefault } ?: addresses.firstOrNull()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout") },
                navigationIcon = {
                    IconButton(onClick = { if (currentStep > 1) currentStep-- else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepItem(1, "Address", currentStep >= 1)
                HorizontalDivider(
                    modifier = Modifier.width(40.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                StepItem(2, "Order Summary", currentStep >= 2)
                HorizontalDivider(
                    modifier = Modifier.width(40.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                StepItem(3, "Payment", currentStep >= 3)
            }

            Spacer(Modifier.height(8.dp))

            when (currentStep) {
                1 -> AddressSelectionStep(
                    addresses = addresses,
                    selectedAddress = selectedAddress,
                    onAddressSelected = { selectedAddress = it },
                    onAddAddress = onAddAddress,
                    onContinue = { if (selectedAddress != null) currentStep = 2 },
                    listState = addressListState
                )
                2 -> OrderSummaryStep(
                    cartItems = cartItems,
                    onContinue = { currentStep = 3 },
                    listState = summaryListState
                )
                3 -> PaymentSelectionStep(
                    cartItems = cartItems,
                    selectedMethod = selectedPaymentMethod,
                    onMethodSelected = { selectedPaymentMethod = it },
                    onPlaceOrder = { selectedAddress?.let { onPlaceOrder(it, selectedPaymentMethod) } },
                    listState = paymentListState
                )
            }
        }
    }
}

@Composable
fun StepItem(step: Int, label: String, isActive: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier.size(24.dp),
            shape = RoundedCornerShape(12.dp),
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = step.toString(), 
                    color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, 
                    fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            fontSize = 12.sp
        )
    }
}

@Composable
fun AddressSelectionStep(
    addresses: List<DeliveryAddress>,
    selectedAddress: DeliveryAddress?,
    onAddressSelected: (DeliveryAddress) -> Unit,
    onAddAddress: () -> Unit,
    onContinue: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (addresses.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "No delivery address saved",
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Add an address to continue checkout",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onAddAddress) {
                        Text("Add Address")
                    }
                }
            }
        } else {
            LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
                items(addresses, key = { it.id }) { address ->
                    AddressItem(
                        address = address,
                        isSelected = selectedAddress?.id == address.id,
                        onClick = { onAddressSelected(address) }
                    )
                }
                item {
                    TextButton(
                        onClick = onAddAddress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Text("+ Add a new address")
                    }
                }
            }
        }

        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            enabled = selectedAddress != null
        ) {
            Text("DELIVER HERE")
        }
    }
}

@Composable
fun OrderSummaryStep(
    cartItems: List<CartItem>,
    onContinue: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
            items(cartItems) { item ->
                SummaryItem(item)
            }
        }

        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("CONTINUE")
        }
    }
}

@Composable
fun SummaryItem(item: CartItem) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 1.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            AsyncImage(
                model = item.product.imageUrls.firstOrNull(),
                contentDescription = null,
                modifier = Modifier.size(60.dp).background(Color.White, RoundedCornerShape(4.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(item.product.name, fontWeight = FontWeight.Medium, maxLines = 1)
                Text("Size: ${item.selectedSize} | Qty: ${item.quantity}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("₹${item.product.discountPrice}", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AddressItem(address: DeliveryAddress, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 1.dp)
            .clickable { onClick() },
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Icon(
                imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = address.fullName, 
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${address.addressLine1}, ${address.addressLine2 ?: ""}", 
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${address.locality}, ${address.district}, ${address.state} - ${address.pincode}", 
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Phone: ${address.phoneNumber}", 
                    fontSize = 14.sp, 
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun PaymentSelectionStep(
    cartItems: List<CartItem>,
    selectedMethod: String,
    onMethodSelected: (String) -> Unit,
    onPlaceOrder: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val methods = listOf("UPI", "Wallets", "Credit / Debit / ATM Card", "Net Banking", "Cash on Delivery")
    val subtotal = calculateSubtotal(cartItems)
    val delivery = calculateDeliveryCharge(subtotal)
    val total = subtotal + delivery

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Price Details", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal")
                            Text("₹${"%.2f".format(subtotal)}")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery")
                            Text(if (delivery == 0.0) "FREE" else "₹${"%.2f".format(delivery)}")
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Amount", fontWeight = FontWeight.Bold)
                            Text("₹${"%.2f".format(total)}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            items(methods, key = { it }) { method ->
                PaymentMethodItem(
                    method = method,
                    isSelected = selectedMethod == method,
                    onClick = { onMethodSelected(method) }
                )
            }
        }

        Button(
            onClick = onPlaceOrder,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFB641B))
        ) {
            Text("CONFIRM ORDER", color = Color.White)
        }
    }
}

@Composable
fun PaymentMethodItem(method: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 1.dp)
            .clickable { onClick() },
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = method,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
