package com.example.shop.data.repository

import com.example.shop.model.WishlistItem
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class WishlistRepository : BaseRepository() {

    fun getWishlist(userId: String): Flow<List<WishlistItem>> = callbackFlow {
        val subscription = db.collection("wishlists")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(WishlistItem::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                trySend(items)
            }

        awaitClose { subscription.remove() }
    }

    suspend fun toggleWishlist(userId: String, productId: String) {
        val docId = "${userId}_$productId"
        val ref = db.collection("wishlists").document(docId)
        val existing = ref.get().await()
        if (existing.exists()) {
            ref.delete().await()
        } else {
            ref.set(
                WishlistItem(
                    id = docId,
                    userId = userId,
                    productId = productId
                )
            ).await()
        }
    }
}
