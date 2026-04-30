// This class handles all budget-related operations
// It manages expenses and budget goals using Firebase
package com.example.smartexpense

import android.content.Context
import android.widget.Toast
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Transaction
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.MutableData
import java.text.SimpleDateFormat
import java.util.*
import android.util.Log

// Main SmartExpenseManager class that handles all budget operations
class SmartExpenseManager {
    // Initialize Firebase database references
    // These point to specific locations in our Firebase database
    private val database: DatabaseReference = FirebaseDatabase.getInstance().getReference("budget")
    private val goalsDatabase: DatabaseReference = FirebaseDatabase.getInstance().getReference("goals")
    private val settingsDatabase: DatabaseReference = FirebaseDatabase.getInstance().getReference("settings")
    
    // Date formatter for displaying dates in a readable format
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    // Main function to add a new expense
    // This function validates and saves the expense to Firebase
    fun addExpense(context: Context, shopName: String, expense: String, category: String, note: String): Boolean {
        // Validate that the expense is a valid number (e.g., "123.45")
        if (!expense.matches(Regex("^\\d+(\\.\\d{1,2})?$"))) {
            Toast.makeText(context, "Please enter a valid number format", Toast.LENGTH_SHORT).show()
            return false
        }

        // Convert expense to double and check it's positive
        val expenseAmount = expense.toDouble()
        if (expenseAmount <= 0) {
            Toast.makeText(context, "Please enter a valid positive amount", Toast.LENGTH_SHORT).show()
            return false
        }

        // Clean up any potentially dangerous characters from input
        // This prevents security issues like HTML injection
        val sanitizedShopName = shopName.replace("[<>]".toRegex(), "")
        val sanitizedNote = note.replace("[<>]".toRegex(), "")

        // Create a map of all the expense data we want to save
        // This will be stored in Firebase with these key-value pairs
        val expenseData = hashMapOf(
            "shopName" to sanitizedShopName,  // Name of the shop or place
            "expense" to expense,              // Amount spent
            "category" to category,            // Category of expense (e.g., Groceries)
            "note" to sanitizedNote,           // Optional note about the expense
            "date" to dateFormat.format(Date())  // Current date
        )

        // Save the expense to Firebase
        // database.push() creates a new unique ID for this expense
        val newExpenseRef = database.push()
        newExpenseRef.setValue(expenseData)
            .addOnSuccessListener {
                // Show success message and update the budget goal
                Toast.makeText(context, "Expense added successfully!", Toast.LENGTH_SHORT).show()
                updateBudgetGoal(context, category, expenseAmount)
                updateTotalBalance(expenseAmount) // Deduct from total balance
            }
            .addOnFailureListener { e ->
                // Show error message if something goes wrong
                Toast.makeText(context, "Failed to add expense: ${e.message}", Toast.LENGTH_SHORT).show()
            }

        return true
    }

    // Private function to update the budget goal when an expense is added
    // This function is called automatically after an expense is added
    private fun updateBudgetGoal(context: Context, category: String, expenseAmount: Double) {
        // Find the budget goal for this category in Firebase
        // We only need one goal per category, so we limit to first result
        goalsDatabase.orderByChild("category").equalTo(category)
            .limitToFirst(1)  // Only get one goal per category
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    val goalSnapshot =
                        snapshot.children.firstOrNull() ?: return@addOnSuccessListener
                    val goalId = goalSnapshot.key ?: return@addOnSuccessListener
                    val goal =
                        goalSnapshot.getValue(BudgetGoal::class.java) ?: return@addOnSuccessListener

                    // Calculate when the current budget period started
                    // This helps us know when to reset the spending amount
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
                            // For yearly goals, reset on January 1st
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

                    // Update the goal using a transaction to ensure data consistency
                    // Transactions prevent race conditions when multiple users update the same goal
                    goalsDatabase.child(goalId).runTransaction(object : Transaction.Handler {
                        override fun doTransaction(mutableData: MutableData): Transaction.Result {
                            val currentGoal = mutableData.getValue(BudgetGoal::class.java)
                            if (currentGoal == null) {
                                // If we can't find the goal, abort the transaction
                                return Transaction.abort()
                            }

                            // If we're in a new period, reset the spending and archive history
                            if (currentTime >= startOfPeriod && currentGoal.startDate < startOfPeriod) {
                                // Archive the previous period's spending
                                val historyRef = FirebaseDatabase.getInstance().getReference("goal_history")
                                val historyId = historyRef.push().key
                                if (historyId != null) {
                                    val periodLabel = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(currentGoal.startDate))
                                    val historyData = hashMapOf(
                                        "category" to currentGoal.category,
                                        "amountSpent" to currentGoal.currentSpending,
                                        "goalAmount" to currentGoal.goalAmount,
                                        "period" to periodLabel,
                                        "timestamp" to currentGoal.startDate
                                    )
                                    historyRef.child(historyId).setValue(historyData)
                                }

                                // New period - start fresh with just this expense
                                currentGoal.currentSpending = expenseAmount
                                currentGoal.startDate = currentTime
                            } else {
                                // Same period - add to existing spending
                                currentGoal.currentSpending += expenseAmount
                            }

                            mutableData.value = currentGoal
                            return Transaction.success(mutableData)
                        }

                        override fun onComplete(
                            error: DatabaseError?,
                            committed: Boolean,
                            currentData: DataSnapshot?
                        ) {
                            if (error != null) {
                                Log.e(
                                    "SmartExpenseManager",
                                    "Error updating goal: ${error.message}"
                                )
                                Toast.makeText(context, "Error updating goal", Toast.LENGTH_SHORT)
                                    .show()
                                return
                            }

                            if (committed) {
                                val goal = currentData?.getValue(BudgetGoal::class.java)
                                if (goal != null) {
                                    val progress = (goal.currentSpending / goal.goalAmount) * 100
                                    if (progress >= goal.alertThreshold) {
                                        Toast.makeText(
                                            context,
                                            "Warning: You've reached ${progress.toInt()}% of your ${goal.period.toLowerCase()} budget for ${goal.category}!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Budget goal updated",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        }
                    })
                } else {
                    Log.e("SmartExpenseManager", "No matching goal found for category: $category")
                    Toast.makeText(
                        context,
                        "No goal set for category: $category",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .addOnFailureListener { exception ->
                Log.e("SmartExpenseManager", "Error retrieving goal: ${exception.message}")
                Toast.makeText(context, "Error updating goal", Toast.LENGTH_SHORT).show()
            }
    }

    // Function to deduct expense from total balance
    private fun updateTotalBalance(amount: Double) {
        settingsDatabase.runTransaction(object : Transaction.Handler {
            override fun doTransaction(mutableData: MutableData): Transaction.Result {
                // Get current settings (which includes balance)
                val currentSettings = mutableData.getValue(Settings::class.java) ?: Settings()

                // Deduct the amount
                currentSettings.totalBalance = (currentSettings.totalBalance ?: 0.0) - amount

                // Save updated settings back to Firebase
                mutableData.value = currentSettings
                return Transaction.success(mutableData)
            }

            override fun onComplete(
                error: DatabaseError?,
                committed: Boolean,
                currentData: DataSnapshot?
            ) {
                if (error != null) {
                    Log.e(
                        "SmartExpenseManager",
                        "Error updating total balance: ${error.message}"
                    )
                }
            }
        })
    }
}
