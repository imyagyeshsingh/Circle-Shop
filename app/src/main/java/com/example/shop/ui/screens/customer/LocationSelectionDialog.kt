package com.example.shop.ui.screens.customer

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.shop.data.indiaStates
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

@Composable
fun LocationSelectionDialog(
    onDismiss: () -> Unit,
    onLocationSelected: (state: String, district: String, locality: String) -> Unit,
    initialState: String = "",
    initialDistrict: String = "",
    initialLocality: String = ""
) {
    var selectedState by remember { mutableStateOf(initialState) }
    var selectedDistrict by remember { mutableStateOf(initialDistrict) }
    var selectedLocality by remember { mutableStateOf(initialLocality) }
    
    // Step-by-step navigation state
    var viewState by remember { 
        mutableStateOf(
            if (initialState.isBlank() || initialState == "India") "state" 
            else if (initialDistrict.isBlank()) "district" 
            else "locality"
        ) 
    }

    // Function to handle going back one step in location selection
    val handleBack = {
        if (viewState == "locality") {
            viewState = "district"
        } else if (viewState == "district") {
            viewState = "state"
        } else {
            onDismiss()
        }
    }

    // Intercept system back button for internal navigation
    BackHandler(enabled = true) {
        handleBack()
    }
    
    var searchQuery by remember { mutableStateOf("") }
    val localities = remember { mutableStateListOf<String>() }
    var isLoadingLocalities by remember { mutableStateOf(false) }

    // Fetch localities dynamically from existing product data
    LaunchedEffect(viewState, selectedState, selectedDistrict) {
        if (viewState == "locality" && selectedState != "India" && selectedState.isNotBlank()) {
            isLoadingLocalities = true
            try {
                val snapshot = FirebaseFirestore.getInstance().collection("products")
                    .whereEqualTo("state", selectedState)
                    .whereEqualTo("district", selectedDistrict)
                    .get().await()
                
                val uniqueLocalities = snapshot.documents.mapNotNull { it.getString("locality") }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()
                
                localities.clear()
                localities.addAll(uniqueLocalities)
            } catch (e: Exception) {
                Log.e("LocationDialog", "Error fetching localities", e)
            } finally {
                isLoadingLocalities = false
            }
        }
    }

    Dialog(
        onDismissRequest = { handleBack() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header with back navigation and clear option
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (viewState != "state") {
                        IconButton(onClick = { 
                            handleBack()
                            searchQuery = ""
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    
                    Text(
                        text = when(viewState) {
                            "state" -> "Select State"
                            "district" -> "Select District"
                            else -> "Select Locality"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    
                    TextButton(onClick = { onLocationSelected("India", "India", "") }) {
                        Text("Clear All")
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.onBackground)
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { 
                        Text(
                            when(viewState) {
                                "state" -> "Search State..."
                                "district" -> "Search District in $selectedState..."
                                else -> "Search Locality in $selectedDistrict..."
                            }
                        ) 
                    },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, null)
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(Modifier.height(16.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (isLoadingLocalities && viewState == "locality") {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            when (viewState) {
                                "state" -> {
                                    item {
                                        ListItem(
                                            headlineContent = { Text("All India", fontWeight = FontWeight.Bold) },
                                            leadingContent = { Icon(Icons.Default.Public, null, tint = MaterialTheme.colorScheme.primary) },
                                            modifier = Modifier.clickable { onLocationSelected("India", "India", "") }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                    
                                    val filteredStates = indiaStates.keys.filter { it.contains(searchQuery, true) }.sorted()
                                    items(filteredStates) { state ->
                                        ListItem(
                                            headlineContent = { Text(state) },
                                            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                                            modifier = Modifier.clickable {
                                                selectedState = state
                                                viewState = "district"
                                                searchQuery = ""
                                            }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                                "district" -> {
                                    val filteredDistricts = (indiaStates[selectedState] ?: emptyList())
                                        .filter { it.contains(searchQuery, true) }.sorted()
                                    
                                    items(filteredDistricts) { district ->
                                        ListItem(
                                            headlineContent = { Text(district) },
                                            supportingContent = { Text(selectedState, style = MaterialTheme.typography.labelSmall) },
                                            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                                            modifier = Modifier.clickable {
                                                selectedDistrict = district
                                                viewState = "locality"
                                                searchQuery = ""
                                            }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                                "locality" -> {
                                    item {
                                        ListItem(
                                            headlineContent = { Text("All in $selectedDistrict", fontWeight = FontWeight.Bold) },
                                            modifier = Modifier.clickable { onLocationSelected(selectedState, selectedDistrict, "") }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }

                                    val filteredLocalities = localities.filter { it.contains(searchQuery, true) }
                                    items(filteredLocalities) { loc ->
                                        ListItem(
                                            headlineContent = { Text(loc) },
                                            modifier = Modifier.clickable { 
                                                selectedLocality = loc
                                                onLocationSelected(selectedState, selectedDistrict, loc) 
                                            },
                                            trailingContent = {
                                                if (selectedLocality == loc) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }

                                    if (searchQuery.isNotBlank() && !localities.any { it.equals(searchQuery.trim(), true) }) {
                                        item {
                                            ListItem(
                                                headlineContent = { Text("Use \"${searchQuery.trim()}\"") },
                                                supportingContent = { Text("Set this as your locality in $selectedDistrict") },
                                                leadingContent = { Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary) },
                                                modifier = Modifier.clickable {
                                                    onLocationSelected(selectedState, selectedDistrict, searchQuery.trim())
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
