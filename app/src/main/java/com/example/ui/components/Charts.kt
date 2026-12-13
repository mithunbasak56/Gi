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
      animationSpec = tween(durationMillis = 700),
      label = "donut_sweep",
    )

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    Box(
      modifier = Modifier.size(138.dp),
      contentAlignment = Alignment.Center,
    ) {
      val trackColor = MaterialTheme.colorScheme.surfaceVariant
      Canvas(modifier = Modifier.size(138.dp)) {
        val strokeWidth = 17.dp.toPx()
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
          val gapAngle = if (breakdowns.size > 1) 4.5f else 0f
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
          text = totalSubtitle.uppercase(),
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
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (breakdowns.isEmpty()) {
        Text(
          text = "Add a plan to see your asset mix.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        breakdowns.forEach { item ->
          val pct = (item.shareFraction * 100f).roundToInt()
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    Modifier.size(8.dp).clip(CircleShape).background(item.category.accentColor)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = item.category.shortLabel,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
              }
              Text(
                text = "${currency.formatCompact(item.totalInvested)} · $pct%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(4.dp)
                  .clip(RoundedCornerShape(50))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
              Box(
                modifier =
                  Modifier.fillMaxWidth(item.shareFraction.coerceIn(0.04f, 1f))
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(item.category.accentColor)
              )
            }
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
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
  val surfaceColor = MaterialTheme.colorScheme.surface

  val maxValue =
    remember(points) {
      max(1.0, points.maxOf { max(it.projectedValue, it.totalContributed) } * 1.1)
    }

  Column(modifier = modifier.fillMaxWidth()) {
    // Sleek scrubbed milestone header pill
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = if (activePoint.year == 0) "STARTING POINT" else "YEAR ${activePoint.year} ESTIMATE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "Invested ${currency.formatCompact(activePoint.totalContributed)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = currency.formatCompact(activePoint.projectedValue),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "+${currency.formatCompact(activePoint.totalGains)} returns",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }

    Spacer(Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.height(190.dp).padding(end = 10.dp),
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
            .height(190.dp)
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
        val padTop = 10.dp.toPx()
        val padBottom = 10.dp.toPx()
        val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

        for (step in 0..2) {
          val y = padTop + usableH * (step / 2f)
          drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)),
          )
        }

        fun xFor(index: Int): Float =
          if (points.lastIndex == 0) 0f else w * (index.toFloat() / points.lastIndex.toFloat())

        fun yFor(value: Double): Float {
          val norm = (value / maxValue).toFloat().coerceIn(0f, 1f)
          return padTop + usableH * (1f - norm)
        }

        val valuePts = points.mapIndexed { idx, pt -> Offset(xFor(idx), yFor(pt.projectedValue)) }
        val contribPts = points.mapIndexed { idx, pt -> Offset(xFor(idx), yFor(pt.totalContributed)) }

        fun smoothPath(pts: List<Offset>): Path {
          val path = Path()
          if (pts.isEmpty()) return path
          path.moveTo(pts.first().x, pts.first().y)
          for (i in 1 until pts.size) {
            val prev = pts[i - 1]
            val curr = pts[i]
            val ctrlX = (prev.x + curr.x) / 2f
            path.cubicTo(ctrlX, prev.y, ctrlX, curr.y, curr.x, curr.y)
          }
          return path
        }

        val valuePath = smoothPath(valuePts)
        val contribPath = smoothPath(contribPts)

        val areaPath =
          Path().apply {
            addPath(valuePath)
            lineTo(valuePts.last().x, h - padBottom)
            lineTo(valuePts.first().x, h - padBottom)
            close()
          }

        drawPath(
          path = areaPath,
          brush =
            Brush.verticalGradient(
              colors =
                listOf(
                  primaryLineColor.copy(alpha = 0.30f),
                  primaryLineColor.copy(alpha = 0.05f),
                  Color.Transparent,
                ),
              startY = padTop,
              endY = h,
            ),
        )

        drawPath(
          path = contribPath,
          color = principalLineColor,
          style =
            Stroke(
              width = 2.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            ),
        )

        drawPath(
          path = valuePath,
          color = primaryLineColor,
          style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val activePos = valuePts[safeIndex]
        drawLine(
          color = primaryLineColor.copy(alpha = 0.35f),
          start = Offset(activePos.x, padTop),
          end = Offset(activePos.x, h - padBottom),
          strokeWidth = 1.5.dp.toPx(),
        )
        drawCircle(
          color = primaryLineColor.copy(alpha = 0.22f),
          radius = 11.dp.toPx(),
          center = activePos,
        )
        drawCircle(
          color = surfaceColor,
          radius = 6.dp.toPx(),
          center = activePos,
        )
        drawCircle(
          color = primaryLineColor,
          radius = 4.dp.toPx(),
          center = activePos,
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 46.dp),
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
      horizontalArrangement = Arrangement.spacedBy(18.dp),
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
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Spacer(Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
