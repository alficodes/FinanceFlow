package com.financeflow.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeflow.app.data.datastore.SettingsRepository
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.model.CurrencyOption
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.data.repository.CategoryWriteResult
import com.financeflow.app.data.repository.FinanceRepository
import com.financeflow.app.util.AmountValidationResult
import com.financeflow.app.util.CurrencyConverter
import com.financeflow.app.util.DateUtils
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.util.RateValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate

enum class RateError {
    INVALID,
    TOO_MANY_DECIMALS
}

enum class AmountError {
    INVALID,
    TOO_MANY_DECIMALS,
    TOO_LARGE
}

enum class CategoryError {
    EMPTY,
    DUPLICATE
}

data class AddEditTransactionUiState(
    val isEditing: Boolean = false,
    val transactionId: Long? = null,
    val isLoaded: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val baseCurrency: CurrencyOption = CurrencyOption.INR,
    val entryCurrency: CurrencyOption = CurrencyOption.INR,
    val exchangeRateInput: String = "1",
    val exchangeRateError: RateError? = null,
    val amountInput: String = "",
    val amountError: AmountError? = null,
    val selectedCategoryId: Long? = null,
    val categoryRequiredError: Boolean = false,
    val availableCategories: List<CategoryEntity> = emptyList(),
    val dateEpochDay: Long = LocalDate.now().toEpochDay(),
    val dateFutureError: Boolean = false,
    val note: String = "",
    val noteLengthError: Boolean = false,
    val isSaving: Boolean = false,
    val isCompleted: Boolean = false,
    val addCategoryError: CategoryError? = null,
    val addCategoryDialogVisible: Boolean = false
) {
    val convertedPreviewMinor: Long?
        get() {
            if (entryCurrency == baseCurrency) return null
            val parsedAmount = (MoneyUtils.parseAmountToMinor(amountInput) as? AmountValidationResult.Valid)
                ?.amountMinor ?: return null
            val parsedRate = (CurrencyConverter.parseRate(exchangeRateInput) as? RateValidationResult.Valid)
                ?.rate ?: return null
            val inverted = CurrencyConverter.shouldInvert(entryCurrency, baseCurrency)
            return CurrencyConverter.convertMinor(
                parsedAmount,
                parsedRate,
                isInverted = inverted,
                minMinor = 1L
            )
        }

    companion object {
        const val MAX_NOTE_LENGTH = 200
    }
}

class AddEditTransactionViewModel(
    private val financeRepository: FinanceRepository,
    private val settingsRepository: SettingsRepository,
    private val editingTransactionId: Long?,
    defaultType: TransactionType
) : ViewModel() {

    private var allCategories: List<CategoryEntity> = emptyList()

    private val _uiState = MutableStateFlow(
        AddEditTransactionUiState(
            isEditing = editingTransactionId != null && editingTransactionId > 0L,
            transactionId = editingTransactionId?.takeIf { it > 0L },
            type = defaultType
        )
    )
    val uiState: StateFlow<AddEditTransactionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            financeRepository.ensureDefaultCategories()
            financeRepository.observeAllCategories().collect { categories ->
                allCategories = categories
                _uiState.update { current ->
                    val filtered = categories.filter { it.type == current.type }
                    val validSelected = current.selectedCategoryId?.takeIf { id ->
                        filtered.any { it.id == id }
                    } ?: filtered.firstOrNull()?.id
                    current.copy(
                        availableCategories = filtered,
                        selectedCategoryId = validSelected
                    )
                }
            }
        }

        viewModelScope.launch {
            val baseCurrency = CurrencyOption.fromSymbol(
                settingsRepository.settingsFlow.first().currencySymbol
            )
            val editId = editingTransactionId?.takeIf { it > 0L }
            if (editId != null) {
                val tx = financeRepository.getTransactionById(editId)
                if (tx != null) {
                    val originalCurrency = CurrencyOption.fromCode(tx.originalCurrencyCode)
                    val useOriginal = originalCurrency != null &&
                        tx.originalAmountMinor != null &&
                        originalCurrency != baseCurrency
                    val restoredCurrency = if (useOriginal) originalCurrency else baseCurrency
                    val restoredAmountMinor = if (useOriginal) tx.originalAmountMinor else tx.amountMinor
                    val restoredRate = if (useOriginal) {
                        CurrencyConverter.impliedRate(
                            entryCurrency = restoredCurrency,
                            baseCurrency = baseCurrency,
                            entryAmountMinor = tx.originalAmountMinor,
                            baseAmountMinor = tx.amountMinor
                        )
                    } else {
                        CurrencyConverter.defaultQuote(restoredCurrency, baseCurrency).rate
                    }

                    _uiState.update { current ->
                        val filtered = allCategories.filter { it.type == tx.type }
                        current.copy(
                            isLoaded = true,
                            type = tx.type,
                            baseCurrency = baseCurrency,
                            entryCurrency = restoredCurrency,
                            exchangeRateInput = CurrencyConverter.formatRate(restoredRate),
                            exchangeRateError = null,
                            amountInput = MoneyUtils.formatMinorForInput(restoredAmountMinor),
                            selectedCategoryId = tx.categoryId,
                            availableCategories = filtered,
                            dateEpochDay = tx.dateEpochDay,
                            note = tx.note
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoaded = true,
                            isEditing = false,
                            transactionId = null,
                            baseCurrency = baseCurrency,
                            entryCurrency = baseCurrency,
                            exchangeRateInput = "1"
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoaded = true,
                        baseCurrency = baseCurrency,
                        entryCurrency = baseCurrency,
                        exchangeRateInput = "1"
                    )
                }
            }
        }
    }

    fun onEntryCurrencyChanged(currency: CurrencyOption) {
        _uiState.update { current ->
            val defaultQuote = CurrencyConverter.defaultQuote(currency, current.baseCurrency)
            current.copy(
                entryCurrency = currency,
                exchangeRateInput = CurrencyConverter.formatRate(defaultQuote.rate),
                exchangeRateError = null
            )
        }
    }

    fun onExchangeRateChanged(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update {
            it.copy(
                exchangeRateInput = sanitized,
                exchangeRateError = null
            )
        }
    }

    fun resetExchangeRate() {
        _uiState.update { current ->
            val defaultQuote = CurrencyConverter.defaultQuote(current.entryCurrency, current.baseCurrency)
            current.copy(
                exchangeRateInput = CurrencyConverter.formatRate(defaultQuote.rate),
                exchangeRateError = null
            )
        }
    }

    fun onTypeChanged(newType: TransactionType) {
        val filtered = allCategories.filter { it.type == newType }
        _uiState.update { current ->
            current.copy(
                type = newType,
                availableCategories = filtered,
                selectedCategoryId = filtered.firstOrNull()?.id,
                categoryRequiredError = false
            )
        }
    }

    fun onAmountChanged(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update {
            it.copy(
                amountInput = sanitized,
                amountError = null
            )
        }
    }

    fun onCategorySelected(categoryId: Long) {
        _uiState.update {
            it.copy(
                selectedCategoryId = categoryId,
                categoryRequiredError = false
            )
        }
    }

    fun onDateSelected(epochDay: Long) {
        val isFuture = DateUtils.isFutureDate(epochDay)
        _uiState.update {
            it.copy(
                dateEpochDay = epochDay,
                dateFutureError = isFuture
            )
        }
    }

    fun onNoteChanged(input: String) {
        val trimmed = if (input.length > AddEditTransactionUiState.MAX_NOTE_LENGTH) {
            input.take(AddEditTransactionUiState.MAX_NOTE_LENGTH)
        } else {
            input
        }
        _uiState.update {
            it.copy(
                note = trimmed,
                noteLengthError = input.length > AddEditTransactionUiState.MAX_NOTE_LENGTH
            )
        }
    }

    fun openAddCategoryDialog() {
        _uiState.update { it.copy(addCategoryDialogVisible = true, addCategoryError = null) }
    }

    fun dismissAddCategoryDialog() {
        _uiState.update { it.copy(addCategoryDialogVisible = false, addCategoryError = null) }
    }

    fun addCustomCategory(name: String, colorHex: String, iconKey: String) {
        val currentType = _uiState.value.type
        viewModelScope.launch {
            when (val result = financeRepository.addCategory(name, currentType, colorHex, iconKey)) {
                is CategoryWriteResult.Success -> {
                    _uiState.update {
                        it.copy(
                            selectedCategoryId = result.id,
                            categoryRequiredError = false,
                            addCategoryDialogVisible = false,
                            addCategoryError = null
                        )
                    }
                }
                CategoryWriteResult.EmptyName -> {
                    _uiState.update { it.copy(addCategoryError = CategoryError.EMPTY) }
                }
                CategoryWriteResult.DuplicateName -> {
                    _uiState.update { it.copy(addCategoryError = CategoryError.DUPLICATE) }
                }
            }
        }
    }

    fun save() {
        val current = _uiState.value
        val amountResult = MoneyUtils.parseAmountToMinor(current.amountInput)
        val amountError = when (amountResult) {
            is AmountValidationResult.Valid -> null
            AmountValidationResult.EmptyOrInvalid -> AmountError.INVALID
            AmountValidationResult.TooManyDecimals -> AmountError.TOO_MANY_DECIMALS
            AmountValidationResult.TooLarge -> AmountError.TOO_LARGE
        }
        val needsConversion = current.entryCurrency != current.baseCurrency
        val rateResult = if (needsConversion) {
            CurrencyConverter.parseRate(current.exchangeRateInput)
        } else {
            RateValidationResult.Valid(BigDecimal.ONE)
        }
        val rateError = when (rateResult) {
            is RateValidationResult.Valid -> null
            RateValidationResult.Invalid -> RateError.INVALID
            RateValidationResult.TooManyDecimals -> RateError.TOO_MANY_DECIMALS
        }
        val categoryError = current.selectedCategoryId == null
        val futureError = DateUtils.isFutureDate(current.dateEpochDay)
        val noteError = current.note.length > AddEditTransactionUiState.MAX_NOTE_LENGTH

        if (amountError != null || rateError != null || categoryError || futureError || noteError) {
            _uiState.update {
                it.copy(
                    amountError = amountError,
                    exchangeRateError = rateError,
                    categoryRequiredError = categoryError,
                    dateFutureError = futureError,
                    noteLengthError = noteError
                )
            }
            return
        }

        val enteredAmountMinor = (amountResult as AmountValidationResult.Valid).amountMinor
        val storedAmountMinor = if (needsConversion) {
            val rate = (rateResult as RateValidationResult.Valid).rate
            val inverted = CurrencyConverter.shouldInvert(current.entryCurrency, current.baseCurrency)
            CurrencyConverter.convertMinor(
                enteredAmountMinor,
                rate,
                isInverted = inverted,
                minMinor = 1L
            )
        } else {
            enteredAmountMinor
        }
        val categoryId = current.selectedCategoryId ?: return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            financeRepository.saveTransaction(
                type = current.type,
                amountMinor = storedAmountMinor,
                categoryId = categoryId,
                dateEpochDay = current.dateEpochDay,
                note = current.note,
                existingId = current.transactionId,
                originalAmountMinor = if (needsConversion) enteredAmountMinor else null,
                originalCurrencyCode = if (needsConversion) current.entryCurrency.name else null
            )
            _uiState.update { it.copy(isSaving = false, isCompleted = true) }
        }
    }

    fun deleteCurrent() {
        val id = _uiState.value.transactionId ?: return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            financeRepository.deleteTransaction(id)
            _uiState.update { it.copy(isSaving = false, isCompleted = true) }
        }
    }
}
