package com.example.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CompoundingFrequency
import com.example.model.CurrencyConfig
import com.example.model.InvestmentCategory
import com.example.model.InvestmentPlan
import com.example.model.currentYearMonth
import com.example.model.defaultDateMillisForYearMonth
import com.example.model.formatDateMillis
import com.example.model.formatYearMonthLabel
import com.example.model.recentYearMonths
import com.example.model.todayUtcDateMillis
import com.example.model.yearMonthFromMillis

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditInvestmentSheet(
  existingPlan: InvestmentPlan?,
  initialCategory: InvestmentCategory = InvestmentCategory.DIVIDEND_STOCK,
  currency: CurrencyConfig,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    category: InvestmentCategory,
    monthlyTarget: Double,
    initialPrincipal: Double,
    annualReturnRate: Double,
    dividendYieldRate: Double,
    compoundingFrequency: CompoundingFrequency,
    notes: String,
  ) -> Unit,
  onDelete: (() -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var category by remember(existingPlan, initialCategory) {
    mutableStateOf(existingPlan?.categoryEnum() ?: initialCategory)
  }
  var name by remember(existingPlan) { mutableStateOf(existingPlan?.name ?: "") }
  var monthlyTargetText by remember(existingPlan) {
    mutableStateOf(
      existingPlan?.monthlyTarget?.let {
        if (it <= 0.0) ""
        else if (it % 1.0 == 0.0) it.toLong().toString()
        else it.toString()
      } ?: ""
    )
  }
  var openingBalanceText by remember(existingPlan) {
    mutableStateOf(
      existingPlan?.initialPrincipal?.let {
        if (it == 0.0) "0" else if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
      } ?: "0"
    )
  }
  var returnRateText by remember(existingPlan) {
    mutableStateOf((existingPlan?.annualReturnRate ?: category.defaultReturnRate).toString())
  }
  var dividendYieldText by remember(existingPlan) {
    mutableStateOf((existingPlan?.dividendYieldRate ?: category.defaultDividendYield).toString())
  }
  var compounding by remember(existingPlan) {
    mutableStateOf(existingPlan?.compoundingEnum() ?: category.defaultCompounding)
  }
  var notes by remember(existingPlan) { mutableStateOf(existingPlan?.notes ?: "") }
  var validationError by remember { mutableStateOf<String?>(null) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .imePadding()
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existingPlan == null) "New Investment Plan" else "Edit Investment Plan",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (existingPlan != null && onDelete != null) {
          IconButton(
            onClick = { showDeleteConfirm = true },
            modifier = Modifier.testTag("delete_investment_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Delete investment plan",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      Text(
        text = "ASSET CATEGORY",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        InvestmentCategory.entries.forEach { item ->
          val selected = item == category
          FilterChip(
            selected = selected,
            onClick = {
              category = item
              if (existingPlan == null) {
                returnRateText = item.defaultReturnRate.toString()
                dividendYieldText = item.defaultDividendYield.toString()
                compounding = item.defaultCompounding
              }
            },
            label = { Text(item.displayName) },
            leadingIcon =
              if (selected) {
                {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else null,
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = item.accentColor.copy(alpha = 0.16f),
                selectedLabelColor = item.accentColor,
                selectedLeadingIconColor = item.accentColor,
              ),
          )
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { if (it.length <= 60) name = it },
        label = { Text("Investment Name") },
        placeholder = {
          Text(
            when (category) {
              InvestmentCategory.DIVIDEND_STOCK -> "e.g., ITC / Dividend Aristocrats"
              InvestmentCategory.PPF -> "e.g., SBI PPF Account"
              InvestmentCategory.INVESTMENT_PLAN -> "e.g., Nifty 50 Index SIP"
              InvestmentCategory.LIQUID_FUND -> "e.g., Emergency Liquid Fund"
              InvestmentCategory.OTHER -> "e.g., Sovereign Gold / Bonds"
            }
          )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier.fillMaxWidth().testTag("investment_name_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = monthlyTargetText,
          onValueChange = { monthlyTargetText = it },
          label = { Text("Monthly (optional)") },
          placeholder = { Text("Flexible (${currency.symbol})") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f).testTag("investment_monthly_input"),
        )
        OutlinedTextField(
          value = openingBalanceText,
          onValueChange = { openingBalanceText = it },
          label = { Text("Existing (${currency.symbol})") },
          placeholder = { Text("0") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f).testTag("investment_opening_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = returnRateText,
          onValueChange = { returnRateText = it },
          label = { Text("Annual Return %") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f).testTag("investment_return_input"),
        )
        OutlinedTextField(
          value = dividendYieldText,
          onValueChange = { dividendYieldText = it },
          label = { Text("Dividend Yield %") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f).testTag("investment_dividend_input"),
        )
      }

      Text(
        text = "COMPOUNDING FREQUENCY",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CompoundingFrequency.entries.forEach { freq ->
          FilterChip(
            selected = compounding == freq,
            onClick = { compounding = freq },
            label = { Text(freq.displayName) },
            modifier = Modifier.weight(1f),
          )
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { if (it.length <= 200) notes = it },
        label = { Text("Notes (optional)") },
        placeholder = { Text("Broker, folio number, or goal") },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )

      if (validationError != null) {
        Text(
          text = validationError!!,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          val cleanName = name.trim()
          val monthlyVal = monthlyTargetText.trim().ifEmpty { "0" }.toDoubleOrNull()
          val openingVal = openingBalanceText.trim().ifEmpty { "0" }.toDoubleOrNull()
          val returnVal = returnRateText.trim().toDoubleOrNull()
          val divVal = dividendYieldText.trim().ifEmpty { "0" }.toDoubleOrNull()

          when {
            cleanName.isEmpty() -> validationError = "Please enter an investment name."
            monthlyVal == null || monthlyVal < 0.0 || monthlyVal > 100_000_000.0 ->
              validationError = "Enter a valid monthly amount (or leave blank)."
            openingVal == null || openingVal < 0.0 || openingVal > 1_000_000_000.0 ->
              validationError = "Enter a valid opening balance (0 or more)."
            returnVal == null || returnVal < 0.0 || returnVal > 100.0 ->
              validationError = "Expected annual return must be between 0% and 100%."
            divVal == null || divVal < 0.0 || divVal > 50.0 ->
              validationError = "Dividend yield must be between 0% and 50%."
            else -> {
              validationError = null
              onSave(
                cleanName,
                category,
                monthlyVal,
                openingVal,
                returnVal,
                divVal,
                compounding,
                notes,
              )
            }
          }
        },
        enabled = !isSaving,
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth().height(52.dp).testTag("save_investment_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
        } else {
          Text(
            text = if (existingPlan == null) "Save Investment Plan" else "Update Plan",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          )
        }
      }
    }
  }

  if (showDeleteConfirm && onDelete != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Remove Investment Plan?") },
      text = {
        Text(
          "This removes \"${existingPlan?.name}\" from your active plans. Existing monthly history entries stay intact unless deleted individually."
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteConfirm = false
            onDelete()
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogContributionSheet(
  plans: List<InvestmentPlan>,
  initialPlan: InvestmentPlan?,
  currency: CurrencyConfig,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onLog: (
    investment: InvestmentPlan,
    amount: Double,
    yearMonth: String,
    contributionDateMillis: Long,
    notes: String,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedPlan by remember(initialPlan, plans) {
    mutableStateOf(initialPlan ?: plans.firstOrNull())
  }
  var amountText by remember(selectedPlan?.id) {
    val defaultAmt = selectedPlan?.monthlyTarget ?: 0.0
    mutableStateOf(
      if (defaultAmt <= 0.0) ""
      else if (defaultAmt % 1.0 == 0.0) defaultAmt.toLong().toString()
      else defaultAmt.toString()
    )
  }
  val monthOptions = remember { recentYearMonths(6) }
  var selectedYearMonth by remember { mutableStateOf(currentYearMonth()) }
  var selectedDateMillis by remember { mutableLongStateOf(todayUtcDateMillis()) }
  var showDatePicker by remember { mutableStateOf(false) }
  var notes by remember { mutableStateOf("") }
  var validationError by remember { mutableStateOf<String?>(null) }

  val displayMonthOptions =
    remember(monthOptions, selectedYearMonth) {
      if (selectedYearMonth in monthOptions) monthOptions
      else listOf(selectedYearMonth) + monthOptions
    }

  val dateInteractionSource = remember { MutableInteractionSource() }
  LaunchedEffect(dateInteractionSource) {
    dateInteractionSource.interactions.collect { interaction ->
      if (interaction is PressInteraction.Release) {
        showDatePicker = true
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .imePadding()
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Log Monthly Contribution",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Text(
        text = "SELECT INVESTMENT",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        plans.forEach { plan ->
          val isSelected = selectedPlan?.id == plan.id
          FilterChip(
            selected = isSelected,
            onClick = {
              selectedPlan = plan
              amountText =
                if (plan.monthlyTarget <= 0.0) ""
                else if (plan.monthlyTarget % 1.0 == 0.0) plan.monthlyTarget.toLong().toString()
                else plan.monthlyTarget.toString()
            },
            label = { Text(plan.name) },
            leadingIcon =
              if (isSelected) {
                {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else null,
          )
        }
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it },
        label = { Text("Contribution Amount (${currency.symbol})") },
        placeholder = { Text("Enter amount invested") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag("contribution_amount_input"),
      )

      OutlinedTextField(
        value = formatDateMillis(selectedDateMillis),
        onValueChange = {},
        readOnly = true,
        label = { Text("Invested Date") },
        singleLine = true,
        interactionSource = dateInteractionSource,
        trailingIcon = {
          IconButton(onClick = { showDatePicker = true }) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = "Select invested date",
            )
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("contribution_date_input"),
      )

      Text(
        text = "CONTRIBUTION MONTH",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        displayMonthOptions.forEach { ym ->
          FilterChip(
            selected = selectedYearMonth == ym,
            onClick = {
              selectedYearMonth = ym
              selectedDateMillis = defaultDateMillisForYearMonth(ym)
            },
            label = { Text(formatYearMonthLabel(ym)) },
          )
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { if (it.length <= 200) notes = it },
        label = { Text("Note (optional)") },
        placeholder = { Text("e.g., Monthly SIP auto-debit") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      if (validationError != null) {
        Text(
          text = validationError!!,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          val plan = selectedPlan
          val amt = amountText.trim().toDoubleOrNull()
          when {
            plan == null -> validationError = "Please select an investment plan first."
            amt == null || amt <= 0.0 || amt > 100_000_000.0 ->
              validationError = "Please enter an amount greater than 0."
            else -> {
              validationError = null
              onLog(plan, amt, selectedYearMonth, selectedDateMillis, notes)
            }
          }
        },
        enabled = !isSaving && plans.isNotEmpty(),
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth().height(52.dp).testTag("save_contribution_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
        } else {
          Spacer(Modifier.width(4.dp))
          Text(
            text = "Save Contribution",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          )
        }
      }
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.takeIf { it > 0L }?.let { picked ->
              selectedDateMillis = picked
              selectedYearMonth = yearMonthFromMillis(picked)
            }
            showDatePicker = false
          }
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}
