package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.DividendStockColor
import com.example.ui.theme.InvestmentPlanColor
import com.example.ui.theme.LiquidFundColor
import com.example.ui.theme.OtherAssetColor
import com.example.ui.theme.PpfColor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class InvestmentCategory(
  val displayName: String,
  val shortLabel: String,
  val defaultReturnRate: Double,
  val defaultDividendYield: Double,
  val defaultCompounding: CompoundingFrequency,
  val accentColor: Color,
) {
  DIVIDEND_STOCK(
    displayName = "Dividend Stock",
    shortLabel = "Dividend",
    defaultReturnRate = 9.5,
    defaultDividendYield = 3.5,
    defaultCompounding = CompoundingFrequency.QUARTERLY,
    accentColor = DividendStockColor,
  ),
  PPF(
    displayName = "PPF",
    shortLabel = "PPF",
    defaultReturnRate = 7.1,
    defaultDividendYield = 0.0,
    defaultCompounding = CompoundingFrequency.ANNUALLY,
    accentColor = PpfColor,
  ),
  INVESTMENT_PLAN(
    displayName = "Investment Plan",
    shortLabel = "Plan / SIP",
    defaultReturnRate = 12.0,
    defaultDividendYield = 0.0,
    defaultCompounding = CompoundingFrequency.MONTHLY,
    accentColor = InvestmentPlanColor,
  ),
  LIQUID_FUND(
    displayName = "Liquid Fund",
    shortLabel = "Liquid",
    defaultReturnRate = 6.5,
    defaultDividendYield = 0.0,
    defaultCompounding = CompoundingFrequency.MONTHLY,
    accentColor = LiquidFundColor,
  ),
  OTHER(
    displayName = "Other",
    shortLabel = "Other",
    defaultReturnRate = 8.0,
    defaultDividendYield = 0.0,
    defaultCompounding = CompoundingFrequency.ANNUALLY,
    accentColor = OtherAssetColor,
  );

  companion object {
    fun fromRaw(raw: String): InvestmentCategory =
      entries.firstOrNull { it.name == raw } ?: OTHER
  }
}

enum class CompoundingFrequency(val displayName: String) {
  MONTHLY("Monthly"),
  QUARTERLY("Quarterly"),
  ANNUALLY("Annually");

  companion object {
    fun fromRaw(raw: String): CompoundingFrequency =
      entries.firstOrNull { it.name == raw } ?: MONTHLY
  }
}

enum class CurrencyConfig(val code: String, val symbol: String, val label: String) {
  INR("INR", "₹", "INR (₹)"),
  USD("USD", "$", "USD ($)"),
  EUR("EUR", "€", "EUR (€)"),
  GBP("GBP", "£", "GBP (£)");

  fun format(amount: Double): String {
    val locale = if (this == INR) Locale("en", "IN") else Locale.US
    val formatter = NumberFormat.getNumberInstance(locale) as DecimalFormat
    formatter.maximumFractionDigits = if (abs(amount) < 100 && amount % 1.0 != 0.0) 2 else 0
    formatter.minimumFractionDigits = 0
    val prefix = if (amount < 0) "-$symbol" else symbol
    return "$prefix${formatter.format(abs(amount))}"
  }

  fun formatCompact(amount: Double): String {
    val absVal = abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
      this == INR && absVal >= 10_000_000 ->
        String.format(Locale.US, "%s%s%.2f Cr", sign, symbol, absVal / 10_000_000.0)
      this == INR && absVal >= 100_000 ->
        String.format(Locale.US, "%s%s%.2f L", sign, symbol, absVal / 100_000.0)
      this != INR && absVal >= 1_000_000 ->
        String.format(Locale.US, "%s%s%.2fM", sign, symbol, absVal / 1_000_000.0)
      absVal >= 1_000 ->
        String.format(Locale.US, "%s%s%.1fK", sign, symbol, absVal / 1_000.0)
      else -> format(amount)
    }
  }

  companion object {
    fun fromCode(code: String): CurrencyConfig =
      entries.firstOrNull { it.code == code } ?: INR
  }
}

@Keep
@IgnoreExtraProperties
data class InvestmentPlan(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val category: String = InvestmentCategory.INVESTMENT_PLAN.name,
  val monthlyTarget: Double = 0.0,
  val initialPrincipal: Double = 0.0,
  val annualReturnRate: Double = 10.0,
  val dividendYieldRate: Double = 0.0,
  val compoundingFrequency: String = CompoundingFrequency.MONTHLY.name,
  val archived: Boolean = false,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun categoryEnum(): InvestmentCategory = InvestmentCategory.fromRaw(category)

  fun compoundingEnum(): CompoundingFrequency = CompoundingFrequency.fromRaw(compoundingFrequency)
}

@Keep
@IgnoreExtraProperties
data class MonthlyContribution(
  @DocumentId val id: String = "",
  val userId: String = "",
  val investmentId: String = "",
  val investmentName: String = "",
  val category: String = InvestmentCategory.INVESTMENT_PLAN.name,
  val amount: Double = 0.0,
  val yearMonth: String = currentYearMonth(),
  val contributionDateMillis: Long = System.currentTimeMillis(),
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun categoryEnum(): InvestmentCategory = InvestmentCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
  @DocumentId val id: String = "",
  val userId: String = "",
  val currencyCode: String = CurrencyConfig.INR.code,
  val defaultHorizonYears: Long = 10L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun currencyConfig(): CurrencyConfig = CurrencyConfig.fromCode(currencyCode)
}

fun currentYearMonth(): String {
  val cal = Calendar.getInstance()
  val year = cal.get(Calendar.YEAR)
  val month = cal.get(Calendar.MONTH) + 1
  return String.format(Locale.US, "%04d-%02d", year, month)
}

fun recentYearMonths(count: Int = 12): List<String> {
  val cal = Calendar.getInstance()
  return List(count) { index ->
    val clone = cal.clone() as Calendar
    clone.add(Calendar.MONTH, -index)
    val year = clone.get(Calendar.YEAR)
    val month = clone.get(Calendar.MONTH) + 1
    String.format(Locale.US, "%04d-%02d", year, month)
  }
}

private val MONTH_ABBR =
  arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

fun formatYearMonthLabel(yearMonth: String): String {
  val parts = yearMonth.split("-")
  if (parts.size != 2) return yearMonth
  val year = parts[0]
  val monthIdx = parts[1].toIntOrNull()?.minus(1) ?: return yearMonth
  val monthName = MONTH_ABBR.getOrElse(monthIdx) { parts[1] }
  return "$monthName $year"
}

fun todayUtcDateMillis(): Long {
  val local = Calendar.getInstance()
  val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
  utc.clear()
  utc.set(
    local.get(Calendar.YEAR),
    local.get(Calendar.MONTH),
    local.get(Calendar.DAY_OF_MONTH),
    0,
    0,
    0,
  )
  return utc.timeInMillis
}

fun formatDateMillis(millis: Long): String {
  if (millis <= 0L) return ""
  val formatter = SimpleDateFormat("dd MMM yyyy", Locale.US)
  formatter.timeZone = TimeZone.getTimeZone("UTC")
  return formatter.format(Date(millis))
}

fun yearMonthFromMillis(millis: Long): String {
  if (millis <= 0L) return currentYearMonth()
  val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
  utc.timeInMillis = millis
  val year = utc.get(Calendar.YEAR)
  val month = utc.get(Calendar.MONTH) + 1
  return String.format(Locale.US, "%04d-%02d", year, month)
}

fun defaultDateMillisForYearMonth(yearMonth: String): Long {
  if (yearMonth == currentYearMonth()) return todayUtcDateMillis()
  val parts = yearMonth.split("-")
  val year = parts.getOrNull(0)?.toIntOrNull()
  val month = parts.getOrNull(1)?.toIntOrNull()
  if (year == null || month == null || month !in 1..12) return todayUtcDateMillis()
  val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
  utc.clear()
  utc.set(year, month - 1, 1, 0, 0, 0)
  return utc.timeInMillis
}
