package com.financeflow.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financeflow.app.R
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.model.CurrencyOption
import com.financeflow.app.data.model.FirstDayOfWeekOption
import com.financeflow.app.data.model.MonthFormatOption
import com.financeflow.app.data.model.ThemeMode
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.ui.components.CategoryEditDialog
import com.financeflow.app.ui.components.CategoryIconTile
import com.financeflow.app.ui.components.CenteredEditorialColumn
import com.financeflow.app.ui.components.ConfirmActionDialog
import com.financeflow.app.ui.components.DeleteCategoryInUseDialog
import com.financeflow.app.ui.components.EditorialChip
import com.financeflow.app.ui.components.EditorialDialog
import com.financeflow.app.ui.components.EditorialPrimaryButton
import com.financeflow.app.ui.components.EditorialSecondaryButton
import com.financeflow.app.ui.components.EyebrowLabel
import com.financeflow.app.ui.components.InsetWell
import com.financeflow.app.ui.components.PaperCard
import com.financeflow.app.ui.components.PlaqueBadge
import com.financeflow.app.ui.components.ScreenHorizontalPadding
import com.financeflow.app.ui.components.SegmentedPillTabs
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.util.CurrencyConverter
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.util.RateValidationResult
import com.financeflow.app.viewmodel.RateError
import com.financeflow.app.viewmodel.SettingsFeedback
import com.financeflow.app.viewmodel.SettingsUiState
import java.math.BigDecimal

private enum class CurrencyActionMode {
    CONVERT,
    CHANGE_UNIT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onConvertCurrency: (CurrencyOption, BigDecimal, Boolean) -> Unit,
    onChangeCurrencyUnit: (CurrencyOption) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onFirstDaySelected: (FirstDayOfWeekOption) -> Unit,
    onMonthFormatSelected: (MonthFormatOption) -> Unit,
    onAddCategory: (name: String, type: TransactionType, colorHex: String, iconKey: String, onSuccess: () -> Unit) -> Unit,
    onUpdateCategory: (CategoryEntity, name: String, colorHex: String, iconKey: String, onSuccess: () -> Unit) -> Unit,
    onClearCategoryError: () -> Unit,
    onRequestDeleteCategory: (CategoryEntity) -> Unit,
    onConfirmReassignAndDelete: (sourceId: Long, targetId: Long) -> Unit,
    onDismissCategoryInUse: () -> Unit,
    onLoadSampleData: () -> Unit,
    onRemoveSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onConsumeFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    var categoryTab by remember { mutableStateOf(TransactionType.EXPENSE) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var clearStep by remember { mutableStateOf(0) } // 0=hidden, 1=first, 2=final
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapMs by remember { mutableLongStateOf(0L) }
    var showDevDialog by remember { mutableStateOf(false) }

    val activeCurrency = CurrencyOption.fromSymbol(uiState.settings.currencySymbol)
    var currencyMode by remember { mutableStateOf(CurrencyActionMode.CONVERT) }
    var targetCurrency by remember(activeCurrency) { mutableStateOf(activeCurrency) }
    var rateInput by remember(activeCurrency, targetCurrency) {
        mutableStateOf(
            CurrencyConverter.formatRate(
                CurrencyConverter.defaultQuote(activeCurrency, targetCurrency).rate
            )
        )
    }
    var rateError by remember(activeCurrency, targetCurrency, currencyMode) {
        mutableStateOf<RateError?>(null)
    }
    var pendingConvertConfirm by remember {
        mutableStateOf<Triple<CurrencyOption, BigDecimal, Boolean>?>(null)
    }

    val filteredCategories = uiState.categories.filter { it.type == categoryTab }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.pageBackground),
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            top = 20.dp,
            bottom = 48.dp
        )
    ) {
        item(key = "header") {
            CenteredEditorialColumn {
                EyebrowLabel(
                    text = stringResource(R.string.settings_eyebrow),
                    color = colors.brass
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = EditorialType.screenTitleH2,
                    color = colors.ink
                )
                AnimatedVisibility(
                    visible = uiState.feedback != null,
                    enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                ) {
                    val feedback = uiState.feedback
                    if (feedback != null) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            val text = when (feedback) {
                                SettingsFeedback.SampleLoaded -> stringResource(R.string.settings_demo_loaded_msg)
                                SettingsFeedback.SampleRemoved -> stringResource(R.string.settings_demo_removed_msg)
                                SettingsFeedback.AllDataCleared -> stringResource(R.string.settings_cleared_msg)
                                is SettingsFeedback.CurrencyConverted -> stringResource(
                                    R.string.settings_converted_msg,
                                    feedback.transactionCount,
                                    feedback.budgetCount,
                                    "\u2066${feedback.target.symbol}\u2069 ${feedback.target.name}"
                                )
                                is SettingsFeedback.CurrencyChangedUnit -> stringResource(
                                    R.string.settings_unit_changed_msg,
                                    "\u2066${feedback.target.symbol}\u2069 ${feedback.target.name}"
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.okBg)
                                    .border(1.dp, colors.okFg.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = text,
                                    style = EditorialType.hint,
                                    color = colors.okFg,
                                    modifier = Modifier.weight(1f)
                                )
                                EditorialSecondaryButton(
                                    text = stringResource(R.string.cd_close),
                                    onClick = onConsumeFeedback,
                                    showBorder = false,
                                    textColor = colors.okFg
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        item(key = "currency") {
            CenteredEditorialColumn {
                val activeDisplay = "\u2066${activeCurrency.symbol}\u2069 ${activeCurrency.name}"
                val targetDisplay = "\u2066${targetCurrency.symbol}\u2069 ${targetCurrency.name}"
                val inverted = CurrencyConverter.shouldInvert(activeCurrency, targetCurrency)
                val quoteBase = if (inverted) targetCurrency else activeCurrency
                val quoteTarget = if (inverted) activeCurrency else targetCurrency
                val quoteBaseDisplay = "\u2066${quoteBase.symbol}\u2069 ${quoteBase.name}"
                val rateResult = CurrencyConverter.parseRate(rateInput)
                val parsedRate = (rateResult as? RateValidationResult.Valid)?.rate
                val sameCurrency = targetCurrency == activeCurrency

                EyebrowLabel(
                    text = stringResource(R.string.settings_section_currency),
                    color = colors.brass
                )
                Spacer(modifier = Modifier.height(10.dp))
                PaperCard(
                    modifier = Modifier.animateContentSize(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_active_currency_label),
                            style = EditorialType.bodyMedium,
                            color = colors.ink
                        )
                        PlaqueBadge(
                            text = "$activeDisplay · ${activeCurrency.label}",
                            containerColor = colors.pageBackground,
                            contentColor = colors.brass
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    SegmentedPillTabs(
                        options = listOf(CurrencyActionMode.CONVERT, CurrencyActionMode.CHANGE_UNIT),
                        selectedOption = currencyMode,
                        labelProvider = { mode ->
                            when (mode) {
                                CurrencyActionMode.CONVERT -> stringResource(R.string.settings_currency_mode_convert)
                                CurrencyActionMode.CHANGE_UNIT -> stringResource(R.string.settings_currency_mode_change)
                            }
                        },
                        onOptionSelected = { currencyMode = it }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            if (currencyMode == CurrencyActionMode.CONVERT) {
                                R.string.settings_currency_convert_desc
                            } else {
                                R.string.settings_currency_change_desc
                            }
                        ),
                        style = EditorialType.hint,
                        color = colors.mutedText
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    EyebrowLabel(text = stringResource(R.string.settings_currency_target_label))
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyOption.entries.forEach { option ->
                            EditorialChip(
                                label = "\u2066${option.symbol}\u2069  ${option.name}",
                                selected = targetCurrency == option,
                                onClick = { targetCurrency = option }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    if (sameCurrency) {
                        Text(
                            text = stringResource(R.string.settings_currency_pick_different),
                            style = EditorialType.hint,
                            color = colors.mutedText
                        )
                    } else if (currencyMode == CurrencyActionMode.CONVERT) {
                        InsetWell(contentPadding = PaddingValues(14.dp)) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    EyebrowLabel(text = stringResource(R.string.settings_exchange_rate_label))
                                    EditorialSecondaryButton(
                                        text = stringResource(R.string.settings_reset_rate),
                                        onClick = {
                                            rateInput = CurrencyConverter.formatRate(
                                                CurrencyConverter.defaultQuote(activeCurrency, targetCurrency).rate
                                            )
                                            rateError = null
                                        },
                                        showBorder = false,
                                        textColor = colors.brass
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_rate_equation, quoteBaseDisplay),
                                        style = EditorialType.monoMedium,
                                        color = colors.ink
                                    )
                                    OutlinedTextField(
                                        value = rateInput,
                                        onValueChange = {
                                            rateInput = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                                            rateError = null
                                        },
                                        singleLine = true,
                                        isError = rateError != null,
                                        suffix = {
                                            Text(
                                                text = quoteTarget.name,
                                                style = EditorialType.mono,
                                                color = colors.mutedText
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = colors.brass,
                                            unfocusedBorderColor = colors.hairline,
                                            focusedTextColor = colors.ink,
                                            unfocusedTextColor = colors.ink,
                                            errorBorderColor = colors.dangerFg
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rateError != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(
                                            when (rateError!!) {
                                                RateError.INVALID -> R.string.settings_rate_error
                                                RateError.TOO_MANY_DECIMALS -> R.string.settings_rate_decimals_error
                                            }
                                        ),
                                        style = EditorialType.hint,
                                        color = colors.dangerFg
                                    )
                                } else if (parsedRate != null) {
                                    val exampleSourceMinor = 1_000_00L
                                    val exampleTargetMinor = CurrencyConverter.convertMinor(
                                        exampleSourceMinor,
                                        parsedRate,
                                        isInverted = inverted,
                                        minMinor = 1L
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.settings_rate_example,
                                            MoneyUtils.formatMinor(exampleSourceMinor, activeCurrency.symbol),
                                            MoneyUtils.formatMinor(exampleTargetMinor, targetCurrency.symbol)
                                        ),
                                        style = EditorialType.mono,
                                        color = colors.brass
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_rate_offline_note),
                                    style = EditorialType.hint,
                                    color = colors.mutedText
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        EditorialPrimaryButton(
                            text = stringResource(R.string.settings_convert_button, targetDisplay),
                            enabled = !uiState.isConvertingCurrency,
                            onClick = {
                                when (val result = CurrencyConverter.parseRate(rateInput)) {
                                    is RateValidationResult.Valid -> {
                                        pendingConvertConfirm = Triple(targetCurrency, result.rate, inverted)
                                    }
                                    RateValidationResult.Invalid -> rateError = RateError.INVALID
                                    RateValidationResult.TooManyDecimals -> rateError = RateError.TOO_MANY_DECIMALS
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        val sampleBefore = MoneyUtils.formatMinor(1_000_00L, activeCurrency.symbol)
                        val sampleAfter = MoneyUtils.formatMinor(1_000_00L, targetCurrency.symbol)
                        Text(
                            text = stringResource(
                                R.string.settings_change_unit_preview,
                                activeDisplay,
                                targetDisplay,
                                sampleBefore,
                                sampleAfter
                            ),
                            style = EditorialType.hint,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        EditorialPrimaryButton(
                            text = stringResource(R.string.settings_change_unit_button, targetDisplay),
                            onClick = { onChangeCurrencyUnit(targetCurrency) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        item(key = "display") {
            CenteredEditorialColumn {
                EyebrowLabel(
                    text = stringResource(R.string.settings_section_display),
                    color = colors.brass
                )
                Spacer(modifier = Modifier.height(10.dp))
                PaperCard {
                    Text(
                        text = stringResource(R.string.settings_theme_label),
                        style = EditorialType.bodyMedium,
                        color = colors.ink
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedPillTabs(
                        options = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK),
                        selectedOption = uiState.settings.themeMode,
                        labelProvider = { mode ->
                            when (mode) {
                                ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                                ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                                ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                            }
                        },
                        onOptionSelected = onThemeSelected
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(thickness = 1.dp, color = colors.hairline)
                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.settings_week_start_label),
                        style = EditorialType.bodyMedium,
                        color = colors.ink
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedPillTabs(
                        options = listOf(FirstDayOfWeekOption.MONDAY, FirstDayOfWeekOption.SUNDAY),
                        selectedOption = uiState.settings.firstDayOfWeek,
                        labelProvider = { option ->
                            when (option) {
                                FirstDayOfWeekOption.MONDAY -> stringResource(R.string.settings_monday)
                                FirstDayOfWeekOption.SUNDAY -> stringResource(R.string.settings_sunday)
                            }
                        },
                        onOptionSelected = onFirstDaySelected
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(thickness = 1.dp, color = colors.hairline)
                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.settings_month_format_label),
                        style = EditorialType.bodyMedium,
                        color = colors.ink
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedPillTabs(
                        options = listOf(MonthFormatOption.FULL, MonthFormatOption.SHORT_YEAR),
                        selectedOption = uiState.settings.monthFormat,
                        labelProvider = { option ->
                            when (option) {
                                MonthFormatOption.FULL -> stringResource(R.string.settings_month_full)
                                MonthFormatOption.SHORT_YEAR -> stringResource(R.string.settings_month_short)
                            }
                        },
                        onOptionSelected = onMonthFormatSelected
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        item(key = "categories") {
            CenteredEditorialColumn {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EyebrowLabel(
                        text = stringResource(R.string.settings_section_categories),
                        color = colors.brass
                    )
                    EditorialChip(
                        label = stringResource(R.string.action_add_category),
                        selected = false,
                        onClick = {
                            onClearCategoryError()
                            showAddCategoryDialog = true
                        },
                        leadingIcon = Icons.Outlined.Add,
                        leadingTint = colors.brass
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_categories_subtitle),
                    style = EditorialType.hint,
                    color = colors.mutedText
                )
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedPillTabs(
                    options = listOf(TransactionType.EXPENSE, TransactionType.INCOME),
                    selectedOption = categoryTab,
                    labelProvider = { type ->
                        if (type == TransactionType.EXPENSE) {
                            stringResource(R.string.tx_tab_expenses)
                        } else {
                            stringResource(R.string.tx_tab_income)
                        }
                    },
                    onOptionSelected = { categoryTab = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                PaperCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    filteredCategories.forEachIndexed { index, category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryIconTile(
                                iconKey = category.iconKey,
                                colorHex = category.colorHex,
                                size = 34.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.name,
                                    style = EditorialType.bodyMedium,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                PlaqueBadge(
                                    text = stringResource(
                                        if (category.isDefault) R.string.settings_default_tag
                                        else R.string.settings_custom_tag
                                    ),
                                    containerColor = colors.pageBackground,
                                    contentColor = colors.mutedText
                                )
                            }
                            if (!category.isDefault) {
                                IconButton(
                                    onClick = {
                                        onClearCategoryError()
                                        editingCategory = category
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.cd_edit),
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteCategory = category },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = colors.dangerFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (index < filteredCategories.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        item(key = "data") {
            CenteredEditorialColumn {
                EyebrowLabel(
                    text = stringResource(R.string.settings_section_data),
                    color = colors.brass
                )
                Spacer(modifier = Modifier.height(10.dp))
                PaperCard {
                    Text(
                        text = stringResource(R.string.settings_clear_all),
                        style = EditorialType.bodyMedium,
                        color = colors.dangerFg
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.settings_clear_all_subtitle),
                        style = EditorialType.hint,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    EditorialSecondaryButton(
                        text = stringResource(R.string.settings_clear_all),
                        onClick = { clearStep = 1 },
                        textColor = colors.dangerFg
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        item(key = "about") {
            CenteredEditorialColumn {
                EyebrowLabel(
                    text = stringResource(R.string.settings_section_about),
                    color = colors.brass
                )
                Spacer(modifier = Modifier.height(10.dp))
                PaperCard {
                    Text(
                        text = stringResource(R.string.settings_about_body),
                        style = EditorialType.body,
                        color = colors.ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_about_storage),
                        style = EditorialType.hint,
                        color = colors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    // Hidden developer trigger: tap the version label 7 times rapidly
                    Text(
                        text = stringResource(R.string.settings_about_version, "1.0.0"),
                        style = EditorialType.mono,
                        color = colors.mutedText,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val now = System.currentTimeMillis()
                            if (now - lastVersionTapMs > 2_000L) {
                                versionTapCount = 1
                            } else {
                                versionTapCount += 1
                            }
                            lastVersionTapMs = now
                            if (versionTapCount >= 7) {
                                versionTapCount = 0
                                showDevDialog = true
                            }
                        }
                    )
                }
            }
        }
    }

    pendingConvertConfirm?.let { (target, rate, inverted) ->
        val activeDisplay = "\u2066${activeCurrency.symbol}\u2069 ${activeCurrency.name}"
        val targetDisplay = "\u2066${target.symbol}\u2069 ${target.name}"
        val quoteBase = if (inverted) target else activeCurrency
        val quoteTarget = if (inverted) activeCurrency else target
        val txCount = uiState.recordCounts.transactionCount
        val budgetCount = uiState.recordCounts.budgetCount
        val body = if (txCount == 0 && budgetCount == 0) {
            stringResource(R.string.settings_convert_confirm_empty, targetDisplay)
        } else {
            stringResource(
                R.string.settings_convert_confirm_body,
                txCount,
                budgetCount,
                activeDisplay,
                targetDisplay,
                quoteBase.name,
                CurrencyConverter.formatRate(rate),
                quoteTarget.name
            )
        }
        ConfirmActionDialog(
            title = stringResource(R.string.settings_convert_confirm_title, targetDisplay),
            body = body,
            confirmLabel = stringResource(R.string.settings_convert_confirm_action),
            onConfirm = {
                pendingConvertConfirm = null
                onConvertCurrency(target, rate, inverted)
            },
            onDismiss = { pendingConvertConfirm = null }
        )
    }

    if (showDevDialog) {
        EditorialDialog(onDismissRequest = { showDevDialog = false }) {
            EyebrowLabel(
                text = stringResource(R.string.dev_tools_eyebrow),
                color = colors.brass
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.dev_tools_title),
                style = EditorialType.sectionTitleH3,
                color = colors.ink
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.settings_load_demo_subtitle),
                style = EditorialType.secondary,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(16.dp))
            EditorialSecondaryButton(
                text = stringResource(R.string.settings_load_demo),
                onClick = {
                    onLoadSampleData()
                    showDevDialog = false
                },
                textColor = colors.brass,
                modifier = Modifier.fillMaxWidth()
            )
            if (uiState.hasSampleData) {
                Spacer(modifier = Modifier.height(10.dp))
                EditorialSecondaryButton(
                    text = stringResource(R.string.settings_remove_demo),
                    onClick = {
                        onRemoveSampleData()
                        showDevDialog = false
                    },
                    textColor = colors.warningFg,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                EditorialSecondaryButton(
                    text = stringResource(R.string.cd_close),
                    onClick = { showDevDialog = false },
                    showBorder = false
                )
            }
        }
    }

    if (showAddCategoryDialog) {
        CategoryEditDialog(
            title = stringResource(R.string.category_dialog_add_title),
            error = uiState.categoryFormError,
            onDismiss = {
                onClearCategoryError()
                showAddCategoryDialog = false
            },
            onSave = { name, colorHex, iconKey ->
                onAddCategory(name, categoryTab, colorHex, iconKey) {
                    showAddCategoryDialog = false
                }
            }
        )
    }

    editingCategory?.let { target ->
        CategoryEditDialog(
            title = stringResource(R.string.category_dialog_edit_title),
            initialName = target.name,
            initialColorHex = target.colorHex,
            initialIconKey = target.iconKey,
            error = uiState.categoryFormError,
            onDismiss = {
                onClearCategoryError()
                editingCategory = null
            },
            onSave = { name, colorHex, iconKey ->
                onUpdateCategory(target, name, colorHex, iconKey) {
                    editingCategory = null
                }
            }
        )
    }

    pendingDeleteCategory?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.category_delete_title),
            body = stringResource(R.string.category_delete_body, target.name),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                pendingDeleteCategory = null
                onRequestDeleteCategory(target)
            },
            onDismiss = { pendingDeleteCategory = null }
        )
    }

    uiState.categoryInUsePrompt?.let { prompt ->
        DeleteCategoryInUseDialog(
            category = prompt.category,
            transactionCount = prompt.transactionCount,
            alternatives = prompt.alternativeCategories,
            onDismiss = onDismissCategoryInUse,
            onMoveAndDelete = { targetId ->
                onConfirmReassignAndDelete(prompt.category.id, targetId)
            }
        )
    }

    if (clearStep == 1) {
        ConfirmActionDialog(
            title = stringResource(R.string.clear_all_step1_title),
            body = stringResource(R.string.clear_all_step1_body),
            confirmLabel = stringResource(R.string.clear_all_step1_confirm),
            isDestructive = true,
            onConfirm = { clearStep = 2 },
            onDismiss = { clearStep = 0 }
        )
    } else if (clearStep == 2) {
        ConfirmActionDialog(
            title = stringResource(R.string.clear_all_step2_title),
            body = stringResource(R.string.clear_all_step2_body),
            confirmLabel = stringResource(R.string.clear_all_step2_confirm),
            isDestructive = true,
            onConfirm = {
                clearStep = 0
                onClearAllData()
            },
            onDismiss = { clearStep = 0 }
        )
    }
}
