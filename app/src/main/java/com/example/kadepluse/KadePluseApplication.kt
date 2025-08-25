package com.example.kadepluse

import android.app.Application
import com.example.kadepluse.utils.FirebaseUtils

class KadePluseApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Firebase
        FirebaseUtils.initializeFirebase()
    }
}
