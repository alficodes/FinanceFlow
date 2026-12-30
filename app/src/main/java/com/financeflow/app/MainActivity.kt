package com.financeflow.app

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.financeflow.app.ui.navigation.FinanceFlowRoot
import com.financeflow.app.ui.theme.FinanceFlowAppTheme
import com.financeflow.app.viewmodel.MainViewModel
import com.financeflow.app.viewmodel.singleViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val appContainer = (application as FinanceFlowApp).container
        val cachedSettings = appContainer.settingsRepository.readCachedSettings()
        val initialUseDark = appContainer.settingsRepository.resolveUseDark(cachedSettings.themeMode)

        // Apply the saved theme before super.onCreate so API 24–30 and first paint never flash light.
        setTheme(
            if (initialUseDark) R.style.Theme_FinanceFlow_Dark
            else R.style.Theme_FinanceFlow_Light
        )

        super.onCreate(savedInstanceState)

        val bgRes = if (initialUseDark) R.color.walnut_bg else R.color.parchment_bg
        window.setBackgroundDrawable(ContextCompat.getColor(this, bgRes).toDrawable())

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !initialUseDark
            isAppearanceLightNavigationBars = !initialUseDark
        }

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = singleViewModelFactory {
                    MainViewModel(
                        settingsRepository = appContainer.settingsRepository,
                        financeRepository = appContainer.financeRepository
                    )
                }
            )
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()

            FinanceFlowAppTheme(themeMode = settings.themeMode) {
                FinanceFlowRoot(
                    appContainer = appContainer,
                    mainViewModel = mainViewModel
                )
            }
        }
    }
}
