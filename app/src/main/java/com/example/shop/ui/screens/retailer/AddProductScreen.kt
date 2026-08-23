package com.example.shop.ui.screens.retailer

import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.shop.model.FootwearProduct
import com.example.shop.model.ShopProfile
import com.example.shop.util.parsePrice
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "AddProductScreen"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddProductScreen(shopProfile: ShopProfile, retailerMobile: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var sizesInput by rememberSaveable { mutableStateOf("6, 7, 8, 9, 10") }
    
    val categoryOptions = listOf("Sneakers", "Running", "Formal", "Casual", "Sandals", "Boots", "Sports")
    var selectedCategory by rememberSaveable { mutableStateOf(shopProfile.category.ifBlank { "Casual" }) }

    // Uris are harder to save automatically, but we can save them as strings if needed.
    // For now, keeping them as remember to avoid complexity unless user specifically wants them saved.
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedVideoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    var isSaving by rememberSaveable { mutableStateOf(false) }
    var uploadStatus by rememberSaveable { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val combined = (selectedImageUris + uris).distinct()
            if (combined.size > 5) {
                Toast.makeText(context, "You can select up to 5 images", Toast.LENGTH_SHORT).show()
                selectedImageUris = combined.take(5)
            } else {
                selectedImageUris = combined
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(2)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val combined = (selectedVideoUris + uris).distinct()
            if (combined.size > 2) {
                Toast.makeText(context, "You can select up to 2 videos", Toast.LENGTH_SHORT).show()
                selectedVideoUris = combined.take(2)
            } else {
                selectedVideoUris = combined
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Product") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product Name") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text("Brand") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text("Price (₹)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Spacer(Modifier.height(16.dp))

            // Category Selection UI
            Text(
                "Select Category",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoryOptions.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = cat,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Product Photos (Min 2, Max 5)",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectedImageUris) { uri ->
                    Box(modifier = Modifier.size(100.dp)) {
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { selectedImageUris = selectedImageUris - uri },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(24.dp)
                                .background(Color.Black.copy(0.6f), RoundedCornerShape(12.dp))
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (selectedImageUris.size < 5) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .clickable { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Add Photo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Product Videos (Max 2, Optional)",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectedVideoUris) { uri ->
                    Box(modifier = Modifier.size(100.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { selectedVideoUris = selectedVideoUris - uri },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(24.dp)
                                .background(Color.Black.copy(0.6f), RoundedCornerShape(12.dp))
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (selectedVideoUris.size < 2) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .clickable { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Add Video",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = sizesInput,
                onValueChange = { sizesInput = it },
                label = { Text("Available Sizes (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            if (isSaving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    uploadStatus,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(16.dp))
            }

            Button(
                onClick = {
                    if (name.isBlank() || price.isBlank()) {
                        Toast.makeText(context, "Name and Price are required", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (parsePrice(price) == null || (parsePrice(price) ?: 0.0) <= 0.0) {
                        Toast.makeText(context, "Enter a valid price", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (selectedImageUris.size < 2) {
                        Toast.makeText(context, "At least 2 photos are required", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isSaving = true
                    scope.launch {
                        try {
                            if (FirebaseAuth.getInstance().currentUser == null) {
                                throw Exception("User session not found. Please log in again.")
                            }

                            val cloudinaryApi = com.example.shop.data.api.CloudinaryApi.create()
                            val cloudinaryRepository = com.example.shop.data.repository.CloudinaryRepository(cloudinaryApi)

                            val imageUrls = mutableListOf<String>()
                            val videoUrls = mutableListOf<String>()

                            try {
                                // Upload Images
                                for ((index, uri) in selectedImageUris.withIndex()) {
                                    var success = false
                                    var retries = 3
                                    var lastError: Exception? = null
                                    while (!success && retries > 0) {
                                        try {
                                            uploadStatus = "Uploading photo ${index + 1}/${selectedImageUris.size}... (0%)"
                                            val response = cloudinaryRepository.uploadMedia(context, uri, isImage = true) { progress ->
                                                val percent = (progress * 100).toInt()
                                                uploadStatus = "Uploading photo ${index + 1}/${selectedImageUris.size}... ($percent%)"
                                            }
                                            if (response.secureUrl.isNotEmpty()) {
                                                imageUrls.add(response.secureUrl)
                                                success = true
                                            } else {
                                                throw Exception("Empty secure_url returned")
                                            }
                                        } catch (e: Exception) {
                                            retries--
                                            lastError = e
                                            if (retries > 0) {
                                                uploadStatus = "Retrying photo ${index + 1}/${selectedImageUris.size}... ($retries attempts left)"
                                                kotlinx.coroutines.delay(1000)
                                            }
                                        }
                                    }
                                    if (!success) {
                                        throw Exception("Failed to upload photo ${index + 1}/${selectedImageUris.size}: ${lastError?.message}")
                                    }
                                }

                                // Upload Videos
                                for ((index, uri) in selectedVideoUris.withIndex()) {
                                    var success = false
                                    var retries = 3
                                    var lastError: Exception? = null
                                    while (!success && retries > 0) {
                                        try {
                                            uploadStatus = "Uploading video ${index + 1}/${selectedVideoUris.size}... (0%)"
                                            val response = cloudinaryRepository.uploadMedia(context, uri, isImage = false) { progress ->
                                                val percent = (progress * 100).toInt()
                                                uploadStatus = "Uploading video ${index + 1}/${selectedVideoUris.size}... ($percent%)"
                                            }
                                            if (response.secureUrl.isNotEmpty()) {
                                                videoUrls.add(response.secureUrl)
                                                success = true
                                            } else {
                                                throw Exception("Empty secure_url returned")
                                            }
                                        } catch (e: Exception) {
                                            retries--
                                            lastError = e
                                            if (retries > 0) {
                                                uploadStatus = "Retrying video ${index + 1}/${selectedVideoUris.size}... ($retries attempts left)"
                                                kotlinx.coroutines.delay(1000)
                                            }
                                        }
                                    }
                                    if (!success) {
                                        throw Exception("Failed to upload video ${index + 1}/${selectedVideoUris.size}: ${lastError?.message}")
                                    }
                                }
                            } catch (e: Exception) {
                                imageUrls.clear()
                                videoUrls.clear()
                                throw e
                            }

                            uploadStatus = "Saving product details..."
                            val product = FootwearProduct(
                                name = name.trim(),
                                brand = brand.trim(),
                                price = price.trim(),
                                originalPrice = price.trim(),
                                discountPrice = price.trim(),
                                discountPercentage = 0,
                                description = description.trim(),
                                imageUrls = imageUrls,
                                videoUrls = videoUrls,
                                category = selectedCategory,
                                sizes = sizesInput.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                retailerMobile = retailerMobile,
                                state = shopProfile.state,
                                district = shopProfile.district,
                                locality = shopProfile.locality,
                                timestamp = System.currentTimeMillis()
                            )

                            FirebaseFirestore.getInstance().collection("products").add(product).await()

                            isSaving = false
                            Toast.makeText(context, "Product Added successfully!", Toast.LENGTH_SHORT).show()
                            onBack()
                        } catch (e: Exception) {
                            isSaving = false
                            Log.e(TAG, "Failed to add product", e)
                            val errorMsg = e.localizedMessage ?: e.message ?: "Unknown Error"
                            Toast.makeText(context, "Failed to add product: $errorMsg", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isSaving) Text("Adding Product...")
                else Text("Save Product")
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
