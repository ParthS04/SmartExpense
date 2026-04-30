// This class initializes the application and Firebase
package com.example.smartexpense

// Import statements for Android and Firebase
import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import android.widget.ArrayAdapter
import android.view.View

class SmartExpenseApplication : Application() {
    // This function is called when the application starts
    // It initializes Firebase for the app
    override fun onCreate() {
        try {
            super.onCreate()
            Log.d("SmartExpenseManagerApp", "=== Application onCreate started ===")
            
            // Initialize Firebase
            try {
                Log.d("SmartExpenseManagerApp", "Initializing Firebase")
                // Initialize Firebase first
                FirebaseApp.initializeApp(this)
                
                // Enable offline persistence
                FirebaseDatabase.getInstance().setPersistenceEnabled(true)
                Log.d("SmartExpenseManagerApp", "Firebase initialized successfully")
            } catch (e: Exception) {
                Log.e("SmartExpenseManagerApp", "Firebase initialization failed: ${e.message}")
                Log.e("SmartExpenseManagerApp", "Stack trace: ${e.stackTraceToString()}")
                // Don't throw the exception, just log it
            }
            
            Log.d("SmartExpenseManagerApp", "=== Application onCreate completed ===")
        } catch (e: Exception) {
            Log.e("SmartExpenseManagerApp", "Application initialization failed: ${e.message}")
            Log.e("SmartExpenseManagerApp", "Stack trace: ${e.stackTraceToString()}")
            // Re-throw the exception to ensure the app doesn't start in a bad state
            throw e
        }
    }
} 