// This activity displays all expenses in a list view
// It allows users to view and delete their expenses
package com.example.smartexpense

// Import statements for Android and Firebase components
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.database.*
import java.util.*

// Main activity class for viewing expenses
class ViewExpensesActivity : AppCompatActivity() {
    // UI components and data structures
    private lateinit var drawerLayout: DrawerLayout  // For the navigation drawer
    private lateinit var toggle: ActionBarDrawerToggle  // For drawer toggle animation
    private lateinit var expensesRecyclerView: RecyclerView  // Shows the list of expenses
    private lateinit var expensesAdapter: ExpensesAdapter  // Manages the list of expenses
    private lateinit var expensesList: ArrayList<Expense>  // Stores the expense data
    private lateinit var databaseReference: DatabaseReference  // Points to Firebase database
    private lateinit var navView: NavigationView  // Navigation menu
    private lateinit var noExpensesTextView: android.widget.TextView // No expenses message
    private lateinit var totalBalanceTextView: android.widget.TextView // Balance display

    // This function is called when the activity is created
    // It sets up the UI and initializes all components
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("ViewExpensesActivity", "=== onCreate started ===")
        setContentView(R.layout.activity_view_expenses)

        try {
            // Log message to track activity lifecycle
            Log.d("ViewExpensesActivity", "Setting up UI components")

            // Set up the app bar (toolbar)
            val toolbar: androidx.appcompat.widget.Toolbar = findViewById(R.id.toolbar)
            setSupportActionBar(toolbar)
            Log.d("ViewExpensesActivity", "Toolbar setup complete")

            // Set up the navigation drawer
            drawerLayout = findViewById(R.id.drawer_layout)
            toggle = ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close
            )
            drawerLayout.addDrawerListener(toggle)
            toggle.syncState()
            Log.d("ViewExpensesActivity", "Navigation drawer setup complete")

            // Set up the navigation menu
            navView = findViewById(R.id.nav_view)
            navView.setNavigationItemSelectedListener { menuItem ->
                Log.d("ViewExpensesActivity", "Navigation item selected: ${menuItem.itemId}")
                when (menuItem.itemId) {
                    R.id.nav_add_expense -> {
                        startActivity(Intent(this, MainActivity::class.java))
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_view_expenses -> {
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_currency_converter -> {
                        startActivity(Intent(this, CurrencyConverterActivity::class.java))
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_budget_goals -> {
                        startActivity(Intent(this, BudgetGoalsActivity::class.java))
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_settings -> {
                        startActivity(Intent(this, SettingsActivity::class.java))
                        drawerLayout.closeDrawers()
                        true
                    }
                    else -> false
                }
            }
            Log.d("ViewExpensesActivity", "Navigation menu setup complete")

            // Set up the RecyclerView to display expenses
            expensesRecyclerView = findViewById(R.id.expensesRecyclerView)
            expensesRecyclerView.layoutManager = LinearLayoutManager(this)
            expensesRecyclerView.setHasFixedSize(true)
            Log.d("ViewExpensesActivity", "RecyclerView setup complete")

            // Initialize the list of expenses and the adapter
            expensesList = ArrayList()
            noExpensesTextView = findViewById(R.id.noExpensesTextView)
            totalBalanceTextView = findViewById(R.id.totalBalanceTextView)
            expensesAdapter = ExpensesAdapter(
                expenses = expensesList,
                onDeleteClick = { expense -> deleteExpense(expense) },
                onItemClick = { expense -> showEditExpenseDialog(expense) }
            )
            expensesRecyclerView.adapter = expensesAdapter
            Log.d("ViewExpensesActivity", "Adapter setup complete")

            val categoryFilterEditText: com.google.android.material.textfield.TextInputEditText = findViewById(R.id.categoryFilterEditText)
            val filterButton: com.google.android.material.button.MaterialButton = findViewById(R.id.filterButton)

            filterButton.setOnClickListener {
                val query = categoryFilterEditText.text.toString().trim()
                filterExpenses(query)
            }

            // Connect to Firebase database with proper error handling
            try {
                Log.d("ViewExpensesActivity", "Initializing Firebase")
                val firebaseDatabase = FirebaseDatabase.getInstance()
                databaseReference = firebaseDatabase.getReference("budget")
                databaseReference.keepSynced(true)  // Keep data synced
                Log.d("ViewExpensesActivity", "Firebase initialization complete")
                
                // Load expenses from Firebase
                fetchExpensesData()
                setupBalanceListener()
            } catch (e: Exception) {
                Log.e("ViewExpensesActivity", "Firebase initialization error: ${e.message}")
                Log.e("ViewExpensesActivity", "Stack trace: ${e.stackTraceToString()}")
                Toast.makeText(this, "Error connecting to database: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Log.e("ViewExpensesActivity", "Error in onCreate: ${e.message}")
            Log.e("ViewExpensesActivity", "Stack trace: ${e.stackTraceToString()}")
            Toast.makeText(this, "Error initializing app: ${e.message}", Toast.LENGTH_LONG).show()
        }
        Log.d("ViewExpensesActivity", "=== onCreate completed ===")
    }

    // Function to fetch expenses from Firebase
    private fun fetchExpensesData() {
        Log.d("ViewExpensesActivity", "=== fetchExpensesData started ===")
        
        // Add listener to Firebase database with proper error handling
        databaseReference.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                Log.d("ViewExpensesActivity", "onDataChange triggered")
                try {
                    // Clear the list and process new data
                    Log.d("ViewExpensesActivity", "Processing ${snapshot.childrenCount} items")
                    expensesList.clear()
                    
                    if (snapshot.exists()) {
                        Log.d("ViewExpensesActivity", "Processing existing data")
                        for (expenseSnapshot in snapshot.children) {
                            try {
                                // Convert Firebase data to Expense object
                                val expense = expenseSnapshot.getValue(Expense::class.java)
                                expense?.id = expenseSnapshot.key
                                if (expense != null) {
                                    Log.d("ViewExpensesActivity", "Added expense: ${expense.shopName}")
                                    expensesList.add(expense)
                                } else {
                                    Log.w("ViewExpensesActivity", "Null expense for key: ${expenseSnapshot.key}")
                                }
                            } catch (e: Exception) {
                                Log.e("ViewExpensesActivity", "Error parsing expense: ${e.message}")
                                Log.e("ViewExpensesActivity", "Stack trace: ${e.stackTraceToString()}")
                            }
                        }
                        Log.d("ViewExpensesActivity", "Total expenses loaded: ${expensesList.size}")
                        // Update the RecyclerView with new data
                        expensesAdapter.notifyDataSetChanged()
                        noExpensesTextView.visibility = if (expensesList.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
                    } else {
                        Log.d("ViewExpensesActivity", "No data found in database")
                        expensesList.clear()
                        expensesAdapter.notifyDataSetChanged()
                        noExpensesTextView.visibility = android.view.View.VISIBLE
                    }
                } catch (e: Exception) {
                    Log.e("ViewExpensesActivity", "Error processing data: ${e.message}")
                    Log.e("ViewExpensesActivity", "Stack trace: ${e.stackTraceToString()}")
                    Toast.makeText(this@ViewExpensesActivity, "Error loading expenses: ${e.message}", Toast.LENGTH_SHORT).show()
                }
                Log.d("ViewExpensesActivity", "=== onDataChange completed ===")
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("ViewExpensesActivity", "Database error: ${error.message}")
                Log.e("ViewExpensesActivity", "Error code: ${error.code}")
                Log.e("ViewExpensesActivity", "Error details: ${error.details}")
                Toast.makeText(this@ViewExpensesActivity, "Failed to load expenses: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
        Log.d("ViewExpensesActivity", "=== fetchExpensesData completed ===")
    }

    // Function to delete an expense
    private fun deleteExpense(expense: Expense) {
        // Show confirmation dialog before deleting
        AlertDialog.Builder(this)
            .setTitle("Delete Expense")
            .setMessage("Are you sure you want to delete this expense?")
            .setPositiveButton("Yes") { dialog, _ ->
                expense.id?.let { expenseId ->
                    // Get the expense amount and category
                    val expenseAmount = expense.expense?.toDoubleOrNull() ?: 0.0
                    val category = expense.category ?: ""
                    
                    // Delete the expense from Firebase
                    databaseReference.child(expenseId).removeValue().addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            // Update the budget goal by subtracting the expense amount
                            updateBudgetGoal(category, -expenseAmount) // Negative amount to subtract
                            refundBalance(expenseAmount) // Add back to total balance
                            Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "Failed to delete expense", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                dialog.dismiss()
            }
            .setNegativeButton("No") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun showEditExpenseDialog(expense: Expense) {
        val builder = AlertDialog.Builder(this)
        
        val shopInput = android.widget.EditText(this).apply { 
            hint = "Shop Name"
            setText(expense.shopName)
        }
        val amountInput = android.widget.EditText(this).apply { 
            hint = "Amount"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(expense.expense)
        }
        
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(50, 20, 50, 0)
            addView(shopInput)
            addView(amountInput)
        }

        builder.setTitle("Edit Expense")
            .setView(layout)
            .setPositiveButton("Update") { _, _ ->
                val newShopName = shopInput.text.toString()
                val newAmountStr = amountInput.text.toString()
                val newAmount = newAmountStr.toDoubleOrNull() ?: 0.0
                val oldAmount = expense.expense?.toDoubleOrNull() ?: 0.0

                if (newAmount > 0) {
                    val updatedExpense = hashMapOf(
                        "shopName" to newShopName,
                        "expense" to newAmountStr,
                        "category" to (expense.category ?: "Others"),
                        "note" to (expense.note ?: ""),
                        "date" to (expense.date ?: "")
                    )

                    databaseReference.child(expense.id!!).updateChildren(updatedExpense as Map<String, Any>)
                        .addOnSuccessListener {
                            // Adjust balance: refund old, deduct new
                            val balanceDiff = oldAmount - newAmount
                            if (balanceDiff != 0.0) {
                                refundBalance(balanceDiff)
                            }
                            // Adjust goal
                            updateBudgetGoal(expense.category ?: "Others", newAmount - oldAmount)
                            Toast.makeText(this, "Expense updated", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Function to update budget goal when an expense is deleted or added
    private fun updateBudgetGoal(category: String, expenseAmount: Double) {
        val goalsDatabase = FirebaseDatabase.getInstance().getReference("goals")
        
        // Find the budget goal for this category in Firebase
        goalsDatabase.orderByChild("category").equalTo(category).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    for (goalSnapshot in snapshot.children) {
                        val goalId = goalSnapshot.key ?: continue
                        val goal = goalSnapshot.getValue(BudgetGoal::class.java) ?: continue
                        
                        // Calculate the start time of the current budget period
                        val currentTime = System.currentTimeMillis()
                        val startOfPeriod = when (goal.period) {
                            "Weekly" -> {
                                // For weekly goals, reset on the first day of the week
                                val calendar = Calendar.getInstance()
                                calendar.timeInMillis = currentTime
                                calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
                                calendar.set(Calendar.HOUR_OF_DAY, 0)
                                calendar.set(Calendar.MINUTE, 0)
                                calendar.set(Calendar.SECOND, 0)
                                calendar.set(Calendar.MILLISECOND, 0)
                                calendar.timeInMillis
                            }
                            "Monthly" -> {
                                // For monthly goals, reset on the first day of the month
                                val calendar = Calendar.getInstance()
                                calendar.timeInMillis = currentTime
                                calendar.set(Calendar.DAY_OF_MONTH, 1)
                                calendar.set(Calendar.HOUR_OF_DAY, 0)
                                calendar.set(Calendar.MINUTE, 0)
                                calendar.set(Calendar.SECOND, 0)
                                calendar.set(Calendar.MILLISECOND, 0)
                                calendar.timeInMillis
                            }
                            "Yearly" -> {
                                val calendar = Calendar.getInstance()
                                calendar.timeInMillis = currentTime
                                calendar.set(Calendar.DAY_OF_YEAR, 1)
                                calendar.set(Calendar.HOUR_OF_DAY, 0)
                                calendar.set(Calendar.MINUTE, 0)
                                calendar.set(Calendar.SECOND, 0)
                                calendar.set(Calendar.MILLISECOND, 0)
                                calendar.timeInMillis
                            }
                            else -> goal.startDate
                        }
                        
                        // Use transaction to update the spending amount
                        goalsDatabase.child(goalId).runTransaction(object : Transaction.Handler {
                            override fun doTransaction(mutableData: MutableData): Transaction.Result {
                                val currentGoal = mutableData.getValue(BudgetGoal::class.java)
                                if (currentGoal == null) {
                                    return Transaction.abort()
                                }
                                
                                // If this is a new period, don't update the spending
                                if (currentTime >= startOfPeriod && currentGoal.startDate < startOfPeriod) {
                                    return Transaction.success(mutableData)
                                }
                                
                                // Update the spending amount
                                currentGoal.currentSpending = maxOf(0.0, currentGoal.currentSpending + expenseAmount)
                                mutableData.value = currentGoal
                                return Transaction.success(mutableData)
                            }

                            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                                if (error != null) {
                                    Log.e("updateBudgetGoal", "Error updating goal: ${error.message}")
                                    Toast.makeText(this@ViewExpensesActivity, "Error updating goal", Toast.LENGTH_SHORT).show()
                                }
                            }
                        })
                    }
                }
            }
    }

    private fun setupBalanceListener() {
        val settingsRef = FirebaseDatabase.getInstance().getReference("settings")
        settingsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val settings = snapshot.getValue(Settings::class.java)
                val balance = settings?.totalBalance ?: 0.0
                totalBalanceTextView.text = "$%.2f".format(balance)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("ViewExpensesActivity", "Error listening to balance: ${error.message}")
            }
        })
    }

    private fun filterExpenses(query: String) {
        if (query.isEmpty()) {
            fetchExpensesData()
            return
        }

        val filteredList = expensesList.filter { 
            it.category.contains(query, ignoreCase = true) || 
            it.shopName.contains(query, ignoreCase = true)
        }
        
        expensesAdapter = ExpensesAdapter(
            expenses = filteredList,
            onDeleteClick = { expense -> deleteExpense(expense) },
            onItemClick = { expense -> showEditExpenseDialog(expense) }
        )
        expensesRecyclerView.adapter = expensesAdapter
        noExpensesTextView.visibility = if (filteredList.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun refundBalance(amount: Double) {
        val settingsRef = FirebaseDatabase.getInstance().getReference("settings")
        settingsRef.runTransaction(object : Transaction.Handler {
            override fun doTransaction(mutableData: MutableData): Transaction.Result {
                val currentSettings = mutableData.getValue(Settings::class.java) ?: Settings()
                currentSettings.totalBalance = (currentSettings.totalBalance ?: 0.0) + amount
                mutableData.value = currentSettings
                return Transaction.success(mutableData)
            }

            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                if (error != null) {
                    Log.e("ViewExpensesActivity", "Error refunding balance: ${error.message}")
                }
            }
        })
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (toggle.onOptionsItemSelected(item)) {
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
