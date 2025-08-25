package com.example.kadepluse

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Switch
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.min

class AddProductFragment : Fragment() {

    private lateinit var etProductName: EditText
    private lateinit var etProductDescription: EditText
    private lateinit var etProductPrice: EditText
    private lateinit var etPreparationTime: EditText
    private lateinit var switchAvailability: Switch
    private lateinit var ivProductImage: ImageView
    private lateinit var btnAddProduct: MaterialButton
    private lateinit var spinnerCategory: Spinner
    private lateinit var btnCancel: MaterialButton

    // Firebase
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    
    // Image handling
    private var selectedImageUri: Uri? = null
    private var selectedImageBase64: String? = null
    private var isUploading = false
    
    // Image picker launcher
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                selectedImageUri = uri
                ivProductImage.setImageURI(uri)
                
                // Convert image to Base64
                convertImageToBase64(uri)
                
                Toast.makeText(context, "Image selected and converted", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_add_product, container, false)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        
        // Verify user is authenticated
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(context, "User not authenticated. Please log in again.", Toast.LENGTH_LONG).show()
            return view
        }
        
        Log.d("AddProduct", "Firebase initialized successfully")
        Log.d("AddProduct", "User authenticated: ${currentUser.uid}")

        setupViews(view)
        setupClickListeners()

        return view
    }

    private fun setupViews(view: View) {
        etProductName = view.findViewById(R.id.etProductName)
        etProductDescription = view.findViewById(R.id.etProductDescription)
        etProductPrice = view.findViewById(R.id.etProductPrice)
        etPreparationTime = view.findViewById(R.id.etPreparationTime)
        switchAvailability = view.findViewById(R.id.switchAvailability)
        ivProductImage = view.findViewById(R.id.ivProductImage)
        btnAddProduct = view.findViewById(R.id.btnAddProduct)
        btnCancel = view.findViewById(R.id.btnCancel)
        spinnerCategory = view.findViewById(R.id.spinnerCategory)

        // Set up category options
        val categories = listOf("Food", "Bakery", "Beverage", "Liquor", "Dessert")
        val adapter = ArrayAdapter(requireContext(), R.layout.spinner_item_custom, categories)
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item_custom)
        spinnerCategory.adapter = adapter
    }

    private fun setupClickListeners() {
        ivProductImage.setOnClickListener {
            showImagePickerDialog()
        }

        btnAddProduct.setOnClickListener {
            if (validateInputs() && !isUploading) {
                addProduct()
            }
        }

        btnCancel.setOnClickListener {
            clearForm()
        }
    }
    
    private fun showImagePickerDialog() {
        val options = arrayOf("Camera", "Gallery")
        val builder = android.app.AlertDialog.Builder(requireContext())
        builder.setTitle("Select Image")
        builder.setItems(options) { _, which ->
            when (which) {
                0 -> openCamera()
                1 -> openGallery()
            }
        }
        builder.show()
    }
    
    private fun openCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(requireActivity().packageManager) != null) {
            imagePickerLauncher.launch(intent)
        } else {
            Toast.makeText(context, "Camera not available", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        intent.type = "image/*"
        imagePickerLauncher.launch(intent)
    }
    
    private fun convertImageToBase64(uri: Uri) {
        try {
            val inputStream: InputStream? = requireContext().contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            
            // Resize image to reduce size (optional but recommended)
            val resizedBitmap = resizeImage(bitmap, 800, 600)
            
            val byteArrayOutputStream = ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream)
            val byteArray = byteArrayOutputStream.toByteArray()
            
            selectedImageBase64 = Base64.encodeToString(byteArray, Base64.DEFAULT)
            
            Log.d("AddProduct", "Image converted to Base64. Size: ${selectedImageBase64?.length ?: 0} characters")
            
        } catch (e: Exception) {
            Log.e("AddProduct", "Failed to convert image to Base64", e)
            Toast.makeText(context, "Failed to process image: ${e.message}", Toast.LENGTH_SHORT).show()
            selectedImageBase64 = null
        }
    }
    
    private fun resizeImage(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val originalWidth = bitmap.width
        val originalHeight = bitmap.height
        
        val ratio = min(
            maxWidth.toFloat() / originalWidth,
            maxHeight.toFloat() / originalHeight
        )
        
        val newWidth = (originalWidth * ratio).toInt()
        val newHeight = (originalHeight * ratio).toInt()
        
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun validateInputs(): Boolean {
        val name = etProductName.text.toString().trim()
        val description = etProductDescription.text.toString().trim()
        val price = etProductPrice.text.toString().trim()
        val prepTime = etPreparationTime.text.toString().trim()

        when {
            name.isEmpty() -> {
                etProductName.error = "Product name is required"
                return false
            }
            description.isEmpty() -> {
                etProductDescription.error = "Description is required"
                return false
            }
            price.isEmpty() -> {
                etProductPrice.error = "Price is required"
                return false
            }
            prepTime.isEmpty() -> {
                etPreparationTime.error = "Preparation time is required"
                return false
            }
            else -> return true
        }
    }

    private fun addProduct() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(context, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        
        val name = etProductName.text.toString().trim()
        val description = etProductDescription.text.toString().trim()
        val priceText = etProductPrice.text.toString().trim()
        val prepTimeText = etPreparationTime.text.toString().trim()
        val isAvailable = switchAvailability.isChecked
        
        // Convert price and prep time to numbers
        val price = priceText.toDoubleOrNull()
        val prepTime = prepTimeText.toIntOrNull()
        
        if (price == null) {
            etProductPrice.error = "Invalid price format"
            return
        }
        
        if (prepTime == null) {
            etPreparationTime.error = "Invalid preparation time"
            return
        }
        
        // Set loading state
        isUploading = true
        btnAddProduct.isEnabled = false
        btnAddProduct.text = "Adding Product..."
        
        // Save product directly to Firestore with Base64 image
        saveProductToFirestore(currentUser.uid, name, description, price, prepTime, isAvailable, selectedImageBase64)
    }
    
    private fun saveProductToFirestore(
        userId: String, name: String, description: String, 
        price: Double, prepTime: Int, isAvailable: Boolean, imageBase64: String?
    ) {
        val category = spinnerCategory.selectedItem?.toString() ?: "General"
        val productData = hashMapOf(
            "name" to name,
            "description" to description,
            "price" to price,
            "preparationTime" to prepTime,
            "isAvailable" to isAvailable,
            "imageBase64" to (imageBase64 ?: ""), // Store as Base64 string
            "businessOwnerId" to userId,
            "createdAt" to System.currentTimeMillis(),
            "orderCount" to 0,
            "category" to category
        )
        
        Log.d("AddProduct", "Saving product to Firestore. Image size: ${imageBase64?.length ?: 0} characters")
        
        firestore.collection("menu_items")
            .add(productData)
            .addOnSuccessListener { documentReference ->
                Log.d("AddProduct", "Product added with ID: ${documentReference.id}")
                Toast.makeText(context, "Product '$name' added successfully!", Toast.LENGTH_SHORT).show()
                clearForm()
                resetUploadState()
            }
            .addOnFailureListener { exception ->
                Log.w("AddProduct", "Error adding product", exception)
                
                // Check if it's a document size issue
                if (exception.message?.contains("maximum size") == true || 
                    exception.message?.contains("too large") == true) {
                    Toast.makeText(context, "Image too large. Please select a smaller image.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Failed to add product: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
                resetUploadState()
            }
    }
    
    private fun resetUploadState() {
        isUploading = false
        btnAddProduct.isEnabled = true
        btnAddProduct.text = "Add Product"
    }

    private fun clearForm() {
        etProductName.text.clear()
        etProductDescription.text.clear()
        etProductPrice.text.clear()
        etPreparationTime.text.clear()
        switchAvailability.isChecked = true
        
        // Reset image
        selectedImageUri = null
        selectedImageBase64 = null
        ivProductImage.setImageResource(R.drawable.ic_launcher_foreground) // Placeholder for image icon
        
        etProductName.clearFocus()
        etProductDescription.clearFocus()
        etProductPrice.clearFocus()
        etPreparationTime.clearFocus()
    }
}
