package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.InvestmentCategory
import com.example.model.InvestmentPlan
import com.example.model.MonthlyContribution
import com.example.model.formatDateMillis
import com.example.model.formatYearMonthLabel
import com.example.ui.PortfolioDashboardData

@Composable
fun PortfolioScreen(
  data: PortfolioDashboardData,
  onAddInvestmentClick: () -> Unit,
  onEditInvestmentClick: (InvestmentPlan) -> Unit,
  onLogContributionClick: (InvestmentPlan) -> Unit,
  onDeleteContribution: (MonthlyContribution) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedSubTab by remember { mutableIntStateOf(0) }
  var selectedCategory by remember { mutableStateOf<InvestmentCategory?>(null) }
  var selectedMonth by remember { mutableStateOf<String?>(null) }
  var contributionToDelete by remember { mutableStateOf<MonthlyContribution?>(null) }

  val currency = data.currency
  val filteredPlans =
    remember(data.activePlans, selectedCategory) {
      if (selectedCategory == null) data.activePlans
      else data.activePlans.filter { it.categoryEnum() == selectedCategory }
    }

  val availableMonths =
    remember(data.contributions) {
      data.contributions.map { it.yearMonth }.distinct().sortedDescending()
    }

  val filteredContributions =
    remember(data.contributions, selectedMonth) {
      if (selectedMonth == null) data.contributions
      else data.contributions.filter { it.yearMonth == selectedMonth }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Sleek Pill Sub-Tab Bar
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(50),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            PillTabButton(
              label = "Plans (${data.activePlans.size})",
              selected = selectedSubTab == 0,
              onClick = { selectedSubTab = 0 },
              modifier = Modifier.weight(1f).testTag("plans_subtab"),
            )
            PillTabButton(
              label = "Monthly Log (${data.contributions.size})",
              selected = selectedSubTab == 1,
              onClick = { selectedSubTab = 1 },
              modifier = Modifier.weight(1f).testTag("history_subtab"),
            )
          }
        }
      }

      if (selectedSubTab == 0) {
        // Soft Category Filter Pills
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SoftFilterPill(
              label = "All",
              selected = selectedCategory == null,
              onClick = { selectedCategory = null },
            )
            InvestmentCategory.entries.forEach { cat ->
              SoftFilterPill(
                label = cat.displayName,
                selected = selectedCategory == cat,
                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
              )
            }
          }
        }

        if (filteredPlans.isEmpty()) {
          item {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = MaterialTheme.shapes.large,
              tonalElevation = 1.dp,
              shadowElevation = 2.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text =
                    if (selectedCategory == null) "No investment plans yet"
                    else "No plans in ${selectedCategory?.displayName}",
                  style = MaterialTheme.typography.titleMedium,
                )
                Button(
                  onClick = onAddInvestmentClick,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("New Plan")
                }
              }
            }
          }
        } else {
          items(filteredPlans, key = { it.id }) { plan ->
            val cat = plan.categoryEnum()
            val loggedTotal = data.contributionsByPlanId[plan.id] ?: 0.0
            val totalPlanValue = plan.initialPrincipal + loggedTotal

            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = MaterialTheme.shapes.large,
              tonalElevation = 1.dp,
              shadowElevation = 2.dp,
              modifier = Modifier.fillMaxWidth().testTag("plan_card_${plan.id}"),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(44.dp)
                          .clip(CircleShape)
                          .background(cat.accentColor.copy(alpha = 0.14f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = categoryIcon(cat),
                        contentDescription = null,
                        tint = cat.accentColor,
                        modifier = Modifier.size(22.dp),
                      )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                      Text(
                        text = plan.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text = cat.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = cat.accentColor,
                      )
                    }
                  }

                  IconButton(
                    onClick = { onEditInvestmentClick(plan) },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Edit,
                      contentDescription = "Edit ${plan.name}",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    PlanStat("Invested", currency.format(totalPlanValue))
                    PlanStat(
                      "Monthly",
                      if (plan.monthlyTarget > 0.0) currency.format(plan.monthlyTarget)
                      else "Flexible",
                    )
                    val rateText =
                      if (plan.dividendYieldRate > 0.0) {
                        "${plan.annualReturnRate}% + ${plan.dividendYieldRate}%"
                      } else {
                        "${plan.annualReturnRate}% p.a."
                      }
                    PlanStat("Return", rateText)
                  }
                }

                if (plan.notes.isNotBlank()) {
                  Text(
                    text = plan.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Compounds ${plan.compoundingEnum().displayName.lowercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Button(
                    onClick = { onLogContributionClick(plan) },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.height(42.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Log Month", style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }
          }
        }
      } else {
        if (availableMonths.isNotEmpty()) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              SoftFilterPill(
                label = "All Months",
                selected = selectedMonth == null,
                onClick = { selectedMonth = null },
              )
              availableMonths.forEach { ym ->
                SoftFilterPill(
                  label = formatYearMonthLabel(ym),
                  selected = selectedMonth == ym,
                  onClick = { selectedMonth = if (selectedMonth == ym) null else ym },
                )
              }
            }
          }
        }

        if (filteredContributions.isEmpty()) {
          item {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = MaterialTheme.shapes.large,
              tonalElevation = 1.dp,
              shadowElevation = 2.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "No monthly contributions logged yet",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Record each monthly deposit to track your wealth history.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          item {
            val filteredTotal = filteredContributions.sumOf { it.amount }
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    if (selectedMonth == null) "Total Logged Contributions"
                    else "${formatYearMonthLabel(selectedMonth!!)} Total",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = currency.format(filteredTotal),
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          items(filteredContributions, key = { it.id }) { item ->
            val cat = item.categoryEnum()
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = MaterialTheme.shapes.medium,
              tonalElevation = 1.dp,
              shadowElevation = 1.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier =
                      Modifier.size(40.dp)
                        .clip(CircleShape)
                        .background(cat.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = categoryIcon(cat),
                      contentDescription = null,
                      tint = cat.accentColor,
                      modifier = Modifier.size(19.dp),
                    )
                  }
                  Spacer(Modifier.width(12.dp))
                  Column {
                    Text(
                      text = item.investmentName,
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    val dateText =
                      if (item.contributionDateMillis > 0L) {
                        formatDateMillis(item.contributionDateMillis)
                      } else {
                        formatYearMonthLabel(item.yearMonth)
                      }
                    Text(
                      text =
                        buildString {
                          append(dateText)
                          append(" · ")
                          append(cat.shortLabel)
                          if (item.notes.isNotBlank()) {
                            append(" · ")
                            append(item.notes)
                          }
                        },
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = currency.format(item.amount),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  IconButton(
                    onClick = { contributionToDelete = item },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Delete contribution",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  contributionToDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { contributionToDelete = null },
      title = { Text("Delete Contribution?") },
      text = {
        Text(
          "Remove ${currency.format(target.amount)} for ${target.investmentName} (${formatYearMonthLabel(target.yearMonth)})?"
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteContribution(target)
            contributionToDelete = null
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { contributionToDelete = null }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun PillTabButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(50),
    shadowElevation = if (selected) 2.dp else 0.dp,
    modifier = modifier.height(42.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color =
          if (selected) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun SoftFilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color =
      if (selected) MaterialTheme.colorScheme.primary
      else MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(50),
    tonalElevation = if (selected) 0.dp else 1.dp,
    shadowElevation = if (selected) 2.dp else 1.dp,
    modifier = modifier.height(40.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 16.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PlanStat(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
