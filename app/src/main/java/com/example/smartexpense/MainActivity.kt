package com.example.smartexpense

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class  MainActivity : AppCompatActivity() {
    // UI Components
    private lateinit var database: DatabaseReference  // Stores all expenses
    private lateinit var goalsDatabase: DatabaseReference  // Stores budget goals
    private lateinit var toolbar: Toolbar

    // Navigation drawer components for the side menu
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView

    // Input fields
    private lateinit var shopNameEditText: EditText
    private lateinit var expenseEditText: EditText
    private lateinit var categoryAutoComplete: MaterialAutoCompleteTextView
    private lateinit var customCategoryEditText: EditText
    private lateinit var expenseNoteEditText: EditText
    private lateinit var addExpenseButton: Button
    private lateinit var addNoteSwitch: SwitchMaterial
    private lateinit var totalBalanceValueTextView: TextView
    private lateinit var balanceCard: View

    // Track when the last expense was added to prevent rapid multiple entries
    private var lastExpenseTime = 0L
    private val MIN_EXPENSE_INTERVAL = 1000L  // Minimum 1 second between expenses

    // Initialize budget manager to handle expense operations
    private val smartExpenseManager = SmartExpenseManager()

    // This function is called when the activity is created
    // It sets up the initial UI and initializes all components
    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            Log.d("MainActivity", "Starting onCreate")
            super.onCreate(savedInstanceState)
            Log.d("MainActivity", "Super.onCreate completed")
            
            // Set the app theme and layout
            Log.d("MainActivity", "Setting theme and content view")
            setTheme(R.style.MainActivityTheme)  // Use MainActivityTheme instead of AppTheme
            setContentView(R.layout.activity_main)
            Log.d("MainActivity", "Content view set successfully")

            // Initialize Firebase database connections with error handling
            try {
                Log.d("MainActivity", "Initializing Firebase database references")
                database = FirebaseDatabase.getInstance().getReference("budget")
                goalsDatabase = FirebaseDatabase.getInstance().getReference("goals")
                Log.d("MainActivity", "Firebase database references initialized successfully")
            } catch (e: Exception) {
                Log.e("MainActivity", "Error initializing Firebase: ${e.message}")
                Log.e("MainActivity", "Stack trace: ${e.stackTraceToString()}")
                Toast.makeText(this, "Error connecting to database", Toast.LENGTH_LONG).show()
                finish()
                return
            }

            // Find views
            Log.d("MainActivity", "Finding views")
            try {
                toolbar = findViewById(R.id.toolbar)  // Initialize toolbar first
                drawerLayout = findViewById(R.id.drawer_layout)
                navView = findViewById(R.id.nav_view)
                
                // Set up toolbar as the app bar
                Log.d("MainActivity", "Setting up toolbar")
                setSupportActionBar(toolbar)
                supportActionBar?.apply {
                    setDisplayHomeAsUpEnabled(true)
                    setDisplayShowHomeEnabled(true)
                    title = getString(R.string.app_name)
                }
                Log.d("MainActivity", "Toolbar setup completed")

                // Initialize other views
                shopNameEditText = findViewById(R.id.shopNameEditText)
                expenseEditText = findViewById(R.id.expenseEditText)
                categoryAutoComplete = findViewById(R.id.categorySpinner)
                customCategoryEditText = findViewById(R.id.customCategoryEditText)
                expenseNoteEditText = findViewById(R.id.expenseNoteEditText)
                addExpenseButton = findViewById(R.id.addExpenseButton)
                addNoteSwitch = findViewById(R.id.addNoteSwitch)
                totalBalanceValueTextView = findViewById(R.id.totalBalanceValueTextView)
                balanceCard = findViewById(R.id.balanceCard)
                Log.d("MainActivity", "All views found successfully")
            } catch (e: Exception) {
                Log.e("MainActivity", "Error finding views: ${e.message}")
                Log.e("MainActivity", "Stack trace: ${e.stackTraceToString()}")
                throw e
            }

            // Set up Drawer Layout and Navigation View
            try {
                Log.d("MainActivity", "Setting up navigation drawer")
                val toggle = ActionBarDrawerToggle(
                    this, drawerLayout, toolbar,
                    R.string.navigation_drawer_open, R.string.navigation_drawer_close
                )
                drawerLayout.addDrawerListener(toggle)
                toggle.syncState()
                Log.d("MainActivity", "Navigation drawer setup completed")
            } catch (e: Exception) {
                Log.e("MainActivity", "Error setting up navigation drawer: ${e.message}")
                Log.e("MainActivity", "Stack trace: ${e.stackTraceToString()}")
                throw e
            }

            // Set up the navigation menu click handlers
            navView.setNavigationItemSelectedListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.nav_add_expense -> {
                        // Stay in MainActivity since we're already here
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_view_expenses -> {
                        // Open the expenses view activity
                        startActivity(Intent(this, ViewExpensesActivity::class.java))
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_currency_converter -> {
                        // Open the currency converter activity
                        startActivity(Intent(this, CurrencyConverterActivity::class.java))
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_budget_goals -> {
                        // Open the budget goals activity
                        startActivity(Intent(this, BudgetGoalsActivity::class.java))
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_settings -> {
                        // Open the settings activity
                        startActivity(Intent(this, SettingsActivity::class.java))
                        drawerLayout.closeDrawers()
                        true
                    }
                    else -> false
                }
            }

            // Set up the category spinner with a comprehensive list of options
            val categories = listOf(
                "Food & Dining",
                "Transportation",
                "Shopping",
                "Entertainment",
                "Medical/Health",
                "Utilities",
                "Rent/Mortgage",
                "Travel",
                "Education",
                "Gifts/Donations",
                "Groceries",
                "Personal Care",
                "Others"
            )
            val categoryAdapter = ArrayAdapter(this, R.layout.dropdown_item, categories)
            categoryAutoComplete.setAdapter(categoryAdapter)

            // Show or hide custom category input based on selection
            val customCategoryLayout: View = findViewById(R.id.customCategoryLayout)
            categoryAutoComplete.setOnItemClickListener { _, _, position, _ ->
                customCategoryLayout.visibility = if (categories[position] == "Others") View.VISIBLE else View.GONE
            }

            // Handle switch for showing/hiding expense note field
            val noteLayout: View = findViewById(R.id.noteLayout)
            addNoteSwitch.setOnCheckedChangeListener { _, isChecked ->
                noteLayout.visibility = if (isChecked) View.VISIBLE else View.GONE
                if (!isChecked) {
                    expenseNoteEditText.text.clear()
                }
            }

            // Setup balance listener
            setupBalanceListener()

            // Setup balance card click to edit
            balanceCard.setOnClickListener {
                showEditBalanceDialog()
            }

            // Set up the "Add Expense" button listener
            addExpenseButton.setOnClickListener {
                // Prevent adding expenses too quickly (rate limiting)
                if (System.currentTimeMillis() - lastExpenseTime < MIN_EXPENSE_INTERVAL) {
                    Toast.makeText(this, "Please wait before adding another expense", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // Get all the input values from the UI
                val shopName = shopNameEditText.text.toString()
                val expense = expenseEditText.text.toString()
                
                // Handle category selection - if "Others" is selected, use custom category
                val category = if (categoryAutoComplete.text.toString() == "Others") {
                    val customCategory = customCategoryEditText.text.toString()
                    if (customCategory.isBlank()) {
                        Toast.makeText(this, "Please enter a custom category", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    customCategory
                } else {
                    categoryAutoComplete.text.toString()
                }

                // Get any optional note that was added
                val expenseNote = expenseNoteEditText.text.toString()

                // Try to add the expense using SmartExpenseManager
                if (smartExpenseManager.addExpense(this, shopName, expense, category, expenseNote)) {
                    // If successful, clear all input fields
                    shopNameEditText.text.clear()
                    expenseEditText.text.clear()
                    categoryAutoComplete.setText("")
                    customCategoryEditText.text.clear()
                    findViewById<View>(R.id.customCategoryLayout).visibility = View.GONE
                    addNoteSwitch.isChecked = false
                    findViewById<View>(R.id.noteLayout).visibility = View.GONE
                    expenseNoteEditText.text.clear()
                    
                    // Update the last expense time
                    lastExpenseTime = System.currentTimeMillis()
                }
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Fatal error in onCreate: ${e.message}")
            Log.e("MainActivity", "Stack trace: ${e.stackTraceToString()}")
            Toast.makeText(this, "Error initializing activity: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun setupBalanceListener() {
        val settingsRef = FirebaseDatabase.getInstance().getReference("settings")
        settingsRef.addValueEventListener(object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                val settings = snapshot.getValue(Settings::class.java)
                val balance = settings?.totalBalance ?: 0.0
                totalBalanceValueTextView.text = "$%.2f".format(balance)
            }

            override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                Log.e("MainActivity", "Error listening to balance: ${error.message}")
            }
        })
    }

    private fun showEditBalanceDialog() {
        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        val input = EditText(this)
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        
        // Get current balance to show as hint
        val currentBalance = totalBalanceValueTextView.text.toString().replace("$", "").toDoubleOrNull() ?: 0.0
        input.setText(currentBalance.toString())

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        params.setMargins(50, 20, 50, 0)
        container.addView(input, params)

        builder.setTitle("Update Total Balance")
            .setMessage("Set your current available funds")
            .setView(container)
            .setPositiveButton("Update") { dialog, _ ->
                val newBalance = input.text.toString().toDoubleOrNull()
                if (newBalance != null) {
                    updateBalanceInFirebase(newBalance)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ -> dialog.cancel() }
            .show()
    }

    private fun updateBalanceInFirebase(newBalance: Double) {
        val settingsRef = FirebaseDatabase.getInstance().getReference("settings")
        settingsRef.runTransaction(object : com.google.firebase.database.Transaction.Handler {
            override fun doTransaction(mutableData: com.google.firebase.database.MutableData): com.google.firebase.database.Transaction.Result {
                val currentSettings = mutableData.getValue(Settings::class.java) ?: Settings()
                currentSettings.totalBalance = newBalance
                mutableData.value = currentSettings
                return com.google.firebase.database.Transaction.success(mutableData)
            }

            override fun onComplete(error: com.google.firebase.database.DatabaseError?, committed: Boolean, currentData: com.google.firebase.database.DataSnapshot?) {
                if (error != null) {
                    Toast.makeText(this@MainActivity, "Failed to update balance", Toast.LENGTH_SHORT).show()
                } else if (committed) {
                    Toast.makeText(this@MainActivity, "Balance updated", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }
}
