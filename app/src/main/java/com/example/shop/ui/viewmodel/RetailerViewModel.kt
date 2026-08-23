package com.example.shop.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shop.data.repository.OrderRepository
import com.example.shop.data.repository.ProductRepository
import com.example.shop.model.FootwearProduct
import com.example.shop.model.Order
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RetailerViewModel : ViewModel() {
    private val orderRepository = OrderRepository()
    private val productRepository = ProductRepository()

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _products = MutableStateFlow<List<FootwearProduct>>(emptyList())
    val products: StateFlow<List<FootwearProduct>> = _products.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private var observationJob: Job? = null

    /**
     * Parallel background sync for Retailer Dashboard.
     * Prevents UI blocking and ensures Amazon-smooth tab switching.
     */
    fun startObservingData(retailerMobile: String) {
        if (observationJob?.isActive == true) return
        
        observationJob = viewModelScope.launch {
            _loading.value = true
            
            // Observe Orders and Products in parallel to reduce perceived latency
            launch {
                orderRepository.getRetailerOrders(retailerMobile).collect {
                    _orders.value = it
                    _loading.value = false
                }
            }
            
            launch {
                productRepository.getAllProducts().collect { allItems ->
                    _products.value = allItems.filter { it.retailerMobile == retailerMobile }
                }
            }
        }
    }

    fun updateOrderStatus(orderId: String, status: String, trackingId: String? = null) {
        viewModelScope.launch {
            try {
                orderRepository.updateOrderStatus(orderId, status, trackingId)
            } catch (e: Exception) {
                // Handle silently or via error flow
            }
        }
    }

    override fun onCleared() {
        observationJob?.cancel()
        super.onCleared()
    }
}
