package com.example.kadepluse

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CheckoutActivity : AppCompatActivity() {

    private lateinit var customerNameField: EditText
    private lateinit var phoneNumberField: EditText
    private lateinit var deliveryAddressField: EditText
    private lateinit var specialInstructionsField: EditText
    private lateinit var orderItemsContainer: LinearLayout
    private lateinit var subtotalText: TextView
    private lateinit var deliveryChargeText: TextView
    private lateinit var totalAmountText: TextView
    private lateinit var placeOrderButton: Button

    private val deliveryCharge = 500.0
    private val STORAGE_PERMISSION_CODE = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_checkout)

        initializeViews()
        setupBackButton()
        loadOrderSummary()
        setupPlaceOrderButton()
    }

    private fun initializeViews() {
        customerNameField = findViewById(R.id.et_customer_name)
        phoneNumberField = findViewById(R.id.et_phone_number)
        deliveryAddressField = findViewById(R.id.et_delivery_address)
        specialInstructionsField = findViewById(R.id.et_special_instructions)
        orderItemsContainer = findViewById(R.id.ll_order_items)
        subtotalText = findViewById(R.id.tv_subtotal)
        deliveryChargeText = findViewById(R.id.tv_delivery_charge)
        totalAmountText = findViewById(R.id.tv_total_amount)
        placeOrderButton = findViewById(R.id.btn_place_order)
    }

    private fun setupBackButton() {
        val backButton = findViewById<ImageView>(R.id.iv_back_button)
        backButton.setOnClickListener {
            finish()
        }
    }

    private fun loadOrderSummary() {
        // Clear existing items
        orderItemsContainer.removeAllViews()

        // Load cart items
        val cartItems = CartManager.getCartItems()
        
        if (cartItems.isEmpty()) {
            Toast.makeText(this, "Your cart is empty!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Add each cart item to the summary
        cartItems.forEach { cartItem ->
            addOrderItemView(cartItem)
        }

        // Update totals
        updateTotals()
    }

    private fun addOrderItemView(cartItem: CartItem) {
        val itemView = layoutInflater.inflate(R.layout.item_checkout_summary, orderItemsContainer, false)
        
        val nameText = itemView.findViewById<TextView>(R.id.tv_item_name)
        val quantityText = itemView.findViewById<TextView>(R.id.tv_item_quantity)
        val priceText = itemView.findViewById<TextView>(R.id.tv_item_total_price)

        nameText.text = cartItem.menuItem.name
        quantityText.text = "x${cartItem.quantity}"
        
        // Calculate total price for this item
        val itemPrice = cartItem.menuItem.price.replace("Rs. ", "").toDoubleOrNull() ?: 0.0
        val totalItemPrice = itemPrice * cartItem.quantity
        priceText.text = "Rs. ${String.format("%.0f", totalItemPrice)}"

        orderItemsContainer.addView(itemView)
    }

    private fun updateTotals() {
        val subtotal = CartManager.getTotalPrice()
        val total = subtotal + deliveryCharge

        subtotalText.text = "Rs. ${String.format("%.0f", subtotal)}"
        deliveryChargeText.text = "Rs. ${String.format("%.0f", deliveryCharge)}"
        totalAmountText.text = "Rs. ${String.format("%.0f", total)}"
    }

    private fun setupPlaceOrderButton() {
        placeOrderButton.setOnClickListener {
            if (validateFields()) {
                placeOrder()
            }
        }
    }

    private fun validateFields(): Boolean {
        val name = customerNameField.text.toString().trim()
        val phone = phoneNumberField.text.toString().trim()
        val address = deliveryAddressField.text.toString().trim()

        when {
            name.isEmpty() -> {
                customerNameField.error = "Please enter your full name"
                customerNameField.requestFocus()
                return false
            }
            phone.isEmpty() -> {
                phoneNumberField.error = "Please enter your phone number"
                phoneNumberField.requestFocus()
                return false
            }
            phone.length < 10 -> {
                phoneNumberField.error = "Please enter a valid phone number"
                phoneNumberField.requestFocus()
                return false
            }
            address.isEmpty() -> {
                deliveryAddressField.error = "Please enter your delivery address"
                deliveryAddressField.requestFocus()
                return false
            }
        }
        return true
    }

    private fun placeOrder() {
        // For modern Android versions, we don't need external storage permission for Downloads
        // Just proceed with order processing
        processOrder()
    }
    
    private fun processOrder() {
        // Create order details
        val orderDetails = createOrderDetails()

        // Save order to Firestore
        val db = FirebaseFirestore.getInstance()
        val auth = FirebaseAuth.getInstance()
        val userId = auth.currentUser?.uid ?: "guest"
        // Try to get restaurant name from the first cart item (if available)
        val restaurantName = CartManager.getCartItems().firstOrNull()?.menuItem?.let { menuItem ->
            menuItem.restaurantName ?: "Restaurant"
        } ?: "Restaurant"

        // Get businessOwnerId from intent extras (passed from CustomerHomeFragment -> RestaurantMenuActivity -> CheckoutActivity)
        val businessOwnerId = intent.getStringExtra("business_owner_id") ?: ""

        val orderData = hashMapOf(
            "customerId" to userId,
            "customerName" to orderDetails["customerName"],
            "phoneNumber" to orderDetails["phoneNumber"],
            "deliveryAddress" to orderDetails["deliveryAddress"],
            "specialInstructions" to orderDetails["specialInstructions"],
            "items" to CartManager.getCartItems().map { cartItem ->
                hashMapOf(
                    "name" to cartItem.menuItem.name,
                    "productName" to cartItem.menuItem.name,
                    "quantity" to cartItem.quantity,
                    "price" to cartItem.menuItem.price,
                    "imageUrl" to cartItem.menuItem.imageUrl
                )
            },
            "restaurantName" to restaurantName,
            "businessOwnerId" to businessOwnerId,
            "subtotal" to orderDetails["subtotal"],
            "deliveryCharge" to orderDetails["deliveryCharge"],
            "total" to orderDetails["total"],
            "timestamp" to com.google.firebase.Timestamp.now(),
            "status" to "pending"
        )

        db.collection("orders")
            .add(orderData)
            .addOnSuccessListener {
                // Generate PDF
                val pdfPath = generateSimpleInvoicePDF(orderDetails)
                // Show success message
                if (pdfPath != null) {
                    Toast.makeText(this, "Order placed successfully! Invoice is downloaded.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Order placed successfully! (PDF generation failed)", Toast.LENGTH_LONG).show()
                }
                // Clear cart
                CartManager.clearCart()
                // Navigate back to customer activity
                val intent = Intent(this, CustomerActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to place order: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
    
    private fun generateSimpleInvoicePDF(orderDetails: Map<String, Any>): String? {
        return try {
            val pdfDocument = android.graphics.pdf.PdfDocument()
            val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            
            val paint = android.graphics.Paint()
            paint.isAntiAlias = true
            val orangeColor = android.graphics.Color.parseColor("#FB6D3A")
            val darkGray = android.graphics.Color.parseColor("#333333")
            val lightGray = android.graphics.Color.parseColor("#666666")
            
            var yPosition = 60f
            val leftMargin = 50f
            val rightMargin = 545f
            val pageWidth = 595f
            
            // Header with company name and logo area
            paint.color = orangeColor
            paint.textSize = 28f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText("KadePluse", leftMargin, yPosition, paint)
            
            paint.textSize = 12f
            paint.typeface = android.graphics.Typeface.DEFAULT
            paint.color = lightGray
            canvas.drawText("Food Delivery Service", leftMargin, yPosition + 25f, paint)
            
            // Invoice title on the right
            paint.color = darkGray
            paint.textSize = 24f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            val invoiceText = "INVOICE"
            val invoiceWidth = paint.measureText(invoiceText)
            canvas.drawText(invoiceText, pageWidth - invoiceWidth - 50f, yPosition, paint)
            
            yPosition += 80f
            
            // Horizontal line separator
            paint.color = orangeColor
            paint.strokeWidth = 2f
            canvas.drawLine(leftMargin, yPosition, rightMargin, yPosition, paint)
            yPosition += 30f
            
            // Invoice details section
            paint.color = darkGray
            paint.textSize = 12f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            
            val invoiceNumber = generateInvoiceNumber()
            canvas.drawText("Invoice Number:", leftMargin, yPosition, paint)
            paint.typeface = android.graphics.Typeface.DEFAULT
            canvas.drawText(invoiceNumber, leftMargin + 120f, yPosition, paint)
            
            yPosition += 20f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText("Invoice Date:", leftMargin, yPosition, paint)
            paint.typeface = android.graphics.Typeface.DEFAULT
            val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
            canvas.drawText(sdf.format(Date()), leftMargin + 120f, yPosition, paint)
            
            yPosition += 20f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText("Order Time:", leftMargin, yPosition, paint)
            paint.typeface = android.graphics.Typeface.DEFAULT
            val timeSdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
            canvas.drawText(timeSdf.format(Date()), leftMargin + 120f, yPosition, paint)
            
            yPosition += 40f
            
            // Customer details section
            paint.color = orangeColor
            paint.textSize = 14f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText("BILL TO:", leftMargin, yPosition, paint)
            yPosition += 25f
            
            paint.color = darkGray
            paint.textSize = 12f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText("${orderDetails["customerName"]}", leftMargin, yPosition, paint)
            yPosition += 18f
            
            paint.typeface = android.graphics.Typeface.DEFAULT
            canvas.drawText("Phone: ${orderDetails["phoneNumber"]}", leftMargin, yPosition, paint)
            yPosition += 18f
            
            // Address with word wrapping
            val address = orderDetails["deliveryAddress"].toString()
            val maxAddressWidth = 300f
            val addressLines = wrapText(address, paint, maxAddressWidth)
            for (line in addressLines) {
                canvas.drawText("$line", leftMargin, yPosition, paint)
                yPosition += 18f
            }
            
            yPosition += 30f
            
            // Items table header
            paint.color = orangeColor
            paint.strokeWidth = 1f
            canvas.drawLine(leftMargin, yPosition, rightMargin, yPosition, paint)
            yPosition += 15f
            
            paint.color = darkGray
            paint.textSize = 12f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText("ITEM", leftMargin + 10f, yPosition, paint)
            canvas.drawText("QTY", leftMargin + 280f, yPosition, paint)
            canvas.drawText("UNIT PRICE", leftMargin + 340f, yPosition, paint)
            canvas.drawText("TOTAL", rightMargin - 80f, yPosition, paint)
            
            yPosition += 10f
            paint.color = orangeColor
            canvas.drawLine(leftMargin, yPosition, rightMargin, yPosition, paint)
            yPosition += 20f
            
            // Items list
            paint.color = darkGray
            paint.textSize = 11f
            paint.typeface = android.graphics.Typeface.DEFAULT
            
            val cartItems = CartManager.getCartItems()
            for (cartItem in cartItems) {
                val itemPrice = cartItem.menuItem.price.replace("Rs. ", "").toDoubleOrNull() ?: 0.0
                val totalItemPrice = itemPrice * cartItem.quantity
                
                // Item name with wrapping if needed
                val itemLines = wrapText(cartItem.menuItem.name, paint, 250f)
                val startY = yPosition
                for ((index, line) in itemLines.withIndex()) {
                    canvas.drawText(line, leftMargin + 10f, yPosition, paint)
                    if (index < itemLines.size - 1) yPosition += 14f
                }
                
                // Reset y to draw other columns aligned with first line
                yPosition = startY
                canvas.drawText("${cartItem.quantity}", leftMargin + 290f, yPosition, paint)
                canvas.drawText("Rs. ${String.format("%.0f", itemPrice)}", leftMargin + 340f, yPosition, paint)
                canvas.drawText("Rs. ${String.format("%.0f", totalItemPrice)}", rightMargin - 80f, yPosition, paint)
                
                yPosition += Math.max(20f, itemLines.size * 14f)
            }
            
            yPosition += 10f
            
            // Totals section
            paint.color = lightGray
            paint.strokeWidth = 1f
            canvas.drawLine(leftMargin + 300f, yPosition, rightMargin, yPosition, paint)
            yPosition += 20f
            
            paint.color = darkGray
            paint.textSize = 12f
            paint.typeface = android.graphics.Typeface.DEFAULT
            
            // Subtotal
            canvas.drawText("Subtotal:", leftMargin + 320f, yPosition, paint)
            canvas.drawText("Rs. ${String.format("%.0f", orderDetails["subtotal"])}", rightMargin - 80f, yPosition, paint)
            yPosition += 18f
            
            // Delivery charge
            canvas.drawText("Delivery Charge:", leftMargin + 320f, yPosition, paint)
            canvas.drawText("Rs. ${String.format("%.0f", orderDetails["deliveryCharge"])}", rightMargin - 80f, yPosition, paint)
            yPosition += 20f
            
            // Total line
            paint.color = orangeColor
            paint.strokeWidth = 2f
            canvas.drawLine(leftMargin + 300f, yPosition, rightMargin, yPosition, paint)
            yPosition += 20f
            
            // Total amount
            paint.color = orangeColor
            paint.textSize = 16f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText("TOTAL:", leftMargin + 320f, yPosition, paint)
            canvas.drawText("Rs. ${String.format("%.0f", orderDetails["total"])}", rightMargin - 80f, yPosition, paint)
            
            yPosition += 60f
            
            // Footer
            paint.color = lightGray
            paint.textSize = 10f
            paint.typeface = android.graphics.Typeface.DEFAULT
            canvas.drawText("Thank you for choosing KadePluse!", leftMargin, yPosition, paint)
            yPosition += 15f
            canvas.drawText("For support, contact us at support@kadepluse.com", leftMargin, yPosition, paint)
            
            pdfDocument.finishPage(page)
            
            // Save PDF to app's internal storage first, then copy to Downloads
            val fileName = "KadePluse_Invoice_$invoiceNumber.pdf"
            val appDir = getExternalFilesDir(null) ?: filesDir
            val tempFile = java.io.File(appDir, fileName)
            
            val fileOutputStream = java.io.FileOutputStream(tempFile)
            pdfDocument.writeTo(fileOutputStream)
            pdfDocument.close()
            fileOutputStream.close()
            
            // Try to copy to Downloads folder
            try {
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                val finalFile = java.io.File(downloadsDir, fileName)
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
                finalFile.absolutePath
            } catch (e: Exception) {
                // If copy fails, return the temp file path
                tempFile.absolutePath
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    private fun wrapText(text: String, paint: android.graphics.Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""
        
        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
            val testWidth = paint.measureText(testLine)
            
            if (testWidth <= maxWidth) {
                currentLine = testLine
            } else {
                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine)
                    currentLine = word
                } else {
                    lines.add(word)
                }
            }
        }
        
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }
        
        return lines
    }
    
    private fun generateInvoiceNumber(): String {
        val timestamp = System.currentTimeMillis()
        val sdf = SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault())
        return "INV${sdf.format(Date(timestamp))}"
    }

    private fun createOrderDetails(): Map<String, Any> {
        val cartItems = CartManager.getCartItems()
        val subtotal = CartManager.getTotalPrice()
        val total = subtotal + deliveryCharge

        return mapOf(
            "customerName" to customerNameField.text.toString().trim(),
            "phoneNumber" to phoneNumberField.text.toString().trim(),
            "deliveryAddress" to deliveryAddressField.text.toString().trim(),
            "specialInstructions" to specialInstructionsField.text.toString().trim(),
            "items" to cartItems.map { cartItem ->
                mapOf(
                    "name" to cartItem.menuItem.name,
                    "price" to cartItem.menuItem.price,
                    "quantity" to cartItem.quantity,
                    "total" to (cartItem.menuItem.price.replace("Rs. ", "").toDoubleOrNull() ?: 0.0) * cartItem.quantity
                )
            },
            "subtotal" to subtotal,
            "deliveryCharge" to deliveryCharge,
            "total" to total,
            "orderTime" to System.currentTimeMillis()
        )
    }
}
