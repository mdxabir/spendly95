package com.spendly.app

import android.app.Application
import com.spendly.app.data.local.SpendlyDatabase
import com.spendly.app.data.preferences.UserPreferences
import com.spendly.app.data.repository.SpendlyRepository
import com.spendly.app.worker.RecurringReminderWorker

class SpendlyApp : Application() {
    val database: SpendlyDatabase by lazy {
        SpendlyDatabase.getDatabase(this)
    }

    val userPreferences: UserPreferences by lazy {
        UserPreferences(this)
    }

    val repository: SpendlyRepository by lazy {
        SpendlyRepository(database, userPreferences)
    }

    override fun onCreate() {
        super.onCreate()
        RecurringReminderWorker.scheduleDailyCheck(this)
    }
}
