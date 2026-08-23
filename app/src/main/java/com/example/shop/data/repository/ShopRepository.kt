package com.example.shop.data.repository

import com.example.shop.model.ShopProfile
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ShopRepository : BaseRepository() {

    suspend fun loadShopProfile(mobile: String): ShopProfile? {
        val doc = db.collection("shops").document(mobile).get().await()
        if (!doc.exists()) return null
        return ShopProfile(
            shopName = doc.getString("shopName") ?: "",
            address = doc.getString("address") ?: "",
            state = doc.getString("state") ?: "",
            district = doc.getString("district") ?: "",
            locality = doc.getString("locality") ?: "",
            pincode = doc.getString("pincode") ?: "",
            contactNumber = doc.getString("contactNumber") ?: "",
            gstNumber = doc.getString("gstNumber") ?: "",
            email = doc.getString("email") ?: "",
            category = doc.getString("category") ?: ""
        )
    }

    suspend fun saveShopProfile(mobile: String, profile: ShopProfile) {
        db.collection("shops").document(mobile).set(profile).await()
    }

    suspend fun shopExists(mobile: String): Boolean {
        return db.collection("shops").document(mobile).get().await().exists()
    }

    fun getAllShops(): Flow<List<ShopProfile>> = callbackFlow {
        val subscription = db.collection("shops")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val shops = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(ShopProfile::class.java)
                } ?: emptyList()

                trySend(shops)
            }

        awaitClose { subscription.remove() }
    }
}
