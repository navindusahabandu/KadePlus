package com.example.kadepluse

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64

class BusinessStoreFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var menuAdapter: BusinessMenuAdapter
    private lateinit var tvMenuItemCount: TextView
    private lateinit var tvTotalOrderCount: TextView
    private lateinit var switchAvailability: Switch
    private val menuItems = mutableListOf<BusinessMenuItem>()
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_business_store, container, false)

        setupViews(view)
        setupRecyclerView()
        loadMenuItems()

        return view
    }

    override fun onResume() {
        super.onResume()
        // Refresh menu items when returning to this fragment
        loadMenuItems()
    }

    private fun setupViews(view: View) {
        recyclerView = view.findViewById(R.id.rvMenuItems)
        tvMenuItemCount = view.findViewById(R.id.tvMenuItemCount)
        tvTotalOrderCount = view.findViewById(R.id.tvTotalOrderCount)
        switchAvailability = view.findViewById(R.id.switchAvailability)

        // Load and set the current availability state from Firestore
        val currentUserId = auth.currentUser?.uid
        if (currentUserId != null) {
            db.collection("business_owners").document(currentUserId)
                .get()
                .addOnSuccessListener { document ->
                    val isAvailable = document.getBoolean("isAvailable") ?: true
                    switchAvailability.isChecked = isAvailable
                }
        }

        // Listen for toggle changes and update Firestore
        switchAvailability.setOnCheckedChangeListener { _, isChecked ->
            val userId = auth.currentUser?.uid
            if (userId != null) {
                db.collection("business_owners").document(userId)
                    .update("isAvailable", isChecked)
                    .addOnSuccessListener {
                        Toast.makeText(context, if (isChecked) "Restaurant is now available" else "Restaurant is now unavailable", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "Failed to update availability", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    private fun setupRecyclerView() {
        menuAdapter = BusinessMenuAdapter(
            menuItems,
            onUpdateClick = { menuItem ->
                showUpdateMenuDialog(menuItem)
            },
            onDeleteClick = { menuItem ->
                showDeleteConfirmation(menuItem)
            }
        )
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = menuAdapter
    }

    private fun loadMenuItems() {
        val currentUserId = auth.currentUser?.uid
        if (currentUserId == null) {
            Toast.makeText(context, "User not authenticated", Toast.LENGTH_SHORT).show()
            return
        }

        // Fetch menu items for this business owner
        db.collection("menu_items")
            .whereEqualTo("businessOwnerId", currentUserId)
            .get()
            .addOnSuccessListener { documents ->
                menuItems.clear()
                for (document in documents) {
                    val menuItem = BusinessMenuItem(
                        id = document.id,
                        name = document.getString("name") ?: "",
                        description = document.getString("description") ?: "",
                        price = "LKR ${document.getDouble("price")?.toInt() ?: 0}.00",
                        isAvailable = document.getBoolean("isAvailable") ?: false,
                        orderCount = (document.getLong("orderCount") ?: 0).toInt(),
                        imageBase64 = document.getString("imageBase64")
                    )
                    menuItems.add(menuItem)
                }
                menuAdapter.notifyDataSetChanged()
                // Set menu item count in orange box
                tvMenuItemCount.text = menuItems.size.toString()
            }
            .addOnFailureListener { exception ->
                Log.e("BusinessStore", "Error loading menu items: ", exception)
                Toast.makeText(context, "Failed to load menu items", Toast.LENGTH_SHORT).show()
            }

        // Fetch total order count for this business owner
        db.collection("orders")
            .whereEqualTo("businessOwnerId", currentUserId)
            .get()
            .addOnSuccessListener { documents ->
                tvTotalOrderCount.text = documents.size().toString()
            }
            .addOnFailureListener { exception ->
                Log.e("BusinessStore", "Error loading orders: ", exception)
                Toast.makeText(context, "Failed to load orders", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showUpdateMenuDialog(menuItem: BusinessMenuItem) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_update_menu_item, null)
        
        // Get references to dialog views
        val etName = dialogView.findViewById<EditText>(R.id.etUpdateItemName)
        val etDescription = dialogView.findViewById<EditText>(R.id.etUpdateItemDescription)
        val etPrice = dialogView.findViewById<EditText>(R.id.etUpdateItemPrice)
        val switchAvailable = dialogView.findViewById<Switch>(R.id.switchUpdateAvailable)
        
        // Pre-fill with current values
        etName.setText(menuItem.name)
        etDescription.setText(menuItem.description)
        etPrice.setText(menuItem.price.replace("LKR ", ""))
        switchAvailable.isChecked = menuItem.isAvailable
        
        val dialog = AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setView(dialogView)
            .create()
        
        // Set up button click listeners
        dialogView.findViewById<MaterialButton>(R.id.btnUpdateSave).setOnClickListener {
            if (validateUpdateInputs(etName, etDescription, etPrice)) {
                updateMenuItem(menuItem, etName, etDescription, etPrice, switchAvailable)
                dialog.dismiss()
            }
        }
        
        dialogView.findViewById<MaterialButton>(R.id.btnUpdateCancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }

    private fun showDeleteConfirmation(menuItem: BusinessMenuItem) {
        val dialog = android.app.Dialog(requireContext())
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_delete_menu_item, null)
        dialog.setContentView(dialogView)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val confirmButton = dialogView.findViewById<MaterialButton>(R.id.btnDeleteConfirm)
        val cancelButton = dialogView.findViewById<MaterialButton>(R.id.btnDeleteCancel)

        confirmButton?.setOnClickListener {
            deleteMenuItem(menuItem)
            Toast.makeText(context, "Menu item deleted successfully", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        cancelButton?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun validateUpdateInputs(
        etName: EditText,
        etDescription: EditText,
        etPrice: EditText
    ): Boolean {
        val name = etName.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val price = etPrice.text.toString().trim()

        when {
            name.isEmpty() -> {
                etName.error = "Item name is required"
                etName.requestFocus()
                return false
            }
            description.isEmpty() -> {
                etDescription.error = "Description is required"
                etDescription.requestFocus()
                return false
            }
            price.isEmpty() -> {
                etPrice.error = "Price is required"
                etPrice.requestFocus()
                return false
            }
            price.toDoubleOrNull() == null -> {
                etPrice.error = "Please enter a valid price"
                etPrice.requestFocus()
                return false
            }
            else -> return true
        }
    }

    private fun updateMenuItem(
        menuItem: BusinessMenuItem,
        etName: EditText,
        etDescription: EditText,
        etPrice: EditText,
        switchAvailable: Switch
    ) {
        val name = etName.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val priceText = etPrice.text.toString().trim()
        val price = priceText.toDoubleOrNull() ?: 0.0
        val isAvailable = switchAvailable.isChecked

        val updates = hashMapOf<String, Any>(
            "name" to name,
            "description" to description,
            "price" to price,
            "isAvailable" to isAvailable
        )

        db.collection("menu_items").document(menuItem.id)
            .update(updates)
            .addOnSuccessListener {
                // Update local list
                val index = menuItems.indexOfFirst { it.id == menuItem.id }
                if (index != -1) {
                    menuItems[index] = menuItem.copy(
                        name = name,
                        description = description,
                        price = "LKR ${price.toInt()}.00",
                        isAvailable = isAvailable
                    )
                    menuAdapter.notifyItemChanged(index)
                }
                Toast.makeText(context, "Menu item updated successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { exception ->
                Log.e("BusinessStore", "Error updating menu item: ", exception)
                Toast.makeText(context, "Failed to update menu item", Toast.LENGTH_SHORT).show()
            }
    }

    private fun deleteMenuItem(menuItem: BusinessMenuItem) {
        db.collection("menu_items").document(menuItem.id)
            .delete()
            .addOnSuccessListener {
                menuItems.remove(menuItem)
                menuAdapter.notifyDataSetChanged()
                Toast.makeText(context, "Menu item deleted successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { exception ->
                Log.e("BusinessStore", "Error deleting menu item: ", exception)
                Toast.makeText(context, "Failed to delete menu item", Toast.LENGTH_SHORT).show()
            }
    }
}

// Data class for business menu items
data class BusinessMenuItem(
    val id: String,
    val name: String,
    val description: String,
    val price: String,
    val isAvailable: Boolean,
    val orderCount: Int,
    val imageBase64: String? = null // Changed from imageUrl to imageBase64
)

// Adapter for business menu items
class BusinessMenuAdapter(
    private val menuItems: List<BusinessMenuItem>,
    private val onUpdateClick: (BusinessMenuItem) -> Unit,
    private val onDeleteClick: (BusinessMenuItem) -> Unit
) : RecyclerView.Adapter<BusinessMenuAdapter.MenuViewHolder>() {

    class MenuViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivItemImage: ImageView = view.findViewById(R.id.ivItemImage)
        val tvItemName: TextView = view.findViewById(R.id.tvItemName)
        val tvItemDescription: TextView = view.findViewById(R.id.tvItemDescription)
        val tvItemPrice: TextView = view.findViewById(R.id.tvItemPrice)
        val tvOrdersCount: TextView = view.findViewById(R.id.tvOrdersCount)
        val btnUpdate: MaterialButton = view.findViewById(R.id.btnUpdate)
        val btnDelete: MaterialButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MenuViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_business_menu_card, parent, false)
        return MenuViewHolder(view)
    }

    override fun onBindViewHolder(holder: MenuViewHolder, position: Int) {
        val menuItem = menuItems[position]
        
        holder.tvItemName.text = menuItem.name
        holder.tvItemDescription.text = menuItem.description
        holder.tvItemPrice.text = menuItem.price
        holder.tvOrdersCount.text = "${menuItem.orderCount} orders"
        
        // Load image from Base64 string
        if (!menuItem.imageBase64.isNullOrEmpty()) {
            try {
                val imageBytes = Base64.decode(menuItem.imageBase64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                holder.ivItemImage.setImageBitmap(bitmap)
            } catch (e: Exception) {
                Log.e("BusinessStore", "Failed to decode Base64 image", e)
                holder.ivItemImage.setImageResource(R.drawable.ic_launcher_foreground)
            }
        } else {
            holder.ivItemImage.setImageResource(R.drawable.ic_launcher_foreground)
        }
        
        // Set button click listeners
        holder.btnUpdate.setOnClickListener {
            onUpdateClick(menuItem)
        }
        
        holder.btnDelete.setOnClickListener {
            onDeleteClick(menuItem)
        }
    }

    override fun getItemCount() = menuItems.size
}
