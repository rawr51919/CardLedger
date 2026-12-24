package com.example

import com.example.data.finance.InterestCalculator
import com.example.data.model.BankAccount
import com.example.data.model.CardType
import com.example.data.model.CompoundingFrequency
import com.example.data.model.InterestDirection
import com.example.data.model.InterestEvent
import com.example.data.model.PaymentCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InterestCalculatorTest {

  @Test
  fun monthlyInterestEarned_matchesApyCompounding() {
    val monthly = InterestCalculator.monthlyInterestEarned(balance = 12000.0, apyPercent = 4.5)
    assertTrue(monthly > 43.0 && monthly < 45.0)
  }

  @Test
  fun monthlyInterestCost_matchesAprFormula() {
    val cost = InterestCalculator.monthlyInterestCost(balance = 2400.0, aprPercent = 24.0)
    assertEquals(48.0, cost, 0.01)
  }

  @Test
  fun projectedInterestForMonths_dailyBeatsAnnually() {
    val daily = InterestCalculator.projectedInterestForMonths(
      principal = 10000.0,
      annualRatePercent = 5.0,
      frequency = CompoundingFrequency.DAILY,
      months = 12,
    )
    val annually = InterestCalculator.projectedInterestForMonths(
      principal = 10000.0,
      annualRatePercent = 5.0,
      frequency = CompoundingFrequency.ANNUALLY,
      months = 12,
    )
    assertTrue(daily > annually)
    assertEquals(500.0, annually, 0.01)
  }

  @Test
  fun computeSummary_separatesToYouAndFromYou() {
    val accounts = listOf(
      BankAccount(
        id = "a1",
        name = "HYSA",
        balance = 10000.0,
        apyRate = 5.0,
        interestDirection = InterestDirection.EARNING.name,
      )
    )
    val cards = listOf(
      PaymentCard(
        id = "c1",
        nickname = "Rewards",
        cardType = CardType.CREDIT.name,
        balance = 1000.0,
        creditLimit = 5000.0,
        aprRate = 24.0,
        interestDirection = InterestDirection.PAYING.name,
      )
    )
    val events = listOf(
      InterestEvent(id = "e1", amount = 40.0, direction = InterestDirection.EARNING.name),
      InterestEvent(id = "e2", amount = 20.0, direction = InterestDirection.PAYING.name),
    )

    val summary = InterestCalculator.computeSummary(accounts, cards, events)
    assertEquals(9000.0, summary.netBalance, 0.01)
    assertEquals(0.20f, summary.overallUtilization, 0.001f)
    assertEquals(40.0, summary.loggedEarnedTotal, 0.01)
    assertEquals(20.0, summary.loggedPaidTotal, 0.01)
    assertTrue(summary.netMonthlyInterest > 15.0)
    assertEquals("a1", summary.topEarningAccount?.id)
    assertEquals("c1", summary.costliestCard?.id)
  }
}
