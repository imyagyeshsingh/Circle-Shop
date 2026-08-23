package com.example.shop.ui.screens.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import com.example.shop.model.CartItem
import com.example.shop.model.FootwearProduct
import com.example.shop.ui.components.ExoPlayerPool
import com.example.shop.ui.components.LocalVideoPlayerPool
import com.example.shop.ui.components.VideoPlayer
import kotlinx.coroutines.launch

@UnstableApi
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: FootwearProduct,
    isLiked: Boolean,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToCart: (CartItem) -> Unit,
    onBuyNow: (CartItem) -> Unit,
    onSaveForLater: (CartItem) -> Unit,
    onShowMessage: (String) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    
    // Initialize ExoPlayerPool for the screen
    val playerPool = remember { ExoPlayerPool(context) }
    DisposableEffect(playerPool) {
        onDispose { playerPool.releaseAll() }
    }

    // Optimized media lists and video detection - strictly remembered
    val mediaUrls = remember(product.imageUrls, product.videoUrls) { product.imageUrls + product.videoUrls }
    val videoUrlsSet = remember(product.videoUrls) { product.videoUrls.toSet() }
    val pagerState = rememberPagerState(pageCount = { mediaUrls.size })
    
    var selectedSize by remember { mutableStateOf("") }

    CompositionLocalProvider(LocalVideoPlayerPool provides playerPool) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(product.brand, maxLines = 1) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { /* Share */ }) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                        }
                        IconButton(onClick = onToggleLike) {
                            Icon(
                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Wishlist",
                                tint = if (isLiked) Color.Red else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    val finalSize = if (product.sizes.isEmpty()) "One Size" else selectedSize
                                    if (product.sizes.isNotEmpty() && selectedSize.isEmpty()) {
                                        onShowMessage("Please select a size first")
                                    } else {
                                        onAddToCart(CartItem(product, finalSize))
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD814), contentColor = Color.Black) // Yellow like Amazon
                            ) {
                                Text("Add to Cart", fontWeight = FontWeight.Bold)
                            }
                            
                            Button(
                                onClick = {
                                    val finalSize = if (product.sizes.isEmpty()) "One Size" else selectedSize
                                    if (product.sizes.isNotEmpty() && selectedSize.isEmpty()) {
                                        onShowMessage("Please select a size first")
                                    } else {
                                        onBuyNow(CartItem(product, finalSize))
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFB641B)) // Flipkart Orange
                            ) {
                                Text("Buy Now", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        
                        Spacer(Modifier.height(8.dp))
                        
                        TextButton(
                            onClick = {
                                val finalSize = if (product.sizes.isEmpty()) "One Size" else selectedSize
                                if (product.sizes.isNotEmpty() && selectedSize.isEmpty()) {
                                    onShowMessage("Please select a size first")
                                } else {
                                    onSaveForLater(CartItem(product, finalSize))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Save, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save for Later", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(scrollState)
            ) {
                // Media Gallery with Pager
                Box(modifier = Modifier.fillMaxWidth().height(350.dp).background(Color.White)) {
                    if (mediaUrls.isNotEmpty()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            key = { index -> if (index < mediaUrls.size) mediaUrls[index] else index },
                            beyondViewportPageCount = 1
                        ) { page ->
                            val url = mediaUrls.getOrNull(page)
                            if (url != null) {
                                // Use derivedStateOf to isolate isPlaying changes to the item scope
                                val isPlayingState = remember(pagerState, page) { 
                                    derivedStateOf { pagerState.currentPage == page } 
                                }
                                MediaPagerItem(
                                    url = url,
                                    isVideo = videoUrlsSet.contains(url),
                                    isPlayingState = isPlayingState,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        
                        // Isolated Page Indicator
                        PageIndicator(
                            pagerState = pagerState,
                            totalPages = mediaUrls.size,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    } else {
                        // Placeholder when no media exists
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "No Media Available",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No Media Available",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                
                if (mediaUrls.isNotEmpty()) {
                    // Thumbnails below main viewer
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = mediaUrls,
                            key = { _, url -> url }
                        ) { index, url ->
                            // Use derivedStateOf to isolate selection changes
                            val isSelectedState = remember(pagerState, index) { 
                                derivedStateOf { pagerState.currentPage == index } 
                            }
                            
                            val onClick = remember(index, pagerState, scope) {
                                { 
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                    Unit
                                }
                            }
                            
                            ThumbnailItem(
                                url = url,
                                isSelectedState = isSelectedState,
                                isVideo = videoUrlsSet.contains(url),
                                onClick = onClick
                            )
                        }
                    }
                }

                // Product Details
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "₹${product.discountPrice}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "₹${product.originalPrice}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "${product.discountPercentage}% OFF",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFF388E3C), // Success Green
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    Spacer(Modifier.height(16.dp))
                    
                    if (product.sizes.isNotEmpty()) {
                        Text(
                            text = "Select Size",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Spacer(Modifier.height(8.dp))
                        
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(items = product.sizes) { size: String ->
                                val isSelected = selectedSize == size
                                Surface(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clickable { selectedSize = size },
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = size,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        
                        Spacer(Modifier.height(24.dp))
                    }
                    
                    Text(
                        text = "Description",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    Text(
                        text = product.description.ifBlank { "No description available for this product." },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 24.sp
                    )
                    
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun MediaPagerItem(
    url: String,
    isVideo: Boolean,
    isPlayingState: State<Boolean>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (isVideo) {
            VideoPlayer(
                videoUrl = url,
                isPlaying = isPlayingState.value,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun PageIndicator(
    pagerState: PagerState,
    totalPages: Int,
    modifier: Modifier = Modifier
) {
    val currentPage by remember { derivedStateOf { pagerState.currentPage } }
    Surface(
        modifier = modifier.padding(16.dp),
        color = Color.Black.copy(alpha = 0.5f),
        shape = CircleShape
    ) {
        Text(
            text = "${currentPage + 1} / $totalPages",
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ThumbnailItem(
    url: String,
    isSelectedState: State<Boolean>,
    isVideo: Boolean,
    onClick: () -> Unit
) {
    val isSelected = isSelectedState.value
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .padding(if (isSelected) 2.dp else 0.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        if (isVideo) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(20.dp)
                    .background(Color.Black.copy(0.4f), CircleShape)
            )
        }
    }
}
