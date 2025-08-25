package com.example.kadepluse

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kadepluse.data.models.Order
import com.example.kadepluse.data.models.OrderItem
import com.example.kadepluse.data.models.OrderStatus
import com.example.kadepluse.R

class BusinessOrderAdapter(private val orders: List<Order>) : RecyclerView.Adapter<BusinessOrderAdapter.OrderViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_business_order_card, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(orders[position])
    }

    override fun getItemCount(): Int = orders.size

    class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvOrderId: TextView = itemView.findViewById(R.id.tv_business_order_id)
        private val tvOrderStatus: TextView = itemView.findViewById(R.id.tv_business_order_status)
        private val tvMenuItems: TextView = itemView.findViewById(R.id.tv_business_order_menu_items)
        private val tvTotal: TextView = itemView.findViewById(R.id.tv_business_order_total)

        fun bind(order: Order) {
            tvOrderId.text = "Order #${order.id}"
            tvOrderStatus.text = order.status.name.replace("_", " ").capitalize()
            tvOrderStatus.setBackgroundResource(R.drawable.bg_capsule_status)
            tvMenuItems.text = order.items.joinToString(", ") { "${it.quantity} x ${it.productName}" }
            tvTotal.text = "Total: LKR %.2f".format(order.totalAmount)
        }
    }
}
