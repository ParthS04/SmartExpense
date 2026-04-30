// This activity shows the splash screen with a fade-in animation
package com.example.smartexpense

// Import statements for Android components
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.animation.AnimationUtils
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    // This function is called when the activity is created
    // It shows the splash screen and then launches MainActivity
    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)
            Log.d("SplashActivity", "=== onCreate started ===")
            setContentView(R.layout.activity_splash)

            // Find the TextView
            val appNameTextView = findViewById<TextView>(R.id.appNameTextView)

            // Load animations
            val fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in)
            val scaleUp = AnimationUtils.loadAnimation(this, android.R.anim.fade_in).apply {
                duration = 1000
            }

            // Set animation duration
            fadeIn.duration = 1500

            // Start animations
            appNameTextView.startAnimation(fadeIn)
            appNameTextView.startAnimation(scaleUp)

            // After 2 seconds, launch MainActivity and close this activity
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    Log.d("SplashActivity", "Starting MainActivity")
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                } catch (e: Exception) {
                    Log.e("SplashActivity", "Error launching MainActivity: ${e.message}")
                    Log.e("SplashActivity", "Stack trace: ${e.stackTraceToString()}")
                    Toast.makeText(this, "Error starting app: ${e.message}", Toast.LENGTH_LONG).show()
                    finish()
                }
            }, 2000)  // 2000 ms = 2 seconds delay
            
            Log.d("SplashActivity", "=== onCreate completed ===")
        } catch (e: Exception) {
            Log.e("SplashActivity", "Fatal error in onCreate: ${e.message}")
            Log.e("SplashActivity", "Stack trace: ${e.stackTraceToString()}")
            Toast.makeText(this, "Error initializing app: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }
}