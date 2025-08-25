package com.example.kadepluse

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var currentUserData: Map<String, Any>? = null
    private var userCollectionName: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        
        loadUserData(view)
    }
    
    private fun loadUserData(view: View) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(requireContext(), "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading state
        showLoading(view, true)
        
        // Search for user across all collections
        val collections = listOf("customers", "business_owners", "delivery_agents")
        searchUserInCollections(view, currentUser.uid, collections, 0)
    }
    
    private fun searchUserInCollections(view: View, userId: String, collections: List<String>, index: Int) {
        if (index >= collections.size) {
            showLoading(view, false)
            Toast.makeText(requireContext(), "User data not found", Toast.LENGTH_SHORT).show()
            return
        }
        
        val collectionName = collections[index]
        
        firestore.collection(collectionName).document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    currentUserData = document.data
                    userCollectionName = collectionName
                    showLoading(view, false)
                    setupViews(view)
                } else {
                    // Try next collection
                    searchUserInCollections(view, userId, collections, index + 1)
                }
            }
            .addOnFailureListener { exception ->
                Log.w("ProfileFragment", "Error searching in $collectionName", exception)
                // Try next collection on error
                searchUserInCollections(view, userId, collections, index + 1)
            }
    }
    
    private fun showLoading(view: View, show: Boolean) {
        // Loading indicator removed. Implement a proper loading UI if needed.
    }

    private fun setupViews(view: View) {
        val welcomeMessage = view.findViewById<TextView>(R.id.tvWelcomeMessage)
        val emailText = view.findViewById<TextView>(R.id.tvEmail)
        val nameText = view.findViewById<TextView>(R.id.tvName)
        val passwordText = view.findViewById<TextView>(R.id.tvPassword)
        val telephoneText = view.findViewById<TextView>(R.id.tvTelephone)
        val editButton = view.findViewById<Button>(R.id.btnEdit)
        val restaurantNameText = view.findViewById<TextView?>(R.id.tvRestaurantName)

        // Get user data from Firebase
        val userData = currentUserData
        if (userData == null) {
            Toast.makeText(requireContext(), "Failed to load user data", Toast.LENGTH_SHORT).show()
            return
        }
        
        val userRole = userData["role"] as? String ?: ""
        val isBusinessOwner = userRole == "BUSINESS_OWNER"
        val fullName = userData["fullName"] as? String ?: "User"
        val email = userData["email"] as? String ?: ""
        val phoneNumber = userData["phoneNumber"] as? String ?: ""
        val restaurantName = userData["restaurantName"] as? String ?: userData["businessName"] as? String ?: ""

        // Set user data from Firebase
        welcomeMessage.text = "Welcome $fullName!"
        emailText.text = email
        nameText.text = fullName
        passwordText.text = "••••••••••••"
        telephoneText.text = phoneNumber
        
        if (isBusinessOwner && restaurantNameText != null && restaurantName.isNotEmpty()) {
            restaurantNameText.text = restaurantName
            restaurantNameText.visibility = View.VISIBLE
        } else if (restaurantNameText != null) {
            restaurantNameText.visibility = View.GONE
        }

        // Set edit button click listener
        editButton.setOnClickListener {
            showEditDialog(emailText, nameText, passwordText, telephoneText, welcomeMessage, restaurantNameText)
        }

        // Add logout functionality programmatically
        addLogoutFunctionality(view)
    }

    private fun showEditDialog(
        emailText: TextView, 
        nameText: TextView, 
        passwordText: TextView, 
        telephoneText: TextView,
        welcomeMessage: TextView,
        restaurantNameText: TextView?
    ) {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_edit_profile)
        // Set dialog window background to transparent to remove unwanted border
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val emailEdit = dialog.findViewById<EditText>(R.id.etEmail)
        val nameEdit = dialog.findViewById<EditText>(R.id.etName)
        val passwordEdit = dialog.findViewById<EditText>(R.id.etPassword)
        val telephoneEdit = dialog.findViewById<EditText>(R.id.etTelephone)
        val restaurantNameEdit = dialog.findViewById<EditText?>(R.id.etRestaurantName)
        val saveButton = dialog.findViewById<Button>(R.id.btnSave)
        val cancelButton = dialog.findViewById<Button>(R.id.btnCancel)

        // Set custom backgrounds programmatically to override any default styling
        val customBackground = resources.getDrawable(R.drawable.edit_field_background, null)
        emailEdit.background = customBackground
        nameEdit.background = customBackground
        passwordEdit.background = customBackground
        telephoneEdit.background = customBackground
        restaurantNameEdit?.background = customBackground

        // Pre-fill current data
        emailEdit.setText(emailText.text.toString())
        nameEdit.setText(nameText.text.toString())
        passwordEdit.setText("") // Don't pre-fill password for security
        telephoneEdit.setText(telephoneText.text.toString())
        restaurantNameEdit?.setText(restaurantNameText?.text?.toString() ?: "")

        // Set button listeners
        saveButton.setOnClickListener {
            val newEmail = emailEdit.text.toString().trim()
            val newName = nameEdit.text.toString().trim()
            val newPassword = passwordEdit.text.toString().trim()
            val newTelephone = telephoneEdit.text.toString().trim()
            val newRestaurantName = restaurantNameEdit?.text?.toString()?.trim() ?: ""

            if (validateInput(newEmail, newName, newPassword, newTelephone)) {
                // Show loading
                saveButton.isEnabled = false
                saveButton.text = "Saving..."
                
                // Update Firebase
                updateUserInFirebase(
                    newEmail, newName, newPassword, newTelephone, newRestaurantName,
                    emailText, nameText, passwordText, telephoneText, welcomeMessage, restaurantNameText,
                    dialog, saveButton
                )
            }
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
    
    private fun updateUserInFirebase(
        newEmail: String, newName: String, newPassword: String, newTelephone: String, newRestaurantName: String,
        emailText: TextView, nameText: TextView, passwordText: TextView, telephoneText: TextView, 
        welcomeMessage: TextView, restaurantNameText: TextView?, dialog: Dialog, saveButton: Button
    ) {
        val currentUser = auth.currentUser
        val collectionName = userCollectionName
        
        if (currentUser == null || collectionName == null) {
            Toast.makeText(requireContext(), "Error: User not found", Toast.LENGTH_SHORT).show()
            saveButton.isEnabled = true
            saveButton.text = "Save"
            return
        }
        
        // Prepare updates map
        val updates = mutableMapOf<String, Any>(
            "fullName" to newName,
            "phoneNumber" to newTelephone,
            "email" to newEmail
        )
        
        // Add role-specific fields
        when (collectionName) {
            "business_owners" -> {
                if (newRestaurantName.isNotEmpty()) {
                    updates["restaurantName"] = newRestaurantName
                }
            }
        }
        
        // Update Firestore document
        firestore.collection(collectionName).document(currentUser.uid)
            .update(updates)
            .addOnSuccessListener {
                // Update Firebase Auth email if changed
                if (newEmail != currentUser.email && newEmail.isNotEmpty()) {
                    currentUser.updateEmail(newEmail)
                        .addOnSuccessListener {
                            updatePasswordIfNeeded(newPassword, currentUser, emailText, nameText, passwordText, telephoneText, welcomeMessage, restaurantNameText, dialog, saveButton, updates)
                        }
                        .addOnFailureListener { exception ->
                            Log.w("ProfileFragment", "Email update failed", exception)
                            // Continue with other updates even if email update fails
                            updatePasswordIfNeeded(newPassword, currentUser, emailText, nameText, passwordText, telephoneText, welcomeMessage, restaurantNameText, dialog, saveButton, updates)
                        }
                } else {
                    updatePasswordIfNeeded(newPassword, currentUser, emailText, nameText, passwordText, telephoneText, welcomeMessage, restaurantNameText, dialog, saveButton, updates)
                }
            }
            .addOnFailureListener { exception ->
                Log.w("ProfileFragment", "Firestore update failed", exception)
                Toast.makeText(requireContext(), "Failed to update profile: ${exception.message}", Toast.LENGTH_LONG).show()
                saveButton.isEnabled = true
                saveButton.text = "Save"
            }
    }
    
    private fun updatePasswordIfNeeded(
        newPassword: String, currentUser: com.google.firebase.auth.FirebaseUser,
        emailText: TextView, nameText: TextView, passwordText: TextView, telephoneText: TextView,
        welcomeMessage: TextView, restaurantNameText: TextView?, dialog: Dialog, saveButton: Button,
        updates: Map<String, Any>
    ) {
        if (newPassword.isNotEmpty()) {
            currentUser.updatePassword(newPassword)
                .addOnSuccessListener {
                    updateUIAndFinish(emailText, nameText, passwordText, telephoneText, welcomeMessage, restaurantNameText, dialog, saveButton, updates, true)
                }
                .addOnFailureListener { exception ->
                    Log.w("ProfileFragment", "Password update failed", exception)
                    Toast.makeText(requireContext(), "Password update failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                    updateUIAndFinish(emailText, nameText, passwordText, telephoneText, welcomeMessage, restaurantNameText, dialog, saveButton, updates, false)
                }
        } else {
            updateUIAndFinish(emailText, nameText, passwordText, telephoneText, welcomeMessage, restaurantNameText, dialog, saveButton, updates, false)
        }
    }
    
    private fun updateUIAndFinish(
        emailText: TextView, nameText: TextView, passwordText: TextView, telephoneText: TextView,
        welcomeMessage: TextView, restaurantNameText: TextView?, dialog: Dialog, saveButton: Button,
        updates: Map<String, Any>, passwordUpdated: Boolean
    ) {
        // Update local data
        currentUserData = currentUserData?.toMutableMap()?.apply {
            putAll(updates)
        }
        
        // Update UI
        emailText.text = updates["email"] as? String ?: emailText.text
        nameText.text = updates["fullName"] as? String ?: nameText.text
        if (passwordUpdated) {
            passwordText.text = "••••••••"
        }
        telephoneText.text = updates["phoneNumber"] as? String ?: telephoneText.text
        welcomeMessage.text = "Welcome ${updates["fullName"]}!"
        
        if (restaurantNameText != null && updates.containsKey("restaurantName")) {
            restaurantNameText.text = updates["restaurantName"] as? String ?: ""
        }
        
        // Show success message
        Toast.makeText(requireContext(), "Profile updated successfully!", Toast.LENGTH_SHORT).show()
        
        // Reset button and close dialog
        saveButton.isEnabled = true
        saveButton.text = "Save"
        dialog.dismiss()
    }

    private fun validateInput(email: String, name: String, password: String, telephone: String): Boolean {
        if (email.isEmpty()) {
            Toast.makeText(requireContext(), "Email cannot be empty", Toast.LENGTH_SHORT).show()
            return false
        }
        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show()
            return false
        }
        if (telephone.isEmpty()) {
            Toast.makeText(requireContext(), "Telephone cannot be empty", Toast.LENGTH_SHORT).show()
            return false
        }
        if (!email.contains("@")) {
            Toast.makeText(requireContext(), "Please enter a valid email", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun addLogoutFunctionality(view: View) {
        // Create logout button programmatically and add it to the layout
        val scrollView = view as? android.widget.ScrollView
        val linearLayout = scrollView?.getChildAt(0) as? LinearLayout
        
        if (linearLayout != null) {
            // Create logout button
            val logoutButton = Button(requireContext()).apply {
                text = "Logout"
                setTextColor(Color.WHITE)
                textSize = 18f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setBackgroundResource(R.drawable.red_button_background)
                
                // Set layout parameters - exact same size as edit button (64dp)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (64 * resources.displayMetrics.density).toInt() // 64dp converted to pixels
                ).apply {
                    topMargin = 24
                    bottomMargin = 96
                }
                layoutParams = params
                
                elevation = 6f
                isAllCaps = false
                
                setOnClickListener {
                    showLogoutDialog()
                }
            }
            
            // Add the logout button to the layout
            linearLayout.addView(logoutButton)
        }
    }

    private fun showLogoutDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_logout_confirmation)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val confirmButton = dialog.findViewById<MaterialButton>(R.id.btnLogoutConfirm)
        val cancelButton = dialog.findViewById<MaterialButton>(R.id.btnLogoutCancel)

        confirmButton.setOnClickListener {
            // Perform Firebase logout
            auth.signOut()
            
            Toast.makeText(requireContext(), "Logged out successfully!", Toast.LENGTH_SHORT).show()
            
            dialog.dismiss()
            
            // Navigate back to login screen
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish()
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
