package com.example.shop.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shop.model.ShopProfile
import com.example.shop.ui.screens.customer.LocationSelectionDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopOnboardingScreen(modifier: Modifier = Modifier, onComplete: (ShopProfile) -> Unit) {
    var shopName by remember { mutableStateOf("") }
    var shopAddress by remember { mutableStateOf("") }
    var selectedState by remember { mutableStateOf("") }
    var selectedDistrict by remember { mutableStateOf("") }
    var locality by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var gstNumber by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    var showLocationDialog by remember { mutableStateOf(false) }

    if (showLocationDialog) {
        LocationSelectionDialog(
            onDismiss = { showLocationDialog = false },
            onLocationSelected = { state, district, loc ->
                selectedState = state
                selectedDistrict = district
                locality = loc
                showLocationDialog = false
            },
            initialState = selectedState,
            initialDistrict = selectedDistrict,
            initialLocality = locality
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Icon(
                imageVector = Icons.Default.ShoppingCart,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Retailer Registration",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Complete your shop profile to continue",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    OnboardingField(shopName, { shopName = it; errorMessage = "" }, "Shop Name *", Icons.Default.Home)
                    OnboardingField(shopAddress, { shopAddress = it; errorMessage = "" }, "Shop Address *", Icons.Default.LocationOn)
                    
                    // Unified Location Selector (Replaces State/District/Locality individual fields)
                    Box(modifier = Modifier.fillMaxWidth().clickable { showLocationDialog = true }) {
                        OutlinedTextField(
                            value = if (selectedState.isNotBlank() && selectedDistrict.isNotBlank()) {
                                "$locality, $selectedDistrict, $selectedState".trimStart(',', ' ')
                            } else "",
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Shop Location (State, District, Locality) *") },
                            trailingIcon = { Icon(Icons.Default.Map, null) },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    OnboardingField(pincode, { if (it.length <= 6) pincode = it; errorMessage = "" }, "Pincode *", Icons.Default.Info, KeyboardType.Number)
                    OnboardingField(contactNumber, { if (it.length <= 10) contactNumber = it; errorMessage = "" }, "Contact Number *", Icons.Default.Phone, KeyboardType.Phone)
                    OnboardingField(email, { email = it; errorMessage = "" }, "Business Email", Icons.Default.Email)
                    OnboardingField(category, { category = it; errorMessage = "" }, "Category", Icons.AutoMirrored.Filled.List)
                    OnboardingField(gstNumber, { gstNumber = it }, "GST Number (Optional)", Icons.Default.CheckCircle)
                    
                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                        onClick = {
                            if (shopName.isNotBlank() && shopAddress.isNotBlank() && selectedState.isNotBlank() && selectedDistrict.isNotBlank() && locality.isNotBlank() && pincode.length == 6 && contactNumber.length == 10) {
                                onComplete(ShopProfile(shopName, shopAddress, selectedState, selectedDistrict, locality, pincode, contactNumber, gstNumber, email, category))
                            } else {
                                errorMessage = "Please fill all mandatory fields correctly."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Create Profile", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun OnboardingField(
    value: String, 
    onValueChange: (String) -> Unit, 
    label: String, 
    icon: ImageVector, 
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true
    )
}
