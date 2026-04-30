// This activity handles currency conversion
// It allows users to convert between different currencies
package com.example.smartexpense

// Import statements for Android components
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import java.util.*

class CurrencyConverterActivity : AppCompatActivity() {
    // UI components for the currency converter
    private lateinit var drawerLayout: DrawerLayout  // Navigation drawer
    private lateinit var toggle: ActionBarDrawerToggle  // Drawer toggle
    private lateinit var amountEditText: EditText  // Input for amount to convert
    private lateinit var fromCurrencySpinner: AutoCompleteTextView  // Select currency to convert from
    private lateinit var toCurrencySpinner: AutoCompleteTextView  // Select currency to convert to
    private lateinit var convertButton: Button  // Button to perform conversion
    private lateinit var resultTextView: TextView  // Display converted amount
    private lateinit var resultCard: com.google.android.material.card.MaterialCardView

    // Map of currency exchange rates (using CAD as base currency: 1 CAD = X units of other)
    // Rates updated to approximate real-world values
    private val currencyRates = mapOf(
        "CAD" to 1.0,       // Base
        "USD" to 0.73,      // 1 CAD = 0.73 USD
        "EUR" to 0.68,      // 1 CAD = 0.68 EUR
        "GBP" to 0.58,      // 1 CAD = 0.58 GBP
        "INR" to 60.8       // 1 CAD = 60.8 INR
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_currency_converter)

        // Set up the app bar (toolbar)
        val toolbar: androidx.appcompat.widget.Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        // Set up the navigation drawer
        drawerLayout = findViewById(R.id.drawer_layout)
        toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.navigation_drawer_open, R.string.navigation_drawer_close
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Set up the navigation menu
        val navView: NavigationView = findViewById(R.id.nav_view)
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
                    drawerLayout.closeDrawers()
                    true
                }
                R.id.nav_budget_goals -> {
                    startActivity(Intent(this, BudgetGoalsActivity::class.java))
                    finish()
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

        // Initialize all UI components
        amountEditText = findViewById(R.id.amountEditText)
        fromCurrencySpinner = findViewById(R.id.fromCurrencySpinner)
        toCurrencySpinner = findViewById(R.id.toCurrencySpinner)
        convertButton = findViewById(R.id.convertButton)
        resultTextView = findViewById(R.id.resultTextView)
        resultCard = findViewById(R.id.resultCard)

        // Get list of available currencies from our rates map
        val currencies = currencyRates.keys.toList()

        // Set up the currency spinners with our available options
        val adapter = ArrayAdapter(this, R.layout.dropdown_item, currencies)
        fromCurrencySpinner.setAdapter(adapter)
        toCurrencySpinner.setAdapter(adapter)

        // Pre-fill some values
        fromCurrencySpinner.setText("USD", false)
        toCurrencySpinner.setText("CAD", false)

        // Set up the convert button click handler
        convertButton.setOnClickListener {
            val amountStr = amountEditText.text.toString()
            val amount = amountStr.toDoubleOrNull()
            val fromCurrency = fromCurrencySpinner.text.toString()
            val toCurrency = toCurrencySpinner.text.toString()

            if (amount != null && fromCurrency.isNotEmpty() && toCurrency.isNotEmpty()) {
                if (fromCurrency != toCurrency) {
                    convertCurrency(amount, fromCurrency, toCurrency)
                } else {
                    Toast.makeText(this, "Please select different currencies", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun convertCurrency(amount: Double, fromCurrency: String, toCurrency: String) {
        val fromRate = currencyRates[fromCurrency] ?: 1.0
        val toRate = currencyRates[toCurrency] ?: 1.0
        
        // Conversion logic: (Amount in From / Rate of From) * Rate of To
        // Since rates are 1 CAD = X Units
        // Amount / fromRate = Value in CAD
        // (Value in CAD) * toRate = Value in To
        
        // Wait, if 1 CAD = 0.73 USD, then $100 USD is (100 / 0.73) CAD = $136.98 CAD. Correct.
        val convertedAmount = (amount / fromRate) * toRate
        
        // Show result and reveal card
        resultTextView.text = "$%.2f %s".format(convertedAmount, toCurrency)
        resultCard.visibility = View.VISIBLE
        
        // Smoothly scroll down to result
        resultCard.alpha = 0f
        resultCard.animate().alpha(1f).setDuration(500).start()
    }
}
