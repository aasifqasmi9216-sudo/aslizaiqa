package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val price: Double,
    val discount: Int, // e.g. 15 for 15% off
    val stockStatus: String, // "In Stock", "Low Stock", "Out of Stock"
    val sku: String,
    val description: String,
    val ingredients: String,
    val benefits: String,
    val usage: String,
    val nutritionalInfo: String,
    val weightOptions: String, // comma separated, e.g. "50g,100g,250g,500g"
    val imageDrawableName: String // name of the drawable resource, e.g. "img_hero_banner" or "img_app_icon"
)

@Entity(tableName = "cart_items")
data class CartItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: String,
    val name: String,
    val weight: String,
    val price: Double,
    val quantity: Int,
    val imageDrawableName: String
)

@Entity(tableName = "wishlist_items")
data class WishlistItem(
    @PrimaryKey val productId: String,
    val name: String,
    val price: Double,
    val imageDrawableName: String
)

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey val bookingId: String, // e.g. AZ-458726
    val customerName: String,
    val phoneNumber: String,
    val email: String,
    val address: String,
    val itemsSummary: String, // e.g., "Garam Masala (100g) x 2, Tea Masala (50g) x 1"
    val totalAmount: Double,
    val paymentMethod: String, // "UPI", "Razorpay", "Card", "COD"
    val status: String, // "Order Received", "Packed", "Dispatched", "In Transit", "Out For Delivery", "Delivered"
    val dateTime: String,
    val couponApplied: String? = null
)

@Entity(tableName = "reviews")
data class Review(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: String,
    val reviewerName: String,
    val rating: Int, // 1 to 5
    val comment: String,
    val isVerified: Boolean = true,
    val dateTime: String
)

@Entity(tableName = "coupons")
data class Coupon(
    @PrimaryKey val code: String,
    val discountPercent: Int,
    val description: String,
    val minOrderAmount: Double
)
