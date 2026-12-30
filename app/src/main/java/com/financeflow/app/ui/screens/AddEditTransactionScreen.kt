package com.financeflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.financeflow.app.R
import com.financeflow.app.data.model.AppSettings
import com.financeflow.app.data.model.CurrencyOption
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.ui.components.CategoryEditDialog
import com.financeflow.app.ui.components.CenteredEditorialColumn
import com.financeflow.app.ui.components.ConfirmActionDialog
import com.financeflow.app.ui.components.EditorialChip
import com.financeflow.app.ui.components.EditorialPrimaryButton
import com.financeflow.app.ui.components.EntryCurrencySelector
import com.financeflow.app.ui.components.EyebrowLabel
import com.financeflow.app.ui.components.InsetWell
import com.financeflow.app.ui.components.NumberedStepper
import com.financeflow.app.ui.components.PaperCard
import com.financeflow.app.ui.components.ScreenHorizontalPadding
import com.financeflow.app.ui.components.SegmentedPillTabs
import com.financeflow.app.ui.theme.BandBrassLine
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.util.CategoryIcons
import com.financeflow.app.util.DateUtils
import com.financeflow.app.viewmodel.AddEditTransactionUiState
import com.financeflow.app.viewmodel.AmountError
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
    uiState: AddEditTransactionUiState,
    settings: AppSettings,
    onBack: () -> Unit,
    onTypeChanged: (TransactionType) -> Unit,
    onAmountChanged: (String) -> Unit,
    onEntryCurrencyChanged: (CurrencyOption) -> Unit,
    onExchangeRateChanged: (String) -> Unit,
    onResetExchangeRate: () -> Unit,
    onCategorySelected: (Long) -> Unit,
    onDateSelected: (Long) -> Unit,
    onNoteChanged: (String) -> Unit,
    onOpenAddCategory: () -> Unit,
    onDismissAddCategory: () -> Unit,
    onCreateCategory: (name: String, colorHex: String, iconKey: String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var amountFocused by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted) {
            onBack()
        }
    }

    val activeStep = when {
        uiState.amountInput.isBlank() -> 0
        uiState.selectedCategoryId == null -> 1
        else -> 2
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.pageBackground)
            .imePadding()
    ) {
        // Editorial top bar for modal entry flow
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.pageBackground)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenHorizontalPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.cardPaper)
                        .border(1.dp, colors.hairline, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.ink
                    )
                }
                Text(
                    text = stringResource(
                        if (uiState.isEditing) R.string.entry_edit_title else R.string.entry_new_title
                    ),
                    style = EditorialType.screenTitleH2,
                    color = colors.ink,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(colors.topBandWalnut)
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(BandBrassLine)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenHorizontalPadding, vertical = 20.dp)
                .navigationBarsPadding()
        ) {
            CenteredEditorialColumn {
                NumberedStepper(
                    steps = listOf(
                        stringResource(R.string.entry_step_1),
                        stringResource(R.string.entry_step_2),
                        stringResource(R.string.entry_step_3)
                    ),
                    activeIndex = activeStep
                )
                Spacer(modifier = Modifier.height(20.dp))

                // Type toggle
                SegmentedPillTabs(
                    options = listOf(TransactionType.EXPENSE, TransactionType.INCOME),
                    selectedOption = uiState.type,
                    labelProvider = { type ->
                        if (type == TransactionType.INCOME) {
                            stringResource(R.string.entry_type_income)
                        } else {
                            stringResource(R.string.entry_type_expense)
                        }
                    },
                    onOptionSelected = onTypeChanged
                )
                Spacer(modifier = Modifier.height(20.dp))

                // Main entry paper card
                PaperCard(contentPadding = PaddingValues(18.dp)) {
                    EyebrowLabel(text = stringResource(R.string.entry_amount_label), color = colors.brass)
                    Spacer(modifier = Modifier.height(8.dp))
                    InsetWell(
                        isFocused = amountFocused,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "\u2066${uiState.entryCurrency.symbol}\u2069",
                                style = EditorialType.screenTitleH2,
                                color = if (uiState.type == TransactionType.INCOME) colors.okFg else colors.dangerFg
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = uiState.amountInput,
                                onValueChange = onAmountChanged,
                                singleLine = true,
                                textStyle = EditorialType.screenTitleH2.copy(color = colors.ink),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                cursorBrush = SolidColor(colors.brass),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { amountFocused = it.isFocused },
                                decorationBox = { innerTextField ->
                                    if (uiState.amountInput.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.entry_amount_placeholder),
                                            style = EditorialType.screenTitleH2,
                                            color = colors.mutedText.copy(alpha = 0.5f)
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                        }
                    }
                    if (uiState.amountError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (uiState.amountError) {
                                AmountError.INVALID -> stringResource(R.string.error_amount_invalid)
                                AmountError.TOO_MANY_DECIMALS -> stringResource(R.string.error_amount_decimals)
                                AmountError.TOO_LARGE -> stringResource(R.string.error_amount_too_large)
                            },
                            style = EditorialType.hint,
                            color = colors.dangerFg
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    EntryCurrencySelector(
                        baseCurrency = CurrencyOption.fromSymbol(settings.currencySymbol),
                        selectedCurrency = uiState.entryCurrency,
                        rateInput = uiState.exchangeRateInput,
                        rateError = uiState.exchangeRateError,
                        convertedPreviewMinor = uiState.convertedPreviewMinor,
                        onSelectCurrency = onEntryCurrencyChanged,
                        onRateChanged = onExchangeRateChanged,
                        onResetRate = onResetExchangeRate
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    EyebrowLabel(text = stringResource(R.string.entry_category_label))
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.availableCategories.forEach { category ->
                            EditorialChip(
                                label = category.name,
                                selected = uiState.selectedCategoryId == category.id,
                                onClick = { onCategorySelected(category.id) },
                                leadingIcon = CategoryIcons.iconFor(category.iconKey),
                                leadingTint = CategoryIcons.parseColor(category.colorHex)
                            )
                        }
                        EditorialChip(
                            label = stringResource(R.string.action_add_category),
                            selected = false,
                            onClick = onOpenAddCategory,
                            leadingIcon = Icons.Outlined.Add,
                            leadingTint = colors.brass
                        )
                    }
                    if (uiState.categoryRequiredError) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.error_category_required),
                            style = EditorialType.hint,
                            color = colors.dangerFg
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    EyebrowLabel(text = stringResource(R.string.entry_date_label))
                    Spacer(modifier = Modifier.height(8.dp))
                    InsetWell(
                        modifier = Modifier.clickable { showDatePicker = true },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = DateUtils.formatTransactionDate(uiState.dateEpochDay),
                                style = EditorialType.monoMedium,
                                color = colors.ink
                            )
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = stringResource(R.string.entry_date_label),
                                tint = colors.brass,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (uiState.dateFutureError) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.error_date_future),
                            style = EditorialType.hint,
                            color = colors.dangerFg
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EyebrowLabel(text = stringResource(R.string.entry_note_label))
                        Text(
                            text = stringResource(
                                R.string.entry_note_counter,
                                uiState.note.length,
                                AddEditTransactionUiState.MAX_NOTE_LENGTH
                            ),
                            style = EditorialType.mono,
                            color = colors.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = uiState.note,
                        onValueChange = onNoteChanged,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.entry_note_placeholder),
                                style = EditorialType.secondary,
                                color = colors.mutedText
                            )
                        },
                        textStyle = EditorialType.body,
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.cardPaper,
                            unfocusedContainerColor = colors.cardPaper,
                            focusedBorderColor = colors.brass,
                            unfocusedBorderColor = colors.hairline,
                            focusedTextColor = colors.ink,
                            unfocusedTextColor = colors.ink,
                            cursorColor = colors.brass
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (uiState.noteLengthError) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.error_note_length,
                                AddEditTransactionUiState.MAX_NOTE_LENGTH
                            ),
                            style = EditorialType.hint,
                            color = colors.dangerFg
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.entry_review_hint),
                    style = EditorialType.hint,
                    color = colors.mutedText
                )

                Spacer(modifier = Modifier.height(20.dp))
                EditorialPrimaryButton(
                    text = stringResource(
                        if (uiState.isEditing) R.string.action_update_entry else R.string.action_save_entry
                    ),
                    onClick = onSave,
                    enabled = !uiState.isSaving,
                    pill = false,
                    modifier = Modifier.fillMaxWidth()
                )

                if (uiState.isEditing) {
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete_entry),
                            style = EditorialType.button,
                            color = colors.dangerFg
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        val todayUtcMillis = remember { DateUtils.epochDayToUtcMillis(LocalDate.now().toEpochDay()) }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(uiState.dateEpochDay),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtcMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = colors.cardPaper),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(DateUtils.utcMillisToEpochDay(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_apply),
                        style = EditorialType.button,
                        color = colors.brass
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = EditorialType.button,
                        color = colors.mutedText
                    )
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.cardPaper,
                    titleContentColor = colors.ink,
                    headlineContentColor = colors.ink,
                    selectedDayContainerColor = colors.ink,
                    selectedDayContentColor = colors.pageBackground,
                    todayContentColor = colors.brass,
                    todayDateBorderColor = colors.brass
                )
            )
        }
    }

    if (uiState.addCategoryDialogVisible) {
        CategoryEditDialog(
            title = stringResource(R.string.category_dialog_add_title),
            error = uiState.addCategoryError,
            onDismiss = onDismissAddCategory,
            onSave = onCreateCategory
        )
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_delete_tx_title),
            body = stringResource(R.string.dialog_delete_tx_body),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
