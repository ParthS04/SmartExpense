// This activity manages budget goals
// Users can view, add, and manage their budget goals here
package com.example.smartexpense

// Import statements for Android and Firebase components
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.Toolbar
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationView
import androidx.appcompat.app.ActionBarDrawerToggle
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.ArrayList

class BudgetGoalsActivity : AppCompatActivity() {
    // UI components and data structures
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var toggle: ActionBarDrawerToggle
    private lateinit var navView: NavigationView

    private lateinit var goalsRecyclerView: RecyclerView
    private lateinit var goalsAdapter: BudgetGoalsAdapter
    private lateinit var goalsList: ArrayList<BudgetGoal>

    private lateinit var databaseReference: DatabaseReference
    private var valueEventListener: ValueEventListener? = null
    private lateinit var noGoalsTextView: android.widget.TextView // Empty state message

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)
            setContentView(R.layout.activity_budget_goals)

            // Initialize Firebase
            databaseReference = FirebaseDatabase.getInstance().reference.child("goals")

            // Set up toolbar
            val toolbar: Toolbar = findViewById(R.id.toolbar)
            setSupportActionBar(toolbar)

            // Set up navigation drawer
            drawerLayout = findViewById(R.id.drawer_layout)
            navView = findViewById(R.id.nav_view)
            toggle = ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close)
            drawerLayout.addDrawerListener(toggle)
            toggle.syncState()

            // Set up RecyclerView
            goalsRecyclerView = findViewById(R.id.goalsRecyclerView)
            noGoalsTextView = findViewById(R.id.noGoalsTextView)
            goalsRecyclerView.layoutManager = LinearLayoutManager(this)
            goalsList = ArrayList()
            goalsAdapter = BudgetGoalsAdapter(goalsList) { goal ->
                showEditGoalDialog(goal)
            }
            goalsRecyclerView.adapter = goalsAdapter

            // Set up buttons
            findViewById<FloatingActionButton>(R.id.addGoalButton).setOnClickListener {
                showAddGoalDialog()
            }

            findViewById<com.google.android.material.button.MaterialButton>(R.id.historyButton).setOnClickListener {
                showHistoryDialog()
            }

            // Set up navigation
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
                        drawerLayout.closeDrawers()
                        true
                    }
                    R.id.nav_settings -> {
                        startActivity(Intent(this, SettingsActivity::class.java))
                        finish()
                        true
                    }
                    else -> false
                }
            }

            // Load budget goals from Firebase
            setupGoalsListener()

        } catch (e: Exception) {
            Log.e("BudgetGoalsActivity", "Error in onCreate: ${e.message}")
            finish()
        }
    }

    private fun setupGoalsListener() {
        valueEventListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val newGoals = ArrayList<BudgetGoal>()
                for (goalSnapshot in snapshot.children) {
                    val goal = goalSnapshot.getValue(BudgetGoal::class.java)
                    if (goal != null) {
                        newGoals.add(goal)
                    }
                }
                goalsAdapter.updateGoals(newGoals)
                noGoalsTextView.visibility = if (newGoals.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("BudgetGoalsActivity", "Error loading goals: ${error.message}")
            }
        }
        databaseReference.addValueEventListener(valueEventListener!!)
    }

    override fun onDestroy() {
        super.onDestroy()
        valueEventListener?.let {
            databaseReference.removeEventListener(it)
        }
    }

    private fun showAddGoalDialog() {
        val builder = AlertDialog.Builder(this)
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_goal, null)

        val goalCategorySpinner = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.goalCategorySpinner)
        val goalPeriodSpinner = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.goalPeriodSpinner)
        val goalAmountEditText = dialogView.findViewById<EditText>(R.id.goalAmountEditText)

        val categories = listOf(
            "Food & Dining", "Transportation", "Shopping", "Entertainment",
            "Medical/Health", "Utilities", "Rent/Mortgage", "Travel",
            "Education", "Gifts/Donations", "Groceries", "Personal Care", "Others"
        )
        val categoryAdapter = ArrayAdapter(this, R.layout.dropdown_item, categories)
        goalCategorySpinner.setAdapter(categoryAdapter)

        val periods = listOf("Weekly", "Monthly", "Yearly")
        val periodAdapter = ArrayAdapter(this, R.layout.dropdown_item, periods)
        goalPeriodSpinner.setAdapter(periodAdapter)

        builder.setTitle("Add Budget Goal")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val selectedCategory = goalCategorySpinner.text.toString()
                val selectedPeriod = goalPeriodSpinner.text.toString()
                val amount = goalAmountEditText.text.toString().trim().toDoubleOrNull()

                if (selectedCategory.isNotEmpty() && amount != null && amount > 0) {
                    val goalId = databaseReference.push().key ?: return@setPositiveButton
                    val newGoal = BudgetGoal(
                        id = goalId,
                        category = selectedCategory,
                        goalAmount = amount,
                        currentSpending = 0.0,
                        alertThreshold = 80.0,
                        period = selectedPeriod,
                        startDate = System.currentTimeMillis()
                    )

                    databaseReference.child(goalId).setValue(newGoal)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditGoalDialog(goal: BudgetGoal) {
        val builder = AlertDialog.Builder(this)
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_goal, null)

        val goalCategorySpinner = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.goalCategorySpinner)
        val goalPeriodSpinner = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.goalPeriodSpinner)
        val goalAmountEditText = dialogView.findViewById<EditText>(R.id.goalAmountEditText)

        val categories = listOf(
            "Food & Dining", "Transportation", "Shopping", "Entertainment",
            "Medical/Health", "Utilities", "Rent/Mortgage", "Travel",
            "Education", "Gifts/Donations", "Groceries", "Personal Care", "Others"
        )
        val categoryAdapter = ArrayAdapter(this, R.layout.dropdown_item, categories)
        goalCategorySpinner.setAdapter(categoryAdapter)

        val periods = listOf("Weekly", "Monthly", "Yearly")
        val periodAdapter = ArrayAdapter(this, R.layout.dropdown_item, periods)
        goalPeriodSpinner.setAdapter(periodAdapter)

        goalCategorySpinner.setText(goal.category, false)
        goalPeriodSpinner.setText(goal.period, false)
        goalAmountEditText.setText(goal.goalAmount.toString())

        builder.setTitle("Edit Budget Goal")
            .setView(dialogView)
            .setPositiveButton("Update") { _, _ ->
                val selectedCategory = goalCategorySpinner.text.toString()
                val selectedPeriod = goalPeriodSpinner.text.toString()
                val amount = goalAmountEditText.text.toString().trim().toDoubleOrNull()

                if (selectedCategory.isNotEmpty() && amount != null && amount > 0) {
                    val updatedGoal = goal.copy(
                        category = selectedCategory,
                        goalAmount = amount,
                        period = selectedPeriod
                    )
                    databaseReference.child(goal.id).setValue(updatedGoal)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showHistoryDialog() {
        val historyRef = FirebaseDatabase.getInstance().getReference("goal_history")
        historyRef.get()
            .addOnSuccessListener { snapshot ->
                val builder = AlertDialog.Builder(this)
                val historyItems = mutableListOf<String>()
                
                if (snapshot.exists()) {
                    val children = snapshot.children.toList()
                        .sortedByDescending { it.child("timestamp").value.toString().toLongOrNull() ?: 0L }
                        .take(20)

                    for (historySnapshot in children) {
                        val category = historySnapshot.child("category").value.toString()
                        val period = historySnapshot.child("period").value.toString()
                        val spent = historySnapshot.child("amountSpent").value.toString().toDoubleOrNull() ?: 0.0
                        val goal = historySnapshot.child("goalAmount").value.toString().toDoubleOrNull() ?: 1.0
                        val percent = (spent / goal * 100).toInt()
                        
                        historyItems.add("$period: $category\nSpent $%.2f of $%.2f ($percent%)".format(spent, goal))
                    }
                }

                if (historyItems.isEmpty()) {
                    historyItems.add("No history recorded yet.\nHistory is created when a budget period ends.")
                }

                builder.setTitle("Budget History")
                    .setItems(historyItems.toTypedArray(), null)
                    .setPositiveButton("Close", null)
                    .show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Could not load history", Toast.LENGTH_SHORT).show()
            }
    }
}
