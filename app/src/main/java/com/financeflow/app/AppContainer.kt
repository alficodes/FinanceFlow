package com.financeflow.app

import android.content.Context
import com.financeflow.app.data.database.FinanceFlowDatabase
import com.financeflow.app.data.datastore.SettingsRepository
import com.financeflow.app.data.repository.FinanceRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: FinanceFlowDatabase by lazy {
        FinanceFlowDatabase.getInstance(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }

    val financeRepository: FinanceRepository by lazy {
        FinanceRepository(database)
    }
}
