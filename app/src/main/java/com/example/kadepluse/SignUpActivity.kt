package com.example.kadepluse

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignUpActivity : AppCompatActivity() {

    private lateinit var spinnerRole: Spinner
    private lateinit var formContainer: LinearLayout
    private lateinit var btnSignUp: MaterialButton
    private lateinit var tvSignIn: TextView
    private lateinit var progressBar: ProgressBar

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var selectedRole = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        // Hide the action bar
        supportActionBar?.hide()

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        initViews()
        setupRoleSpinner()
        setupClickListeners()
    }

    private fun initViews() {
        spinnerRole = findViewById(R.id.spinner_role)
        formContainer = findViewById(R.id.ll_form_container)
        btnSignUp = findViewById(R.id.btn_sign_up)
        tvSignIn = findViewById(R.id.tv_sign_in)
        
        // Create progress bar programmatically
        progressBar = ProgressBar(this)
        progressBar.visibility = View.GONE
        
        // Add progress bar to the layout
        val parent = findViewById<android.view.ViewGroup>(android.R.id.content)
        parent.addView(progressBar)
    }

    private fun setupRoleSpinner() {
        // Create custom adapter for better styling
        val roles = resources.getStringArray(R.array.user_roles)
        val adapter = ArrayAdapter(this, R.layout.spinner_item, roles)
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        spinnerRole.adapter = adapter
        
        spinnerRole.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position > 0) { // Skip "Select Role" option
                    selectedRole = roles[position]
                    generateForm(selectedRole)
                } else {
                    selectedRole = ""
                    formContainer.removeAllViews()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupClickListeners() {
        btnSignUp.setOnClickListener {
            if (validateForm()) {
                performSignUp()
            }
        }

        tvSignIn.setOnClickListener {
            // Navigate to sign in activity
            finish()
        }
    }

    private fun generateForm(role: String) {
        formContainer.removeAllViews()

        // Common fields for all roles
        addInputField("Full Name", "", "name")
        addInputField("Email", "", "email")
        addInputField("Phone Number", "", "phone")
        addInputField("Password", "", "password", isPassword = true)
        addInputField("Confirm Password", "", "confirm_password", isPassword = true)

        // Role-specific fields
        when (role) {
            "Customer" -> {
                // Delivery Address field removed as requested
            }
            "Business Owner" -> {
                addInputField("Business Name", "", "business_name")
                addInputField("Business Address", "", "business_address")
                addInputField("Business Type", "", "business_type")
                addInputField("Business License", "", "license")
                addInputField("Tax ID", "", "tax_id")
            }
            "Delivery Agent" -> {
                addInputField("Vehicle Type", "", "vehicle_type")
                addInputField("License Number", "", "license_number")
                addInputField("Emergency Contact", "", "emergency_contact")
                addInputField("Current Address", "", "current_address")
            }
        }
    }

    private fun addInputField(
        label: String,
        hint: String,
        tag: String,
        isPassword: Boolean = false
    ) {
        val textInputLayout = TextInputLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 20.dpToPx()
            }
            this.hint = label
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxBackgroundColorResource(R.color.background_light)
            // Create color state list for stroke colors that match your theme
            val strokeColors = android.content.res.ColorStateList(
                arrayOf(
                    intArrayOf(android.R.attr.state_focused), // focused
                    intArrayOf() // default
                ),
                intArrayOf(
                    resources.getColor(R.color.brand_orange, theme), // focused color (orange)
                    resources.getColor(R.color.text_primary, theme) // default color (black)
                )
            )
            setBoxStrokeColorStateList(strokeColors)
            boxStrokeWidth = 1.dpToPx()
            boxStrokeWidthFocused = 2.dpToPx()
            setBoxCornerRadii(14f, 14f, 14f, 14f)
            
            // Style the hint and error colors
            setHintTextColor(
                android.content.res.ColorStateList(
                    arrayOf(
                        intArrayOf(android.R.attr.state_focused),
                        intArrayOf()
                    ),
                    intArrayOf(
                        resources.getColor(R.color.brand_orange, theme), // focused hint (orange)
                        resources.getColor(R.color.text_primary, theme) // default hint (darker)
                    )
                )
            )
            setErrorTextColor(
                android.content.res.ColorStateList.valueOf(
                    resources.getColor(R.color.brand_orange, theme)
                )
            )
        }

        val editText = TextInputEditText(this).apply {
            this.tag = tag
            if (isPassword) {
                inputType = android.text.InputType.TYPE_CLASS_TEXT or 
                           android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            textSize = 16f
            setTextColor(resources.getColor(R.color.text_primary, theme))
            setPadding(20.dpToPx(), 22.dpToPx(), 20.dpToPx(), 22.dpToPx())
            background = null // Remove default background
        }

        textInputLayout.addView(editText)
        formContainer.addView(textInputLayout)
    }

    private fun validateForm(): Boolean {
        if (selectedRole.isEmpty()) {
            Toast.makeText(this, "Please select a role", Toast.LENGTH_SHORT).show()
            return false
        }

        var isValid = true
        val emailField = formContainer.findViewWithTag<TextInputEditText>("email")
        val passwordField = formContainer.findViewWithTag<TextInputEditText>("password")
        val confirmPasswordField = formContainer.findViewWithTag<TextInputEditText>("confirm_password")
        
        // Validate all fields are filled
        for (i in 0 until formContainer.childCount) {
            val textInputLayout = formContainer.getChildAt(i) as? TextInputLayout
            val editText = textInputLayout?.editText
            if (editText?.text.toString().trim().isEmpty()) {
                textInputLayout?.error = "This field is required"
                isValid = false
            } else {
                textInputLayout?.error = null
            }
        }
        
        // Validate email format
        val email = emailField?.text.toString().trim()
        if (email.isNotEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            (emailField?.parent?.parent as? TextInputLayout)?.error = "Please enter a valid email address"
            isValid = false
        }
        
        // Validate password length
        val password = passwordField?.text.toString().trim()
        if (password.isNotEmpty() && password.length < 6) {
            (passwordField?.parent?.parent as? TextInputLayout)?.error = "Password must be at least 6 characters"
            isValid = false
        }
        
        // Validate password confirmation
        val confirmPassword = confirmPasswordField?.text.toString().trim()
        if (password != confirmPassword) {
            (confirmPasswordField?.parent?.parent as? TextInputLayout)?.error = "Passwords do not match"
            isValid = false
        }

        return isValid
    }
    
    private fun performSignUp() {
        val email = formContainer.findViewWithTag<TextInputEditText>("email")?.text.toString().trim()
        val password = formContainer.findViewWithTag<TextInputEditText>("password")?.text.toString().trim()
        
        // Show loading
        setLoading(true)
        
        // Create user with Firebase Auth
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Sign up success
                    val user = auth.currentUser
                    Log.d("SignUpActivity", "createUserWithEmail:success")
                    
                    // Create user document in Firestore
                    user?.let { firebaseUser ->
                        createUserDocument(firebaseUser.uid, email)
                    }
                } else {
                    // If sign up fails, display a message to the user.
                    setLoading(false)
                    Log.w("SignUpActivity", "createUserWithEmail:failure", task.exception)
                    Toast.makeText(this, "Registration failed: ${task.exception?.message}", 
                        Toast.LENGTH_LONG).show()
                }
            }
    }
    
    private fun createUserDocument(userId: String, email: String) {
        // Collect form data
        val fullName = formContainer.findViewWithTag<TextInputEditText>("name")?.text.toString().trim()
        val phoneNumber = formContainer.findViewWithTag<TextInputEditText>("phone")?.text.toString().trim()
        
        // Create base user data
        val userData = mutableMapOf<String, Any>(
            "email" to email,
            "fullName" to fullName,
            "role" to selectedRole.uppercase().replace(" ", "_"),
            "phoneNumber" to phoneNumber,
            "createdAt" to System.currentTimeMillis()
        )
        
        // Add role-specific data
        when (selectedRole) {
            "Customer" -> {
                val address = formContainer.findViewWithTag<TextInputEditText>("address")?.text.toString().trim()
                userData["address"] = address
            }
            "Business Owner" -> {
                val businessName = formContainer.findViewWithTag<TextInputEditText>("business_name")?.text.toString().trim()
                val businessAddress = formContainer.findViewWithTag<TextInputEditText>("business_address")?.text.toString().trim()
                val businessType = formContainer.findViewWithTag<TextInputEditText>("business_type")?.text.toString().trim()
                val license = formContainer.findViewWithTag<TextInputEditText>("license")?.text.toString().trim()
                val taxId = formContainer.findViewWithTag<TextInputEditText>("tax_id")?.text.toString().trim()
                
                userData["restaurantName"] = businessName
                userData["businessAddress"] = businessAddress
                userData["businessType"] = businessType
                userData["businessLicense"] = license
                userData["taxId"] = taxId
            }
            "Delivery Agent" -> {
                val vehicleType = formContainer.findViewWithTag<TextInputEditText>("vehicle_type")?.text.toString().trim()
                val licenseNumber = formContainer.findViewWithTag<TextInputEditText>("license_number")?.text.toString().trim()
                val emergencyContact = formContainer.findViewWithTag<TextInputEditText>("emergency_contact")?.text.toString().trim()
                val currentAddress = formContainer.findViewWithTag<TextInputEditText>("current_address")?.text.toString().trim()
                
                userData["vehicleType"] = vehicleType.uppercase()
                userData["licenseNumber"] = licenseNumber
                userData["emergencyContact"] = emergencyContact
                userData["currentAddress"] = currentAddress
            }
        }
        
        // Save to Firestore in role-specific collection
        val collectionName = when (selectedRole) {
            "Customer" -> "customers"
            "Business Owner" -> "business_owners"
            "Delivery Agent" -> "delivery_agents"
            else -> "customers" // fallback
        }
        
        firestore.collection(collectionName).document(userId)
            .set(userData)
            .addOnSuccessListener {
                setLoading(false)
                Log.d("SignUpActivity", "User document created successfully")
                Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show()
                navigateToRoleActivity(selectedRole.uppercase().replace(" ", "_"), fullName)
            }
            .addOnFailureListener { exception ->
                setLoading(false)
                Log.w("SignUpActivity", "Error creating user document", exception)
                Toast.makeText(this, "Error saving user data: ${exception.message}", 
                    Toast.LENGTH_LONG).show()
            }
    }
    
    private fun navigateToRoleActivity(role: String, fullName: String) {
        val targetActivity = when (role) {
            "CUSTOMER" -> CustomerActivity::class.java
            "BUSINESS_OWNER" -> BusinessOwnerActivity::class.java  
            "DELIVERY_AGENT" -> DeliveryAgentActivity::class.java
            else -> {
                Toast.makeText(this, "Invalid user role: $role", Toast.LENGTH_LONG).show()
                return
            }
        }
        
        // Show success message with role info
        val roleMessage = when (role) {
            "CUSTOMER" -> "Welcome Customer!"
            "BUSINESS_OWNER" -> "Welcome Business Owner!"
            "DELIVERY_AGENT" -> "Welcome Delivery Agent!"
            else -> "Welcome!"
        }
        
        Toast.makeText(this, "$roleMessage $fullName", Toast.LENGTH_SHORT).show()
        
        // Navigate to role-specific activity
        val intent = Intent(this, targetActivity)
        intent.putExtra("userId", auth.currentUser?.uid)
        intent.putExtra("role", role)
        intent.putExtra("fullName", fullName)
        startActivity(intent)
        finish()
        
        // Add smooth transition
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
    
    private fun setLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        btnSignUp.isEnabled = !isLoading
        spinnerRole.isEnabled = !isLoading
        
        // Disable/enable all form fields
        for (i in 0 until formContainer.childCount) {
            val textInputLayout = formContainer.getChildAt(i) as? TextInputLayout
            textInputLayout?.editText?.isEnabled = !isLoading
        }
    }

    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}
