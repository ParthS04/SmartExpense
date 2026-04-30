package com.example.smartexpense

data class Settings(
    val budgetPeriod: String = "Monthly",
    val resetDate: String = "1",
    val currency: String = "USD",
    val autoReset: Boolean = true,
    var totalBalance: Double? = 0.0
)