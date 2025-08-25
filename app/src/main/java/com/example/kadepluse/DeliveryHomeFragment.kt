package com.example.kadepluse

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton

class DeliveryHomeFragment : Fragment() {

    private lateinit var ordersContainer: LinearLayout
    private var currentFilter: String = "all"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_delivery_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ordersContainer = view.findViewById(R.id.ordersContainer)

        // --- Search functionality ---
        val etSearch = view.findViewById<EditText>(R.id.etSearch)
        etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterOrdersByAddress(s.toString())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        // --- End search functionality ---

        setupFilterButtons()
        loadAvailableOrders()
    }

    private fun setupFilterButtons() {
        val filterAll = view?.findViewById<TextView>(R.id.tvFilterAll)
        val filterNearby = view?.findViewById<TextView>(R.id.tvFilterNearby)
        val filterHighPay = view?.findViewById<TextView>(R.id.tvFilterHighPay)
        val filterUrgent = view?.findViewById<TextView>(R.id.tvFilterUrgent)

        // Set initial filter state
        setActiveFilter(filterAll)
        currentFilter = "all"

        filterAll?.setOnClickListener { 
            setActiveFilter(filterAll)
            filterOrders("all") 
        }
        filterNearby?.setOnClickListener { 
            setActiveFilter(filterNearby)
            filterOrders("nearby") 
        }
        filterHighPay?.setOnClickListener { 
            setActiveFilter(filterHighPay)
            filterOrders("high_pay") 
        }
        filterUrgent?.setOnClickListener { 
            setActiveFilter(filterUrgent)
            filterOrders("urgent") 
        }
    }

    private fun setActiveFilter(activeFilter: TextView?) {
        val allFilters = listOf(
            view?.findViewById<TextView>(R.id.tvFilterAll),
            view?.findViewById<TextView>(R.id.tvFilterNearby),
            view?.findViewById<TextView>(R.id.tvFilterHighPay),
            view?.findViewById<TextView>(R.id.tvFilterUrgent)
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
        loadAvailableOrders()
    }

    private fun loadAvailableOrders() {
        // Clear existing orders
        ordersContainer.removeAllViews()

        // Fetch orders from Firestore
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        db.collection("orders")
            .whereEqualTo("status", "pending")
            .get()
            .addOnSuccessListener { documents ->
                val orders = documents.mapNotNull { doc ->
                    val orderId = doc.id
                    val restaurantName = doc.getString("restaurantName") ?: "-"
                    val address = doc.getString("deliveryAddress") ?: "-"
                    val deliveryFee = "LKR 500" // Fixed fee
                    val total = doc.getDouble("total")?.let { "LKR ${it.toInt()}" } ?: "-"
                    // Distance and rating are not in Firestore, use placeholders
                    val distance = "12KM"
                    val rating = "4.5" // Constant as per user request
                    OrderData(orderId, restaurantName, address, deliveryFee, distance, total, rating)
                }
                // Create order cards
                for (order in orders) {
                    createOrderCard(order)
                }
            }
            .addOnFailureListener {
                // Optionally show error
            }
    }

    private fun createOrderCard(order: OrderData) {
        val orderCardView = LayoutInflater.from(requireContext())
            .inflate(R.layout.item_delivery_order_card, ordersContainer, false)

        // Populate order data
        orderCardView.findViewById<TextView>(R.id.tvOrderId).text = "Order #${order.orderId}"
        orderCardView.findViewById<TextView>(R.id.tvDeliveryFee).text = order.deliveryFee
        orderCardView.findViewById<TextView>(R.id.tvRestaurantName).text = order.restaurantName
        orderCardView.findViewById<TextView>(R.id.tvDeliveryAddress).text = order.address
        orderCardView.findViewById<TextView>(R.id.tvDistance).text = order.distance
        orderCardView.findViewById<TextView>(R.id.tvOrderTotal).text = order.total
        orderCardView.findViewById<TextView>(R.id.tvCustomerRating).text = order.rating

        // Set accept button click listener
        orderCardView.findViewById<MaterialButton>(R.id.btnAcceptOrder).setOnClickListener {
            acceptOrder(order.orderId)
        }

        ordersContainer.addView(orderCardView)
    }

    private fun filterOrdersByAddress(query: String) {
        val searchText = query.trim().lowercase()
        for (i in 0 until ordersContainer.childCount) {
            val card = ordersContainer.getChildAt(i)
            val addressView = card.findViewById<TextView>(R.id.tvDeliveryAddress)
            val restaurantView = card.findViewById<TextView>(R.id.tvRestaurantName)
            val address = addressView?.text?.toString()?.lowercase() ?: ""
            val restaurantName = restaurantView?.text?.toString()?.lowercase() ?: ""
            card.visibility =
                if (searchText.isEmpty() || address.contains(searchText) || restaurantName.contains(searchText)) View.VISIBLE else View.GONE
        }
    }

    private fun acceptOrder(orderId: String) {
        // Get current delivery agent's ID (assumes agent is logged in)
        val agentId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        // Update order status to 'in_progress' and assign deliveryAgentId
        db.collection("orders").document(orderId)
            .update(mapOf(
                "status" to "in_progress",
                "deliveryAgentId" to agentId
            ))
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Accepted order #$orderId", Toast.LENGTH_SHORT).show()
                loadAvailableOrders() // Refresh to remove accepted order
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Failed to accept order.", Toast.LENGTH_SHORT).show()
            }
    }

    data class OrderData(
        val orderId: String,
        val restaurantName: String,
        val address: String,
        val deliveryFee: String,
        val distance: String,
        val total: String,
        val rating: String
    )
}
