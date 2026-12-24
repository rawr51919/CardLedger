package com.example.data.finance

import com.example.data.model.BankAccount
import com.example.data.model.CardType
import com.example.data.model.CompoundingFrequency
import com.example.data.model.CurrencyCode
import com.example.data.model.InterestDirection
import com.example.data.model.InterestEvent
import com.example.data.model.PaymentCard
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

object InterestCalculator {

  /** Estimated monthly interest earned for an account given its APY % (interest TO you). */
  fun monthlyInterestEarned(balance: Double, apyPercent: Double): Double {
    if (balance <= 0.0 || apyPercent <= 0.0) return 0.0
    val monthlyRate = (1.0 + apyPercent / 100.0).pow(1.0 / 12.0) - 1.0
    return balance * monthlyRate
  }

  /** Estimated annual interest earned for an account given its APY % (interest TO you). */
  fun annualInterestEarned(balance: Double, apyPercent: Double): Double {
    if (balance <= 0.0 || apyPercent <= 0.0) return 0.0
    return balance * (apyPercent / 100.0)
  }

  /** Compound interest projection over [months] using nominal annual rate and compounding frequency. */
  fun projectedInterestForMonths(
    principal: Double,
    annualRatePercent: Double,
    frequency: CompoundingFrequency,
    months: Int,
  ): Double {
    if (principal <= 0.0 || annualRatePercent <= 0.0 || months <= 0) return 0.0
    val years = months / 12.0
    val n = frequency.periodsPerYear.toDouble()
    val rate = annualRatePercent / 100.0
    val finalAmount = principal * (1.0 + rate / n).pow(n * years)
    return (finalAmount - principal).coerceAtLeast(0.0)
  }

  /** Estimated monthly finance charge if a credit card balance revolves at [aprPercent]. */
  fun monthlyInterestCost(balance: Double, aprPercent: Double): Double {
    if (balance <= 0.0 || aprPercent <= 0.0) return 0.0
    return balance * (aprPercent / 100.0) / 12.0
  }

  /** Daily periodic interest cost on a revolving credit card balance. */
  fun dailyInterestCost(balance: Double, aprPercent: Double): Double {
    if (balance <= 0.0 || aprPercent <= 0.0) return 0.0
    return balance * (aprPercent / 100.0) / 365.0
  }

  /** Annual interest cost if a credit balance remains unreduced at [aprPercent]. */
  fun annualInterestCost(balance: Double, aprPercent: Double): Double {
    if (balance <= 0.0 || aprPercent <= 0.0) return 0.0
    return balance * (aprPercent / 100.0)
  }

  /** Credit utilization ratio between 0.0 and 1.0+ */
  fun creditUtilization(balance: Double, limit: Double): Float {
    if (limit <= 0.0) return 0f
    return (balance / limit).toFloat().coerceAtLeast(0f)
  }

  /** Balance-weighted average APY across accounts earning interest. */
  fun weightedAverageApy(accounts: List<BankAccount>): Double {
    val totalCash = accounts.sumOf { it.balance }
    if (totalCash <= 0.0) return 0.0
    val weightedSum = accounts.sumOf { account ->
      val effectiveApy = if (account.parsedDirection == InterestDirection.EARNING) account.apyRate else 0.0
      account.balance * effectiveApy
    }
    return weightedSum / totalCash
  }

  /** Balance-weighted average APR across credit cards carrying a balance. */
  fun weightedAverageApr(cards: List<PaymentCard>): Double {
    val creditCards = cards.filter { it.parsedCardType == CardType.CREDIT && it.balance > 0.0 }
    val totalDebt = creditCards.sumOf { it.balance }
    if (totalDebt <= 0.0) return 0.0
    val weightedSum = creditCards.sumOf { card ->
      val effectiveApr = if (card.parsedDirection == InterestDirection.PAYING) card.aprRate else 0.0
      card.balance * effectiveApr
    }
    return weightedSum / totalDebt
  }

  /** Days remaining until the next occurrence of [dayOfMonth] (1..31). */
  fun daysUntilDayOfMonth(dayOfMonth: Int): Int {
    val safeDay = dayOfMonth.coerceIn(1, 31)
    val today = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
      val maxThisMonth = getActualMaximum(Calendar.DAY_OF_MONTH)
      set(Calendar.DAY_OF_MONTH, safeDay.coerceAtMost(maxThisMonth))
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val todayStart = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (target.before(todayStart)) {
      target.add(Calendar.MONTH, 1)
      val maxNext = target.getActualMaximum(Calendar.DAY_OF_MONTH)
      target.set(Calendar.DAY_OF_MONTH, safeDay.coerceAtMost(maxNext))
    }
    val diffMillis = target.timeInMillis - today.timeInMillis
    return ((diffMillis / (1000L * 60 * 60 * 24)).toInt() + 1).coerceAtLeast(0)
  }

  fun computeSummary(
    accounts: List<BankAccount>,
    cards: List<PaymentCard>,
    events: List<InterestEvent>,
  ): LedgerSummary {
    val totalCash = accounts.sumOf { it.balance }
    val creditCards = cards.filter { it.parsedCardType == CardType.CREDIT }
    val totalCreditDebt = creditCards.sumOf { it.balance }
    val totalCreditLimit = creditCards.sumOf { it.creditLimit }

    val monthlyEarnedFromAccounts = accounts
      .filter { it.parsedDirection == InterestDirection.EARNING }
      .sumOf { monthlyInterestEarned(it.balance, it.apyRate) }

    val monthlyEarnedFromCards = cards
      .filter { it.parsedDirection == InterestDirection.EARNING }
      .sumOf { monthlyInterestEarned(it.balance, it.aprRate) }

    val monthlyPaidFromCards = cards
      .filter { it.parsedDirection == InterestDirection.PAYING }
      .sumOf { monthlyInterestCost(it.balance, it.aprRate) }

    val monthlyPaidFromAccounts = accounts
      .filter { it.parsedDirection == InterestDirection.PAYING }
      .sumOf { monthlyInterestCost(it.balance, it.apyRate) }

    val totalMonthlyEarned = monthlyEarnedFromAccounts + monthlyEarnedFromCards
    val totalMonthlyPaid = monthlyPaidFromCards + monthlyPaidFromAccounts

    val loggedEarnedTotal = events
      .filter { it.parsedDirection == InterestDirection.EARNING }
      .sumOf { it.amount }
    val loggedPaidTotal = events
      .filter { it.parsedDirection == InterestDirection.PAYING }
      .sumOf { it.amount }

    val topEarningAccount = accounts
      .filter { it.parsedDirection == InterestDirection.EARNING && it.apyRate > 0.0 }
      .maxByOrNull { monthlyInterestEarned(it.balance, it.apyRate) }

    val costliestCard = cards
      .filter { it.parsedDirection == InterestDirection.PAYING && it.aprRate > 0.0 && it.balance > 0.0 }
      .maxByOrNull { monthlyInterestCost(it.balance, it.aprRate) }

    return LedgerSummary(
      totalCash = totalCash,
      totalCreditDebt = totalCreditDebt,
      totalCreditLimit = totalCreditLimit,
      netBalance = totalCash - totalCreditDebt,
      monthlyInterestEarned = totalMonthlyEarned,
      monthlyInterestPaid = totalMonthlyPaid,
      netMonthlyInterest = totalMonthlyEarned - totalMonthlyPaid,
      weightedAvgApy = weightedAverageApy(accounts),
      weightedAvgApr = weightedAverageApr(cards),
      loggedEarnedTotal = loggedEarnedTotal,
      loggedPaidTotal = loggedPaidTotal,
      topEarningAccount = topEarningAccount,
      costliestCard = costliestCard,
      debitCardCount = cards.count { it.parsedCardType == CardType.DEBIT },
      creditCardCount = creditCards.size,
      overallUtilization = creditUtilization(totalCreditDebt, totalCreditLimit),
    )
  }
}

data class LedgerSummary(
  val totalCash: Double = 0.0,
  val totalCreditDebt: Double = 0.0,
  val totalCreditLimit: Double = 0.0,
  val netBalance: Double = 0.0,
  val monthlyInterestEarned: Double = 0.0,
  val monthlyInterestPaid: Double = 0.0,
  val netMonthlyInterest: Double = 0.0,
  val weightedAvgApy: Double = 0.0,
  val weightedAvgApr: Double = 0.0,
  val loggedEarnedTotal: Double = 0.0,
  val loggedPaidTotal: Double = 0.0,
  val topEarningAccount: BankAccount? = null,
  val costliestCard: PaymentCard? = null,
  val debitCardCount: Int = 0,
  val creditCardCount: Int = 0,
  val overallUtilization: Float = 0f,
)

object Formatters {
  private val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)
  private val shortMonthFormat = SimpleDateFormat("MMM", Locale.US)

  fun formatCurrency(
    amount: Double,
    currency: CurrencyCode = CurrencyCode.USD,
    masked: Boolean = false,
    showDecimals: Boolean = true,
  ): String {
    if (masked) return "${currency.symbol}•••••"
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
      minimumFractionDigits = if (showDecimals) 2 else 0
      maximumFractionDigits = if (showDecimals) 2 else 0
    }
    val prefix = if (amount < -0.004) "-${currency.symbol}" else currency.symbol
    return "$prefix${formatter.format(abs(amount))}"
  }

  fun formatSignedCurrency(
    amount: Double,
    currency: CurrencyCode = CurrencyCode.USD,
    masked: Boolean = false,
  ): String {
    if (masked) return "${currency.symbol}••••"
    val formatted = formatCurrency(abs(amount), currency, masked = false)
    return when {
      amount > 0.004 -> "+$formatted"
      amount < -0.004 -> "-$formatted"
      else -> formatted
    }
  }

  fun formatRate(rate: Double): String = String.format(Locale.US, "%.2f%%", rate)

  fun formatDate(millis: Long): String {
    if (millis <= 0L) return "Today"
    return dateFormat.format(Date(millis))
  }

  fun formatShortMonth(millis: Long): String = shortMonthFormat.format(Date(millis))

  fun ordinalDay(day: Int): String {
    val suffix = if (day in 11..13) "th" else when (day % 10) {
      1 -> "st"
      2 -> "nd"
      3 -> "rd"
      else -> "th"
    }
    return "$day$suffix"
  }
}
