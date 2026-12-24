package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.finance.Formatters
import com.example.data.finance.InterestCalculator
import com.example.data.model.BankAccount
import com.example.data.model.CardType
import com.example.data.model.CurrencyCode
import com.example.data.model.InterestDirection
import com.example.data.model.InterestEvent
import com.example.data.model.PaymentCard
import com.example.data.model.UserPreferences
import com.example.data.security.BiometricStatus
import com.example.ui.components.DirectionPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StyledPaymentCard
import com.example.ui.components.UtilizationBar
import com.example.ui.components.cardGradientColors
import com.example.ui.theme.CardLedgerThemeExtras
import com.example.ui.theme.FinancialNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
  card: PaymentCard,
  linkedAccount: BankAccount?,
  events: List<InterestEvent>,
  currency: CurrencyCode,
  masked: Boolean,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onLogInterest: () -> Unit,
  onOpenLinkedAccount: (BankAccount) -> Unit,
  onDeleteEvent: (InterestEvent) -> Unit,
) {
  BackHandler(onBack = onBack)
  var showDeleteConfirm by remember { mutableStateOf(false) }
  val extras = CardLedgerThemeExtras.colors
  val cardEvents = remember(events, card.id) { events.filter { it.targetId == card.id } }

  val dailyCost = if (card.parsedDirection == InterestDirection.PAYING) {
    InterestCalculator.dailyInterestCost(card.balance, card.aprRate)
  } else 0.0
  val monthlyImpact = when (card.parsedDirection) {
    InterestDirection.PAYING -> InterestCalculator.monthlyInterestCost(card.balance, card.aprRate)
    InterestDirection.EARNING -> InterestCalculator.monthlyInterestEarned(card.balance, card.aprRate)
    InterestDirection.NONE -> 0.0
  }
  val annualImpact = when (card.parsedDirection) {
    InterestDirection.PAYING -> InterestCalculator.annualInterestCost(card.balance, card.aprRate)
    InterestDirection.EARNING -> InterestCalculator.annualInterestEarned(card.balance, card.aprRate)
    InterestDirection.NONE -> 0.0
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(card.nickname) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("card_detail_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = onEdit, modifier = Modifier.testTag("card_detail_edit")) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit card")
          }
          IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("card_detail_delete")) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete card", tint = extras.paying)
          }
        },
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        StyledPaymentCard(
          card = card,
          linkedAccountName = linkedAccount?.name,
          currency = currency,
          masked = masked,
          onClick = {},
        )
      }

      // Linked bank account jump card
      if (linkedAccount != null) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .clickable { onOpenLinkedAccount(linkedAccount) },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column(modifier = Modifier.weight(1f)) {
                Text("Linked Bank Account", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("${linkedAccount.name} (${linkedAccount.institution})", style = MaterialTheme.typography.titleSmall)
                Text(
                  "${Formatters.formatCurrency(linkedAccount.balance, currency, masked)} · ${Formatters.formatRate(linkedAccount.apyRate)} APY to you",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Interest Impact Breakdown
      item {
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
              Text("Interest Impact", style = MaterialTheme.typography.titleMedium)
              DirectionPill(
                direction = card.parsedDirection,
                rateText = Formatters.formatRate(card.aprRate),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              DetailMetricCol(
                label = "Daily",
                value = Formatters.formatSignedCurrency(
                  if (card.parsedDirection == InterestDirection.PAYING) -dailyCost else monthlyImpact / 30.0,
                  currency,
                  masked,
                ),
                color = if (card.parsedDirection == InterestDirection.PAYING) extras.paying else extras.earning,
              )
              DetailMetricCol(
                label = "Monthly",
                value = Formatters.formatSignedCurrency(
                  if (card.parsedDirection == InterestDirection.PAYING) -monthlyImpact else monthlyImpact,
                  currency,
                  masked,
                ),
                color = if (card.parsedDirection == InterestDirection.PAYING) extras.paying else extras.earning,
              )
              DetailMetricCol(
                label = "Annual",
                value = Formatters.formatSignedCurrency(
                  if (card.parsedDirection == InterestDirection.PAYING) -annualImpact else annualImpact,
                  currency,
                  masked,
                ),
                color = if (card.parsedDirection == InterestDirection.PAYING) extras.paying else extras.earning,
              )
            }
          }
        }
      }

      // Billing Cycle & Autopay (for credit cards)
      if (card.parsedCardType == CardType.CREDIT) {
        item {
          val daysToDue = InterestCalculator.daysUntilDayOfMonth(card.dueDay.toInt())
          val util = InterestCalculator.creditUtilization(card.balance, card.creditLimit)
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
              Text("Billing & Utilization", style = MaterialTheme.typography.titleMedium)
              if (card.creditLimit > 0.0) {
                UtilizationBar(ratio = util)
                Text(
                  "${(util * 100).toInt()}% used · Available ${
                    Formatters.formatCurrency((card.creditLimit - card.balance).coerceAtLeast(0.0), currency, masked)
                  }",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                DetailMetricCol("Statement Closes", Formatters.ordinalDay(card.statementCloseDay.toInt()), MaterialTheme.colorScheme.onSurface)
                DetailMetricCol("Due Date", "${Formatters.ordinalDay(card.dueDay.toInt())} (${daysToDue}d)", MaterialTheme.colorScheme.onSurface)
                DetailMetricCol("Autopay", if (card.autopayEnabled) "On" else "Off", if (card.autopayEnabled) extras.earning else MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }

      if (card.notes.isNotBlank()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Notes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(card.notes, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }

      item {
        SectionHeader(
          title = "Card Interest History",
          actionLabel = "+ Log",
          onAction = onLogInterest,
        )
      }

      if (cardEvents.isEmpty()) {
        item {
          OutlinedButton(
            onClick = onLogInterest,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Log Interest Event for ${card.nickname}")
          }
        }
      } else {
        items(cardEvents, key = { it.id }) { event ->
          InterestEventRow(event, currency, masked, onDelete = { onDeleteEvent(event) })
        }
      }

      item { Spacer(Modifier.height(24.dp)) }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Remove ${card.nickname}?") },
      text = { Text("This deletes the card from your ledger. Your linked bank account will stay untouched.") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDelete()
          },
          colors = ButtonDefaults.buttonColors(containerColor = extras.paying),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
  account: BankAccount,
  linkedCards: List<PaymentCard>,
  events: List<InterestEvent>,
  currency: CurrencyCode,
  masked: Boolean,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onLogInterest: () -> Unit,
  onOpenCard: (PaymentCard) -> Unit,
  onDeleteEvent: (InterestEvent) -> Unit,
) {
  BackHandler(onBack = onBack)
  var showDeleteConfirm by remember { mutableStateOf(false) }
  val (startColor, endColor) = cardGradientColors(account.parsedTheme)
  val extras = CardLedgerThemeExtras.colors
  val accountEvents = remember(events, account.id) { events.filter { it.targetId == account.id } }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(account.name) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("account_detail_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = onEdit, modifier = Modifier.testTag("account_detail_edit")) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit account")
          }
          IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("account_detail_delete")) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete account", tint = extras.paying)
          }
        },
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Banner
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .padding(20.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${account.institution} · ${account.parsedType.label}",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f),
              )
              DirectionPill(
                direction = account.parsedDirection,
                rateText = "${Formatters.formatRate(account.apyRate)} APY",
                onDarkCard = true,
              )
            }
            Text(
              text = Formatters.formatCurrency(account.balance, currency, masked),
              style = FinancialNumberStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            Text(
              text = buildString {
                append("${account.parsedCompounding.label} compounding")
                if (account.lastFour.isNotBlank()) append(" · •••• ${account.lastFour}")
              },
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.78f),
            )
          }
        }
      }

      // Compound Growth Projections
      item {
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
            Text("Projected Interest To You", style = MaterialTheme.typography.titleMedium)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              listOf(1 to "1 Mo", 6 to "6 Mo", 12 to "1 Yr", 60 to "5 Yr").forEach { (months, label) ->
                val proj = InterestCalculator.projectedInterestForMonths(
                  account.balance,
                  account.apyRate,
                  account.parsedCompounding,
                  months,
                )
                DetailMetricCol(
                  label = label,
                  value = Formatters.formatSignedCurrency(proj, currency, masked),
                  color = extras.earning,
                )
              }
            }
          }
        }
      }

      // Linked Cards
      item { SectionHeader(title = "Linked Cards (${linkedCards.size})") }
      if (linkedCards.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
          ) {
            Text(
              "No cards are tied to this account yet. Edit any debit or credit card to link it here.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(linkedCards, key = { it.id }) { card ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onOpenCard(card) },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column(modifier = Modifier.weight(1f)) {
                Text("${card.nickname} · ${card.parsedCardType.label}", style = MaterialTheme.typography.titleSmall)
                Text(
                  "${card.issuer}${if (card.lastFour.isNotBlank()) " ••${card.lastFour}" else ""}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                Formatters.formatCurrency(card.balance, currency, masked),
                style = FinancialNumberStyle.copy(fontSize = 14.sp),
              )
            }
          }
        }
      }

      item {
        SectionHeader(
          title = "Account Interest History",
          actionLabel = "+ Log",
          onAction = onLogInterest,
        )
      }

      if (accountEvents.isEmpty()) {
        item {
          OutlinedButton(
            onClick = onLogInterest,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Log Interest Earned")
          }
        }
      } else {
        items(accountEvents, key = { it.id }) { event ->
          InterestEventRow(event, currency, masked, onDelete = { onDeleteEvent(event) })
        }
      }

      item { Spacer(Modifier.height(24.dp)) }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete ${account.name}?") },
      text = {
        Text(
          if (linkedCards.isNotEmpty()) {
            "This will delete the account and unlink ${linkedCards.size} connected card(s)."
          } else {
            "This removes the bank account from your ledger."
          }
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDelete()
          },
          colors = ButtonDefaults.buttonColors(containerColor = extras.paying),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun DetailMetricCol(label: String, value: String, color: Color) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = FinancialNumberStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold), color = color)
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  userEmail: String?,
  preferences: UserPreferences,
  biometricStatus: BiometricStatus,
  onBack: () -> Unit,
  onToggleBiometric: (Boolean) -> Unit,
  onToggleAutoLock: (Boolean) -> Unit,
  onToggleHideBalances: (Boolean) -> Unit,
  onSelectCurrency: (CurrencyCode) -> Unit,
  onLockNow: () -> Unit,
  onSignOut: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val extras = CardLedgerThemeExtras.colors

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Security & Preferences") },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Account Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("Cloud-Synced Account", style = MaterialTheme.typography.titleSmall)
              Text(
                userEmail ?: "Signed in with Google",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Connected", tint = extras.earning)
          }
        }
      }

      // Biometric Security Controls
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text("Biometric Vault", style = MaterialTheme.typography.titleMedium)

            SettingSwitchRow(
              icon = Icons.Rounded.Fingerprint,
              title = "Biometric Lock",
              subtitle = if (biometricStatus == BiometricStatus.AVAILABLE) {
                "Require fingerprint, face, or device passcode"
              } else {
                "No biometric or screen lock enrolled on device"
              },
              checked = preferences.biometricLockEnabled,
              onCheckedChange = onToggleBiometric,
              testTag = "toggle_biometric_lock",
            )
            SettingSwitchRow(
              icon = Icons.Rounded.Lock,
              title = "Auto-Lock on Background",
              subtitle = "Re-lock when leaving CardLedger",
              checked = preferences.autoLockOnBackground,
              enabled = preferences.biometricLockEnabled,
              onCheckedChange = onToggleAutoLock,
              testTag = "toggle_auto_lock",
            )
            SettingSwitchRow(
              icon = Icons.Rounded.VisibilityOff,
              title = "Mask Balances by Default",
              subtitle = "Hide monetary amounts until revealed",
              checked = preferences.hideBalancesByDefault,
              onCheckedChange = onToggleHideBalances,
              testTag = "toggle_hide_balances",
            )

            OutlinedButton(
              onClick = onLockNow,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_lock_now_button"),
            ) {
              Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Lock Vault Now")
            }
          }
        }
      }

      // Currency Picker
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("Display Currency", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CurrencyCode.entries.forEach { code ->
                FilterChip(
                  selected = preferences.currencyCode == code,
                  onClick = { onSelectCurrency(code) },
                  label = { Text(code.label) },
                )
              }
            }
          }
        }
      }

      // Privacy Notice
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Privacy-First Manual Ledger", style = MaterialTheme.typography.titleSmall)
              Text(
                "CardLedger never connects directly to your bank and never stores full card numbers, CVVs, PINs, or account credentials.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item {
        Button(
          onClick = onSignOut,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = extras.payingContainer,
            contentColor = extras.paying,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("settings_sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Sign out", style = MaterialTheme.typography.labelLarge)
        }
      }

      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  enabled: Boolean = true,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(22.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      enabled = enabled,
      modifier = Modifier.testTag(testTag),
    )
  }
}
