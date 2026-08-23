package com.example.shop.util

import com.example.shop.model.CartItem
import kotlin.math.roundToInt

private const val FREE_DELIVERY_THRESHOLD = 500.0
private const val DELIVERY_CHARGE = 40.0

/**
 * Safely parses any object (String, Number, null) into a Double.
 * Handles nulls, empty strings, and numeric strings with commas.
 * Returns null if parsing fails, allowing for validation.
 */
fun parsePrice(price: Any?): Double? {
    if (price == null) return null
    if (price is Number) return price.toDouble()
    val str = price.toString().trim().replace(",", "")
    if (str.isEmpty()) return null
    return str.toDoubleOrNull()
}

/**
 * Safely parses any object into a Double, returning 0.0 as a safe default.
 */
fun parsePriceSafe(price: Any?): Double = parsePrice(price) ?: 0.0

fun calculateSubtotal(cartItems: List<CartItem>): Double {
    return cartItems.sumOf { item ->
        val unitPrice = parsePriceSafe(item.product.discountPrice)
        unitPrice * item.quantity
    }
}

fun calculateOriginalSubtotal(cartItems: List<CartItem>): Double {
    return cartItems.sumOf { item ->
        val unitPrice = parsePriceSafe(item.product.originalPrice)
        unitPrice * item.quantity
    }
}

fun calculateDeliveryCharge(subtotal: Double): Double {
    return if (subtotal > FREE_DELIVERY_THRESHOLD) 0.0 else DELIVERY_CHARGE
}

fun calculateOrderTotal(cartItems: List<CartItem>): Double {
    val subtotal = calculateSubtotal(cartItems)
    return subtotal + calculateDeliveryCharge(subtotal)
}

fun isFreeDelivery(subtotal: Double): Boolean = subtotal > FREE_DELIVERY_THRESHOLD

fun formatRatingStars(averageRating: Float): Int {
    return averageRating.toInt().coerceIn(0, 5)
}

fun formatRoundedRating(averageRating: Float): Int {
    return averageRating.roundToInt().coerceIn(0, 5)
}

private fun Float.roundToInt(): Int = kotlin.math.round(this).toInt()
