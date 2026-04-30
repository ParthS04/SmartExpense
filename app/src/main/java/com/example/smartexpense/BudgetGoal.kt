// This file defines the BudgetGoal data class
// It represents a budget goal for a specific category
package com.example.smartexpense

// Data class representing a budget goal
// This class holds all the information about a budget goal for a specific category
data class BudgetGoal(
    // Unique identifier for this budget goal
    val id: String = "",
    
    // The category this budget goal belongs to (e.g., "Groceries", "Meals")
    val category: String = "",
    
    // The total amount you want to budget for this category
    val goalAmount: Double = 0.0,
    
    // The current amount spent in this category
    // This is mutable (var) because it can change when new expenses are added
    var currentSpending: Double = 0.0,
    
    // The percentage at which you want to be alerted
    // Default is 80% - when you reach 80% of your goal, you'll get a warning
    val alertThreshold: Double = 80.0,
    
    // The time period for this budget goal
    // Can be "Weekly", "Monthly", or "Yearly"
    val period: String = "Monthly",
    
    // When this budget period started
    // This is mutable because it can be reset when a new period begins
    var startDate: Long = System.currentTimeMillis()
)
