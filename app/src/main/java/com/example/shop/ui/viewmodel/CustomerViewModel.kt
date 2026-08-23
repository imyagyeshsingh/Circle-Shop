package com.example.shop.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shop.data.repository.*
import com.example.shop.model.*
import com.example.shop.util.parsePrice
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CustomerViewModel : ViewModel() {
    private val productRepository = ProductRepository()
    private val wishlistRepository = WishlistRepository()
    private val cartRepository = CartRepository()
    private val orderRepository = OrderRepository()
    private val addressRepository = AddressRepository()
    private val shopRepository = ShopRepository()

    private val _products = MutableStateFlow<List<FootwearProduct>>(emptyList())
    val products: StateFlow<List<FootwearProduct>> = _products.asStateFlow()

    private val _shops = MutableStateFlow<List<ShopProfile>>(emptyList())
    val shops: StateFlow<List<ShopProfile>> = _shops.asStateFlow()

    private val _wishlist = MutableStateFlow<List<WishlistItem>>(emptyList())
    val wishlist: StateFlow<List<WishlistItem>> = _wishlist.asStateFlow()

    // --- Amazon-Style Performance Engine ---
    
    // 1. Pagination & Scroll States
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _canLoadMore = MutableStateFlow(true)
    val canLoadMore: StateFlow<Boolean> = _canLoadMore.asStateFlow()

    // 2. Pre-processed Reactive Sections (Prevents UI stuttering)
    val sneakerProducts: StateFlow<List<FootwearProduct>> = _products
        .map { list -> list.filter { it.category == "Sneakers" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val runningProducts: StateFlow<List<FootwearProduct>> = _products
        .map { list -> list.filter { it.category == "Running" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _addresses = MutableStateFlow<List<DeliveryAddress>>(emptyList())
    val addresses: StateFlow<List<DeliveryAddress>> = _addresses.asStateFlow()

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _productsLoading = MutableStateFlow(true)
    val productsLoading: StateFlow<Boolean> = _productsLoading.asStateFlow()

    private val _productsError = MutableStateFlow<String?>(null)
    val productsError: StateFlow<String?> = _productsError.asStateFlow()

    private val _cartDocs = MutableStateFlow<List<CartItemDoc>>(emptyList())
    private val _savedDocs = MutableStateFlow<List<CartItemDoc>>(emptyList())

    private var currentUserId: String = ""

    // Optimized reactive cart items: Rehydrates only when products or cart IDs change
    val cartItems: StateFlow<List<CartItem>> = combine(_cartDocs, _products) { docs, products ->
        if (currentUserId.isBlank()) emptyList() 
        else cartRepository.hydrateCartItems(docs, products, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Optimized reactive saved items
    val savedForLater: StateFlow<List<CartItem>> = combine(_savedDocs, _products) { docs, products ->
        if (currentUserId.isBlank()) emptyList()
        else cartRepository.hydrateCartItems(docs, products, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var loadedUserId: String? = null
    private var dataCollectionJob: Job? = null
    private val toggleJobs = mutableMapOf<String, Job>()

    /**
     * Optimized Loading Strategy:
     * 1. Fetches initial batch of products instantly.
     * 2. Synchronizes profile data in background parallel jobs.
     * 3. Maintains visual continuity (no flickering during user profile refresh).
     */
    fun loadData(userId: String) {
        if (loadedUserId == userId && dataCollectionJob?.isActive == true) return
        
        // Clear specific user data if account changed, but keep product list for visual flow
        if (loadedUserId != userId) {
            clearUserData()
        }
        
        loadedUserId = userId
        currentUserId = userId

        dataCollectionJob?.cancel()
        dataCollectionJob = viewModelScope.launch {
            // Critical Path: marketplace content loaded first
            launch {
                productRepository.getInitialProducts(limit = 20).collect { initialList ->
                    _products.value = initialList
                    _productsLoading.value = false
                    _canLoadMore.value = initialList.size >= 20
                }
            }
            launch {
                shopRepository.getAllShops().collect { _shops.value = it }
            }

            // Background Path: Profile & Real-time Sync (Silently update UI)
            launch { wishlistRepository.getWishlist(userId).collect { _wishlist.value = it } }
            launch { cartRepository.observeCartDocs(userId).collect { _cartDocs.value = it } }
            launch { cartRepository.observeSavedForLaterDocs(userId).collect { _savedDocs.value = it } }
            launch { addressRepository.getAddresses(userId).collect { _addresses.value = it } }
            launch { orderRepository.getOrders(userId).collect { _orders.value = it } }
        }
    }

    /**
     * Infinite Scroll: Fetch more items as user nears bottom
     */
    fun loadMoreProducts() {
        if (_isLoadingMore.value || !_canLoadMore.value) return
        
        viewModelScope.launch {
            _isLoadingMore.value = true
            try {
                val newItems = productRepository.getMoreProducts(limit = 20)
                if (newItems.isEmpty()) {
                    _canLoadMore.value = false
                } else {
                    _products.update { current -> (current + newItems).distinctBy { it.id } }
                }
            } catch (e: Exception) {
                _productsError.value = "Failed to load more. Check connection."
            } finally {
                _isLoadingMore.value = false
            }
        }
    }

    private fun clearUserData() {
        _wishlist.value = emptyList()
        _cartDocs.value = emptyList()
        _savedDocs.value = emptyList()
        _addresses.value = emptyList()
        _orders.value = emptyList()
        if (_products.value.isEmpty()) {
            _productsLoading.value = true
        }
    }

    fun clearSession(resetLoadedUser: Boolean = true) {
        dataCollectionJob?.cancel()
        dataCollectionJob = null
        if (resetLoadedUser) {
            loadedUserId = null
            currentUserId = ""
        }
        _products.value = emptyList()
        _shops.value = emptyList()
        _wishlist.value = emptyList()
        _cartDocs.value = emptyList()
        _savedDocs.value = emptyList()
        _addresses.value = emptyList()
        _orders.value = emptyList()
        _productsLoading.value = true
        _productsError.value = null
        toggleJobs.values.forEach { it.cancel() }
        toggleJobs.clear()
    }

    fun toggleWishlist(userId: String, productId: String) {
        if (toggleJobs[productId]?.isActive == true) return

        val snapshotBeforeOptimistic = _wishlist.value
        val isCurrentlyWishlisted = snapshotBeforeOptimistic.any { it.productId == productId }

        // Optimistic UI update for instant feedback
        _wishlist.update { list ->
            if (isCurrentlyWishlisted) {
                list.filter { it.productId != productId }
            } else {
                list + WishlistItem(id = "${userId}_$productId", userId = userId, productId = productId)
            }
        }

        toggleJobs[productId] = viewModelScope.launch {
            try {
                wishlistRepository.toggleWishlist(userId, productId)
                if (!isCurrentlyWishlisted) {
                    productRepository.incrementWishlistCount(productId)
                }
            } catch (e: Exception) {
                // Rollback on failure
                _wishlist.value = snapshotBeforeOptimistic
                _productsError.value = e.localizedMessage
            } finally {
                toggleJobs.remove(productId)
            }
        }
    }

    fun addToCart(item: CartItem) {
        if (parsePrice(item.product.discountPrice) == null) {
            _productsError.value = "Invalid product price"
            return
        }
        viewModelScope.launch {
            runCatching { cartRepository.addOrIncrementCartItem(item.userId, item) }
                .onSuccess { isNew ->
                    if (isNew) {
                        productRepository.incrementCartCount(item.product.id)
                    }
                }
                .onFailure { _productsError.value = it.localizedMessage }
        }
    }

    fun saveForLater(item: CartItem) {
        if (parsePrice(item.product.discountPrice) == null) {
            _productsError.value = "Invalid product price"
            return
        }
        viewModelScope.launch {
            runCatching { cartRepository.upsertSavedItem(item.userId, item) }
                .onSuccess {
                    productRepository.incrementSaveCount(item.product.id)
                }
                .onFailure { _productsError.value = it.localizedMessage }
        }
    }

    fun updateCartQuantity(item: CartItem, delta: Int) {
        viewModelScope.launch {
            val existing = cartItems.value.find {
                it.product.id == item.product.id && it.selectedSize == item.selectedSize
            } ?: return@launch
            val newQty = (existing.quantity + delta).coerceAtLeast(1)
            runCatching {
                cartRepository.setCartItemQuantity(item.userId, existing, newQty)
            }.onFailure { _productsError.value = it.localizedMessage }
        }
    }

    fun removeFromCart(item: CartItem) {
        viewModelScope.launch {
            runCatching { cartRepository.removeCartItem(item.userId, item) }
                .onFailure { _productsError.value = it.localizedMessage }
        }
    }

    fun moveToSaveForLater(item: CartItem) {
        viewModelScope.launch {
            runCatching { cartRepository.moveToSaveForLater(item.userId, item) }
                .onSuccess {
                    productRepository.incrementSaveCount(item.product.id)
                }
                .onFailure { _productsError.value = it.localizedMessage }
        }
    }

    fun moveToCartFromSaved(item: CartItem) {
        viewModelScope.launch {
            runCatching { cartRepository.moveToCartFromSaved(item.userId, item) }
                .onSuccess { isNew ->
                    if (isNew) {
                        productRepository.incrementCartCount(item.product.id)
                    }
                }
                .onFailure { _productsError.value = it.localizedMessage }
        }
    }

    fun removeSavedItem(item: CartItem) {
        viewModelScope.launch {
            runCatching { cartRepository.removeSavedItem(item.userId, item) }
                .onFailure { _productsError.value = it.localizedMessage }
        }
    }

    fun placeOrder(order: Order, clearCart: Boolean = true, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        viewModelScope.launch {
            runCatching {
                orderRepository.placeOrder(order)
                if (clearCart) {
                    cartRepository.clearCart(order.userId)
                }
            }.onSuccess {
                order.items.forEach { item ->
                    productRepository.incrementOrderCount(item.productId)
                }
                onSuccess()
            }.onFailure {
                onFailure(it as? Exception ?: Exception(it.localizedMessage))
            }
        }
    }

    fun addAddress(address: DeliveryAddress, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        viewModelScope.launch {
            runCatching { addressRepository.addAddress(address) }
                .onSuccess { onSuccess() }
                .onFailure {
                    onFailure(it as? Exception ?: Exception(it.localizedMessage))
                }
        }
    }

    fun deleteAddress(addressId: String, onFailure: (Exception) -> Unit) {
        viewModelScope.launch {
            runCatching { addressRepository.deleteAddress(addressId) }
                .onFailure {
                    onFailure(it as? Exception ?: Exception(it.localizedMessage))
                }
        }
    }

    fun incrementProductViewCount(productId: String) {
        viewModelScope.launch {
            runCatching { productRepository.incrementViewCount(productId) }
        }
    }

    fun clearError() {
        _productsError.value = null
    }
}
