package com.example.shop.data.repository

import com.example.shop.model.DeliveryAddress
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AddressRepository : BaseRepository() {

    fun getAddresses(userId: String): Flow<List<DeliveryAddress>> = callbackFlow {
        val subscription = db.collection("delivery_addresses")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val addresses = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(DeliveryAddress::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                trySend(addresses)
            }

        awaitClose { subscription.remove() }
    }

    suspend fun addAddress(address: DeliveryAddress): String {
        val newRef = db.collection("delivery_addresses").document()
        val toSave = address.copy(id = newRef.id)

        val existingDefaults = if (toSave.isDefault) {
            getExistingDefaultAddresses(toSave.userId)
        } else null

        db.runTransaction { transaction ->
            existingDefaults?.documents?.forEach { doc ->
                transaction.update(doc.reference, "isDefault", false)
            }
            transaction.set(newRef, toSave)
        }.await()

        return newRef.id
    }

    suspend fun updateAddress(address: DeliveryAddress) {
        val existingDefaults = if (address.isDefault) {
            getExistingDefaultAddresses(address.userId)
        } else null

        db.runTransaction { transaction ->
            existingDefaults?.documents?.forEach { doc ->
                if (doc.id != address.id) {
                    transaction.update(doc.reference, "isDefault", false)
                }
            }
            transaction.set(
                db.collection("delivery_addresses").document(address.id),
                address
            )
        }.await()
    }

    suspend fun deleteAddress(addressId: String) {
        db.collection("delivery_addresses").document(addressId).delete().await()
    }

    private suspend fun getExistingDefaultAddresses(userId: String): QuerySnapshot {
        return db.collection("delivery_addresses")
            .whereEqualTo("userId", userId)
            .whereEqualTo("isDefault", true)
            .get()
            .await()
    }
}
