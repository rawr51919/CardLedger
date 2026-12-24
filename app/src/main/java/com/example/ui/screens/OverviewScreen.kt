package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.finance.Formatters
import com.example.data.finance.InterestCalculator
import com.example.data.model.BankAccount
import com.example.data.model.CurrencyCode
import com.example.data.model.InterestDirection
import com.example.data.model.InterestEvent
import com.example.data.model.PaymentCard
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.InterestFlowSplitCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.UtilizationBar
import com.example.ui.theme.CardLedgerThemeExtras
import com.example.ui.theme.FinancialNumberStyle
import com.example.ui.viewmodel.LedgerDashboardData

@Composable
fun OverviewScreen(
  data: LedgerDashboardData,
  currency: CurrencyCode,
  masked: Boolean,
  onAddCard: () -> Unit,
  onAddAccount: () -> Unit,
  onLogInterest: () -> Unit,
  onOpenCard: (PaymentCard) -> Unit,
  onOpenAccount: (BankAccount) -> Unit,
  onOpenInterestTab: () -> Unit,
  onOpenAiAdvisor: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val summary = data.summary
  val extras = CardLedgerThemeExtras.colors
  val isEmpty = data.accounts.isEmpty() && data.cards.isEmpty() && data.events.isEmpty()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Hero Net Interest Position Card
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(26.dp))
          .background(Brush.linearGradient(listOf(extras.heroStart, extras.heroEnd)))
          .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp)),
      ) {
        Canvas(modifier = Modifier.matchParentSize()) {
          drawCircle(
            color = Color(0xFFE5C878).copy(alpha = 0.08f),
            radius = size.height * 0.9f,
            center = Offset(size.width * 0.98f, 0f),
          )
          drawCircle(
            color = Color(0xFF34D399).copy(alpha = 0.07f),
            radius = size.height * 0.65f,
            center = Offset(size.width * 0.05f, size.height * 1.1f),
          )
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Net Monthly Interest",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFBBD2C9),
              )
              Text(
                text = Formatters.formatSignedCurrency(summary.netMonthlyInterest, currency, masked),
                style = FinancialNumberStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                color = when {
                  summary.netMonthlyInterest > 0.004 -> Color(0xFF6EE7B7)
                  summary.netMonthlyInterest < -0.004 -> Color(0xFFFFA5B0)
                  else -> Color.White
                },
              )
              Text(
                text = when {
                  summary.netMonthlyInterest > 0.004 -> "Interest is working for you"
                  summary.netMonthlyInterest < -0.004 -> "Credit APR exceeds savings yield"
                  else -> "Add cards and bank accounts to project flow"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
              )
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
              Text(
                text = "${Formatters.formatRate(summary.weightedAvgApy)} avg APY",
                style = FinancialNumberStyle.copy(fontSize = 11.sp),
                color = Color(0xFFE5C878),
              )
            }
          }

          // Three compact balance metrics
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(Color.Black.copy(alpha = 0.22f))
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            HeroStatColumn(
              label = "Bank Total",
              value = Formatters.formatCurrency(summary.totalCash, currency, masked, showDecimals = false),
              valueColor = Color.White,
            )
            HeroStatColumn(
              label = "Card Debt",
              value = Formatters.formatCurrency(summary.totalCreditDebt, currency, masked, showDecimals = false),
              valueColor = Color(0xFFFFBAC2),
            )
            HeroStatColumn(
              label = "Net Balance",
              value = Formatters.formatCurrency(summary.netBalance, currency, masked, showDecimals = false),
              valueColor = Color(0xFF6EE7B7),
              alignEnd = true,
            )
          }
        }
      }
    }

    // Quick Action Pills
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QuickActionButton(
          label = "Card",
          icon = Icons.Rounded.CreditCard,
          onClick = onAddCard,
          modifier = Modifier
            .weight(1f)
            .testTag("quick_add_card"),
        )
        QuickActionButton(
          label = "Account",
          icon = Icons.Rounded.AccountBalance,
          onClick = onAddAccount,
          modifier = Modifier
            .weight(1f)
            .testTag("quick_add_account"),
        )
        QuickActionButton(
          label = "Interest",
          icon = Icons.Rounded.ReceiptLong,
          onClick = onLogInterest,
          modifier = Modifier
            .weight(1f)
            .testTag("quick_log_interest"),
        )
      }
    }

    // AI Interest Advisor Entry Card
    item {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .clickable(onClick = onOpenAiAdvisor)
          .testTag("overview_ai_advisor_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(
          1.dp,
          MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
        ),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "AI Interest Advisor",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Get tailored APY/APR insights & ask payoff questions",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open AI Interest Advisor",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    if (isEmpty) {
      item {
        EmptyLedgerState(
          title = "Build your card ledger",
          body = "Start by adding your checking or savings accounts, then link your debit and credit cards to see your exact interest position.",
          ctaLabel = "Add First Bank Account",
          onCtaClick = onAddAccount,
        )
      }
    } else {
      // Interest Flow Split Visual
      item {
        InterestFlowSplitCard(
          monthlyEarned = summary.monthlyInterestEarned,
          monthlyPaid = summary.monthlyInterestPaid,
          currency = currency,
          masked = masked,
          onClickSimulator = onOpenInterestTab,
        )
      }

      // Highlights Row (Top Earning Account & Costliest Card)
      if (summary.topEarningAccount != null || summary.costliestCard != null) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            summary.topEarningAccount?.let { account ->
              val monthly = InterestCalculator.monthlyInterestEarned(account.balance, account.apyRate)
              HighlightInsightCard(
                label = "TOP EARNER",
                title = account.name,
                rateText = "${Formatters.formatRate(account.apyRate)} APY",
                amountText = Formatters.formatSignedCurrency(monthly, currency, masked) + "/mo",
                isEarning = true,
                onClick = { onOpenAccount(account) },
                modifier = Modifier.weight(1f),
              )
            }
            summary.costliestCard?.let { card ->
              val monthly = InterestCalculator.monthlyInterestCost(card.balance, card.aprRate)
              HighlightInsightCard(
                label = "COSTLIEST APR",
                title = card.nickname,
                rateText = "${Formatters.formatRate(card.aprRate)} APR",
                amountText = Formatters.formatSignedCurrency(-monthly, currency, masked) + "/mo",
                isEarning = false,
                onClick = { onOpenCard(card) },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Overall Credit Utilization card
      if (summary.totalCreditLimit > 0.0) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Overall Credit Utilization",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${(summary.overallUtilization * 100).toInt()}%",
                  style = FinancialNumberStyle.copy(fontSize = 16.sp),
                  color = when {
                    summary.overallUtilization < 0.30f -> extras.earning
                    summary.overallUtilization < 0.50f -> extras.caution
                    else -> extras.paying
                  },
                )
              }
              UtilizationBar(ratio = summary.overallUtilization)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${summary.creditCardCount} credit · ${summary.debitCardCount} debit cards",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${Formatters.formatCurrency(summary.totalCreditDebt, currency, masked, false)} / ${
                    Formatters.formatCurrency(summary.totalCreditLimit, currency, masked, false)
                  }",
                  style = FinancialNumberStyle.copy(fontSize = 11.5.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Recent Interest Events
      item {
        SectionHeader(
          title = "Recent Interest Activity",
          actionLabel = if (data.events.isNotEmpty()) "See all" else null,
          onAction = onOpenInterestTab,
        )
      }

      if (data.events.isEmpty()) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clickable(onClick = onLogInterest),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("Log your first interest entry", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Track monthly HYSA credits earned or credit card finance charges.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      } else {
        items(data.events.take(4), key = { it.id }) { event ->
          InterestEventRow(event = event, currency = currency, masked = masked, onDelete = null)
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun HeroStatColumn(
  label: String,
  value: String,
  valueColor: Color,
  alignEnd: Boolean = false,
) {
  Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.68f),
    )
    Text(
      text = value,
      style = FinancialNumberStyle.copy(fontSize = 15.sp),
      color = valueColor,
      maxLines = 1,
    )
  }
}

@Composable
private fun QuickActionButton(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilledTonalButton(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
    modifier = modifier.height(50.dp),
  ) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun HighlightInsightCard(
  label: String,
  title: String,
  rateText: String,
  amountText: String,
  isEarning: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extras = CardLedgerThemeExtras.colors
  val accent = if (isEarning) extras.earning else extras.paying
  val bg = if (isEarning) extras.earningContainer else extras.payingContainer

  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(bg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isEarning) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp),
          )
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = accent,
          maxLines = 1,
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = rateText,
        style = FinancialNumberStyle.copy(fontSize = 11.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = amountText,
        style = FinancialNumberStyle.copy(fontSize = 15.sp),
        color = accent,
      )
    }
  }
}

@Composable
fun InterestEventRow(
  event: InterestEvent,
  currency: CurrencyCode,
  masked: Boolean,
  onDelete: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val extras = CardLedgerThemeExtras.colors
  val isEarning = event.parsedDirection == InterestDirection.EARNING
  val accent = if (isEarning) extras.earning else extras.paying
  val bg = if (isEarning) extras.earningContainer else extras.payingContainer

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(bg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isEarning) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
          contentDescription = if (isEarning) "Interest earned" else "Interest paid",
          tint = accent,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = event.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${event.targetName} · ${Formatters.formatDate(event.eventDateMillis)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        val signed = if (isEarning) event.amount else -event.amount
        Text(
          text = Formatters.formatSignedCurrency(signed, currency, masked),
          style = FinancialNumberStyle.copy(fontSize = 14.5.sp),
          color = accent,
        )
        Text(
          text = if (isEarning) "To you" else "From you",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (onDelete != null) {
        androidx.compose.material3.IconButton(onClick = onDelete) {
          Icon(
            imageVector = androidx.compose.material.icons.Icons.Rounded.DeleteOutline,
            contentDescription = "Delete interest entry",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
          )
        }
      }
    }
  }
}
