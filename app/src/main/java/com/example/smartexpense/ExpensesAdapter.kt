// This adapter manages the RecyclerView for displaying expenses
package com.example.smartexpense

// Import statements for Android and RecyclerView components
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ExpensesAdapter(
    private val expenses: List<Expense>,
    private val onDeleteClick: (Expense) -> Unit,
    private val onItemClick: (Expense) -> Unit
) : RecyclerView.Adapter<ExpensesAdapter.ExpenseViewHolder>() {

    // ViewHolder class that holds references to UI elements for each expense item
    class ExpenseViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val categoryTextView: TextView = view.findViewById(R.id.categoryTextView)
        val amountTextView: TextView = view.findViewById(R.id.amountTextView)
        val dateTextView: TextView = view.findViewById(R.id.dateTextView)
        val shopNameTextView: TextView = view.findViewById(R.id.shopNameTextView)
    }

    // Create a new ViewHolder when needed
    // This inflates the layout for an expense item
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_expense, parent, false)
        return ExpenseViewHolder(view)
    }

    // Bind data to the ViewHolder's UI elements
    // This function is called when an item needs to be displayed
    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        val expense = expenses[position]
        
        // Set text with null safety
        holder.categoryTextView.text = expense.category.ifEmpty { "Other" }
        holder.dateTextView.text = expense.date.ifEmpty { "No Date" }
        holder.amountTextView.text = "$${expense.expense}"
        holder.shopNameTextView.text = expense.shopName.ifEmpty { "Unknown Shop" }

        // Set up click listener for edit action
        holder.itemView.setOnClickListener {
            onItemClick(expense)
        }

        // Set up click listener for delete action
        holder.itemView.setOnLongClickListener {
            onDeleteClick(expense)
            true
        }
    }

    // Return the number of items in the list
    override fun getItemCount(): Int = expenses.size
}