package com.example.kadepluse

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    
    private val splashTimeOut: Long = 5000 // 5 seconds
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        
        // Hide the action bar
        supportActionBar?.hide()
        
        // No animations needed for logo-only splash screen
        
        // Navigate to GetStartedActivity after timeout
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this@SplashActivity, GetStartedActivity::class.java)
            startActivity(intent)
            finish()
            
            // Add smooth transition
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }, splashTimeOut)
    }
    
    override fun onBackPressed() {
        // Disable back button on splash screen
        // Do nothing
    }
}
