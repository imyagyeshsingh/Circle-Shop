package com.example.shop.model

import android.os.Parcelable
import com.google.firebase.firestore.PropertyName
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue

@Parcelize
data class ShopProfile(
    val shopName: String = "",
    val address: String = "",
    val state: String = "",
    val district: String = "",
    val locality: String = "",
    val pincode: String = "",
    val contactNumber: String = "",
    val gstNumber: String = "",
    val email: String = "",
    val category: String = ""
) : Parcelable

@Parcelize
data class CartItemDoc(
    val id: String = "",
    val productId: String = "",
    val selectedSize: String = "",
    val quantity: Int = 1
) : Parcelable

@Parcelize
data class FootwearProduct(
    val id: String = "",
    val name: String = "",
    val price: @RawValue Any? = "0",
    val originalPrice: @RawValue Any? = "0",
    val discountPrice: @RawValue Any? = "0",
    val discountPercentage: Int = 0,
    val brand: String = "",
    val description: String = "",
    val category: String = "Casual",
    val color: String = "",
    val gender: String = "Unisex",
    val upperMaterial: String = "",
    val soleMaterial: String = "",
    val closureType: String = "",
    val occasion: String = "Casual",
    val careInstructions: String = "",
    val styleCode: String = "",
    val warranty: String = "",
    val weight: String = "",
    val sizes: List<String> = emptyList(),
    val imageUrls: List<String> = emptyList(),
    val videoUrls: List<String> = emptyList(),
    val retailerMobile: String = "",
    val state: String = "",
    val district: String = "",
    val locality: String = "",
    val averageRating: Float = 0f,
    val reviewCount: Int = 0,
    val viewCount: Long = 0,
    val cartCount: Long = 0,
    val wishlistCount: Long = 0,
    val orderCount: Long = 0,
    val saveCount: Long = 0,
    val timestamp: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class CartItem(
    val product: FootwearProduct = FootwearProduct(),
    val selectedSize: String = "",
    val quantity: Int = 1,
    val userId: String = ""
) : Parcelable

@Parcelize
data class WishlistItem(
    val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val addedTimestamp: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class Order(
    val id: String = "",
    val userId: String = "",
    val orderDate: Long = System.currentTimeMillis(),
    val orderStatus: String = "Pending",
    val totalAmount: Double = 0.0,
    val deliveryAddressId: String = "",
    val deliveryAddress: DeliveryAddress? = null,
    val paymentMethod: String = "COD",
    val trackingId: String? = null,
    val items: List<OrderItem> = emptyList(),
    val retailerMobiles: List<String> = emptyList()
) : Parcelable

@Parcelize
data class OrderItem(
    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val selectedSize: String = "",
    val quantity: Int = 1,
    val priceAtPurchase: @RawValue Any? = 0.0,
    val discountPriceAtPurchase: @RawValue Any? = 0.0,
    val retailerMobile: String = ""
) : Parcelable

@Parcelize
data class DeliveryAddress(
    val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val addressLine1: String = "",
    val addressLine2: String? = null,
    val locality: String = "",
    val district: String = "",
    val state: String = "",
    val pincode: String = "",
    val phoneNumber: String = "",
    @get:PropertyName("isDefault")
    @set:PropertyName("isDefault")
    var isDefault: Boolean = false
) : Parcelable

@Parcelize
data class Coupon(
    val id: String = "",
    val code: String = "",
    val description: String = "",
    val discountType: String = "percentage",
    val discountValue: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val expiryDate: Long = 0,
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true
) : Parcelable

@Parcelize
data class ProductReview(
    val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val reviewText: String = "",
    val reviewDate: Long = System.currentTimeMillis()
) : Parcelable
