# 💰 SmartExpense

**SmartExpense** is a premium, high-performance Android finance manager designed for precision and elegance. Built with **Kotlin** and **Firebase**, it provides a sleek "Dark Finance" experience for tracking daily expenses, managing real-time balances, and achieving long-term budget goals.

## ✨ Elite Features

- **💎 Premium Dark UI** — A high-contrast "Dark Finance" aesthetic (Pure Black, Graphite, and Mint accents) for a professional look and feel.
- **📈 Real-Time Balance Tracking** — Manually set your total balance and watch it update automatically as you spend.
- **🔄 Intelligent Refunds** — Editing or deleting expenses automatically "refunds" the difference back to your total balance.
- **🎯 Advanced Budget Goals** — Set category-specific limits with real-time "Available Balance" tracking.
- **📜 Budget History** — Automatically archives past performances, allowing you to track your financial growth month-over-month.
- **💱 Accurate Currency Converter** — Real-time conversion with corrected exchange rates and a premium UI.
- **🔍 Smart Filtering** — Quickly find expenses by category or shop name with real-time search logic.

## 🛠 Tech Stack

| Layer | Technology |
|-------|-----------|
| **Language** | Kotlin |
| **UI Architecture** | Material Design 3 + XML (Premium Custom Theming) |
| **Backend** | Firebase Realtime Database |
| **Business Logic** | Firebase Transactions (Ensuring Data Integrity) |
| **Navigation** | Advanced Drawer Layout & Navigation View |

## 🚀 Getting Started

### Prerequisites

- Android Studio (Hedgehog or later)
- JDK 17+
- A Firebase project with Realtime Database enabled

### Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com/ParthS04/SmartExpense.git
   ```

2. **Firebase Integration:**
   - Create a new project in the [Firebase Console](https://console.firebase.google.com/).
   - Add an Android app with the package name `com.example.smartexpense`.
   - Download the `google-services.json` and place it in the `app/` directory of this project.
   - Enable **Realtime Database** and set your security rules.

3. **Build & Run:**
   - Open the project in Android Studio.
   - Build and run on a physical device or emulator (Min SDK 21).

## 📂 Project Structure

```
app/src/main/
├── java/com/example/smartexpense/
│   ├── MainActivity.kt           # Dashboard & Balance Management
│   ├── ViewExpensesActivity.kt    # Interactive History & Filtering
│   ├── BudgetGoalsActivity.kt     # Goal Setting & History Archiving
│   ├── CurrencyConverterActivity.kt
│   ├── SettingsActivity.kt        # Secure Sync & Data Management
│   └── SmartExpenseManager.kt     # Core Logic & Firebase Transactions
├── res/
│   ├── layout/                   # Premium XML Layouts
│   ├── values/                   # "Dark Finance" Color Tokens & Themes
│   └── menu/                     # Navigation Logic
└── AndroidManifest.xml
```

## 📄 License

This project is open source and available under the [MIT License](LICENSE).

---

Built with precision by [Parth Soni](https://github.com/ParthS04)
