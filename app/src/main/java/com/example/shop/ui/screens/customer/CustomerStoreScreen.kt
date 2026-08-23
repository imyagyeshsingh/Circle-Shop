@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.example.shop.ui.screens.customer

import android.os.Parcelable
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.shop.model.Order
import com.example.shop.model.OrderItem
import com.example.shop.model.ShopProfile
import com.example.shop.model.FootwearProduct
import com.example.shop.model.CartItem
import com.example.shop.ui.components.MarketplaceProductCard
import com.example.shop.ui.components.ProductCardShimmer
import com.example.shop.ui.components.PromotionalCarousel
import com.example.shop.ui.components.PromotionItem
import com.example.shop.ui.components.shimmer
import com.example.shop.ui.viewmodel.CustomerViewModel
import com.example.shop.util.calculateOrderTotal
import com.example.shop.util.parsePrice
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import com.example.shop.R

private enum class CustomerOverlay {
    None, Checkout, ProductDetail, Orders, Wishlist, Addresses, Help, FAQs, Terms, Privacy, ProductList
}

@Parcelize
data class BrandShortcut(val name: String, val imageUrl: String, val localRes: Int? = null) : Parcelable

@Composable
fun CustomerStoreScreen(
    modifier: Modifier = Modifier,
    mobile: String,
    onLogout: () -> Unit,
    themePreference: String,
    onThemeChange: (String) -> Unit,
    viewModel: CustomerViewModel = viewModel()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    
    val products by viewModel.products.collectAsState()
    val shops by viewModel.shops.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val savedForLater by viewModel.savedForLater.collectAsState()
    val wishlist by viewModel.wishlist.collectAsState()
    val addresses by viewModel.addresses.collectAsState()
    val orders by viewModel.orders.collectAsState()
    val productsLoading by viewModel.productsLoading.collectAsState()
    val productsError by viewModel.productsError.collectAsState()
    
    val sneakers by viewModel.sneakerProducts.collectAsState()
    val runningShoes by viewModel.runningProducts.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    
    fun showNotification(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var debouncedSearchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchFocused by rememberSaveable { mutableStateOf(false) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var userLocation by rememberSaveable { mutableStateOf("India") }
    var showLocationDialog by rememberSaveable { mutableStateOf(false) }
    
    var overlayStack by rememberSaveable { mutableStateOf(listOf(CustomerOverlay.None.name)) }
    val currentOverlay = remember(overlayStack) { CustomerOverlay.valueOf(overlayStack.last()) }
    
    var selectedProductId by rememberSaveable { mutableStateOf("") }
    var productListTitle by rememberSaveable { mutableStateOf("") }
    var productListFilterQuery by rememberSaveable { mutableStateOf("") }
    var productListFilterLocation by rememberSaveable { mutableStateOf("India") }

    var checkoutItems by rememberSaveable { mutableStateOf<List<CartItem>>(emptyList()) }
    var isFromCart by rememberSaveable { mutableStateOf(false) }

    val homeGridState = rememberLazyGridState()
    val categoriesGridState = rememberLazyGridState()
    val cartListState = rememberLazyListState()
    val accountListState = rememberLazyListState()
    val wishlistGridState = rememberLazyGridState()
    val ordersListState = rememberLazyListState()

    fun pushOverlay(overlay: CustomerOverlay) {
        overlayStack = overlayStack + overlay.name
    }

    fun popOverlay() {
        if (overlayStack.size > 1) {
            overlayStack = overlayStack.dropLast(1)
        }
    }

    fun openProductList(title: String, query: String = "", location: String = "India") {
        productListTitle = title
        productListFilterQuery = query
        productListFilterLocation = location
        pushOverlay(CustomerOverlay.ProductList)
    }

    // Mapping brands to your local drawable files.
    val trendingBrands = remember {
        listOf(
            BrandShortcut("Nike", "https://img.icons8.com/color/144/nike.png", R.drawable.nike),
            BrandShortcut("Adidas", "https://img.icons8.com/color/144/adidas-trefoil.png", R.drawable.adidas_logo),
            BrandShortcut("Puma", "https://img.icons8.com/color/144/puma.png", R.drawable.puma_logo), 
            BrandShortcut("Reebok", "https://img.icons8.com/color/144/reebok.png", R.drawable.reebok_logo),
            BrandShortcut("Skechers", "https://img.icons8.com/color/144/skechers.png", R.drawable.skechers_logo),
            BrandShortcut("Asics", "https://img.icons8.com/color/144/asics.png", R.drawable.asics_logo)
        )
    }

    val promoItems = remember {
        listOf(
            PromotionItem(
                imageUrl = "https://images.unsplash.com/photo-1600185365483-26d7a4cc7519",
                title = "Nike Air Max",
                subtitle = "Feel the comfort of air",
                discount = "30% OFF"
            ),
            PromotionItem(
                imageUrl = "https://images.unsplash.com/photo-1542291026-7eec264c27ff",
                title = "Adidas Ultraboost",
                subtitle = "Run like the wind",
                discount = "Up to 50% OFF"
            ),
            PromotionItem(
                imageUrl = "https://images.unsplash.com/photo-1460353581641-37baddab0fa2",
                title = "Sports Special",
                subtitle = "Best for your workouts",
                discount = "Buy 1 Get 1"
            )
        )
    }

    var showLocationAlert by rememberSaveable { mutableStateOf(false) }
    
    val shouldShowBackHandler = remember(overlayStack, isSearchFocused, searchQuery, selectedTab, homeGridState.firstVisibleItemIndex, categoriesGridState.firstVisibleItemIndex, cartListState.firstVisibleItemIndex, accountListState.firstVisibleItemIndex) {
        overlayStack.size > 1 || 
        isSearchFocused || 
        searchQuery.isNotEmpty() || 
        selectedTab != 0 || 
        (selectedTab == 0 && homeGridState.firstVisibleItemIndex > 0) ||
        (selectedTab == 1 && categoriesGridState.firstVisibleItemIndex > 0) ||
        (selectedTab == 2 && cartListState.firstVisibleItemIndex > 0) ||
        (selectedTab == 3 && accountListState.firstVisibleItemIndex > 0)
    }

    BackHandler(enabled = shouldShowBackHandler) {
        when {
            overlayStack.size > 1 -> popOverlay()
            isSearchFocused -> {
                isSearchFocused = false
                focusManager.clearFocus()
            }
            searchQuery.isNotEmpty() -> {
                searchQuery = ""
            }
            selectedTab == 0 && homeGridState.firstVisibleItemIndex > 0 -> {
                scope.launch { homeGridState.animateScrollToItem(0) }
            }
            selectedTab == 1 && categoriesGridState.firstVisibleItemIndex > 0 -> {
                scope.launch { categoriesGridState.animateScrollToItem(0) }
            }
            selectedTab == 2 && cartListState.firstVisibleItemIndex > 0 -> {
                scope.launch { cartListState.animateScrollToItem(0) }
            }
            selectedTab == 3 && accountListState.firstVisibleItemIndex > 0 -> {
                scope.launch { accountListState.animateScrollToItem(0) }
            }
            selectedTab != 0 -> {
                selectedTab = 0
            }
        }
    }

    val selectedProduct = remember(selectedProductId, products) {
        products.find { it.id == selectedProductId }
    }

    LaunchedEffect(mobile) { viewModel.loadData(mobile) }

    LaunchedEffect(productsError) {
        productsError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty()) isSearching = true
        delay(300)
        debouncedSearchQuery = searchQuery
        isSearching = false
    }

    LaunchedEffect(debouncedSearchQuery) {
        if (debouncedSearchQuery.isNotBlank() && userLocation == "India") showLocationAlert = true
    }

    if (showLocationAlert) {
        AlertDialog(
            onDismissRequest = { showLocationAlert = false },
            title = { Text("Location Preference") },
            text = { Text("Please choose your state and city with locality for best results.") },
            confirmButton = {
                TextButton(onClick = { 
                    showLocationAlert = false
                    showLocationDialog = true 
                }) { Text("Select Location") }
            },
            dismissButton = {
                TextButton(onClick = { showLocationAlert = false }) { Text("Ignore") }
            }
        )
    }

    if (showLocationDialog) {
        LocationSelectionDialog(
            onDismiss = { showLocationDialog = false },
            onLocationSelected = { _, district, _ ->
                userLocation = district
                showLocationDialog = false
                openProductList("Products in $district", location = district)
            }
        )
    }

    when (currentOverlay) {
        CustomerOverlay.Checkout -> {
            CheckoutScreen(
                cartItems = checkoutItems,
                addresses = addresses,
                onBack = { popOverlay() },
                onAddAddress = { pushOverlay(CustomerOverlay.Addresses) },
                onPlaceOrder = { address, paymentMethod ->
                    val order = Order(
                        userId = mobile,
                        totalAmount = calculateOrderTotal(checkoutItems),
                        deliveryAddressId = address.id,
                        deliveryAddress = address,
                        paymentMethod = paymentMethod,
                        items = checkoutItems.map {
                            OrderItem(
                                productId = it.product.id,
                                productName = it.product.name,
                                productImage = it.product.imageUrls.firstOrNull() ?: "",
                                selectedSize = it.selectedSize,
                                quantity = it.quantity,
                                priceAtPurchase = parsePrice(it.product.originalPrice) ?: 0.0,
                                discountPriceAtPurchase = parsePrice(it.product.discountPrice) ?: 0.0,
                                retailerMobile = it.product.retailerMobile
                            )
                        },
                        retailerMobiles = checkoutItems.map { it.product.retailerMobile }.distinct()
                    )
                    viewModel.placeOrder(order, clearCart = isFromCart, onSuccess = {
                        Toast.makeText(context, "Order placed successfully!", Toast.LENGTH_LONG).show()
                        overlayStack = listOf(CustomerOverlay.None.name, CustomerOverlay.Orders.name)
                        selectedTab = 3
                    }, onFailure = { e ->
                        Toast.makeText(context, "Failed to place order: ${e.message}", Toast.LENGTH_LONG).show()
                    })
                }
            )
        }

        CustomerOverlay.ProductDetail -> {
            selectedProduct?.let { product ->
                ProductDetailScreen(
                    product = product,
                    isLiked = wishlist.any { it.productId == product.id },
                    onToggleLike = { viewModel.toggleWishlist(mobile, product.id) },
                    onAddToCart = { item: CartItem ->
                        viewModel.addToCart(item.copy(userId = mobile))
                        showNotification("Added to cart!")
                    },
                    onBuyNow = { item: CartItem ->
                        checkoutItems = listOf(item.copy(userId = mobile))
                        isFromCart = false
                        pushOverlay(CustomerOverlay.Checkout)
                    },
                    onSaveForLater = { item: CartItem -> 
                        viewModel.saveForLater(item.copy(userId = mobile))
                        showNotification("Saved for later!")
                    },
                    onBack = { popOverlay() },
                    onShowMessage = { showNotification(it) },
                    snackbarHostState = snackbarHostState
                )
                LaunchedEffect(product.id) { viewModel.incrementProductViewCount(product.id) }
            } ?: LaunchedEffect(Unit) { popOverlay() }
        }

        CustomerOverlay.Orders -> OrdersScreen(orders = orders, onBack = { popOverlay() }, listState = ordersListState)
        CustomerOverlay.Wishlist -> WishlistScreen(
            products = products,
            wishlistProductIds = wishlist.map { it.productId }.toSet(),
            onProductClick = { product ->
                selectedProductId = product.id
                pushOverlay(CustomerOverlay.ProductDetail)
            },
            onLikeToggle = { viewModel.toggleWishlist(mobile, it) },
            onBack = { popOverlay() },
            gridState = wishlistGridState
        )
        CustomerOverlay.Addresses -> AddressManagementScreen(
            mobile = mobile,
            addresses = addresses,
            onAddAddress = viewModel::addAddress,
            onDeleteAddress = viewModel::deleteAddress,
            onBack = { popOverlay() }
        )
        CustomerOverlay.Help -> HelpScreen(onBack = { popOverlay() })
        CustomerOverlay.FAQs -> FAQScreen(onBack = { popOverlay() })
        CustomerOverlay.Terms -> TermsScreen(onBack = { popOverlay() })
        CustomerOverlay.Privacy -> PrivacyPolicyScreen(onBack = { popOverlay() })

        CustomerOverlay.ProductList -> {
            val shopNameMap = remember(shops) { shops.associate { it.contactNumber to it.shopName } }
            val filteredForList = remember(productListFilterQuery, productListFilterLocation, products, shopNameMap) {
                products.filter { product ->
                    val matchesQuery = productListFilterQuery.isBlank() ||
                        product.name.contains(productListFilterQuery, ignoreCase = true) ||
                        product.brand.contains(productListFilterQuery, ignoreCase = true) ||
                        product.category.contains(productListFilterQuery, ignoreCase = true) ||
                        (shopNameMap[product.retailerMobile]?.contains(productListFilterQuery, ignoreCase = true) == true)
                    val matchesLocation = productListFilterLocation == "India" || product.district.equals(productListFilterLocation, ignoreCase = true)
                    matchesQuery && matchesLocation
                }
            }
            ProductListScreen(
                title = productListTitle,
                products = filteredForList,
                wishlistProductIds = wishlist.map { it.productId }.toSet(),
                onProductClick = { product ->
                    selectedProductId = product.id
                    pushOverlay(CustomerOverlay.ProductDetail)
                },
                onLikeToggle = { viewModel.toggleWishlist(mobile, it) },
                onBack = { popOverlay() }
            )
        }

        CustomerOverlay.None -> {
            val shopNameMap = remember(shops) { shops.associate { it.contactNumber to it.shopName } }
            val filteredShops = remember(debouncedSearchQuery, shops) {
                if (debouncedSearchQuery.isBlank()) emptyList()
                else shops.filter { it.shopName.contains(debouncedSearchQuery, ignoreCase = true) }
            }
            val filteredProducts = remember(debouncedSearchQuery, products, userLocation, shopNameMap) {
                products.filter { product ->
                    val matchesQuery = debouncedSearchQuery.isBlank() ||
                        product.name.contains(debouncedSearchQuery, ignoreCase = true) ||
                        product.brand.contains(debouncedSearchQuery, ignoreCase = true) ||
                        product.category.contains(debouncedSearchQuery, ignoreCase = true) ||
                        (shopNameMap[product.retailerMobile]?.contains(debouncedSearchQuery, ignoreCase = true) == true)
                    val matchesLocation = userLocation == "India" || product.district.equals(userLocation, ignoreCase = true)
                    matchesQuery && matchesLocation
                }
            }
            
            val userName = remember(addresses) {
                addresses.find { it.isDefault }?.fullName ?: addresses.firstOrNull()?.fullName
            }

            val showFab by remember {
                derivedStateOf {
                    when (selectedTab) {
                        0 -> homeGridState.firstVisibleItemIndex > 0
                        1 -> categoriesGridState.firstVisibleItemIndex > 0
                        2 -> cartListState.firstVisibleItemIndex > 0
                        3 -> accountListState.firstVisibleItemIndex > 0
                        else -> false
                    }
                }
            }

            Scaffold(
                modifier = modifier,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = {
                                if (selectedTab == 0) {
                                    scope.launch { homeGridState.animateScrollToItem(0) }
                                } else {
                                    selectedTab = 0
                                }
                                isSearchFocused = false
                            },
                            icon = { Icon(Icons.Default.Home, null) },
                            label = { Text("Home") }
                        )
                        NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1; isSearchFocused = false }, icon = { Icon(Icons.Default.Category, null) }, label = { Text("Categories") })
                        NavigationBarItem(
                            selected = selectedTab == 2, 
                            onClick = { selectedTab = 2; isSearchFocused = false }, 
                            icon = { 
                                BadgedBox(badge = { if (cartItems.isNotEmpty()) Badge { Text(cartItems.size.toString()) } }) {
                                    Icon(Icons.Default.ShoppingCart, null)
                                }
                            }, 
                            label = { Text("Cart") }
                        )
                        NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3; isSearchFocused = false }, icon = { Icon(Icons.Default.Person, null) }, label = { Text("Account") })
                    }
                },
                floatingActionButton = {
                    if (showFab) {
                        FloatingActionButton(
                            onClick = {
                                scope.launch {
                                    when (selectedTab) {
                                        0 -> homeGridState.animateScrollToItem(0)
                                        1 -> categoriesGridState.animateScrollToItem(0)
                                        2 -> cartListState.animateScrollToItem(0)
                                        3 -> accountListState.animateScrollToItem(0)
                                    }
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(bottom = 16.dp).size(48.dp),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Scroll to top")
                        }
                    }
                }
            ) { paddingValues ->
                Column(modifier = Modifier.fillMaxSize().padding(bottom = paddingValues.calculateBottomPadding()).background(MaterialTheme.colorScheme.background)) {
                    // --- MODERN DARK HEADER ---
                    Column(modifier = Modifier.fillMaxWidth().background(brush = Brush.verticalGradient(colors = listOf(Color(0xFF1A1A1A), Color(0xFF000000)))).statusBarsPadding()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { scope.launch { homeGridState.animateScrollToItem(0) } }
                            ) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), modifier = Modifier.size(32.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Circle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("Circle Shop", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.1f), modifier = Modifier.clip(RoundedCornerShape(8.dp))) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { showLocationDialog = true }) {
                                        Icon(Icons.Default.LocationOn, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(text = userLocation, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 100.dp))
                                    }
                                    if (userLocation != "India") {
                                        Spacer(Modifier.width(4.dp))
                                        IconButton(onClick = { userLocation = "India" }, modifier = Modifier.size(20.dp)) { Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
                                    } else {
                                        Icon(Icons.Default.KeyboardArrowDown, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp).clickable { showLocationDialog = true })
                                    }
                                }
                            }
                        }
                        Surface(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 4.dp).height(52.dp).shadow(12.dp, RoundedCornerShape(14.dp)), shape = RoundedCornerShape(14.dp), color = Color(0xFF1E1E1E), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))) {
                            TextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it; if (it.isNotEmpty()) isSearchFocused = true },
                                modifier = Modifier.fillMaxWidth().onFocusChanged { isSearchFocused = it.isFocused },
                                placeholder = { Text("Search shoes, brands...", color = Color.Gray, fontSize = 14.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (searchQuery.isNotEmpty()) { IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Close, null, tint = Color.Gray) } }
                                        VerticalDivider(modifier = Modifier.height(24.dp).padding(horizontal = 4.dp), color = Color.White.copy(alpha = 0.1f))
                                        IconButton(onClick = { /* Mic */ }) { Icon(Icons.Default.Mic, null, tint = MaterialTheme.colorScheme.primary) }
                                        IconButton(onClick = { /* Scan */ }) { Icon(Icons.Default.PhotoCamera, null, tint = MaterialTheme.colorScheme.primary) }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { 
                                    focusManager.clearFocus()
                                    isSearchFocused = false
                                    if (searchQuery.isNotBlank()) {
                                        openProductList("Search: $searchQuery", query = searchQuery, location = userLocation)
                                    }
                                }),
                                colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = MaterialTheme.colorScheme.primary),
                                singleLine = true
                            )
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            when (selectedTab) {
                                0 -> {
                                    if (productsLoading) {
                                        LazyColumn(modifier = Modifier.fillMaxSize()) { items(3) { Row(modifier = Modifier.fillMaxWidth()) { ProductCardShimmer(Modifier.weight(1f)); ProductCardShimmer(Modifier.weight(1f)) } } }
                                    } else if (debouncedSearchQuery.isNotBlank() && filteredProducts.isEmpty() && filteredShops.isEmpty()) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(if (userLocation != "India") "No results found in $userLocation" else "No results found", color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(12.dp)); Button(onClick = { userLocation = "India"; searchQuery = "" }) { Text("Clear All Filters") } } }
                                    } else {
                                        LazyVerticalGrid(
                                            state = homeGridState,
                                            columns = GridCells.Fixed(2),
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (debouncedSearchQuery.isBlank()) {
                                                item(span = { GridItemSpan(2) }, key = "brands_row") {
                                                    BrandShortcutsRow(trendingBrands) { openProductList(it, query = it, location = userLocation) }
                                                }

                                                item(span = { GridItemSpan(2) }, key = "promo_carousel") {
                                                    PromotionalCarousel(
                                                        items = promoItems,
                                                        onItemClick = { query -> openProductList(query, query = query, location = userLocation) }
                                                    )
                                                }

                                                item(span = { GridItemSpan(2) }, key = "flash_sale") {
                                                    FlashSaleSection(products.take(6)) { product ->
                                                        selectedProductId = product.id
                                                        pushOverlay(CustomerOverlay.ProductDetail)
                                                    }
                                                }

                                                item(span = { GridItemSpan(2) }, key = "sneakers_header") {
                                                    SectionHeader("Top Rated Sneakers") { openProductList("Sneakers", query = "Sneakers", location = userLocation) }
                                                }
                                                
                                                items(sneakers.take(4), key = { "sneaker_${it.id}" }) { product ->
                                                    MarketplaceProductCard(
                                                        product = product,
                                                        isLiked = wishlist.any { it.productId == product.id },
                                                        onLikeToggle = { viewModel.toggleWishlist(mobile, product.id) },
                                                        onClick = {
                                                            selectedProductId = product.id
                                                            pushOverlay(CustomerOverlay.ProductDetail)
                                                        }
                                                    )
                                                }
                                                
                                                item(span = { GridItemSpan(2) }, key = "special_offer") {
                                                    SpecialOfferPoster()
                                                }

                                                item(span = { GridItemSpan(2) }, key = "running_header") {
                                                    SectionHeader("Running Essentials") { openProductList("Running", query = "Running", location = userLocation) }
                                                }
                                                
                                                items(runningShoes.take(4), key = { "running_${it.id}" }) { product ->
                                                    MarketplaceProductCard(
                                                        product = product,
                                                        isLiked = wishlist.any { it.productId == product.id },
                                                        onLikeToggle = { viewModel.toggleWishlist(mobile, product.id) },
                                                        onClick = {
                                                            selectedProductId = product.id
                                                            pushOverlay(CustomerOverlay.ProductDetail)
                                                        }
                                                    )
                                                }
                                                
                                                item(span = { GridItemSpan(2) }, key = "bottom_spacer") { Spacer(Modifier.height(80.dp)) }
                                            } else {
                                                if (filteredShops.isNotEmpty()) {
                                                    item(span = { GridItemSpan(2) }, key = "shops_result") {
                                                        Column(modifier = Modifier.padding(16.dp)) {
                                                            Text("Shops", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                            Spacer(Modifier.height(8.dp))
                                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                                items(filteredShops, key = { shop -> shop.contactNumber }) { shop ->
                                                                    ShopResultCard(shop) { openProductList(shop.shopName, query = shop.shopName, location = userLocation) }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                
                                                if (filteredProducts.isNotEmpty()) {
                                                    item(span = { GridItemSpan(2) }, key = "products_result_header") {
                                                        Text("Products", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
                                                    }
                                                    items(filteredProducts, key = { product -> "search_${product.id}" }) { product ->
                                                        MarketplaceProductCard(
                                                            product = product,
                                                            isLiked = wishlist.any { it.productId == product.id },
                                                            onLikeToggle = { viewModel.toggleWishlist(mobile, product.id) },
                                                            onClick = {
                                                                selectedProductId = product.id
                                                                pushOverlay(CustomerOverlay.ProductDetail)
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                1 -> CategoriesScreen(onCategoryClick = { openProductList(it, query = it, location = userLocation) }, gridState = categoriesGridState)
                                2 -> CartScreen(
                                    cartItems = cartItems,
                                    savedItems = savedForLater,
                                    onIncreaseQty = { item: CartItem -> viewModel.updateCartQuantity(item, 1) },
                                    onDecreaseQty = { item: CartItem -> viewModel.updateCartQuantity(item, -1) },
                                    onRemoveItem = { item: CartItem -> viewModel.removeFromCart(item) },
                                    onSaveForLater = { item: CartItem -> 
                                        viewModel.moveToSaveForLater(item)
                                        showNotification("Saved for later!")
                                    },
                                    onMoveToCart = { item: CartItem -> 
                                        viewModel.moveToCartFromSaved(item)
                                        showNotification("Added to cart!")
                                    },
                                    onRemoveSavedItem = { item: CartItem -> viewModel.removeSavedItem(item) },
                                    onCheckout = { 
                                        checkoutItems = cartItems
                                        isFromCart = true
                                        pushOverlay(CustomerOverlay.Checkout)
                                    },
                                    onShopNow = { selectedTab = 0 },
                                    listState = cartListState
                                )
                                3 -> AccountScreen(
                                    mobile = mobile,
                                    userName = userName ?: "User",
                                    themePreference = themePreference,
                                    onThemeChange = onThemeChange,
                                    onOrdersClick = { pushOverlay(CustomerOverlay.Orders) },
                                    onWishlistClick = { pushOverlay(CustomerOverlay.Wishlist) },
                                    onAddressClick = { pushOverlay(CustomerOverlay.Addresses) },
                                    onCouponsClick = { /* Coupons screen */ },
                                    onHelpClick = { pushOverlay(CustomerOverlay.Help) },
                                    onFAQsClick = { pushOverlay(CustomerOverlay.FAQs) },
                                    onTermsClick = { pushOverlay(CustomerOverlay.Terms) },
                                    onPrivacyClick = { pushOverlay(CustomerOverlay.Privacy) },
                                    onLogout = onLogout,
                                    listState = accountListState
                                )
                            }
                        }

                        if (isSearching) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.3f)), contentAlignment = Alignment.TopCenter) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoriesScreen(onCategoryClick: (String) -> Unit, gridState: LazyGridState) {
    val categories = remember {
        listOf(
            "Sneakers" to "https://images.unsplash.com/photo-1600185365483-26d7a4cc7519",
            "Running" to "https://images.unsplash.com/photo-1542291026-7eec264c27ff",
            "Formal" to "https://images.unsplash.com/photo-1533867617858-e7b97e060509",
            "Casual" to "https://images.unsplash.com/photo-1552346154-21d32810aba3",
            "Sandals" to "https://images.unsplash.com/photo-1603487742131-4160ec999306",
            "Boots" to "https://images.unsplash.com/photo-1608256246200-53e635b5b65f",
            "Sports" to "https://images.unsplash.com/photo-1460353581641-37baddab0fa2"
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(categories, key = { it.first }) { (name, imageUrl) ->
            Card(
                modifier = Modifier.fillMaxWidth().height(160.dp).clickable { onCategoryClick(name) },
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        error = painterResource(id = android.R.drawable.ic_menu_gallery)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                )
                            )
                    )
                    Text(
                        text = name,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, onSeeAll: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        TextButton(onClick = onSeeAll) { Text("See All", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun FlashSaleSection(products: List<FootwearProduct>, onProductClick: (FootwearProduct) -> Unit) {
    var hours by remember { mutableStateOf("02") }
    var minutes by remember { mutableStateOf("45") }
    var seconds by remember { mutableStateOf("12") }
    
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D1B1B)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FlashOn, null, tint = Color(0xFFFFD814), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Flash Sale", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFD814))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ends in: ", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                    TimerUnit(hours)
                    Text(":", fontWeight = FontWeight.Bold, color = Color.White)
                    TimerUnit(minutes)
                    Text(":", fontWeight = FontWeight.Bold, color = Color.White)
                    TimerUnit(seconds)
                }
            }
            
            Spacer(Modifier.height(16.dp))
            
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(products, key = { product -> "flash_" + product.id }) { product ->
                    Card(
                        modifier = Modifier.width(110.dp).clickable { onProductClick(product) },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF3D2B2B)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)) {
                            AsyncImage(
                                model = product.imageUrls.firstOrNull(),
                                contentDescription = null,
                                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop,
                                error = painterResource(id = android.R.drawable.ic_menu_gallery)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("₹" + product.discountPrice, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                            Surface(color = Color(0xFFD32F2F), shape = RoundedCornerShape(4.dp)) {
                                Text("" + product.discountPercentage + "% OFF", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimerUnit(time: String) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.size(24.dp).padding(horizontal = 1.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(time, color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BrandShortcutsRow(brands: List<BrandShortcut>, onBrandClick: (String) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(brands, key = { brand -> brand.name }) { brand ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(80.dp)
                    .clickable { onBrandClick(brand.name) }
            ) {
                // Ensure a perfect circular container with enforced white background for consistency
                Surface(
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(4.dp, CircleShape),
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.2f))
                ) {
                    Box(
                        contentAlignment = Alignment.Center, 
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .clip(CircleShape) // Ensures images don't overflow the circular bounds
                    ) {
                        if (brand.localRes != null) {
                            Image(
                                painter = painterResource(id = brand.localRes),
                                contentDescription = brand.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit // Fit ensures the entire logo is visible and clear
                            )
                        } else {
                            SubcomposeAsyncImage(
                                model = brand.imageUrl,
                                contentDescription = brand.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit, // Fit ensures clarity and visibility
                                loading = { Box(Modifier.fillMaxSize().shimmer()) },
                                error = {
                                    Icon(
                                        imageVector = Icons.Default.Category,
                                        contentDescription = null, 
                                        tint = Color.Gray.copy(alpha = 0.2f)
                                    )
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = brand.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun SpecialOfferPoster() {
    Card(
        modifier = Modifier.fillMaxWidth().height(160.dp).padding(horizontal = 16.dp, vertical = 8.dp).shadow(10.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = "https://images.unsplash.com/photo-1556906781-9a412961c28c",
                contentDescription = "Special Offer",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                error = painterResource(id = android.R.drawable.ic_menu_gallery)
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    brush = Brush.horizontalGradient(colors = listOf(Color.Black.copy(0.7f), Color.Transparent))
                )
            )
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                Surface(color = Color.Red, shape = RoundedCornerShape(4.dp)) {
                    Text("LIMITED TIME", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
                Text("Summer Footwear Sale", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("Min. 40% - 70% Off", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun ShopResultCard(shop: ShopProfile, onClick: () -> Unit) {
    Card(modifier = Modifier.width(160.dp).clickable { onClick() }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp)) { Icon(Icons.Default.Store, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.height(8.dp)); Text(shop.shopName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface); Text(shop.locality + ", " + shop.district, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HelpScreen(onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Help & Support") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }) }) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp)) { Text("How can we help you?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp)); Text("Circle Shop offers local delivery within 24 hours. For any help, email us at support@circleshop.in") }
    }
}
