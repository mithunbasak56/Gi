package com.example.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InvestmentCategory
import com.example.model.InvestmentPlan
import com.example.model.formatYearMonthLabel
import com.example.ui.PortfolioDashboardData
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.rememberAsyncDrawableBitmap
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.WarmGoldAccent
import java.util.Locale

fun categoryIcon(category: InvestmentCategory): ImageVector =
  when (category) {
    InvestmentCategory.DIVIDEND_STOCK -> Icons.Rounded.ShowChart
    InvestmentCategory.PPF -> Icons.Rounded.AccountBalance
    InvestmentCategory.INVESTMENT_PLAN -> Icons.Rounded.AutoGraph
    InvestmentCategory.LIQUID_FUND -> Icons.Rounded.Savings
    InvestmentCategory.OTHER -> Icons.Rounded.Category
  }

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
    } else if (data.loggedThisMonth > 0.0) {
      1f
    } else {
      0f
    }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Modern Hero Wealth Card with ambient glow
      item {
        Surface(
          shape = MaterialTheme.shapes.extraLarge,
          shadowElevation = 6.dp,
          modifier = Modifier.fillMaxWidth().animateContentSize(),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors = listOf(Color(0xFF071E17), Color(0xFF0C3629), Color(0xFF104938))
                  )
                )
                .drawBehind {
                  drawCircle(
                    brush =
                      Brush.radialGradient(
                        colors = listOf(Color(0x382EE59D), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.12f),
                        radius = size.width * 0.52f,
                      ),
                    center = Offset(size.width * 0.92f, size.height * 0.12f),
                    radius = size.width * 0.52f,
                  )
                  drawCircle(
                    brush =
                      Brush.radialGradient(
                        colors = listOf(Color(0x22F5C563), Color.Transparent),
                        center = Offset(size.width * 0.10f, size.height * 0.95f),
                        radius = size.width * 0.40f,
                      ),
                    center = Offset(size.width * 0.10f, size.height * 0.95f),
                    radius = size.width * 0.40f,
                  )
                }
                .padding(22.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "NET INVESTED CAPITAL",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF9ED5C2),
                )
                Surface(
                  color = Color(0x22FFFFFF),
                  shape = RoundedCornerShape(50),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CalendarMonth,
                      contentDescription = null,
                      tint = ElectricMint,
                      modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                      text = formatYearMonthLabel(data.currentMonth),
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White,
                    )
                  }
                }
              }

              Text(
                text = currency.format(data.totalInvestedToDate),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                modifier = Modifier.testTag("total_invested_text"),
              )

              // Monthly Contribution Goal Bar
              Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "This month's contributions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFBFE3D6),
                  )
                  Text(
                    text =
                      if (data.totalMonthlyTarget > 0.0) {
                        "${currency.format(data.loggedThisMonth)} / ${currency.format(data.totalMonthlyTarget)}"
                      } else {
                        "${currency.format(data.loggedThisMonth)} logged"
                      },
                    style =
                      MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                  )
                }
                LinearProgressIndicator(
                  progress = { monthProgress },
                  color = ElectricMint,
                  trackColor = Color(0x2EFFFFFF),
                  strokeCap = StrokeCap.Round,
                  modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                )
              }

              // Projection Preview Strip
              Surface(
                color = Color(0x1BFFFFFF),
                shape = RoundedCornerShape(18.dp),
                onClick = onOpenProjectionsClick,
                modifier = Modifier.fillMaxWidth().testTag("projection_preview_card"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier =
                        Modifier.size(36.dp).clip(CircleShape).background(Color(0x28F5C563)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = WarmGoldAccent,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                      Text(
                        text = "${data.projectionSummary.horizonYears}-Year Forecast",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFC2E3D7),
                      )
                      Text(
                        text = currency.formatCompact(data.projectionSummary.projectedCorpus),
                        style =
                          MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = WarmGoldAccent,
                      )
                    }
                  }
                  Surface(
                    color = Color(0x22FFFFFF),
                    shape = RoundedCornerShape(50),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text =
                          String.format(
                            Locale.US,
                            "%.1fx",
                            data.projectionSummary.wealthMultiplier,
                          ),
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricMint,
                      )
                      Spacer(Modifier.width(4.dp))
                      Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open projections",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                      )
                    }
                  }
                }
              }

              // Pill Action Buttons
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = { onAddInvestmentClick(null) },
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = Color.White,
                      contentColor = Color(0xFF071E17),
                    ),
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("add_investment_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("New Plan", style = MaterialTheme.typography.labelLarge)
                }

                if (data.activePlans.isNotEmpty()) {
                  Button(
                    onClick = { onLogContributionClick(null) },
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = ElectricMint,
                        contentColor = Color(0xFF04251A),
                      ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_log_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Payments,
                      contentDescription = null,
                      modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Log Month", style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }
          }
        }
      }

      if (data.activePlans.isEmpty()) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              val heroBitmap by rememberAsyncDrawableBitmap(R.drawable.img_wealth_hero_1797162791056)
              if (heroBitmap != null) {
                Image(
                  bitmap = heroBitmap!!,
                  contentDescription = stringResource(R.string.cd_app_hero),
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.fillMaxWidth().height(130.dp).clip(MaterialTheme.shapes.medium),
                )
              } else {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(130.dp)
                      .clip(MaterialTheme.shapes.medium)
                      .background(Color(0xFF0C3629))
                )
              }
              Text(
                text = "Build your monthly wealth engine",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  "Pick an asset class below to set your monthly target, opening balance, and expected return rate.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                InvestmentCategory.entries.forEach { cat ->
                  Surface(
                    onClick = { onAddInvestmentClick(cat) },
                    color = cat.accentColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(48.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 14.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = categoryIcon(cat),
                        contentDescription = null,
                        tint = cat.accentColor,
                        modifier = Modifier.size(17.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text(
                        text = cat.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = cat.accentColor,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      } else {
        // Quick Insights 2-column strip
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            InsightMiniCard(
              label = "Monthly Goal",
              value =
                if (data.totalMonthlyTarget > 0.0) currency.format(data.totalMonthlyTarget)
                else "Flexible",
              subtitle = "${data.activePlans.size} active plans",
              icon = Icons.Rounded.Payments,
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            InsightMiniCard(
              label = "Projected Gains",
              value = "+${currency.formatCompact(data.projectionSummary.projectedGains)}",
              subtitle = "In ${data.projectionSummary.horizonYears} years",
              icon = Icons.Rounded.TrendingUp,
              accent = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Monthly Checklist Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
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
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = "$completedCount / ${data.activePlans.size} done",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        items(data.activePlans, key = { it.id }) { plan ->
          val isLogged = plan.id in data.contributedPlanIdsThisMonth
          val cat = plan.categoryEnum()
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier =
                    Modifier.size(42.dp)
                      .clip(CircleShape)
                      .background(cat.accentColor.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = categoryIcon(cat),
                    contentDescription = null,
                    tint = cat.accentColor,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = plan.name,
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                      imageVector =
                        if (isLogged) Icons.Rounded.CheckCircle
                        else Icons.Rounded.RadioButtonUnchecked,
                      contentDescription =
                        if (isLogged) "Logged this month" else "Pending this month",
                      tint =
                        if (isLogged) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  Text(
                    text =
                      if (plan.monthlyTarget > 0.0) {
                        "${cat.shortLabel} · ${currency.format(plan.monthlyTarget)}/mo"
                      } else {
                        "${cat.shortLabel} · Flexible monthly"
                      },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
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
                Button(
                  onClick = { onLogContributionClick(plan) },
                  shape = RoundedCornerShape(50),
                  contentPadding = PaddingValues(horizontal = 18.dp),
                  modifier = Modifier.height(42.dp),
                ) {
                  Text("Log", style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }
        }

        // Asset Allocation Card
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
    }
  }
}

@Composable
private fun InsightMiniCard(
  label: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.medium,
    tonalElevation = 1.dp,
    shadowElevation = 2.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(34.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(18.dp),
        )
      }
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
