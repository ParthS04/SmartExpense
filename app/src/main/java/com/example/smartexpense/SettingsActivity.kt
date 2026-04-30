// This activity handles app settings
// Users can configure budget period and reset options here
package com.example.smartexpense

// Import statements for Android and Firebase components
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import androidx.appcompat.widget.Toolbar
import androidx.appcompat.app.ActionBarDrawerToggle
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.util.*

class SettingsActivity : AppCompatActivity() {
    // UI components and data structures
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var toggle: ActionBarDrawerToggle
    private lateinit var navView: NavigationView

    // Firebase database reference
    private lateinit var databaseReference: DatabaseReference

    // UI elements for settings configuration
    private lateinit var periodSpinner: AutoCompleteTextView
    private lateinit var resetDateSpinner: AutoCompleteTextView
    private lateinit var autoResetSwitch: SwitchMaterial

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        // Connect to Firebase database for settings
        databaseReference = FirebaseDatabase.getInstance().getReference("settings")

        // Set up the app bar (toolbar)
        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        // Set up the navigation drawer
        drawerLayout = findViewById(R.id.drawer_layout)
        navView = findViewById(R.id.nav_view)
        toggle = ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close)
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Set up navigation menu item handlers
        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_add_expense -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_view_expenses -> {
                    startActivity(Intent(this, ViewExpensesActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_currency_converter -> {
                    startActivity(Intent(this, CurrencyConverterActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_budget_goals -> {
                    startActivity(Intent(this, BudgetGoalsActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_settings -> {
                    drawerLayout.closeDrawers()
                    true
                }
                else -> false
            }
        }

        // Initialize all settings UI components
        periodSpinner = findViewById(R.id.periodSpinner)
        resetDateSpinner = findViewById(R.id.resetDateSpinner)
        autoResetSwitch = findViewById(R.id.autoResetSwitch)
        val resetAllButton: com.google.android.material.button.MaterialButton = findViewById(R.id.resetAllButton)

        resetAllButton.setOnClickListener {
            showResetConfirmationDialog()
        }

        // Set up the period spinner with options
        val periods = arrayOf("Monthly", "Weekly", "Yearly")
        val periodAdapter = ArrayAdapter(this, R.layout.dropdown_item, periods)
        periodSpinner.setAdapter(periodAdapter)

        // Set up listener for when period changes
        periodSpinner.setOnItemClickListener { _, _, _, _ ->
            updateResetDateOptions()
            saveSettings()
        }

        // Set up listeners to save settings when changed
        resetDateSpinner.setOnItemClickListener { _, _, _, _ ->
            saveSettings()
        }

        autoResetSwitch.setOnCheckedChangeListener { _, _ ->
            saveSettings()
        }

        // Load any previously saved settings
        loadSettings()
    }

    private fun updateResetDateOptions() {
        val resetDates = when (periodSpinner.text.toString()) {
            "Monthly" -> (1..31).map { it.toString() }
            "Weekly" -> listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
            "Yearly" -> listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
            else -> (1..31).map { it.toString() }
        }
        val resetDateAdapter = ArrayAdapter(this, R.layout.dropdown_item, resetDates)
        resetDateSpinner.setAdapter(resetDateAdapter)
    }

    private fun loadSettings() {
        databaseReference.get().addOnSuccessListener { snapshot ->
            val settings = snapshot.getValue(Settings::class.java)
            if (settings != null) {
                periodSpinner.setText(settings.budgetPeriod, false)
                updateResetDateOptions()
                resetDateSpinner.setText(settings.resetDate, false)
                autoResetSwitch.isChecked = settings.autoReset
            }
        }
    }

    private fun saveSettings() {
        val updates = hashMapOf<String, Any>(
            "budgetPeriod" to periodSpinner.text.toString().ifEmpty { "Monthly" },
            "resetDate" to resetDateSpinner.text.toString().ifEmpty { "1" },
            "autoReset" to autoResetSwitch.isChecked
        )
        
        databaseReference.updateChildren(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "Settings synced", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Sync error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showResetConfirmationDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Reset All Data")
            .setMessage("Are you sure you want to delete all expense history? This cannot be undone.")
            .setPositiveButton("Reset") { _, _ ->
                FirebaseDatabase.getInstance().getReference("budget").removeValue()
                    .addOnSuccessListener {
                        Toast.makeText(this, "All expenses cleared", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}