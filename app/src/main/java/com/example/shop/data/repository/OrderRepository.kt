package com.example.shop.data.repository

import com.example.shop.model.Order
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class OrderRepository : BaseRepository() {

    fun getOrders(userId: String): Flow<List<Order>> = callbackFlow {
        val subscription = db.collection("orders")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val orders = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Order::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                trySend(orders.sortedByDescending { it.orderDate })
            }

        awaitClose { subscription.remove() }
    }

    fun getRetailerOrders(retailerMobile: String): Flow<List<Order>> = callbackFlow {
        val subscription = db.collection("orders")
            .whereArrayContains("retailerMobiles", retailerMobile)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val orders = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Order::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                trySend(orders.sortedByDescending { it.orderDate })
            }

        awaitClose { subscription.remove() }
    }

    suspend fun placeOrder(order: Order) {
        db.collection("orders").add(order).await()
    }

    suspend fun updateOrderStatus(orderId: String, status: String, trackingId: String? = null) {
        val updates = mutableMapOf<String, Any>("orderStatus" to status)
        trackingId?.let { updates["trackingId"] = it }
        db.collection("orders").document(orderId).update(updates).await()
    }
}
