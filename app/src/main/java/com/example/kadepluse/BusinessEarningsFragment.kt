
package com.example.kadepluse

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kadepluse.utils.BusinessEarning

class BusinessEarningsFragment : Fragment() {

    private lateinit var tvTotalEarnings: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var earningsAdapter: BusinessEarningsAdapter
    private val earningsList = mutableListOf<com.example.kadepluse.utils.BusinessEarning>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_business_earnings, container, false)

        setupViews(view)
        setupRecyclerView()
        loadEarnings()

        return view
    }

    private fun setupViews(view: View) {
        tvTotalEarnings = view.findViewById(R.id.tvTotalEarnings)
        recyclerView = view.findViewById(R.id.rvEarnings)
    }

    private fun setupRecyclerView() {
        earningsAdapter = BusinessEarningsAdapter(earningsList)
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = earningsAdapter
    }

    private fun loadEarnings() {
        com.example.kadepluse.utils.FirebaseUtils.fetchBusinessEarnings { list, total ->
            earningsList.clear()
            earningsList.addAll(list)
            tvTotalEarnings.text = "LKR ${String.format("%,.2f", total)}"
            earningsAdapter.notifyDataSetChanged()
        }
    }
}


// Adapter for business earnings
class BusinessEarningsAdapter(
    private val earningsList: List<com.example.kadepluse.utils.BusinessEarning>
) : RecyclerView.Adapter<BusinessEarningsAdapter.EarningsViewHolder>() {

    class EarningsViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvOrderId: TextView = view.findViewById(R.id.tvOrderId)
        val tvOrderStatus: TextView? = view.findViewById(R.id.tvOrderStatus)
        val tvItemName: TextView = view.findViewById(R.id.tvItemName)
        val tvQuantity: TextView = view.findViewById(R.id.tvQuantity)
        val tvEarningAmount: TextView = view.findViewById(R.id.tvEarningAmount)
        val tvEarningDate: TextView = view.findViewById(R.id.tvEarningDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EarningsViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_business_earning_card, parent, false)
        return EarningsViewHolder(view)
    }

    override fun onBindViewHolder(holder: EarningsViewHolder, position: Int) {
        val earning = earningsList[position]
        
        holder.tvOrderId.text = "Order ID: ${earning.orderId}"
        holder.tvItemName.text = "Item: ${earning.itemName}"
        holder.tvQuantity.text = "Qty: ${earning.quantity}"
        holder.tvEarningAmount.text = earning.totalAmount
        holder.tvEarningDate.text = earning.date
        holder.tvOrderStatus?.apply {
            text = "Status: ${earning.status}"
            visibility = View.VISIBLE
        }
    }

    override fun getItemCount() = earningsList.size
}
