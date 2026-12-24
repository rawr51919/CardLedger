package com.example.data.ai

import android.util.Log
import com.example.data.finance.Formatters
import com.example.data.finance.InterestCalculator
import com.example.data.model.CardType
import com.example.data.model.CurrencyCode
import com.example.data.model.InterestDirection
import com.example.ui.viewmodel.LedgerDashboardData
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "LedgerAiService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class AdvisorActionItem(
  val title: String,
  val rationale: String,
  val estimatedMonthlyImpact: String,
)

data class PortfolioInsightReport(
  val headline: String,
  val verdict: String,
  val priorityActions: List<AdvisorActionItem>,
  val watchouts: List<String>,
)

class LedgerAiService {

  private val systemPrompt = content {
    text(
      """
      You are the personal finance & interest analyst inside CardLedger, a manual card and bank account tracker.
      Be concise, practical, mathematically accurate, and easy to scan.
      Focus on separating interest going TO the user (savings/HYSA/CD APY) vs. interest going FROM the user (revolving credit card APR), credit utilization under 30%, autopay, and cash-flow optimization.
      Never ask for or reference full card numbers, CVVs, PINs, or bank login credentials.
      Include a subtle reminder when relevant that these are educational estimates, not licensed financial advice.
      """.trimIndent()
    )
  }

  private val insightSchema = Schema.obj(
    properties = mapOf(
      "headline" to Schema.string(description = "A crisp 1-sentence summary of the user's net interest position."),
      "verdict" to Schema.enumeration(
        values = listOf("POSITIVE", "NEGATIVE", "BALANCED", "GETTING_STARTED"),
        description = "Overall monthly interest flow status."
      ),
      "priorityActions" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Short action title (max 6 words)."),
            "rationale" to Schema.string(description = "1-2 concise sentences referencing the user's accounts/cards and rates."),
            "estimatedMonthlyImpact" to Schema.string(description = "Short estimate like '+$18/mo earned' or 'Save $32/mo'."),
          )
        ),
        description = "Up to 3 prioritized, concrete actions."
      ),
      "watchouts" to Schema.array(
        items = Schema.string(description = "Short risk or opportunity callout (max 18 words)."),
        description = "Up to 3 concise watchouts."
      ),
    )
  )

  private fun chatConfig(level: ThinkingLevel) = generationConfig {
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private fun insightConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = insightSchema
    maxOutputTokens = 4096
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val primaryChatModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL_NAME,
      generationConfig = chatConfig(ThinkingLevel.LOW),
      systemInstruction = systemPrompt,
    )
  }

  private val fallbackChatModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL_NAME,
      generationConfig = chatConfig(ThinkingLevel.MINIMAL),
      systemInstruction = systemPrompt,
    )
  }

  private val primaryInsightModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL_NAME,
      generationConfig = insightConfig(ThinkingLevel.LOW),
      systemInstruction = systemPrompt,
    )
  }

  private val fallbackInsightModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL_NAME,
      generationConfig = insightConfig(ThinkingLevel.MINIMAL),
      systemInstruction = systemPrompt,
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  fun buildLedgerContext(data: LedgerDashboardData, currency: CurrencyCode): String {
    val s = data.summary
    val accountLookup = data.accounts.associateBy { it.id }
    return buildString {
      appendLine("Currency: ${currency.code} (${currency.symbol})")
      appendLine("Bank Total: ${Formatters.formatCurrency(s.totalCash, currency)}")
      appendLine("Credit Debt Total: ${Formatters.formatCurrency(s.totalCreditDebt, currency)}")
      appendLine("Total Credit Limit: ${Formatters.formatCurrency(s.totalCreditLimit, currency)} (${(s.overallUtilization * 100).toInt()}% utilized)")
      appendLine("Est. Monthly Interest TO User: ${Formatters.formatCurrency(s.monthlyInterestEarned, currency)}")
      appendLine("Est. Monthly Interest FROM User: ${Formatters.formatCurrency(s.monthlyInterestPaid, currency)}")
      appendLine("Net Monthly Interest: ${Formatters.formatSignedCurrency(s.netMonthlyInterest, currency)}")
      appendLine("Weighted Avg APY: ${Formatters.formatRate(s.weightedAvgApy)}")
      appendLine("Weighted Avg APR: ${Formatters.formatRate(s.weightedAvgApr)}")
      appendLine("Logged Interest Earned Total: ${Formatters.formatCurrency(s.loggedEarnedTotal, currency)}")
      appendLine("Logged Interest Paid Total: ${Formatters.formatCurrency(s.loggedPaidTotal, currency)}")
      appendLine()
      appendLine("Bank Accounts (${data.accounts.size}):")
      if (data.accounts.isEmpty()) {
        appendLine("- None added yet")
      } else {
        data.accounts.forEach { acc ->
          val monthly = if (acc.parsedDirection == InterestDirection.EARNING) {
            InterestCalculator.monthlyInterestEarned(acc.balance, acc.apyRate)
          } else 0.0
          appendLine(
            "- ${acc.name} (${acc.institution}, ${acc.parsedType.shortLabel}): balance=${
              Formatters.formatCurrency(acc.balance, currency)
            }, apy=${Formatters.formatRate(acc.apyRate)}, direction=${acc.parsedDirection.label}, compounding=${acc.parsedCompounding.label}, estMonthly=${
              Formatters.formatCurrency(monthly, currency)
            }"
          )
        }
      }
      appendLine()
      appendLine("Cards (${data.cards.size}):")
      if (data.cards.isEmpty()) {
        appendLine("- None added yet")
      } else {
        data.cards.forEach { card ->
          val linked = accountLookup[card.linkedAccountId]?.name ?: "Unlinked"
          val monthly = when (card.parsedDirection) {
            InterestDirection.PAYING -> InterestCalculator.monthlyInterestCost(card.balance, card.aprRate)
            InterestDirection.EARNING -> InterestCalculator.monthlyInterestEarned(card.balance, card.aprRate)
            InterestDirection.NONE -> 0.0
          }
          val utilText = if (card.parsedCardType == CardType.CREDIT && card.creditLimit > 0.0) {
            ", limit=${Formatters.formatCurrency(card.creditLimit, currency)}, util=${
              (InterestCalculator.creditUtilization(card.balance, card.creditLimit) * 100).toInt()
            }%"
          } else ""
          appendLine(
            "- ${card.nickname} (${card.issuer}, ${card.parsedCardType.label}, linked=$linked): balance=${
              Formatters.formatCurrency(card.balance, currency)
            }$utilText, rate=${Formatters.formatRate(card.aprRate)}, direction=${card.parsedDirection.label}, autopay=${card.autopayEnabled}, dueDay=${card.dueDay}, estMonthly=${
              Formatters.formatCurrency(monthly, currency)
            }"
          )
        }
      }
    }
  }

  suspend fun generatePortfolioInsight(
    data: LedgerDashboardData,
    currency: CurrencyCode,
  ): PortfolioInsightReport {
    val contextBlock = buildLedgerContext(data, currency)
    val prompt = """
      Analyze this user's CardLedger snapshot and return structured insights.
      Never include last-4 digits or sensitive credentials.

      $contextBlock
    """.trimIndent()

    val rawJson = runWithFallback(primaryInsightModel, fallbackInsightModel) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
        }
      }
      buffer.toString()
    }

    if (rawJson.isBlank()) {
      error("AI returned an empty insight report.")
    }

    val json = JSONObject(rawJson)
    val headline = json.optString("headline", "Interest overview ready")
    val verdict = json.optString("verdict", "BALANCED")
    val actionsJson = json.optJSONArray("priorityActions")
    val actions = mutableListOf<AdvisorActionItem>()
    if (actionsJson != null) {
      for (i in 0 until actionsJson.length()) {
        val obj = actionsJson.optJSONObject(i) ?: continue
        actions.add(
          AdvisorActionItem(
            title = obj.optString("title", "Optimize balance"),
            rationale = obj.optString("rationale", ""),
            estimatedMonthlyImpact = obj.optString("estimatedMonthlyImpact", ""),
          )
        )
      }
    }
    val watchoutsJson = json.optJSONArray("watchouts")
    val watchouts = mutableListOf<String>()
    if (watchoutsJson != null) {
      for (i in 0 until watchoutsJson.length()) {
        val text = watchoutsJson.optString(i).trim()
        if (text.isNotEmpty()) watchouts.add(text)
      }
    }

    return PortfolioInsightReport(
      headline = headline,
      verdict = verdict,
      priorityActions = actions,
      watchouts = watchouts,
    )
  }

  suspend fun streamChatReply(
    data: LedgerDashboardData,
    currency: CurrencyCode,
    history: List<Content>,
    userMessage: String,
    onPartialText: (String) -> Unit,
  ): String {
    val contextBlock = buildLedgerContext(data, currency)
    val contextualPrompt = """
      User's current CardLedger snapshot (for context, do not repeat back verbatim):
      $contextBlock

      User question: $userMessage
    """.trimIndent()

    return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
      val chat = model.startChat(history = history)
      val buffer = StringBuilder()
      chat.sendMessageStream(contextualPrompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
          onPartialText(buffer.toString())
        }
      }
      buffer.toString()
    }
  }
}
