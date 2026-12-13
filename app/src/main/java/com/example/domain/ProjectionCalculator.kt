package com.example.domain

import com.example.model.CompoundingFrequency
import com.example.model.InvestmentPlan
import com.example.model.MonthlyContribution
import kotlin.math.pow

data class YearlyProjectionPoint(
  val year: Int,
  val totalContributed: Double,
  val projectedValue: Double,
  val totalGains: Double,
  val annualDividendIncome: Double,
)

data class PortfolioProjectionSummary(
  val horizonYears: Int,
  val currentInvested: Double,
  val monthlyPlanned: Double,
  val totalFutureContributions: Double,
  val totalContributedAtEnd: Double,
  val projectedCorpus: Double,
  val projectedGains: Double,
  val annualDividendAtEnd: Double,
  val wealthMultiplier: Double,
  val yearlyPoints: List<YearlyProjectionPoint>,
)

object ProjectionCalculator {

  fun calculateProjections(
    plans: List<InvestmentPlan>,
    contributions: List<MonthlyContribution>,
    horizonYears: Int,
    stepUpPercent: Double = 0.0,
    extraMonthlyAmount: Double = 0.0,
    reinvestDividends: Boolean = true,
    selectedPlanId: String? = null,
  ): PortfolioProjectionSummary {
    val activePlans =
      plans.filter { !it.archived && (selectedPlanId == null || it.id == selectedPlanId) }

    val clampedHorizon = horizonYears.coerceIn(1, 40)
    val contributionsByPlan = contributions.groupBy { it.investmentId }

    if (activePlans.isEmpty()) {
      return PortfolioProjectionSummary(
        horizonYears = clampedHorizon,
        currentInvested = 0.0,
        monthlyPlanned = 0.0,
        totalFutureContributions = 0.0,
        totalContributedAtEnd = 0.0,
        projectedCorpus = 0.0,
        projectedGains = 0.0,
        annualDividendAtEnd = 0.0,
        wealthMultiplier = 1.0,
        yearlyPoints =
          (0..clampedHorizon).map { yr ->
            YearlyProjectionPoint(yr, 0.0, 0.0, 0.0, 0.0)
          },
      )
    }

    val totalTargetBase = activePlans.sumOf { it.monthlyTarget.coerceAtLeast(0.0) }

    // Track per-plan simulation state so each asset compounds at its own rate & frequency
    class PlanSimState(
      val plan: InvestmentPlan,
      var balance: Double,
      var contributed: Double,
      val baseMonthly: Double,
      val effectiveMonthlyRate: Double,
      val dividendRate: Double,
    )

    val states =
      activePlans.map { plan ->
        val loggedForPlan =
          contributionsByPlan[plan.id]?.sumOf { it.amount.coerceAtLeast(0.0) } ?: 0.0
        val currentPrincipal = plan.initialPrincipal.coerceAtLeast(0.0) + loggedForPlan
        val capitalRate = (plan.annualReturnRate.coerceIn(0.0, 100.0)) / 100.0
        val divRate = (plan.dividendYieldRate.coerceIn(0.0, 50.0)) / 100.0
        val effectiveAnnualRate =
          if (reinvestDividends) capitalRate + divRate else capitalRate

        val monthlyRate = effectiveMonthlyRate(effectiveAnnualRate, plan.compoundingEnum())
        val extraShare =
          if (extraMonthlyAmount <= 0.0) 0.0
          else if (totalTargetBase > 0.0) extraMonthlyAmount * (plan.monthlyTarget / totalTargetBase)
          else extraMonthlyAmount / activePlans.size

        PlanSimState(
          plan = plan,
          balance = currentPrincipal,
          contributed = currentPrincipal,
          baseMonthly = (plan.monthlyTarget.coerceAtLeast(0.0) + extraShare),
          effectiveMonthlyRate = monthlyRate,
          dividendRate = divRate,
        )
      }

    val initialCurrentInvested = states.sumOf { it.contributed }
    val initialMonthlyPlanned = states.sumOf { it.baseMonthly }
    val yearlyPoints = mutableListOf<YearlyProjectionPoint>()
    yearlyPoints.add(
      YearlyProjectionPoint(
        year = 0,
        totalContributed = initialCurrentInvested,
        projectedValue = initialCurrentInvested,
        totalGains = 0.0,
        annualDividendIncome = states.sumOf { it.balance * it.dividendRate },
      )
    )

    val stepUpFactor = 1.0 + (stepUpPercent.coerceIn(0.0, 50.0) / 100.0)

    for (year in 1..clampedHorizon) {
      val yearMultiplier = stepUpFactor.pow(year - 1)
      for (month in 1..12) {
        for (state in states) {
          val monthlyInstallment = state.baseMonthly * yearMultiplier
          state.balance = (state.balance + monthlyInstallment) * (1.0 + state.effectiveMonthlyRate)
          state.contributed += monthlyInstallment
        }
      }
      val sumContributed = states.sumOf { it.contributed }
      val sumBalance = states.sumOf { it.balance }
      val sumDividend = states.sumOf { it.balance * it.dividendRate }
      yearlyPoints.add(
        YearlyProjectionPoint(
          year = year,
          totalContributed = sumContributed,
          projectedValue = sumBalance,
          totalGains = (sumBalance - sumContributed).coerceAtLeast(0.0),
          annualDividendIncome = sumDividend,
        )
      )
    }

    val finalPoint = yearlyPoints.last()
    val futureContributions = (finalPoint.totalContributed - initialCurrentInvested).coerceAtLeast(0.0)
    val multiplier =
      if (finalPoint.totalContributed > 0.0) finalPoint.projectedValue / finalPoint.totalContributed
      else 1.0

    return PortfolioProjectionSummary(
      horizonYears = clampedHorizon,
      currentInvested = initialCurrentInvested,
      monthlyPlanned = initialMonthlyPlanned,
      totalFutureContributions = futureContributions,
      totalContributedAtEnd = finalPoint.totalContributed,
      projectedCorpus = finalPoint.projectedValue,
      projectedGains = finalPoint.totalGains,
      annualDividendAtEnd = finalPoint.annualDividendIncome,
      wealthMultiplier = multiplier,
      yearlyPoints = yearlyPoints,
    )
  }

  private fun effectiveMonthlyRate(
    annualRate: Double,
    compounding: CompoundingFrequency,
  ): Double {
    if (annualRate <= 0.0) return 0.0
    return when (compounding) {
      CompoundingFrequency.MONTHLY -> annualRate / 12.0
      CompoundingFrequency.QUARTERLY -> (1.0 + annualRate / 4.0).pow(1.0 / 3.0) - 1.0
      CompoundingFrequency.ANNUALLY -> (1.0 + annualRate).pow(1.0 / 12.0) - 1.0
    }
  }
}
