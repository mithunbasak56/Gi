package com.example

import com.example.domain.ProjectionCalculator
import com.example.model.CompoundingFrequency
import com.example.model.InvestmentCategory
import com.example.model.InvestmentPlan
import com.example.model.MonthlyContribution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectionCalculatorTest {

  @Test
  fun emptyPortfolioReturnsZeroProjectionWithCorrectYears() {
    val summary =
      ProjectionCalculator.calculateProjections(
        plans = emptyList(),
        contributions = emptyList(),
        horizonYears = 10,
      )
    assertEquals(10, summary.horizonYears)
    assertEquals(11, summary.yearlyPoints.size)
    assertEquals(0.0, summary.projectedCorpus, 0.001)
  }

  @Test
  fun ppfAndDividendPlansCompoundAndTrackContributionsAccurately() {
    val ppfPlan =
      InvestmentPlan(
        id = "ppf_1",
        name = "PPF Account",
        category = InvestmentCategory.PPF.name,
        monthlyTarget = 10000.0,
        initialPrincipal = 100000.0,
        annualReturnRate = 7.1,
        dividendYieldRate = 0.0,
        compoundingFrequency = CompoundingFrequency.ANNUALLY.name,
      )
    val divPlan =
      InvestmentPlan(
        id = "div_1",
        name = "Dividend Basket",
        category = InvestmentCategory.DIVIDEND_STOCK.name,
        monthlyTarget = 5000.0,
        initialPrincipal = 50000.0,
        annualReturnRate = 9.0,
        dividendYieldRate = 3.5,
        compoundingFrequency = CompoundingFrequency.QUARTERLY.name,
      )
    val contributions =
      listOf(
        MonthlyContribution(
          id = "c1",
          investmentId = "ppf_1",
          amount = 10000.0,
          yearMonth = "2026-12",
        )
      )

    val reinvested =
      ProjectionCalculator.calculateProjections(
        plans = listOf(ppfPlan, divPlan),
        contributions = contributions,
        horizonYears = 10,
        reinvestDividends = true,
      )
    val notReinvested =
      ProjectionCalculator.calculateProjections(
        plans = listOf(ppfPlan, divPlan),
        contributions = contributions,
        horizonYears = 10,
        reinvestDividends = false,
      )

    // Current invested = 100k + 50k + 10k = 160k
    assertEquals(160_000.0, reinvested.currentInvested, 0.01)
    // Future = 15k * 120 months = 1,800,000; Total contributed = 1,960,000
    assertEquals(1_960_000.0, reinvested.totalContributedAtEnd, 0.01)
    assertTrue(reinvested.projectedCorpus > reinvested.totalContributedAtEnd)
    assertTrue(reinvested.projectedCorpus > notReinvested.projectedCorpus)
    assertTrue(reinvested.annualDividendAtEnd > 0.0)
  }

  @Test
  fun stepUpIncreasesTotalContributionsAndCorpus() {
    val sip =
      InvestmentPlan(
        id = "sip_1",
        name = "Nifty 50 SIP",
        category = InvestmentCategory.INVESTMENT_PLAN.name,
        monthlyTarget = 10000.0,
        initialPrincipal = 0.0,
        annualReturnRate = 12.0,
        dividendYieldRate = 0.0,
        compoundingFrequency = CompoundingFrequency.MONTHLY.name,
      )
    val flat =
      ProjectionCalculator.calculateProjections(
        plans = listOf(sip),
        contributions = emptyList(),
        horizonYears = 10,
        stepUpPercent = 0.0,
      )
    val stepUp =
      ProjectionCalculator.calculateProjections(
        plans = listOf(sip),
        contributions = emptyList(),
        horizonYears = 10,
        stepUpPercent = 10.0,
      )

    assertTrue(stepUp.totalContributedAtEnd > flat.totalContributedAtEnd)
    assertTrue(stepUp.projectedCorpus > flat.projectedCorpus)
  }
}
