package com.example.kadepluse.utils

import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseUtils {
    
    // Initialize Firebase (call this in Application class)
    fun initializeFirebase() {
        // Firebase is automatically initialized, but you can add custom config here
    }
    
    // Get current user ID
    fun getCurrentUserId(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }
    
    // Check if user is logged in
    fun isUserLoggedIn(): Boolean {
        return FirebaseAuth.getInstance().currentUser != null
    }
    
    // Get Firestore instance
    fun getFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance()
    }
    
    // Get Auth instance
    fun getAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance()
    }
    
    /**
     * Fetch all orders for the current business owner from Firestore and map to BusinessEarning.
     * @param onResult callback with (earningsList, totalEarnings)
     */
    fun fetchBusinessEarnings(onResult: (List<BusinessEarning>, Double) -> Unit) {
        val userId = getCurrentUserId() ?: return onResult(emptyList(), 0.0)
        getFirestore().collection(FirebaseConstants.ORDERS_COLLECTION)
            .whereEqualTo("businessOwnerId", userId)
            .get()
            .addOnSuccessListener { documents ->
                val earningsList = mutableListOf<BusinessEarning>()
                var total = 0.0
                for (doc in documents) {
                    val orderId = doc.id
                    val items = doc.get("items") as? List<Map<String, Any>> ?: emptyList()
                    val firstItem = items.firstOrNull()
                    val itemName = firstItem?.get("productName") as? String ?: "-"
                    val quantity = firstItem?.get("quantity")?.toString() ?: "-"
                    val totalAmount = doc.getDouble("totalAmount") ?: doc.getDouble("total") ?: 0.0
                    val date = doc.getTimestamp("createdAt")?.toDate() ?: doc.getDate("createdAt")
                    val dateStr = date?.let { android.text.format.DateUtils.getRelativeTimeSpanString(it.time).toString() } ?: "-"
                    val status = doc.getString("status") ?: "-"
                    earningsList.add(BusinessEarning(
                        orderId = orderId,
                        itemName = itemName,
                        quantity = quantity,
                        totalAmount = "LKR ${String.format("%,.0f", totalAmount)}",
                        date = dateStr,
                        status = status
                    ))
                    total += totalAmount
                }
                onResult(earningsList, total)
            }
            .addOnFailureListener { onResult(emptyList(), 0.0) }
    }
}
data class BusinessEarning(
    val orderId: String,
    val itemName: String,
    val quantity: String,
    val totalAmount: String,
    val date: String,
    val status: String
)

// Extension functions for common Firebase operations
fun FirebaseFirestore.users() = collection("users")
fun FirebaseFirestore.restaurants() = collection("restaurants")
fun FirebaseFirestore.products() = collection("products")
fun FirebaseFirestore.orders() = collection("orders")

// Constants for Firebase collections
object FirebaseConstants {
    const val USERS_COLLECTION = "users"
    const val RESTAURANTS_COLLECTION = "restaurants"
    const val PRODUCTS_COLLECTION = "products"
    const val ORDERS_COLLECTION = "orders"
    const val MENU_ITEMS_COLLECTION = "menu_items"
}
