package com.example.kadepluse

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var tilUsername: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var etUsername: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var tvForgotPassword: TextView
    private lateinit var tvSignUp: TextView
    private lateinit var progressBar: ProgressBar
    
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Hide the action bar
        supportActionBar?.hide()

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        initViews()
        setupClickListeners()
    }

    private fun initViews() {
        tilUsername = findViewById(R.id.til_username)
        tilPassword = findViewById(R.id.til_password)
        etUsername = findViewById(R.id.et_username)
        etPassword = findViewById(R.id.et_password)
        btnLogin = findViewById(R.id.btn_login)
        tvForgotPassword = findViewById(R.id.tv_forgot_password)
        tvSignUp = findViewById(R.id.tv_sign_up)
        
        // Create progress bar programmatically
        progressBar = ProgressBar(this)
        progressBar.visibility = View.GONE
        
        // Add progress bar to the layout
        val parent = findViewById<android.view.ViewGroup>(android.R.id.content)
        parent.addView(progressBar)
    }

    private fun setupClickListeners() {
        btnLogin.setOnClickListener {
            if (validateInput()) {
                performLogin()
            }
        }

        tvForgotPassword.setOnClickListener {

        }

        tvSignUp.setOnClickListener {
            // Navigate to SignUpActivity
            startActivity(Intent(this, SignUpActivity::class.java))
        }
    }

    private fun validateInput(): Boolean {
        val email = etUsername.text.toString().trim()
        val password = etPassword.text.toString().trim()

        var isValid = true

        // Validate email
        if (email.isEmpty()) {
            tilUsername.error = "Email is required"
            isValid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilUsername.error = "Please enter a valid email address"
            isValid = false
        } else {
            tilUsername.error = null
        }

        // Validate password
        if (password.isEmpty()) {
            tilPassword.error = "Password is required"
            isValid = false
        } else if (password.length < 6) {
            tilPassword.error = "Password must be at least 6 characters"
            isValid = false
        } else {
            tilPassword.error = null
        }

        return isValid
    }

    private fun performLogin() {
        val email = etUsername.text.toString().trim()
        val password = etPassword.text.toString().trim()

        // Show loading
        setLoading(true)

        // Sign in with Firebase Auth
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                setLoading(false)
                
                if (task.isSuccessful) {
                    // Sign in success
                    val user = auth.currentUser
                    Log.d("LoginActivity", "signInWithEmail:success")
                    
                    // Get user role from Firestore
                    getUserRoleAndNavigate(user?.uid ?: "")
                    
                } else {
                    // If sign in fails, display a message to the user.
                    Log.w("LoginActivity", "signInWithEmail:failure", task.exception)
                    Toast.makeText(this, "Authentication failed: ${task.exception?.message}", 
                        Toast.LENGTH_LONG).show()
                }
            }
    }
    
    private fun getUserRoleAndNavigate(userId: String) {
        Log.d("LoginActivity", "Looking for user document with UID: $userId")
        
        // Search across all user collections
        val collections = listOf("customers", "business_owners", "delivery_agents")
        
        searchUserInCollections(userId, collections, 0)
    }
    
    private fun searchUserInCollections(userId: String, collections: List<String>, index: Int) {
        if (index >= collections.size) {
            Log.w("LoginActivity", "Document with UID $userId does not exist in any collection")
            Toast.makeText(this, "User data not found", Toast.LENGTH_SHORT).show()
            return
        }
        
        val collectionName = collections[index]
        Log.d("LoginActivity", "Searching in collection: $collectionName")
        
        firestore.collection(collectionName).document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val role = document.getString("role") ?: ""
                    val fullName = document.getString("fullName") ?: ""
                    
                    Log.d("LoginActivity", "Found user in $collectionName - Role: $role, Name: $fullName")
                    navigateToRoleActivity(role, fullName)
                } else {
                    // Try next collection
                    searchUserInCollections(userId, collections, index + 1)
                }
            }
            .addOnFailureListener { exception ->
                Log.w("LoginActivity", "Error searching in $collectionName", exception)
                // Try next collection on error
                searchUserInCollections(userId, collections, index + 1)
            }
    }
    
    private fun navigateToRoleActivity(role: String, fullName: String) {
        val targetActivity = when (role.uppercase()) {
            "CUSTOMER" -> CustomerActivity::class.java
            "BUSINESS_OWNER" -> BusinessOwnerActivity::class.java  
            "DELIVERY_AGENT" -> DeliveryAgentActivity::class.java
            else -> {
                Toast.makeText(this, "Invalid user role: $role", Toast.LENGTH_LONG).show()
                return
            }
        }
        
        // Show success message with role info
        val roleMessage = when (role.uppercase()) {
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
        btnLogin.isEnabled = !isLoading
        etUsername.isEnabled = !isLoading
        etPassword.isEnabled = !isLoading
    }

    override fun onBackPressed() {
        // Optional: Handle back button behavior
        super.onBackPressed()
    }
}
