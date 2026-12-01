# Spendly — Complete Native Android App (100% Kotlin + Jetpack Compose)

A complete, offline-first native Android personal finance and expense tracker built with **Kotlin 2.0**, **Jetpack Compose Material 3**, **Room**, **DataStore**, and **WorkManager** for **Bangladeshi Taka (৳ BDT)** and **Asia/Dhaka** timezone.

## Included Architecture & Features
- **Custom Floating Capsule Bottom Navigation Bar (`FloatingBottomNavBar.kt`):** Floating 72 dp dark charcoal-green capsule with spring-animated active pill expansion, muted inactive icons, haptic feedback, and gesture navigation inset support.
- **Exact Financial Engine (`FinanceUtils.kt`):** Integer `Long` BDT calculations (zero floating-point errors), independent account balances (`Opening + Income - Expense + Transfers In - Transfers Out`), transfers excluded from income/expense reports, and Asia/Dhaka start-inclusive/end-exclusive date boundaries.
- **All 5 Functional Screens:** Home Dashboard (with Compose Canvas weekly chart & FAB), Transactions (search, filters, sort, date groups, edit/delete), Reports (7d/30d Canvas bar charts, Income vs Expense, Donut chart + tap-to-filter drill-down), Budgets (monthly & category budgets with 80% & 100% warnings), and More (Accounts, Categories, Recurring reminders, SAF JSON Backup/Restore, CSV Export/Import, Dark/Light/System Theme, SHA-256 PIN Lock).
- **Unit Tests (`FinanceCalculationTest.kt`):** JUnit 4 verification suite for balance math, edits, deletes, transfers, budget warnings, and leap-year/month boundaries.
- **Cloud APK & AAB Compiler (`.github/workflows/build-apk-aab.yml`):** Ready-to-run GitHub Actions workflow to compile both `app-debug.apk` and `app-release.aab` without needing a PC.

## Build Locally (Android Studio)
1. Open this folder in **Android Studio Ladybug (2024.2+)** with **JDK 17**.
2. Wait for Gradle Sync to finish.
3. Run on any Android device or emulator running **Android 8.0 (API 26)+**, or build artifacts via:
   ```bash
   gradle testDebugUnitTest assembleDebug bundleRelease
   ```
