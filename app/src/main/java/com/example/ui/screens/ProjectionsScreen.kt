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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CurrencyConfig
import com.example.ui.PortfolioDashboardData
import com.example.ui.ProjectionParameters
import com.example.ui.components.ProjectionGrowthChart
import java.util.Locale
import kotlin.math.roundToInt

private val HORIZON_PRESETS = listOf(3, 5, 10, 15, 20, 30)

@Composable
fun ProjectionsScreen(
  data: PortfolioDashboardData,
  onUpdateParams: ((ProjectionParameters) -> ProjectionParameters) -> Unit,
  onSelectHorizon: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val currency = data.currency
  val params = data.projectionParams
  val summary = data.projectionSummary

  val extraStep =
    when (currency) {
      CurrencyConfig.INR -> 1000f
      else -> 50f
    }
  val extraMax =
    when (currency) {
      CurrencyConfig.INR -> 25000f
      else -> 1500f
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Portfolio vs Plan Filter Pills
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SoftFilterPill(
            label = "Entire Portfolio",
            selected = params.selectedPlanId == null,
            onClick = { onUpdateParams { it.copy(selectedPlanId = null) } },
          )
          data.activePlans.forEach { plan ->
            SoftFilterPill(
              label = plan.name,
              selected = params.selectedPlanId == plan.id,
              onClick = { onUpdateParams { it.copy(selectedPlanId = plan.id) } },
            )
          }
        }
      }

      // Segmented Horizon Pill Track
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
            HORIZON_PRESETS.forEach { yrs ->
              val selected = params.horizonYears == yrs
              Surface(
                onClick = { onSelectHorizon(yrs) },
                color =
                  if (selected) MaterialTheme.colorScheme.surface
                  else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50),
                shadowElevation = if (selected) 2.dp else 0.dp,
                modifier = Modifier.weight(1f).height(38.dp).testTag("horizon_chip_${yrs}"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "${yrs}Y",
                    style = MaterialTheme.typography.labelLarge,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Growth Chart Card
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = MaterialTheme.shapes.large,
          tonalElevation = 1.dp,
          shadowElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Compound Growth Trajectory",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (data.activePlans.isEmpty()) {
              Text(
                text =
                  "Add at least one investment plan to visualize compound growth over time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              ProjectionGrowthChart(
                points = summary.yearlyPoints,
                currency = currency,
              )
            }
          }
        }
      }

      // 2x2 Key Metrics Summary
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MetricTile(
              title = "${summary.horizonYears}Y Projected Corpus",
              value = currency.formatCompact(summary.projectedCorpus),
              subtitle = currency.format(summary.projectedCorpus),
              icon = Icons.Rounded.AutoAwesome,
              accent = MaterialTheme.colorScheme.primary,
              highlight = true,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              title = "Estimated Gains",
              value = currency.formatCompact(summary.projectedGains),
              subtitle =
                String.format(Locale.US, "%.2fx total invested", summary.wealthMultiplier),
              icon = Icons.Rounded.TrendingUp,
              accent = MaterialTheme.colorScheme.secondary,
              highlight = false,
              modifier = Modifier.weight(1f),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MetricTile(
              title = "Total Contributions",
              value = currency.formatCompact(summary.totalContributedAtEnd),
              subtitle = "Now ${currency.formatCompact(summary.currentInvested)} + future",
              icon = Icons.Rounded.Savings,
              accent = MaterialTheme.colorScheme.tertiary,
              highlight = false,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              title =
                if (summary.annualDividendAtEnd > 0.0) "Est. Annual Dividends"
                else "Monthly Pace",
              value =
                if (summary.annualDividendAtEnd > 0.0)
                  currency.formatCompact(summary.annualDividendAtEnd)
                else currency.format(summary.monthlyPlanned),
              subtitle =
                if (summary.annualDividendAtEnd > 0.0)
                  "${currency.formatCompact(summary.annualDividendAtEnd / 12.0)}/mo passive"
                else "Base monthly target",
              icon = Icons.Rounded.Payments,
              accent = MaterialTheme.colorScheme.primary,
              highlight = false,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // What-If Simulator Controls
      item {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = MaterialTheme.shapes.large,
          tonalElevation = 1.dp,
          shadowElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "What-If Simulator",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Annual Monthly Step-Up",
                  style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                  text = "${params.stepUpPercent.roundToInt()}% / yr",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Slider(
                value = params.stepUpPercent.toFloat(),
                onValueChange = { v ->
                  onUpdateParams { it.copy(stepUpPercent = v.roundToInt().toDouble()) }
                },
                valueRange = 0f..20f,
                steps = 19,
                modifier = Modifier.testTag("step_up_slider"),
              )
            }

            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Extra Monthly Boost",
                  style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                  text = "+${currency.format(params.extraMonthlyAmount)} / mo",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Slider(
                value = params.extraMonthlyAmount.toFloat().coerceIn(0f, extraMax),
                onValueChange = { v ->
                  val snapped = ((v / extraStep).roundToInt() * extraStep).toDouble()
                  onUpdateParams { it.copy(extraMonthlyAmount = snapped) }
                },
                valueRange = 0f..extraMax,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Reinvest Dividends",
                  style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                  text = "Compound dividend payouts back into holdings",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = params.reinvestDividends,
                onCheckedChange = { checked ->
                  onUpdateParams { it.copy(reinvestDividends = checked) }
                },
                modifier = Modifier.testTag("reinvest_dividends_switch"),
              )
            }
          }
        }
      }

      if (summary.yearlyPoints.size > 1) {
        item {
          Text(
            text = "Year-by-Year Milestones",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp),
          )
        }

        items(summary.yearlyPoints.drop(1), key = { it.year }) { pt ->
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 1.dp,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "Year ${pt.year}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                  text = "Invested ${currency.formatCompact(pt.totalContributed)}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = currency.formatCompact(pt.projectedValue),
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "+${currency.formatCompact(pt.totalGains)} gains",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetricTile(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  highlight: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    color =
      if (highlight) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.medium,
    tonalElevation = if (highlight) 0.dp else 1.dp,
    shadowElevation = 2.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(CircleShape)
            .background(
              if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
              else accent.copy(alpha = 0.14f)
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(17.dp),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color =
            if (highlight) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color =
            if (highlight) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color =
            if (highlight) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
