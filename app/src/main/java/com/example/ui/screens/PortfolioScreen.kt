package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
  var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Plans, 1 = Monthly Log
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
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
            SegmentedButton(
              selected = selectedSubTab == 0,
              onClick = { selectedSubTab = 0 },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              modifier = Modifier.testTag("plans_subtab"),
            ) {
              Text("Plans (${data.activePlans.size})")
            }
            SegmentedButton(
              selected = selectedSubTab == 1,
              onClick = { selectedSubTab = 1 },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              modifier = Modifier.testTag("history_subtab"),
            ) {
              Text("Monthly Log (${data.contributions.size})")
            }
          }
        }
      }

      if (selectedSubTab == 0) {
        // Category Filter Row
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedCategory == null,
              onClick = { selectedCategory = null },
              label = { Text("All") },
            )
            InvestmentCategory.entries.forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                label = { Text(cat.displayName) },
              )
            }
          }
        }

        if (filteredPlans.isEmpty()) {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = MaterialTheme.shapes.large,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text =
                    if (selectedCategory == null) "No investment plans yet"
                    else "No plans in ${selectedCategory?.displayName}",
                  style = MaterialTheme.typography.titleMedium,
                )
                OutlinedButton(
                  onClick = onAddInvestmentClick,
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Add Investment Plan")
                }
              }
            }
          }
        } else {
          items(filteredPlans, key = { it.id }) { plan ->
            val cat = plan.categoryEnum()
            val loggedTotal = data.contributionsByPlanId[plan.id] ?: 0.0
            val totalPlanValue = plan.initialPrincipal + loggedTotal

            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = MaterialTheme.shapes.large,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth().testTag("plan_card_${plan.id}"),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Surface(
                      color = cat.accentColor.copy(alpha = 0.14f),
                      shape = RoundedCornerShape(50),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Box(
                          modifier =
                            Modifier.size(8.dp).clip(CircleShape).background(cat.accentColor)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                          text = cat.displayName,
                          style = MaterialTheme.typography.labelMedium,
                          color = cat.accentColor,
                        )
                      }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                      text = plan.name,
                      style = MaterialTheme.typography.titleLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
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

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  PlanStat("Invested", currency.format(totalPlanValue))
                  PlanStat("Monthly", currency.format(plan.monthlyTarget))
                  val rateText =
                    if (plan.dividendYieldRate > 0.0) {
                      "${plan.annualReturnRate}% + ${plan.dividendYieldRate}% div"
                    } else {
                      "${plan.annualReturnRate}% p.a."
                    }
                  PlanStat("Est. Return", rateText)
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
                  FilledTonalButton(
                    onClick = { onLogContributionClick(plan) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Log Month")
                  }
                }
              }
            }
          }
        }
      } else {
        // Monthly Log History Sub-Tab
        if (availableMonths.isNotEmpty()) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = selectedMonth == null,
                onClick = { selectedMonth = null },
                label = { Text("All Months") },
              )
              availableMonths.forEach { ym ->
                FilterChip(
                  selected = selectedMonth == ym,
                  onClick = { selectedMonth = if (selectedMonth == ym) null else ym },
                  label = { Text(formatYearMonthLabel(ym)) },
                )
              }
            }
          }
        }

        if (filteredContributions.isEmpty()) {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = MaterialTheme.shapes.large,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                  text = "Use the Log Month button to record each monthly investment.",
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
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    if (selectedMonth == null) "Total Logged Contributions"
                    else "Total for ${formatYearMonthLabel(selectedMonth!!)}",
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
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = MaterialTheme.shapes.medium,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                      Modifier.size(10.dp).clip(CircleShape).background(cat.accentColor)
                  )
                  Spacer(Modifier.width(12.dp))
                  Column {
                    Text(
                      text = item.investmentName,
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text =
                        buildString {
                          append(formatYearMonthLabel(item.yearMonth))
                          append(" • ")
                          append(cat.shortLabel)
                          if (item.notes.isNotBlank()) {
                            append(" • ")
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

      item { Spacer(Modifier.height(72.dp)) }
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
