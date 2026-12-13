package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.YearlyProjectionPoint
import com.example.model.CurrencyConfig
import com.example.ui.CategoryBreakdown
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CategoryDonutChart(
  breakdowns: List<CategoryBreakdown>,
  totalDisplay: String,
  totalSubtitle: String,
  currency: CurrencyConfig,
  modifier: Modifier = Modifier,
) {
  val animatedProgress by
    animateFloatAsState(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 600),
      label = "donut_sweep",
    )

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    Box(
      modifier = Modifier.size(144.dp),
      contentAlignment = Alignment.Center,
    ) {
      val trackColor = MaterialTheme.colorScheme.surfaceVariant
      Canvas(modifier = Modifier.size(144.dp)) {
        val strokeWidth = 20.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        val arcSize = Size(diameter, diameter)

        if (breakdowns.isEmpty() || breakdowns.all { it.shareFraction <= 0f }) {
          drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
          )
        } else {
          var startAngle = -90f
          val gapAngle = if (breakdowns.size > 1) 3.5f else 0f
          breakdowns.forEach { item ->
            val rawSweep = item.shareFraction * 360f * animatedProgress
            val sweep = (rawSweep - gapAngle).coerceAtLeast(2f)
            drawArc(
              color = item.category.accentColor,
              startAngle = startAngle,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            startAngle += rawSweep
          }
        }
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = totalSubtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = totalDisplay,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (breakdowns.isEmpty()) {
        Text(
          text = "Add your first investment to see allocation across asset classes.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        breakdowns.forEach { item ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier =
                  Modifier.size(10.dp)
                    .clip(CircleShape)
                    .background(item.category.accentColor)
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = item.category.shortLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
              )
            }
            val pct = (item.shareFraction * 100f).roundToInt()
            Text(
              text = "${currency.formatCompact(item.totalInvested)} ($pct%)",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ProjectionGrowthChart(
  points: List<YearlyProjectionPoint>,
  currency: CurrencyConfig,
  modifier: Modifier = Modifier,
) {
  if (points.size < 2) return

  var selectedIndex by remember(points.size) { mutableIntStateOf(points.lastIndex) }
  val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
  val activePoint = points[safeIndex]

  val primaryLineColor = MaterialTheme.colorScheme.primary
  val principalLineColor = MaterialTheme.colorScheme.secondary
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

  val maxValue =
    remember(points) {
      max(1.0, points.maxOf { max(it.projectedValue, it.totalContributed) } * 1.08)
    }

  Column(modifier = modifier.fillMaxWidth()) {
    // Interactive scrubbed milestone pill
    Surface(
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = if (activePoint.year == 0) "Today" else "Year ${activePoint.year}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "Invested: ${currency.formatCompact(activePoint.totalContributed)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = currency.formatCompact(activePoint.projectedValue),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "+${currency.formatCompact(activePoint.totalGains)} returns",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Y-axis compact labels
      Column(
        modifier = Modifier.height(180.dp).padding(end = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = currency.formatCompact(maxValue),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = currency.formatCompact(maxValue * 0.5),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = currency.formatCompact(0.0),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Canvas(
        modifier =
          Modifier.weight(1f)
            .height(180.dp)
            .pointerInput(points.size) {
              detectTapGestures { offset ->
                val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                selectedIndex = (ratio * points.lastIndex).roundToInt().coerceIn(0, points.lastIndex)
              }
            }
            .pointerInput(points.size) {
              detectHorizontalDragGestures { change, _ ->
                change.consume()
                val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                selectedIndex = (ratio * points.lastIndex).roundToInt().coerceIn(0, points.lastIndex)
              }
            }
      ) {
        val w = size.width
        val h = size.height
        val padTop = 8.dp.toPx()
        val padBottom = 8.dp.toPx()
        val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

        // Horizontal gridlines
        for (step in 0..2) {
          val y = padTop + usableH * (step / 2f)
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
          )
        }

        fun xFor(index: Int): Float =
          if (points.lastIndex == 0) 0f else w * (index.toFloat() / points.lastIndex.toFloat())

        fun yFor(value: Double): Float {
          val norm = (value / maxValue).toFloat().coerceIn(0f, 1f)
          return padTop + usableH * (1f - norm)
        }

        val valuePath = Path()
        val areaPath = Path()
        val contribPath = Path()

        points.forEachIndexed { idx, pt ->
          val x = xFor(idx)
          val yVal = yFor(pt.projectedValue)
          val yContrib = yFor(pt.totalContributed)
          if (idx == 0) {
            valuePath.moveTo(x, yVal)
            areaPath.moveTo(x, h - padBottom)
            areaPath.lineTo(x, yVal)
            contribPath.moveTo(x, yContrib)
          } else {
            valuePath.lineTo(x, yVal)
            areaPath.lineTo(x, yVal)
            contribPath.lineTo(x, yContrib)
          }
          if (idx == points.lastIndex) {
            areaPath.lineTo(x, h - padBottom)
            areaPath.close()
          }
        }

        // Translucent gradient under projected curve
        drawPath(
          path = areaPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(primaryLineColor.copy(alpha = 0.28f), Color.Transparent),
              startY = padTop,
              endY = h,
            ),
        )

        // Contributed principal dashed curve
        drawPath(
          path = contribPath,
          color = principalLineColor,
          style =
            Stroke(
              width = 2.2.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
            ),
        )

        // Projected value solid curve
        drawPath(
          path = valuePath,
          color = primaryLineColor,
          style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Active marker
        val activeX = xFor(safeIndex)
        val activeY = yFor(activePoint.projectedValue)
        drawLine(
          color = primaryLineColor.copy(alpha = 0.45f),
          start = Offset(activeX, padTop),
          end = Offset(activeX, h - padBottom),
          strokeWidth = 1.5.dp.toPx(),
        )
        drawCircle(
          color = primaryLineColor.copy(alpha = 0.22f),
          radius = 10.dp.toPx(),
          center = Offset(activeX, activeY),
        )
        drawCircle(
          color = primaryLineColor,
          radius = 5.dp.toPx(),
          center = Offset(activeX, activeY),
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 42.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      val midYear = points[points.size / 2].year
      Text(
        text = "Now",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Yr $midYear",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Yr ${points.last().year}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(Modifier.height(10.dp))

    Row(
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ChartLegendItem(color = primaryLineColor, label = "Projected Corpus")
      ChartLegendItem(color = principalLineColor, label = "Total Invested")
    }
  }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
    Spacer(Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
