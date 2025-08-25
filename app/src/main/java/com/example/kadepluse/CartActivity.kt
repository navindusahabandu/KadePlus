package com.example.kadepluse

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class CartActivity : AppCompatActivity() {

    private lateinit var cartContainer: LinearLayout
    private lateinit var tvSubtotal: TextView
    private lateinit var tvTotal: TextView
    private lateinit var btnCheckout: MaterialButton
    private lateinit var tvEmptyCart: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        supportActionBar?.hide()

        initializeViews()
        setupBackButton()
        loadCartItems()
        updateTotals()
    }

    private fun initializeViews() {
        cartContainer = findViewById(R.id.ll_cart_container)
        tvSubtotal = findViewById(R.id.tv_subtotal)
        tvTotal = findViewById(R.id.tv_total)
        btnCheckout = findViewById(R.id.btn_checkout)
        tvEmptyCart = findViewById(R.id.tv_empty_cart)

        btnCheckout.setOnClickListener {
            if (!CartManager.isEmpty()) {
                proceedToCheckout()
            } else {
                Toast.makeText(this, "Cart is empty!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupBackButton() {
        val backButton = findViewById<ImageView>(R.id.iv_back_button)
        backButton.setOnClickListener {
            finish()
        }
    }

    private fun loadCartItems() {
        cartContainer.removeAllViews()
        val cartItems = CartManager.getCartItems()

        if (cartItems.isEmpty()) {
            tvEmptyCart.visibility = TextView.VISIBLE
            btnCheckout.isEnabled = false
            btnCheckout.alpha = 0.5f
        } else {
            tvEmptyCart.visibility = TextView.GONE
            btnCheckout.isEnabled = true
            btnCheckout.alpha = 1.0f

            cartItems.forEach { cartItem ->
                addCartItemView(cartItem)
            }
        }
    }

    private fun addCartItemView(cartItem: CartItem) {
        val cardView = layoutInflater.inflate(R.layout.item_cart_card, null) as MaterialCardView

        val nameTextView = cardView.findViewById<TextView>(R.id.tv_cart_item_name)
        val descriptionTextView = cardView.findViewById<TextView>(R.id.tv_cart_item_description)
        val priceTextView = cardView.findViewById<TextView>(R.id.tv_cart_item_price)
        val quantityTextView = cardView.findViewById<TextView>(R.id.tv_quantity)
        val btnDecrease = cardView.findViewById<MaterialButton>(R.id.btn_decrease)
        val btnIncrease = cardView.findViewById<MaterialButton>(R.id.btn_increase)
        val btnRemove = cardView.findViewById<MaterialButton>(R.id.btn_remove)
        val imageView = cardView.findViewById<ImageView>(R.id.iv_menu_item)

        nameTextView.text = cartItem.menuItem.name
        descriptionTextView.text = cartItem.menuItem.description
        val itemPrice = cartItem.menuItem.price.replace("Rs. ", "").replace("LKR ", "").toDoubleOrNull() ?: 0.0
        val totalItemPrice = itemPrice * cartItem.quantity
        priceTextView.text = "LKR ${String.format("%.0f", totalItemPrice)}"
        quantityTextView.text = cartItem.quantity.toString()

        // Show menu item image (base64 or URL)
        var imageLoaded = false
        val imageField = cartItem.menuItem.imageUrl
        if (imageField.isNotEmpty()) {
            if (imageField.startsWith("data:image") || imageField.length > 100) {
                try {
                    val base64Data = if (imageField.contains(",")) imageField.substringAfter(",") else imageField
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
                        .load(imageField)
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

        btnDecrease.setOnClickListener {
            if (cartItem.quantity > 1) {
                CartManager.updateQuantity(cartItem.menuItem, cartItem.quantity - 1)
                loadCartItems()
                updateTotals()
            }
        }

        btnIncrease.setOnClickListener {
            CartManager.updateQuantity(cartItem.menuItem, cartItem.quantity + 1)
            loadCartItems()
            updateTotals()
        }

        btnRemove.setOnClickListener {
            CartManager.removeItem(cartItem.menuItem)
            loadCartItems()
            updateTotals()
            Toast.makeText(this, "${cartItem.menuItem.name} removed from cart", Toast.LENGTH_SHORT).show()
        }

        cartContainer.addView(cardView)
    }

    private fun updateTotals() {
        val subtotal = CartManager.getTotalPrice()
        val total = subtotal // You can add tax, delivery fee here
        
        tvSubtotal.text = "Rs. ${String.format("%.0f", subtotal)}"
        tvTotal.text = "Rs. ${String.format("%.0f", total)}"
    }

    private fun proceedToCheckout() {
        val intent = Intent(this, CheckoutActivity::class.java)
        startActivity(intent)
    }
}
