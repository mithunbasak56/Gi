package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InvestmentCategory
import com.example.model.InvestmentPlan
import com.example.model.formatYearMonthLabel
import com.example.ui.PortfolioDashboardData
import com.example.ui.components.CategoryDonutChart

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
  data: PortfolioDashboardData,
  onAddInvestmentClick: (InvestmentCategory?) -> Unit,
  onLogContributionClick: (InvestmentPlan?) -> Unit,
  onOpenProjectionsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val currency = data.currency
  val monthProgress =
    if (data.totalMonthlyTarget > 0.0) {
      (data.loggedThisMonth / data.totalMonthlyTarget).toFloat().coerceIn(0f, 1f)
    } else {
      0f
    }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Portfolio Summary Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
          modifier = Modifier.fillMaxWidth().animateContentSize(),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors = listOf(Color(0xFF0A3D2E), Color(0xFF0F5E47), Color(0xFF176B50))
                  )
                )
                .padding(20.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "TOTAL INVESTED",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFBDE6D5),
                )
                Surface(
                  color = Color(0x28FFFFFF),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = formatYearMonthLabel(data.currentMonth),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              Text(
                text = currency.format(data.totalInvestedToDate),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                modifier = Modifier.testTag("total_invested_text"),
              )

              // This Month's Contribution Progress
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "Logged this month",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD5EBE2),
                  )
                  Text(
                    text =
                      "${currency.format(data.loggedThisMonth)} / ${currency.format(data.totalMonthlyTarget)}",
                    style =
                      MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                  )
                }
                LinearProgressIndicator(
                  progress = { monthProgress },
                  color = Color(0xFFF3C669),
                  trackColor = Color(0x38FFFFFF),
                  strokeCap = StrokeCap.Round,
                  modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                )
              }

              // Projection Preview Strip
              Surface(
                color = Color(0x22FFFFFF),
                shape = RoundedCornerShape(14.dp),
                onClick = onOpenProjectionsClick,
                modifier = Modifier.fillMaxWidth().testTag("projection_preview_card"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(
                      text = "${data.projectionSummary.horizonYears}-Year Projected Corpus",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color(0xFFD5EBE2),
                    )
                    Text(
                      text = currency.formatCompact(data.projectionSummary.projectedCorpus),
                      style =
                        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                      color = Color(0xFFF7D58B),
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = "Simulate",
                      style = MaterialTheme.typography.labelLarge,
                      color = Color.White,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                      imageVector = Icons.Rounded.ArrowForward,
                      contentDescription = "Open projections",
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }

              // Primary Action Row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = { onAddInvestmentClick(null) },
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = Color.White,
                      contentColor = Color(0xFF0A3D2E),
                    ),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("add_investment_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Add Plan", style = MaterialTheme.typography.labelLarge)
                }

                if (data.activePlans.isNotEmpty()) {
                  Button(
                    onClick = { onLogContributionClick(null) },
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF3C669),
                        contentColor = Color(0xFF281A00),
                      ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_log_button"),
                  ) {
                    Text("Log Month", style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }
          }
        }
      }

      if (data.activePlans.isEmpty()) {
        // Illustrated Empty State with Quick Starters
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_wealth_hero_1797162791056),
                contentDescription = stringResource(R.string.cd_app_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(MaterialTheme.shapes.medium),
              )
              Text(
                text = "Start building your monthly wealth plan",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  "Add the assets you invest in each month—dividend stocks, PPF, mutual fund SIPs, liquid funds, or anything else—to track contributions and forecast long-term returns.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                InvestmentCategory.entries.forEach { cat ->
                  OutlinedButton(
                    onClick = { onAddInvestmentClick(cat) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                      tint = cat.accentColor,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(cat.displayName)
                  }
                }
              }
            }
          }
        }
      } else {
        // This Month's Contribution Checklist
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${formatYearMonthLabel(data.currentMonth)} Checklist",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            val completedCount =
              data.activePlans.count { it.id in data.contributedPlanIdsThisMonth }
            Text(
              text = "$completedCount of ${data.activePlans.size} done",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        items(data.activePlans, key = { it.id }) { plan ->
          val isLogged = plan.id in data.contributedPlanIdsThisMonth
          val cat = plan.categoryEnum()
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium,
            border =
              BorderStroke(
                1.dp,
                if (isLogged) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant,
              ),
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
                Icon(
                  imageVector =
                    if (isLogged) Icons.Rounded.CheckCircle
                    else Icons.Rounded.RadioButtonUnchecked,
                  contentDescription = if (isLogged) "Logged this month" else "Pending this month",
                  tint =
                    if (isLogged) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                  modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                  Text(
                    text = plan.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier =
                        Modifier.size(8.dp).clip(CircleShape).background(cat.accentColor)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = "${cat.shortLabel} • Target ${currency.format(plan.monthlyTarget)}/mo",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              if (isLogged) {
                TextButton(
                  onClick = { onLogContributionClick(plan) },
                  modifier = Modifier.height(48.dp),
                ) {
                  Text("Add More")
                }
              } else {
                FilledTonalButton(
                  onClick = { onLogContributionClick(plan) },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.height(48.dp),
                ) {
                  Text("Log")
                }
              }
            }
          }
        }

        // Category Allocation Card
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Text(
                text = "Asset Allocation",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              CategoryDonutChart(
                breakdowns = data.categoryBreakdowns,
                totalDisplay = currency.formatCompact(data.totalInvestedToDate),
                totalSubtitle = "Invested",
                currency = currency,
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(72.dp)) }
    }
  }
}
