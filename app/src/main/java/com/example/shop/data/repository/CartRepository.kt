package com.example.shop.data.repository

import com.example.shop.model.CartItem
import com.example.shop.model.CartItemDoc
import com.example.shop.model.FootwearProduct
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CartRepository : BaseRepository() {

    fun observeCartDocs(userId: String): Flow<List<CartItemDoc>> = callbackFlow {
        val subscription = db.collection("carts")
            .document(userId)
            .collection("items")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CartItemDoc::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(docs)
            }
        awaitClose { subscription.remove() }
    }

    fun observeSavedForLaterDocs(userId: String): Flow<List<CartItemDoc>> = callbackFlow {
        val subscription = db.collection("saved_for_later")
            .document(userId)
            .collection("items")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CartItemDoc::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(docs)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun addOrIncrementCartItem(userId: String, item: CartItem): Boolean {
        val docId = "${item.product.id}_${item.selectedSize}"
        val docRef = db.collection("carts")
            .document(userId)
            .collection("items")
            .document(docId)

        return db.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            val isNew = !snapshot.exists()
            if (snapshot.exists()) {
                val currentQty = (snapshot.getLong("quantity") ?: 0L).toInt()
                transaction.update(docRef, "quantity", currentQty + item.quantity)
            } else {
                val doc = CartItemDoc(
                    id = docId,
                    productId = item.product.id,
                    selectedSize = item.selectedSize,
                    quantity = item.quantity
                )
                transaction.set(docRef, doc)
            }
            isNew
        }.await()
    }

    suspend fun upsertCartItem(userId: String, item: CartItem) {
        val docId = "${item.product.id}_${item.selectedSize}"
        val doc = CartItemDoc(
            id = docId,
            productId = item.product.id,
            selectedSize = item.selectedSize,
            quantity = item.quantity
        )
        db.collection("carts")
            .document(userId)
            .collection("items")
            .document(docId)
            .set(doc)
            .await()
    }

    suspend fun upsertSavedItem(userId: String, item: CartItem) {
        val docId = "${item.product.id}_${item.selectedSize}"
        val doc = CartItemDoc(
            id = docId,
            productId = item.product.id,
            selectedSize = item.selectedSize,
            quantity = item.quantity
        )
        db.collection("saved_for_later")
            .document(userId)
            .collection("items")
            .document(docId)
            .set(doc)
            .await()
    }

    suspend fun moveToSaveForLater(userId: String, item: CartItem) {
        removeCartItem(userId, item)
        upsertSavedItem(userId, item)
    }

    suspend fun moveToCartFromSaved(userId: String, item: CartItem): Boolean {
        removeSavedItem(userId, item)
        return addOrIncrementCartItem(userId, item)
    }

    suspend fun setCartItemQuantity(userId: String, item: CartItem, quantity: Int) {
        if (quantity <= 0) {
            removeCartItem(userId, item)
            return
        }
        upsertCartItem(userId, item.copy(quantity = quantity))
    }

    suspend fun removeCartItem(userId: String, item: CartItem) {
        val docId = "${item.product.id}_${item.selectedSize}"
        db.collection("carts")
            .document(userId)
            .collection("items")
            .document(docId)
            .delete()
            .await()
    }

    suspend fun removeSavedItem(userId: String, item: CartItem) {
        val docId = "${item.product.id}_${item.selectedSize}"
        db.collection("saved_for_later")
            .document(userId)
            .collection("items")
            .document(docId)
            .delete()
            .await()
    }

    suspend fun clearCart(userId: String) {
        val snapshot = db.collection("carts")
            .document(userId)
            .collection("items")
            .get()
            .await()
        val batch = db.batch()
        snapshot.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
    }

    /**
     * Hydrates CartItemDoc with full FootwearProduct details.
     * Optimized to O(N) using a lookup map to ensure smooth loading like Amazon.
     */
    fun hydrateCartItems(
        docs: List<CartItemDoc>,
        products: List<FootwearProduct>,
        userId: String
    ): List<CartItem> {
        if (docs.isEmpty()) return emptyList()
        val productMap = products.associateBy { it.id }
        return docs.mapNotNull { doc ->
            val product = productMap[doc.productId] ?: return@mapNotNull null
            CartItem(
                product = product,
                selectedSize = doc.selectedSize,
                quantity = doc.quantity,
                userId = userId
            )
        }
    }
}
