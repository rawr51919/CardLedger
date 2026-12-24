package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.finance.Formatters
import com.example.data.finance.InterestCalculator
import com.example.data.model.CompoundingFrequency
import com.example.data.model.CurrencyCode
import com.example.data.model.InterestDirection
import com.example.data.model.InterestEvent
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CardLedgerThemeExtras
import com.example.ui.theme.FinancialNumberStyle
import com.example.ui.viewmodel.LedgerDashboardData
import java.util.Calendar

private enum class EventFilter(val label: String) {
  ALL("All"),
  EARNING("To You"),
  PAYING("From You"),
}

@Composable
fun InterestHubScreen(
  data: LedgerDashboardData,
  currency: CurrencyCode,
  masked: Boolean,
  onLogInterest: () -> Unit,
  onDeleteEvent: (InterestEvent) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extras = CardLedgerThemeExtras.colors
  var filter by remember { mutableStateOf(EventFilter.ALL) }

  val filteredEvents = remember(data.events, filter) {
    when (filter) {
      EventFilter.ALL -> data.events
      EventFilter.EARNING -> data.events.filter { it.parsedDirection == InterestDirection.EARNING }
      EventFilter.PAYING -> data.events.filter { it.parsedDirection == InterestDirection.PAYING }
    }
  }

  val monthlyBuckets = remember(data.events) { buildLastSixMonthBuckets(data.events) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Dual summary stat cards: Earned vs Paid
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        InterestTotalCard(
          label = "Logged To You",
          amount = data.summary.loggedEarnedTotal,
          sublabel = "Proj. ${Formatters.formatSignedCurrency(data.summary.monthlyInterestEarned, currency, masked)}/mo",
          isEarning = true,
          currency = currency,
          masked = masked,
          modifier = Modifier.weight(1f),
        )
        InterestTotalCard(
          label = "Logged From You",
          amount = data.summary.loggedPaidTotal,
          sublabel = "Proj. ${Formatters.formatSignedCurrency(-data.summary.monthlyInterestPaid, currency, masked)}/mo",
          isEarning = false,
          currency = currency,
          masked = masked,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // 6-Month Earned vs Paid Bar Chart
    item {
      MonthlyInterestBarChart(
        buckets = monthlyBuckets,
        earningColor = extras.earning,
        payingColor = extras.paying,
      )
    }

    // Interactive What-If Interest Simulator
    item {
      InterestSimulatorCard(currency = currency)
    }

    // Logged Interest History
    item {
      SectionHeader(
        title = "Interest Ledger",
        actionLabel = "Log Entry",
        onAction = onLogInterest,
      )
    }

    if (data.events.isNotEmpty()) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          EventFilter.entries.forEach { option ->
            FilterChip(
              selected = filter == option,
              onClick = { filter = option },
              label = { Text(option.label) },
              modifier = Modifier.testTag("interest_filter_${option.name.lowercase()}"),
            )
          }
        }
      }
    }

    if (data.events.isEmpty()) {
      item {
        EmptyLedgerState(
          title = "No interest entries yet",
          body = "Log savings APY payouts earned to you or credit card finance charges going from you.",
          ctaLabel = "Log Interest Entry",
          onCtaClick = onLogInterest,
          showIllustration = false,
        )
      }
    } else if (filteredEvents.isEmpty()) {
      item {
        Text(
          text = "No entries under \"${filter.label}\".",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 8.dp),
        )
      }
    } else {
      items(filteredEvents, key = { it.id }) { event ->
        InterestEventRow(
          event = event,
          currency = currency,
          masked = masked,
          onDelete = { onDeleteEvent(event) },
        )
      }
    }

    item { Spacer(Modifier.height(76.dp)) }
  }
}

@Composable
private fun InterestTotalCard(
  label: String,
  amount: Double,
  sublabel: String,
  isEarning: Boolean,
  currency: CurrencyCode,
  masked: Boolean,
  modifier: Modifier = Modifier,
) {
  val extras = CardLedgerThemeExtras.colors
  val accent = if (isEarning) extras.earning else extras.paying
  val container = if (isEarning) extras.earningContainer else extras.payingContainer

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = container,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = if (isEarning) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = accent,
        )
      }
      Text(
        text = Formatters.formatSignedCurrency(if (isEarning) amount else -amount, currency, masked),
        style = FinancialNumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
        color = accent,
      )
      Text(
        text = sublabel,
        style = MaterialTheme.typography.labelSmall,
        color = accent.copy(alpha = 0.85f),
      )
    }
  }
}

private data class MonthBucket(
  val label: String,
  val earned: Double,
  val paid: Double,
)

private fun buildLastSixMonthBuckets(events: List<InterestEvent>): List<MonthBucket> {
  val now = Calendar.getInstance()
  val buckets = mutableListOf<MonthBucket>()
  for (offset in 5 downTo 0) {
    val cal = Calendar.getInstance().apply {
      timeInMillis = now.timeInMillis
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, -offset)
    }
    val targetYear = cal.get(Calendar.YEAR)
    val targetMonth = cal.get(Calendar.MONTH)
    var earned = 0.0
    var paid = 0.0
    events.forEach { ev ->
      val evCal = Calendar.getInstance().apply { timeInMillis = ev.eventDateMillis }
      if (evCal.get(Calendar.YEAR) == targetYear && evCal.get(Calendar.MONTH) == targetMonth) {
        if (ev.parsedDirection == InterestDirection.EARNING) earned += ev.amount else paid += ev.amount
      }
    }
    buckets.add(MonthBucket(Formatters.formatShortMonth(cal.timeInMillis), earned, paid))
  }
  return buckets
}

@Composable
private fun MonthlyInterestBarChart(
  buckets: List<MonthBucket>,
  earningColor: Color,
  payingColor: Color,
) {
  val maxValue = (buckets.maxOfOrNull { maxOf(it.earned, it.paid) } ?: 0.0).coerceAtLeast(1.0)
  val baselineColor = MaterialTheme.colorScheme.outlineVariant

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("6-Month Interest Trend", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          LegendDot("To You", earningColor)
          LegendDot("From You", payingColor)
        }
      }

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp),
      ) {
        val count = buckets.size
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.28f).coerceAtMost(24.dp.toPx())
        val gap = 4.dp.toPx()
        val chartHeight = size.height - 6.dp.toPx()

        drawLine(
          color = baselineColor,
          start = Offset(0f, chartHeight),
          end = Offset(size.width, chartHeight),
          strokeWidth = 1.dp.toPx(),
        )

        buckets.forEachIndexed { idx, bucket ->
          val centerX = slotWidth * idx + slotWidth / 2f
          val earnedH = ((bucket.earned / maxValue) * (chartHeight - 10f)).toFloat()
            .coerceAtLeast(if (bucket.earned > 0) 6f else 2f)
          val paidH = ((bucket.paid / maxValue) * (chartHeight - 10f)).toFloat()
            .coerceAtLeast(if (bucket.paid > 0) 6f else 2f)

          drawRoundRect(
            color = if (bucket.earned > 0) earningColor else earningColor.copy(alpha = 0.16f),
            topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - earnedH),
            size = Size(barWidth, earnedH),
            cornerRadius = CornerRadius(6f, 6f),
          )
          drawRoundRect(
            color = if (bucket.paid > 0) payingColor else payingColor.copy(alpha = 0.16f),
            topLeft = Offset(centerX + gap / 2f, chartHeight - paidH),
            size = Size(barWidth, paidH),
            cornerRadius = CornerRadius(6f, 6f),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
      ) {
        buckets.forEach { bucket ->
          Text(
            text = bucket.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InterestSimulatorCard(currency: CurrencyCode) {
  val extras = CardLedgerThemeExtras.colors
  var isEarningMode by remember { mutableStateOf(true) }
  var balance by remember { mutableFloatStateOf(5000f) }
  var ratePercent by remember { mutableFloatStateOf(4.5f) }
  var termMonths by remember { mutableIntStateOf(12) }

  val impactAmount = remember(isEarningMode, balance, ratePercent, termMonths) {
    if (isEarningMode) {
      InterestCalculator.projectedInterestForMonths(
        principal = balance.toDouble(),
        annualRatePercent = ratePercent.toDouble(),
        frequency = CompoundingFrequency.MONTHLY,
        months = termMonths,
      )
    } else {
      InterestCalculator.monthlyInterestCost(balance.toDouble(), ratePercent.toDouble()) * termMonths
    }
  }
  val accent = if (isEarningMode) extras.earning else extras.paying

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("What-If Interest Simulator", style = MaterialTheme.typography.titleMedium)

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = isEarningMode,
          onClick = {
            isEarningMode = true
            ratePercent = 4.5f
          },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
        ) {
          Text("Savings (To You)")
        }
        SegmentedButton(
          selected = !isEarningMode,
          onClick = {
            isEarningMode = false
            ratePercent = 22.99f
          },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
        ) {
          Text("Credit APR (From You)")
        }
      }

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Balance", style = MaterialTheme.typography.labelMedium)
          Text(
            Formatters.formatCurrency(balance.toDouble(), currency, showDecimals = false),
            style = FinancialNumberStyle.copy(fontSize = 14.sp),
          )
        }
        Slider(
          value = balance,
          onValueChange = { balance = it },
          valueRange = 500f..50000f,
          colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        )
      }

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(if (isEarningMode) "APY Rate" else "APR Rate", style = MaterialTheme.typography.labelMedium)
          Text(
            Formatters.formatRate(ratePercent.toDouble()),
            style = FinancialNumberStyle.copy(fontSize = 14.sp),
          )
        }
        Slider(
          value = ratePercent,
          onValueChange = { ratePercent = it },
          valueRange = 0.5f..36f,
          colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(6 to "6 mo", 12 to "1 yr", 36 to "3 yr", 60 to "5 yr").forEach { (months, label) ->
          FilterChip(
            selected = termMonths == months,
            onClick = { termMonths = months },
            label = { Text(label) },
          )
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isEarningMode) extras.earningContainer else extras.payingContainer,
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isEarningMode) "Projected Earned" else "Est. Interest Cost",
            style = MaterialTheme.typography.labelLarge,
            color = accent,
          )
          Text(
            text = Formatters.formatSignedCurrency(if (isEarningMode) impactAmount else -impactAmount, currency),
            style = FinancialNumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            color = accent,
          )
        }
      }
    }
  }
}
