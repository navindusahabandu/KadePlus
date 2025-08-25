package com.example.kadepluse

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class GetStartedActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_get_started)

        // Hide the action bar
        supportActionBar?.hide()

        // Initialize views
        val btnGetStarted = findViewById<MaterialButton>(R.id.btn_get_started)
        val tvSignUp = findViewById<TextView>(R.id.tv_sign_up)

        // Set click listeners
        btnGetStarted.setOnClickListener {
            try {
                navigateToLoginActivity()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Navigation error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        tvSignUp.setOnClickListener {
            navigateToSignUpActivity()
        }
    }

    private fun navigateToLoginActivity() {
        try {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            
            // Add smooth transition
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error opening login screen: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun navigateToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
        
        // Add smooth transition
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun navigateToSignUpActivity() {
        val intent = Intent(this, SignUpActivity::class.java)
        startActivity(intent)
        
        // Add smooth transition
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    override fun onBackPressed() {
        // Optional: Handle back button behavior
        super.onBackPressed()
    }
}
