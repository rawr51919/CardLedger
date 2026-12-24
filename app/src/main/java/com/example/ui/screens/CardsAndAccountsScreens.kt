package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.finance.Formatters
import com.example.data.finance.InterestCalculator
import com.example.data.model.AccountType
import com.example.data.model.BankAccount
import com.example.data.model.CardType
import com.example.data.model.CurrencyCode
import com.example.data.model.InterestDirection
import com.example.data.model.PaymentCard
import com.example.ui.components.DirectionPill
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.StyledPaymentCard
import com.example.ui.components.cardGradientColors
import com.example.ui.theme.CardLedgerThemeExtras
import com.example.ui.theme.FinancialNumberStyle

private enum class CardFilter(val label: String) {
  ALL("All"),
  CREDIT("Credit"),
  DEBIT("Debit"),
  PAYING("From You"),
  LINKED("Linked"),
}

@Composable
fun CardsScreen(
  cards: List<PaymentCard>,
  accounts: List<BankAccount>,
  currency: CurrencyCode,
  masked: Boolean,
  onAddCard: () -> Unit,
  onCardClick: (PaymentCard) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedFilter by remember { mutableStateOf(CardFilter.ALL) }
  val accountLookup = remember(accounts) { accounts.associateBy { it.id } }

  val filteredCards = remember(cards, selectedFilter) {
    when (selectedFilter) {
      CardFilter.ALL -> cards
      CardFilter.CREDIT -> cards.filter { it.parsedCardType == CardType.CREDIT }
      CardFilter.DEBIT -> cards.filter { it.parsedCardType == CardType.DEBIT }
      CardFilter.PAYING -> cards.filter { it.parsedDirection == InterestDirection.PAYING }
      CardFilter.LINKED -> cards.filter { it.linkedAccountId.isNotBlank() }
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (cards.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CardFilter.entries.forEach { filter ->
            FilterChip(
              selected = selectedFilter == filter,
              onClick = { selectedFilter = filter },
              label = { Text(filter.label) },
              modifier = Modifier.testTag("card_filter_${filter.name.lowercase()}"),
            )
          }
        }
      }
    }

    if (cards.isEmpty()) {
      item {
        EmptyLedgerState(
          title = "No cards tracked yet",
          body = "Add debit and credit cards to link them to your bank accounts and see APR charges vs. utilization at a glance.",
          ctaLabel = "Add Card",
          onCtaClick = onAddCard,
        )
      }
    } else if (filteredCards.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Text(
            text = "No cards match the \"${selectedFilter.label}\" filter.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(filteredCards, key = { it.id }) { card ->
        val linkedName = accountLookup[card.linkedAccountId]?.let { "${it.name} (${it.institution})" }
        StyledPaymentCard(
          card = card,
          linkedAccountName = linkedName,
          currency = currency,
          masked = masked,
          onClick = { onCardClick(card) },
          modifier = Modifier.testTag("card_item_${card.id}"),
        )
      }
    }

    item { Spacer(Modifier.height(76.dp)) }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(
  accounts: List<BankAccount>,
  cards: List<PaymentCard>,
  currency: CurrencyCode,
  masked: Boolean,
  onAddAccount: () -> Unit,
  onAccountClick: (BankAccount) -> Unit,
  onCardClick: (PaymentCard) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedType by remember { mutableStateOf<AccountType?>(null) }
  val totalCash = remember(accounts) { accounts.sumOf { it.balance } }
  val avgApy = remember(accounts) { InterestCalculator.weightedAverageApy(accounts) }
  val monthlyEarned = remember(accounts) {
    accounts
      .filter { it.parsedDirection == InterestDirection.EARNING }
      .sumOf { InterestCalculator.monthlyInterestEarned(it.balance, it.apyRate) }
  }
  val cardsByAccount = remember(cards) { cards.groupBy { it.linkedAccountId } }

  val filteredAccounts = remember(accounts, selectedType) {
    if (selectedType == null) accounts else accounts.filter { it.parsedType == selectedType }
  }
  val extras = CardLedgerThemeExtras.colors

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (accounts.isNotEmpty()) {
      // Total Liquidity Summary Hero
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(extras.heroStart, extras.heroEnd)))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
              color = Color(0xFF34D399).copy(alpha = 0.09f),
              radius = size.height * 0.8f,
              center = Offset(size.width * 0.95f, size.height * 0.1f),
            )
          }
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
                text = "Total Bank Balances",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFBBD2C9),
              )
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(Color.White.copy(alpha = 0.16f))
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text(
                  text = "${Formatters.formatRate(avgApy)} weighted APY",
                  style = FinancialNumberStyle.copy(fontSize = 11.sp),
                  color = Color(0xFF86EFAC),
                )
              }
            }
            Text(
              text = Formatters.formatCurrency(totalCash, currency, masked),
              style = FinancialNumberStyle.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            Text(
              text = "Est. earning ${Formatters.formatSignedCurrency(monthlyEarned, currency, masked)} / mo to you",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFA7F3D0),
            )
          }
        }
      }

      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedType == null,
            onClick = { selectedType = null },
            label = { Text("All") },
          )
          AccountType.entries.forEach { type ->
            FilterChip(
              selected = selectedType == type,
              onClick = { selectedType = type },
              label = { Text(type.shortLabel) },
            )
          }
        }
      }
    }

    if (accounts.isEmpty()) {
      item {
        EmptyLedgerState(
          title = "No bank accounts yet",
          body = "Track checking, savings, high-yield savings, money market, or CD accounts with APY compounding rates and linked cards.",
          ctaLabel = "Add Bank Account",
          onCtaClick = onAddAccount,
          showIllustration = false,
        )
      }
    } else {
      items(filteredAccounts, key = { it.id }) { account ->
        val linked = cardsByAccount[account.id].orEmpty()
        AccountSummaryCard(
          account = account,
          linkedCards = linked,
          currency = currency,
          masked = masked,
          onClick = { onAccountClick(account) },
          onCardClick = onCardClick,
        )
      }
    }

    item { Spacer(Modifier.height(76.dp)) }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountSummaryCard(
  account: BankAccount,
  linkedCards: List<PaymentCard>,
  currency: CurrencyCode,
  masked: Boolean,
  onClick: () -> Unit,
  onCardClick: (PaymentCard) -> Unit,
) {
  val (startColor, endColor) = cardGradientColors(account.parsedTheme)
  val extras = CardLedgerThemeExtras.colors
  val monthlyYield = if (account.parsedDirection == InterestDirection.EARNING) {
    InterestCalculator.monthlyInterestEarned(account.balance, account.apyRate)
  } else 0.0

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag("account_item_${account.id}"),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(startColor, endColor))),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.AccountBalance,
            contentDescription = account.parsedType.label,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = account.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = buildString {
              append(account.institution)
              append(" · ")
              append(account.parsedType.shortLabel)
              if (account.lastFour.isNotBlank()) append(" · ••${account.lastFour}")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        DirectionPill(
          direction = account.parsedDirection,
          rateText = "${Formatters.formatRate(account.apyRate)} APY",
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column {
          Text(
            text = "Current Balance",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = Formatters.formatCurrency(account.balance, currency, masked),
            style = FinancialNumberStyle.copy(fontSize = 22.sp),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "${account.parsedCompounding.label} compounding",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (monthlyYield > 0.0) {
            Text(
              text = "${Formatters.formatSignedCurrency(monthlyYield, currency, masked)} / mo",
              style = FinancialNumberStyle.copy(fontSize = 14.sp),
              color = extras.earning,
            )
          }
        }
      }

      if (linkedCards.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          linkedCards.forEach { card ->
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceContainer,
              border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { onCardClick(card) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CreditCard,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "${card.nickname}${if (card.lastFour.isNotBlank()) " · ••${card.lastFour}" else ""}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}
