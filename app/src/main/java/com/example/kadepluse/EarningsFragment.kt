package com.example.kadepluse

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment

class EarningsFragment : Fragment() {

    private lateinit var earningsContainer: LinearLayout
    private lateinit var tvTotalEarnings: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_earnings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        earningsContainer = view.findViewById(R.id.earningsContainer)
        tvTotalEarnings = view.findViewById(R.id.tvTotalEarnings)

        loadEarnings()
    }

    private fun loadEarnings() {
        // Clear existing earnings
        earningsContainer.removeAllViews()

        val agentId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        db.collection("orders")
            .whereEqualTo("deliveryAgentId", agentId)
            .whereEqualTo("status", "DELIVERED")
            .get()
            .addOnSuccessListener { documents ->
                val earnings = documents.mapNotNull { doc ->
                    val orderId = doc.id
                    val restaurantName = doc.getString("restaurantName") ?: "-"
                    EarningData(orderId, restaurantName, "LKR 500")
                }
                val totalAmount = earnings.size * 500
                tvTotalEarnings.text = "LKR ${String.format("%,.2f", totalAmount.toDouble())}"
                for (earning in earnings) {
                    createEarningCard(earning)
                }
            }
            .addOnFailureListener {
                tvTotalEarnings.text = "LKR 0.00"
            }
    }

    private fun createEarningCard(earning: EarningData) {
        val earningCardView = LayoutInflater.from(requireContext())
            .inflate(R.layout.item_earning_card, earningsContainer, false)

        // Populate earning data
        earningCardView.findViewById<TextView>(R.id.tvOrderId).text = "Order #${earning.orderId}"
        earningCardView.findViewById<TextView>(R.id.tvRestaurantName).text = earning.restaurantName
        earningCardView.findViewById<TextView>(R.id.tvEarningAmount).text = earning.amount

        earningsContainer.addView(earningCardView)
    }

    data class EarningData(
        val orderId: String,
        val restaurantName: String,
        val amount: String
    )
}
