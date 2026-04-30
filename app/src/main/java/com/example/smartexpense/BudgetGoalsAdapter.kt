// This adapter manages the RecyclerView for displaying budget goals
package com.example.smartexpense

// Import statements for Android and RecyclerView components
import android.graphics.Color
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.*
import java.util.concurrent.TimeUnit
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError

class BudgetGoalsAdapter(
    private val goals: MutableList<BudgetGoal>,
    private val onGoalClick: (BudgetGoal) -> Unit
) : RecyclerView.Adapter<BudgetGoalsAdapter.GoalViewHolder>() {
    
    // ViewHolder class that holds references to UI elements for each budget goal item
    class GoalViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        // TextView for displaying the goal category (e.g., "Food", "Entertainment")
        val categoryTextView: TextView = view.findViewById(R.id.categoryTextView)
        // TextView for showing the budget period (e.g., "Weekly Budget", "Monthly Budget")
        val periodTextView: TextView = view.findViewById(R.id.periodTextView)
        // TextView for displaying the target budget amount
        val amountTextView: TextView = view.findViewById(R.id.amountTextView)
        // TextView for showing current spending amount
        val currentSpendingTextView: TextView = view.findViewById(R.id.currentSpendingTextView)
        // TextView for showing available balance
        val availableTextView: TextView = view.findViewById(R.id.availableTextView)
        // ProgressBar that shows progress towards the budget goal
        val progressBar: ProgressBar = view.findViewById(R.id.progressBar)
    }

    // Create a new ViewHolder when needed
    // This inflates the layout for a budget goal item
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_budget_goal, parent, false)
        return GoalViewHolder(view)
    }

    // Bind data to the ViewHolder's UI elements
    // This function is called when an item needs to be displayed
    override fun onBindViewHolder(holder: GoalViewHolder, position: Int) {
        val goal = goals[position]
        Log.d("BudgetGoalsAdapter", "Binding goal at position $position: Category=${goal.category}, Goal Amount=${goal.goalAmount}, Current Spending=${goal.currentSpending}")

        // Set basic goal information
        holder.categoryTextView.text = goal.category
        holder.periodTextView.text = goal.period
        
        // Calculate and display spending amounts
        val currentSpending = calculatePeriodSpending(goal)
        val availableAmount = maxOf(0.0, goal.goalAmount - currentSpending)
        
        holder.amountTextView.text = "$%.2f".format(goal.goalAmount)
        holder.currentSpendingTextView.text = "Spent: $%.2f".format(currentSpending)
        holder.availableTextView.text = "Available: $%.2f".format(availableAmount)

        // Calculate and display progress
        val progress = if (goal.goalAmount > 0) {
            val percentage = (currentSpending / goal.goalAmount) * 100
            Log.d("BudgetGoalsAdapter", "Raw percentage: $percentage")
            percentage.toInt().coerceIn(0, 100)
        } else {
            0
        }
        
        Log.d("BudgetGoalsAdapter", "Final progress: $progress%")
        holder.progressBar.progress = progress
        
        // Change progress bar color based on spending level
        // Red for high spending, Orange for moderate, Green for low
        val color = when {
            progress >= 90 -> Color.RED  // High spending warning
            progress >= 75 -> Color.parseColor("#FFA500") // Orange warning
            else -> Color.parseColor("#4CAF50") // Green for good
        }
        holder.progressBar.progressTintList = android.content.res.ColorStateList.valueOf(color)

        holder.itemView.setOnClickListener { onGoalClick(goal) }
    }

    // Calculate the current spending amount for the given period
    // This function determines how much spending is counted for the current period
    private fun calculatePeriodSpending(goal: BudgetGoal): Double {
        val currentTime = System.currentTimeMillis()
        
        // Determine the start of the current period based on the goal's period type
        val startOfPeriod = when (goal.period) {
            "Weekly" -> {
                // Calculate start of current week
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
                // Calculate start of current month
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
                // Calculate start of current year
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

        // Use the later of either the period start or the goal's start date
        val effectiveStartDate = maxOf(startOfPeriod, goal.startDate)
        
        // If we're before the start date, return 0 spending
        if (currentTime < effectiveStartDate) {
            return 0.0
        }

        // Return the current spending amount
        return goal.currentSpending
    }

    // Return the number of items in the list
    override fun getItemCount(): Int {
        return goals.size
    }

    // Update the list of goals and refresh the UI
    fun updateGoals(newGoals: List<BudgetGoal>) {
        goals.clear()
        goals.addAll(newGoals)
        notifyDataSetChanged()
        Log.d("BudgetGoalsAdapter", "Updated goals list with ${newGoals.size} items")
    }
}
