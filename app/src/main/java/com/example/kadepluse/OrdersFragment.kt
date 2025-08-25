package com.example.kadepluse

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment

class OrdersFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_orders, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val orderContainer = view.findViewById<LinearLayout>(R.id.order_container)
        orderContainer.removeAllViews()

        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        val userId = auth.currentUser?.uid ?: "guest"

        db.collection("orders")
            .whereEqualTo("customerId", userId)
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                android.util.Log.d("OrdersFragment", "Fetched ${documents.size()} orders for userId=$userId")
                for (document in documents) {
                    android.util.Log.d("OrdersFragment", "Order doc: ${document.id} data=${document.data}")
                    val orderId = document.id
                    val restaurantName = document.getString("restaurantName") ?: "Restaurant"
                    val total = document.get("total")?.toString() ?: "0"
                    val status = document.getString("status") ?: "pending"
                    val items = document.get("items") as? List<Map<String, Any>> ?: emptyList()
                    val firstItem = items.firstOrNull()
                    val imageUrl = firstItem?.get("imageUrl") as? String ?: ""

                    val card = layoutInflater.inflate(R.layout.item_order_card, orderContainer, false)
                    card.findViewById<TextView>(R.id.tv_order_id).text = "Order #$orderId"
                    card.findViewById<TextView>(R.id.tv_restaurant_name).text = restaurantName
                    card.findViewById<TextView>(R.id.tv_total_bill).text = "Total: Rs. $total"

                    // Add status capsule
                    val statusTextView = card.findViewById<TextView?>(R.id.tv_order_status)
                    if (statusTextView != null) {
                        statusTextView.text = status.replaceFirstChar { it.uppercase() }
                        // Style as capsule
                        statusTextView.setPadding(32, 8, 32, 8)
                        statusTextView.setTextColor(android.graphics.Color.WHITE)
                        statusTextView.textSize = 12f
                        statusTextView.background = resources.getDrawable(R.drawable.bg_capsule_status, null)
                        // Optionally, color by status
                        when (status.lowercase()) {
                            "pending" -> statusTextView.setBackgroundColor(android.graphics.Color.parseColor("#FB6D3A")) // orange
                            "completed" -> statusTextView.setBackgroundColor(android.graphics.Color.parseColor("#4CAF50")) // green
                            "cancelled" -> statusTextView.setBackgroundColor(android.graphics.Color.parseColor("#F44336")) // red
                            else -> statusTextView.setBackgroundColor(android.graphics.Color.DKGRAY)
                        }
                    }

                    val imageView = card.findViewById<ImageView>(R.id.iv_restaurant_logo)
                    var imageLoaded = false
                    if (imageUrl.isNotEmpty()) {
                        if (imageUrl.startsWith("data:image") || imageUrl.length > 100) {
                            try {
                                val base64Data = if (imageUrl.contains(",")) imageUrl.substringAfter(",") else imageUrl
                                val decodedBytes = android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
                                val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                                imageView.setImageBitmap(bitmap)
                                imageLoaded = true
                            } catch (e: Exception) {
                                imageLoaded = false
                            }
                        }
                        if (!imageLoaded) {
                            try {
                                com.bumptech.glide.Glide.with(this)
                                    .load(imageUrl)
                                    .placeholder(R.drawable.restlogo)
                                    .error(R.drawable.restlogo)
                                    .into(imageView)
                                imageLoaded = true
                            } catch (e: Exception) {
                                imageLoaded = false
                            }
                        }
                    }
                    if (!imageLoaded) {
                        imageView.setImageResource(R.drawable.restlogo)
                    }

                    orderContainer.addView(card)
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("OrdersFragment", "Failed to fetch orders: ${e.message}", e)
            }
    }
}

data class OrderData(val id: String, val restaurantName: String, val logoRes: Int, val total: Int) 