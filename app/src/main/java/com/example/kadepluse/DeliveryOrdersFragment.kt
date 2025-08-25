package com.example.kadepluse

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.*

class DeliveryOrdersFragment : Fragment() {

    private lateinit var ordersContainer: LinearLayout
    private var currentFilter: String = "ongoing"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_delivery_orders, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ordersContainer = view.findViewById(R.id.ordersContainer)

        setupFilterButtons()
        loadAcceptedOrders()
    }

    private fun setupFilterButtons() {
        val filterOngoing = view?.findViewById<TextView>(R.id.tvFilterOngoing)
        val filterCompleted = view?.findViewById<TextView>(R.id.tvFilterCompleted)

        // Set initial filter state
        setActiveFilter(filterOngoing)
        currentFilter = "ongoing"

        filterOngoing?.setOnClickListener { 
            setActiveFilter(filterOngoing)
            filterOrders("ongoing") 
        }
        filterCompleted?.setOnClickListener { 
            setActiveFilter(filterCompleted)
            filterOrders("completed") 
        }
    }

    private fun setActiveFilter(activeFilter: TextView?) {
        val allFilters = listOf(
            view?.findViewById<TextView>(R.id.tvFilterOngoing),
            view?.findViewById<TextView>(R.id.tvFilterCompleted)
        )

        // Reset all filters to inactive state
        allFilters.forEach { filter ->
            filter?.apply {
                setBackgroundResource(R.drawable.filter_inactive_background)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            }
        }

        // Set active filter
        activeFilter?.apply {
            setBackgroundResource(R.drawable.filter_active_background)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
        }
    }

    private fun filterOrders(filterType: String) {
        currentFilter = filterType
        loadAcceptedOrders()
    }

    private fun loadAcceptedOrders() {
        // Clear existing orders
        ordersContainer.removeAllViews()

        val agentId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        if (currentFilter == "completed") {
            db.collection("orders")
                .whereEqualTo("deliveryAgentId", agentId)
                .whereEqualTo("status", "DELIVERED")
                .get()
                .addOnSuccessListener { documents ->
                    val orders = documents.mapNotNull { doc ->
                        val orderId = doc.id
                        val restaurantName = doc.getString("restaurantName") ?: "-"
                        val address = doc.getString("deliveryAddress") ?: "-"
                        val startTime = doc.getTimestamp("timestamp")?.toDate()?.let {
                            java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(it)
                        } ?: "-"
                        val total = doc.getDouble("total")?.let { "LKR ${it.toInt()}" } ?: "-"
                        val earning = doc.getDouble("deliveryCharge")?.let { "LKR ${it.toInt()}" } ?: "LKR 500"
                        val status = "Completed"
                        val rating = "4.5" // Constant as per user request
                        AcceptedOrderData(orderId, restaurantName, address, startTime, total, earning, status, rating)
                    }
                    for (order in orders) {
                        createAcceptedOrderCard(order)
                    }
                    if (orders.isEmpty()) {
                        val noOrdersText = TextView(requireContext()).apply {
                            text = "No completed orders yet"
                            textSize = 16f
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                            gravity = android.view.Gravity.CENTER
                            setPadding(0, 48, 0, 48)
                        }
                        ordersContainer.addView(noOrdersText)
                    }
                }
                .addOnFailureListener {
                    // Optionally show error
                }
        } else {
            // Ongoing: PICKED_UP, OUT_FOR_DELIVERY, in_progress (legacy)
            db.collection("orders")
                .whereEqualTo("deliveryAgentId", agentId)
                .whereIn("status", listOf("PICKED_UP", "OUT_FOR_DELIVERY", "in_progress"))
                .get()
                .addOnSuccessListener { documents ->
                    val orders = documents.mapNotNull { doc ->
                        val orderId = doc.id
                        val restaurantName = doc.getString("restaurantName") ?: "-"
                        val address = doc.getString("deliveryAddress") ?: "-"
                        val startTime = doc.getTimestamp("timestamp")?.toDate()?.let {
                            java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(it)
                        } ?: "-"
                        val total = doc.getDouble("total")?.let { "LKR ${it.toInt()}" } ?: "-"
                        val earning = doc.getDouble("deliveryCharge")?.let { "LKR ${it.toInt()}" } ?: "LKR 500"
                        val status = doc.getString("status") ?: "In Progress"
                        val rating = "4.5" // Constant as per user request
                        AcceptedOrderData(orderId, restaurantName, address, startTime, total, earning, status, rating)
                    }
                    for (order in orders) {
                        createAcceptedOrderCard(order)
                    }
                    if (orders.isEmpty()) {
                        val noOrdersText = TextView(requireContext()).apply {
                            text = "No ongoing orders"
                            textSize = 16f
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                            gravity = android.view.Gravity.CENTER
                            setPadding(0, 48, 0, 48)
                        }
                        ordersContainer.addView(noOrdersText)
                    }
                }
                .addOnFailureListener {
                    // Optionally show error
                }
        }
    }

    private fun createAcceptedOrderCard(order: AcceptedOrderData) {
        val orderCardView = LayoutInflater.from(requireContext())
            .inflate(R.layout.item_accepted_order_card, ordersContainer, false)

        // Populate order data
        orderCardView.findViewById<TextView>(R.id.tvOrderId).text = "Order #${order.orderId}"
        // Show status as capsule text
        val tvOrderStatus = orderCardView.findViewById<TextView>(R.id.tvOrderStatus)
        val statusText = when (order.status) {
            "DELIVERED" -> "Completed"
            "PICKED_UP", "OUT_FOR_DELIVERY", "in_progress" -> "In Progress"
            else -> order.status
        }
        tvOrderStatus.text = statusText
        // Set capsule color based on status
        when (order.status) {
            "DELIVERED" -> {
                tvOrderStatus.setBackgroundResource(0)
                tvOrderStatus.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.green_completed))
            }
            "PICKED_UP", "OUT_FOR_DELIVERY", "in_progress" -> {
                tvOrderStatus.setBackgroundResource(0)
                tvOrderStatus.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_orange))
            }
            else -> {
                tvOrderStatus.setBackgroundResource(R.drawable.status_background)
            }
        }
        orderCardView.findViewById<TextView>(R.id.tvRestaurantName).text = order.restaurantName
        orderCardView.findViewById<TextView>(R.id.tvDeliveryAddress).text = order.address
        orderCardView.findViewById<TextView>(R.id.tvStartTime).text = order.startTime
        orderCardView.findViewById<TextView>(R.id.tvOrderTotal).text = order.total
        orderCardView.findViewById<TextView>(R.id.tvEarning).text = order.earning
        orderCardView.findViewById<TextView>(R.id.tvCustomerRating).text = order.rating

        // Set button behavior based on status
        val btnDelivered = orderCardView.findViewById<MaterialButton>(R.id.btnDelivered)
        if (order.status == "DELIVERED") {
            btnDelivered.visibility = View.VISIBLE
            btnDelivered.text = "Delivered"
            btnDelivered.isEnabled = false
            btnDelivered.background = ContextCompat.getDrawable(requireContext(), R.drawable.delivered_button_background)
        } else {
            btnDelivered.visibility = View.VISIBLE
            btnDelivered.text = "Mark as Delivered"
            btnDelivered.isEnabled = true
            btnDelivered.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.brand_orange)
            btnDelivered.setOnClickListener {
                // Update order status in Firestore to 'DELIVERED'
                val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                db.collection("orders").document(order.orderId)
                    .update("status", "DELIVERED")
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Order #${order.orderId} marked as delivered!", Toast.LENGTH_SHORT).show()
                        loadAcceptedOrders() // Refresh to update the order status
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Failed to mark as delivered.", Toast.LENGTH_SHORT).show()
                    }
            }
        }

        ordersContainer.addView(orderCardView)
    }

    private fun markAsDelivered(orderId: String) {
        Toast.makeText(requireContext(), "Order #$orderId marked as delivered!", Toast.LENGTH_SHORT).show()
        // In real app, would make API call to update order status
        loadAcceptedOrders() // Refresh to update the order status
    }

    data class AcceptedOrderData(
        val orderId: String,
        val restaurantName: String,
        val address: String,
        val startTime: String,
        val total: String,
        val earning: String,
        val status: String,
        val rating: String
    )
}
