package com.financeflow.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeflow.app.data.datastore.SettingsRepository
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.model.AppSettings
import com.financeflow.app.data.model.CurrencyOption
import com.financeflow.app.data.model.FirstDayOfWeekOption
import com.financeflow.app.data.model.MonthFormatOption
import com.financeflow.app.data.model.ThemeMode
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.data.repository.CategoryWriteResult
import com.financeflow.app.data.repository.ConversionSummary
import com.financeflow.app.data.repository.DeleteCategoryResult
import com.financeflow.app.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.YearMonth

sealed interface SettingsFeedback {
    data object SampleLoaded : SettingsFeedback
    data object SampleRemoved : SettingsFeedback
    data object AllDataCleared : SettingsFeedback
    data class CurrencyConverted(
        val target: CurrencyOption,
        val transactionCount: Int,
        val budgetCount: Int
    ) : SettingsFeedback
    data class CurrencyChangedUnit(val target: CurrencyOption) : SettingsFeedback
}

data class CategoryInUsePrompt(
    val category: CategoryEntity,
    val transactionCount: Int,
    val alternativeCategories: List<CategoryEntity>
)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val categories: List<CategoryEntity> = emptyList(),
    val hasSampleData: Boolean = false,
    val hasAnyTransactions: Boolean = false,
    val recordCounts: ConversionSummary = ConversionSummary(),
    val isConvertingCurrency: Boolean = false,
    val categoryFormError: CategoryError? = null,
    val categoryInUsePrompt: CategoryInUsePrompt? = null,
    val feedback: SettingsFeedback? = null
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val financeRepository: FinanceRepository,
    private val selectedMonthFlow: StateFlow<YearMonth>
) : ViewModel() {

    private val categoryErrorFlow = MutableStateFlow<CategoryError?>(null)
    private val categoryInUseFlow = MutableStateFlow<CategoryInUsePrompt?>(null)
    private val feedbackFlow = MutableStateFlow<SettingsFeedback?>(null)
    private val convertingFlow = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(
            settingsRepository.settingsFlow,
            financeRepository.observeAllCategories(),
            financeRepository.observeHasSampleData(),
            financeRepository.observeHasAnyTransactions(),
            financeRepository.observeRecordCounts()
        ) { settings, categories, hasSample, hasTx, counts ->
            listOf(settings, categories, hasSample, hasTx, counts)
        },
        combine(
            categoryErrorFlow,
            categoryInUseFlow,
            feedbackFlow,
            convertingFlow
        ) { error, inUse, feedback, converting ->
            listOf(error, inUse, feedback, converting)
        }
    ) { core, extras ->
        val settings = core[0] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val categories = core[1] as List<CategoryEntity>
        val hasSample = core[2] as Boolean
        val hasTx = core[3] as Boolean
        val counts = core[4] as ConversionSummary
        SettingsUiState(
            settings = settings,
            categories = categories,
            hasSampleData = hasSample,
            hasAnyTransactions = hasTx,
            recordCounts = counts,
            isConvertingCurrency = extras[3] as Boolean,
            categoryFormError = extras[0] as CategoryError?,
            categoryInUsePrompt = extras[1] as CategoryInUsePrompt?,
            feedback = extras[2] as SettingsFeedback?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun changeCurrencyUnitOnly(target: CurrencyOption) {
        viewModelScope.launch {
            settingsRepository.setCurrencySymbol(target.symbol)
            feedbackFlow.value = SettingsFeedback.CurrencyChangedUnit(target)
        }
    }

    fun convertCurrency(target: CurrencyOption, rate: BigDecimal, isInverted: Boolean) {
        if (convertingFlow.value) return
        if (rate.compareTo(BigDecimal.ZERO) <= 0) return
        viewModelScope.launch {
            convertingFlow.value = true
            try {
                val summary = financeRepository.convertAllAmounts(rate, isInverted)
                settingsRepository.setCurrencySymbol(target.symbol)
                feedbackFlow.value = SettingsFeedback.CurrencyConverted(
                    target = target,
                    transactionCount = summary.transactionCount,
                    budgetCount = summary.budgetCount
                )
            } finally {
                convertingFlow.value = false
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setFirstDayOfWeek(option: FirstDayOfWeekOption) {
        viewModelScope.launch { settingsRepository.setFirstDayOfWeek(option) }
    }

    fun setMonthFormat(option: MonthFormatOption) {
        viewModelScope.launch { settingsRepository.setMonthFormat(option) }
    }

    fun addCategory(
        name: String,
        type: TransactionType,
        colorHex: String,
        iconKey: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (financeRepository.addCategory(name, type, colorHex, iconKey)) {
                is CategoryWriteResult.Success -> {
                    categoryErrorFlow.value = null
                    onSuccess()
                }
                CategoryWriteResult.EmptyName -> categoryErrorFlow.value = CategoryError.EMPTY
                CategoryWriteResult.DuplicateName -> categoryErrorFlow.value = CategoryError.DUPLICATE
            }
        }
    }

    fun updateCategory(
        category: CategoryEntity,
        name: String,
        colorHex: String,
        iconKey: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (financeRepository.updateCategory(category, name, colorHex, iconKey)) {
                is CategoryWriteResult.Success -> {
                    categoryErrorFlow.value = null
                    onSuccess()
                }
                CategoryWriteResult.EmptyName -> categoryErrorFlow.value = CategoryError.EMPTY
                CategoryWriteResult.DuplicateName -> categoryErrorFlow.value = CategoryError.DUPLICATE
            }
        }
    }

    fun clearCategoryError() {
        categoryErrorFlow.value = null
    }

    fun requestDeleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            val count = financeRepository.getTransactionCountForCategory(category.id)
            if (count > 0) {
                val alternatives = uiState.value.categories.filter {
                    it.type == category.type && it.id != category.id
                }
                categoryInUseFlow.value = CategoryInUsePrompt(
                    category = category,
                    transactionCount = count,
                    alternativeCategories = alternatives
                )
            } else {
                financeRepository.deleteCategory(category.id)
            }
        }
    }

    fun confirmReassignAndDelete(sourceCategoryId: Long, targetCategoryId: Long) {
        viewModelScope.launch {
            val result = financeRepository.deleteCategory(sourceCategoryId, targetCategoryId)
            if (result is DeleteCategoryResult.Deleted) {
                categoryInUseFlow.value = null
            }
        }
    }

    fun dismissCategoryInUsePrompt() {
        categoryInUseFlow.value = null
    }

    fun loadSampleData() {
        viewModelScope.launch {
            financeRepository.loadSampleData(selectedMonthFlow.value)
            feedbackFlow.value = SettingsFeedback.SampleLoaded
        }
    }

    fun removeSampleData() {
        viewModelScope.launch {
            financeRepository.removeSampleData()
            feedbackFlow.value = SettingsFeedback.SampleRemoved
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            financeRepository.clearAllData()
            feedbackFlow.value = SettingsFeedback.AllDataCleared
        }
    }

    fun consumeFeedback() {
        feedbackFlow.value = null
    }
}
