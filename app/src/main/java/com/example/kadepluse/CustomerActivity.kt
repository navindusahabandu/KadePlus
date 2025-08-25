package com.example.kadepluse

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.example.kadepluse.OrdersFragment

class CustomerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer)

        // Hide the action bar
        supportActionBar?.hide()

        // Initialize with home fragment
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, CustomerHomeFragment())
                .commit()
        }

        setupBottomNavigation()
    }

    private fun setupBottomNavigation() {
        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottom_navigation_customer)
        
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    // Handle home navigation
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, CustomerHomeFragment())
                        .commit()
                    true
                }
                R.id.nav_orders -> {
                    // Handle orders navigation
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, OrdersFragment())
                        .commit()
                    true
                }
                R.id.nav_profile -> {
                    // Handle profile navigation
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, ProfileFragment())
                        .commit()
                    true
                }
                else -> false
            }
        }
    }
}
