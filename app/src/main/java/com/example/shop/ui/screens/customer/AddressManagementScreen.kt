package com.example.shop.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shop.model.DeliveryAddress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressManagementScreen(
    mobile: String,
    addresses: List<DeliveryAddress>,
    onAddAddress: (DeliveryAddress, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) -> Unit,
    onDeleteAddress: (String, onFailure: (Exception) -> Unit) -> Unit,
    onBack: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddAddressDialog(
            mobile = mobile,
            isFirstAddress = addresses.isEmpty(),
            onDismiss = { showAddDialog = false },
            onSave = { address ->
                onAddAddress(
                    address,
                    {
                        showAddDialog = false
                        Toast.makeText(context, "Address saved", Toast.LENGTH_SHORT).show()
                    },
                    { error ->
                        Toast.makeText(context, error.message ?: "Failed to save address", Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved Addresses") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text("+")
            }
        }
    ) { padding ->
        if (addresses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Text("No saved addresses", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { showAddDialog = true }) {
                        Text("Add Address")
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                items(addresses, key = { it.id }) { address ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Text(
                                        address.fullName, 
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (address.isDefault) {
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                "DEFAULT",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "${address.addressLine1}, ${address.locality}",
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${address.district}, ${address.state} - ${address.pincode}",
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Phone: ${address.phoneNumber}", 
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                onDeleteAddress(address.id) { error ->
                                    Toast.makeText(context, error.message ?: "Delete failed", Toast.LENGTH_LONG).show()
                                }
                            }) {
                                Icon(
                                    Icons.Default.Delete, 
                                    contentDescription = "Delete", 
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAddressDialog(
    mobile: String,
    isFirstAddress: Boolean,
    onDismiss: () -> Unit,
    onSave: (DeliveryAddress) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var addressLine1 by remember { mutableStateOf("") }
    var locality by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(mobile) }
    var isDefault by remember { mutableStateOf(isFirstAddress) }
    var error by remember { mutableStateOf("") }
    
    var showLocationDialog by remember { mutableStateOf(false) }

    if (showLocationDialog) {
        LocationSelectionDialog(
            onDismiss = { showLocationDialog = false },
            onLocationSelected = { s, d, l ->
                state = s
                district = d
                locality = l
                showLocationDialog = false
            },
            initialState = state,
            initialDistrict = district,
            initialLocality = locality
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Address") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(addressLine1, { addressLine1 = it }, label = { Text("Address (House No, Building, Street)") }, modifier = Modifier.fillMaxWidth())
                
                // Location Selector
                Box(modifier = Modifier.fillMaxWidth().clickable { showLocationDialog = true }) {
                    OutlinedTextField(
                        value = if (state.isNotBlank()) "$locality, $district, $state".trimStart(',', ' ') else "",
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Locality, District, State *") },
                        trailingIcon = { Icon(Icons.Default.Map, null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                OutlinedTextField(
                    pincode,
                    { if (it.length <= 6) pincode = it },
                    label = { Text("Pincode") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    phone,
                    { if (it.length <= 10) phone = it },
                    label = { Text("Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isDefault = !isDefault },
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("Set as default address", color = MaterialTheme.colorScheme.onSurface)
                }
                if (error.isNotEmpty()) {
                    Text(
                        error, 
                        color = MaterialTheme.colorScheme.error, 
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (fullName.isBlank() || addressLine1.isBlank() || locality.isBlank() || district.isBlank() || state.isBlank() || pincode.length != 6 || phone.length != 10) {
                    error = "Please fill all fields correctly"
                } else {
                    onSave(
                        DeliveryAddress(
                            userId = mobile,
                            fullName = fullName.trim(),
                            addressLine1 = addressLine1.trim(),
                            locality = locality.trim(),
                            district = district.trim(),
                            state = state.trim(),
                            pincode = pincode.trim(),
                            phoneNumber = phone.trim(),
                            isDefault = isDefault
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
