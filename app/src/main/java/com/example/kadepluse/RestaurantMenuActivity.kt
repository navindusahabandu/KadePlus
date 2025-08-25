package com.example.kadepluse

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class RestaurantMenuActivity : AppCompatActivity() {
    private val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

    private lateinit var btnAllItems: MaterialButton
    private lateinit var btnFoods: MaterialButton
    private lateinit var btnBeverages: MaterialButton
    private lateinit var btnLiquors: MaterialButton
    private lateinit var btnBakery: MaterialButton
    private lateinit var btnDessert: MaterialButton
    private lateinit var menuContainer: LinearLayout
    private lateinit var restaurantNameText: TextView
    private lateinit var restaurantDetailsText: TextView
    private lateinit var cartIcon: RelativeLayout
    private lateinit var cartBadge: TextView

    // Filter buttons list for easy management
    private lateinit var filterButtons: List<MaterialButton>
    private val categories = listOf("All", "Foods", "Beverages", "Liquors", "Bakery", "Dessert")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_restaurant_menu)

        // Hide the action bar
        supportActionBar?.hide()

        // Get restaurant data from intent
        val restaurantName = intent.getStringExtra("restaurant_name") ?: "SALT Restaurant"
        val restaurantDescription = intent.getStringExtra("restaurant_description") ?: "Traditional Sri Lankan Cuisine"
        val restaurantRating = intent.getStringExtra("restaurant_rating") ?: "⭐ 4.5 (250+ reviews)"

        initializeViews()
        setupRestaurantInfo(restaurantName, restaurantDescription, restaurantRating)
        setupFilterButtons()
        setupBackButton()
        initializeCartIcon()
        // Menu items are loaded via Firestore in filterMenuByCategory and on startup
        filterMenuByCategory("All")
        
        // Ensure header stability after initialization
        ensureHeaderStability()
    }

    private fun initializeViews() {
        btnAllItems = findViewById(R.id.btn_all_items)
        btnFoods = findViewById(R.id.btn_foods)
        btnBeverages = findViewById(R.id.btn_beverages)
        btnLiquors = findViewById(R.id.btn_liquors)
        btnBakery = findViewById(R.id.btn_bakery)
        btnDessert = findViewById(R.id.btn_dessert)
        menuContainer = findViewById(R.id.ll_menu_container)
        restaurantNameText = findViewById(R.id.tv_restaurant_name)
        restaurantDetailsText = findViewById(R.id.tv_restaurant_details)
        cartIcon = findViewById(R.id.rl_cart_icon)
        cartBadge = findViewById(R.id.tv_cart_badge)

        filterButtons = listOf(btnAllItems, btnFoods, btnBeverages, btnLiquors, btnBakery, btnDessert)
        
        // Ensure header stability
        cartBadge.visibility = TextView.GONE
        
        // Ensure the header text remains visible and stable
        val headerText = findViewById<TextView>(R.id.tv_header_title)
        if (headerText != null) {
            headerText.text = "Menu"
            headerText.visibility = TextView.VISIBLE
        }
    }

    private fun setupRestaurantInfo(name: String, description: String, rating: String) {
        restaurantNameText.text = name
        restaurantDetailsText.text = "$rating • $description"
    }

    private fun setupBackButton() {
        val backButton = findViewById<ImageView>(R.id.iv_back_button)
        backButton.setOnClickListener {
            finish()
        }
    }

    private fun setupFilterButtons() {
        filterButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                selectFilterButton(button)
                filterMenuByCategory(categories[index])
            }
        }
    }

    private fun selectFilterButton(selectedButton: MaterialButton) {
        // Reset all buttons to white bg and orange text (outline style)
        filterButtons.forEach { button ->
            button.backgroundTintList = ContextCompat.getColorStateList(this, R.color.white)
            button.setTextColor(ContextCompat.getColor(this, R.color.brand_orange))
            button.strokeColor = ContextCompat.getColorStateList(this, R.color.brand_orange)
        }

        // Set selected button to orange bg and white text
        selectedButton.backgroundTintList = ContextCompat.getColorStateList(this, R.color.brand_orange)
        selectedButton.setTextColor(ContextCompat.getColor(this, R.color.white))
        selectedButton.strokeColor = ContextCompat.getColorStateList(this, R.color.brand_orange)
    }

    private fun filterMenuByCategory(category: String) {
        menuContainer.removeAllViews()
        val businessOwnerId = intent.getStringExtra("business_owner_id") ?: ""
        if (businessOwnerId.isEmpty()) {
            Toast.makeText(this, "Error: No business owner ID provided. Cannot load menu.", Toast.LENGTH_LONG).show()
            return
        }
        db.collection("menu_items")
            .whereEqualTo("businessOwnerId", businessOwnerId)
            .get()
            .addOnSuccessListener { documents ->
                for (document in documents) {
                    val name = document.getString("name") ?: ""
                    val description = document.getString("description") ?: ""
                    val priceValue = document.get("price")
                    val price = when (priceValue) {
                        is String -> priceValue
                        is Number -> priceValue.toString()
                        else -> ""
                    }
                    val imageBase64 = document.getString("imageBase64") ?: ""
                    val imageUrl = document.getString("imageUrl") ?: ""
                    val imageField = if (imageBase64.isNotEmpty()) imageBase64 else imageUrl
                    val categoryValue = document.getString("category") ?: "Foods"
                    val normalizedCategory = categoryValue.trim().lowercase().removeSuffix("s")
                    val normalizedFilter = category.trim().lowercase().removeSuffix("s")
                    if (category == "All" || normalizedCategory == normalizedFilter) {
                        val menuItem = MenuItem(name, description, price, categoryValue, imageField)
                        addMenuItemCard(menuItem)
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load menu items", Toast.LENGTH_SHORT).show()
            }
    }


    private fun addMenuItemCard(item: MenuItem) {
        val cardView = layoutInflater.inflate(R.layout.item_menu_card, null) as MaterialCardView

        // Set proper layout parameters with margins
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        layoutParams.setMargins(0, 0, 0, 20) // Add 20dp bottom margin between cards
        cardView.layoutParams = layoutParams

        val nameTextView = cardView.findViewById<TextView>(R.id.tv_item_name)
        val descriptionTextView = cardView.findViewById<TextView>(R.id.tv_item_description)
        val priceTextView = cardView.findViewById<TextView>(R.id.tv_item_price)
        val imageView = cardView.findViewById<ImageView>(R.id.iv_menu_item)
        val addButton = cardView.findViewById<MaterialButton>(R.id.btn_add_item)
        val quantityControls = cardView.findViewById<LinearLayout>(R.id.ll_quantity_controls)
        val decreaseButton = cardView.findViewById<MaterialButton>(R.id.btn_decrease)
        val increaseButton = cardView.findViewById<MaterialButton>(R.id.btn_increase)
        val quantityText = cardView.findViewById<TextView>(R.id.tv_quantity)


        nameTextView.text = item.name
        descriptionTextView.text = item.description
        priceTextView.text = "LKR ${item.price}"

        // Attach restaurant name to MenuItem for cart/checkout
        val restaurantName = restaurantNameText.text.toString()
        val menuItemWithRestaurant = item.copy(restaurantName = restaurantName)

        // Load image from base64 if present, else from URL, else set default image
        var imageLoaded = false
        if (item.imageUrl.isNotEmpty()) {
            // Try to decode as base64
            if (item.imageUrl.startsWith("data:image") || item.imageUrl.length > 100) {
                try {
                    val base64Data = if (item.imageUrl.contains(",")) item.imageUrl.substringAfter(",") else item.imageUrl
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
                        .load(item.imageUrl)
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

        // Update UI based on current cart state
        updateQuantityUI(addButton, quantityControls, quantityText, menuItemWithRestaurant)

        // Add button click - add first item to cart
        addButton.setOnClickListener {
            CartManager.addItem(menuItemWithRestaurant)
            updateQuantityUI(addButton, quantityControls, quantityText, menuItemWithRestaurant)
            updateCartBadge()
            showCartUpdateMessage("${item.name} added to cart!")
        }

        // Decrease button click
        decreaseButton.setOnClickListener {
            CartManager.removeItem(menuItemWithRestaurant)
            updateQuantityUI(addButton, quantityControls, quantityText, menuItemWithRestaurant)
            updateCartBadge()
            showCartUpdateMessage("${item.name} updated in cart!")
        }

        // Increase button click
        increaseButton.setOnClickListener {
            CartManager.addItem(menuItemWithRestaurant)
            updateQuantityUI(addButton, quantityControls, quantityText, menuItemWithRestaurant)
            updateCartBadge()
            showCartUpdateMessage("${item.name} added to cart!")
        }

        menuContainer.addView(cardView)
    }

    // ...existing code...

    private fun initializeCartIcon() {
        // Setup cart icon click
        cartIcon.setOnClickListener {
            val intent = Intent(this, CheckoutActivity::class.java)
            // Correctly retrieve businessOwnerId from this activity's intent, not the new one
            val businessOwnerId = this.intent.getStringExtra("business_owner_id") ?: ""
            intent.putExtra("business_owner_id", businessOwnerId)
            startActivity(intent)
        }
        // Update cart badge
        updateCartBadge()
    }

    private fun updateCartBadge() {
        val totalItems = CartManager.getTotalItems()
        if (totalItems > 0) {
            cartBadge.text = totalItems.toString()
            cartBadge.visibility = TextView.VISIBLE
        } else {
            cartBadge.visibility = TextView.GONE
        }
        
        // Ensure header stability by maintaining proper layout
        cartIcon.requestLayout()
        
        // Post a delayed update to ensure layout stability
        cartIcon.post {
            cartIcon.requestLayout()
            ensureHeaderStability()
        }
    }

    private fun updateQuantityUI(
        addButton: MaterialButton,
        quantityControls: LinearLayout,
        quantityText: TextView,
        item: MenuItem
    ) {
        val quantity = CartManager.getItemQuantity(item)
        if (quantity > 0) {
            // Show quantity controls, hide add button
            addButton.visibility = View.GONE
            quantityControls.visibility = View.VISIBLE
            quantityText.text = quantity.toString()
        } else {
            // Show add button, hide quantity controls
            addButton.visibility = View.VISIBLE
            quantityControls.visibility = View.GONE
        }
    }

    private fun showCartUpdateMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    private fun ensureHeaderStability() {
        // Ensure the header text is always visible
        val headerText = findViewById<TextView>(R.id.tv_header_title)
        if (headerText != null) {
            headerText.text = "Menu"
            headerText.visibility = TextView.VISIBLE
        }
        
        // Ensure cart icon maintains proper dimensions
        cartIcon.layoutParams = cartIcon.layoutParams.apply {
            width = 40.dpToPx()
            height = 40.dpToPx()
        }
    }
    
    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}
