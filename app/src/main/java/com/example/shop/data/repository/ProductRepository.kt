package com.example.shop.data.repository

import com.example.shop.model.FootwearProduct
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ProductRepository : BaseRepository() {

    private var lastVisibleProduct: DocumentSnapshot? = null

    /**
     * Optimized: Real-time listener for the first batch of products.
     * Subsequent batches are fetched on-demand (pagination).
     */
    fun getInitialProducts(limit: Long = 20): Flow<List<FootwearProduct>> = callbackFlow {
        val query = db.collection("products")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit)

        val subscription = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }

            if (snapshot != null && !snapshot.isEmpty) {
                lastVisibleProduct = snapshot.documents[snapshot.size() - 1]
                val products = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FootwearProduct::class.java)?.copy(id = doc.id)
                }
                trySend(products)
            } else {
                trySend(emptyList())
            }
        }

        awaitClose { subscription.remove() }
    }

    /**
     * Amazon-style pagination: Fetch next set of products.
     */
    suspend fun getMoreProducts(limit: Long = 20): List<FootwearProduct> {
        val query = db.collection("products")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit)
        
        val paginatedQuery = lastVisibleProduct?.let { query.startAfter(it) } ?: query
        
        val snapshot = paginatedQuery.get().await()
        if (snapshot.isEmpty) return emptyList()
        
        lastVisibleProduct = snapshot.documents[snapshot.size() - 1]
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(FootwearProduct::class.java)?.copy(id = doc.id)
        }
    }

    fun getAllProducts(): Flow<List<FootwearProduct>> = callbackFlow {
        val subscription = db.collection("products")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val products = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(FootwearProduct::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                trySend(products)
            }

        awaitClose { subscription.remove() }
    }

    suspend fun getProductById(productId: String): FootwearProduct? {
        val doc = db.collection("products").document(productId).get().await()
        if (!doc.exists()) return null
        return doc.toObject(FootwearProduct::class.java)?.copy(id = doc.id)
    }

    suspend fun incrementViewCount(productId: String) {
        db.collection("products").document(productId)
            .update("viewCount", FieldValue.increment(1))
            .await()
    }

    suspend fun incrementCartCount(productId: String) {
        db.collection("products").document(productId)
            .update("cartCount", FieldValue.increment(1))
            .await()
    }

    suspend fun incrementWishlistCount(productId: String) {
        db.collection("products").document(productId)
            .update("wishlistCount", FieldValue.increment(1))
            .await()
    }

    suspend fun incrementOrderCount(productId: String) {
        db.collection("products").document(productId)
            .update("orderCount", FieldValue.increment(1))
            .await()
    }

    suspend fun incrementSaveCount(productId: String) {
        db.collection("products").document(productId)
            .update("saveCount", FieldValue.increment(1))
            .await()
    }
}
