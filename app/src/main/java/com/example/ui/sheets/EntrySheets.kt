package com.example.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.finance.Formatters
import com.example.data.model.AccountType
import com.example.data.model.BankAccount
import com.example.data.model.CardNetwork
import com.example.data.model.CardType
import com.example.data.model.CompoundingFrequency
import com.example.data.model.EventTargetType
import com.example.data.model.InterestDirection
import com.example.data.model.InterestEvent
import com.example.data.model.LedgerColorTheme
import com.example.data.model.PaymentCard
import com.example.ui.components.ThemeSwatchRow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountEditorSheet(
  initial: BankAccount?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (BankAccount) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember { mutableStateOf(initial?.name.orEmpty()) }
  var institution by remember { mutableStateOf(initial?.institution.orEmpty()) }
  var accountType by remember { mutableStateOf(initial?.parsedType ?: AccountType.HIGH_YIELD_SAVINGS) }
  var balanceText by remember { mutableStateOf(initial?.balance?.let { if (it == 0.0) "" else it.toString() }.orEmpty()) }
  var apyText by remember { mutableStateOf(initial?.apyRate?.let { if (it == 0.0) "" else it.toString() }.orEmpty()) }
  var direction by remember { mutableStateOf(initial?.parsedDirection ?: InterestDirection.EARNING) }
  var compounding by remember { mutableStateOf(initial?.parsedCompounding ?: CompoundingFrequency.MONTHLY) }
  var lastFour by remember { mutableStateOf(initial?.lastFour.orEmpty()) }
  var colorTheme by remember { mutableStateOf(initial?.parsedTheme ?: LedgerColorTheme.EMERALD) }
  var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
  var errorText by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (initial == null) "Add Bank Account" else "Edit Bank Account",
        style = MaterialTheme.typography.headlineMedium,
      )

      PrivacyInlineBanner("Enter nicknames and last 4 digits only — never full account or routing numbers.")

      OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(80) },
        label = { Text("Account nickname") },
        placeholder = { Text("e.g., High-Yield Savings") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("account_name_input"),
      )

      OutlinedTextField(
        value = institution,
        onValueChange = { institution = it.take(80) },
        label = { Text("Bank / credit union") },
        placeholder = { Text("e.g., Ally Bank, Chase") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("account_institution_input"),
      )

      Text("Account Type", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AccountType.entries.forEach { type ->
          FilterChip(
            selected = accountType == type,
            onClick = { accountType = type },
            label = { Text(type.shortLabel) },
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = balanceText,
          onValueChange = { balanceText = sanitizeDecimal(it) },
          label = { Text("Balance") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("account_balance_input"),
        )
        OutlinedTextField(
          value = apyText,
          onValueChange = { apyText = sanitizeDecimal(it) },
          label = { Text("APY %") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("account_apy_input"),
        )
      }

      Text("Interest Direction", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(InterestDirection.EARNING, InterestDirection.NONE, InterestDirection.PAYING).forEach { dir ->
          FilterChip(
            selected = direction == dir,
            onClick = { direction = dir },
            label = { Text(dir.label) },
          )
        }
      }

      Text("Compounding", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CompoundingFrequency.entries.forEach { freq ->
          FilterChip(
            selected = compounding == freq,
            onClick = { compounding = freq },
            label = { Text(freq.label) },
          )
        }
      }

      OutlinedTextField(
        value = lastFour,
        onValueChange = { lastFour = it.filter { ch -> ch.isDigit() }.take(4) },
        label = { Text("Last 4 digits (optional)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Text("Accent Color", style = MaterialTheme.typography.labelLarge)
      ThemeSwatchRow(selected = colorTheme, onSelect = { colorTheme = it })

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it.take(300) },
        label = { Text("Notes (optional)") },
        minLines = 2,
        maxLines = 3,
        modifier = Modifier.fillMaxWidth(),
      )

      if (errorText != null) {
        Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }

      Button(
        enabled = !isSaving,
        onClick = {
          val balance = balanceText.toDoubleOrNull() ?: 0.0
          val apy = apyText.toDoubleOrNull() ?: 0.0
          when {
            name.isBlank() -> errorText = "Please enter an account nickname."
            institution.isBlank() -> errorText = "Please enter the bank or institution name."
            balance < 0.0 || balance > 100_000_000.0 -> errorText = "Enter a valid non-negative balance."
            apy < 0.0 || apy > 100.0 -> errorText = "Enter an APY between 0% and 100%."
            lastFour.isNotEmpty() && lastFour.length != 4 -> errorText = "Last 4 digits must be 4 numbers or blank."
            else -> {
              errorText = null
              onSave(
                (initial ?: BankAccount()).copy(
                  name = name.trim(),
                  institution = institution.trim(),
                  accountType = accountType.name,
                  balance = balance,
                  apyRate = apy,
                  interestDirection = direction.name,
                  compoundingFrequency = compounding.name,
                  colorTheme = colorTheme.name,
                  lastFour = lastFour,
                  notes = notes.trim(),
                )
              )
            }
          }
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_account_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        } else {
          Text(if (initial == null) "Save Account" else "Update Account", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CardEditorSheet(
  initial: PaymentCard?,
  accounts: List<BankAccount>,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (PaymentCard) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var nickname by remember { mutableStateOf(initial?.nickname.orEmpty()) }
  var issuer by remember { mutableStateOf(initial?.issuer.orEmpty()) }
  var cardType by remember { mutableStateOf(initial?.parsedCardType ?: CardType.CREDIT) }
  var network by remember { mutableStateOf(initial?.parsedNetwork ?: CardNetwork.VISA) }
  var lastFour by remember { mutableStateOf(initial?.lastFour.orEmpty()) }
  var linkedAccountId by remember { mutableStateOf(initial?.linkedAccountId.orEmpty()) }
  var balanceText by remember { mutableStateOf(initial?.balance?.let { if (it == 0.0) "" else it.toString() }.orEmpty()) }
  var limitText by remember { mutableStateOf(initial?.creditLimit?.let { if (it == 0.0) "" else it.toString() }.orEmpty()) }
  var aprText by remember { mutableStateOf(initial?.aprRate?.let { if (it == 0.0) "" else it.toString() }.orEmpty()) }
  var direction by remember {
    mutableStateOf(
      initial?.parsedDirection ?: if (cardType == CardType.CREDIT) InterestDirection.PAYING else InterestDirection.NONE
    )
  }
  var closeDayText by remember { mutableStateOf((initial?.statementCloseDay ?: 15L).toString()) }
  var dueDayText by remember { mutableStateOf((initial?.dueDay ?: 1L).toString()) }
  var autopay by remember { mutableStateOf(initial?.autopayEnabled ?: false) }
  var colorTheme by remember { mutableStateOf(initial?.parsedTheme ?: LedgerColorTheme.OBSIDIAN) }
  var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
  var accountMenuExpanded by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (initial == null) "Add Card" else "Edit Card",
        style = MaterialTheme.typography.headlineMedium,
      )

      PrivacyInlineBanner("Manual tracking only — enter nickname and last 4 digits. Never enter full card numbers or CVVs.")

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = cardType == CardType.CREDIT,
          onClick = {
            cardType = CardType.CREDIT
            if (initial == null) direction = InterestDirection.PAYING
          },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
        ) { Text("Credit Card") }
        SegmentedButton(
          selected = cardType == CardType.DEBIT,
          onClick = {
            cardType = CardType.DEBIT
            if (initial == null) direction = InterestDirection.NONE
          },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
        ) { Text("Debit Card") }
      }

      OutlinedTextField(
        value = nickname,
        onValueChange = { nickname = it.take(80) },
        label = { Text("Card nickname") },
        placeholder = { Text("e.g., Everyday Rewards") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("card_nickname_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = issuer,
          onValueChange = { issuer = it.take(80) },
          label = { Text("Issuer") },
          placeholder = { Text("Chase, Amex...") },
          singleLine = true,
          modifier = Modifier.weight(1.4f).testTag("card_issuer_input"),
        )
        OutlinedTextField(
          value = lastFour,
          onValueChange = { lastFour = it.filter { ch -> ch.isDigit() }.take(4) },
          label = { Text("Last 4") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(0.9f).testTag("card_last_four_input"),
        )
      }

      Text("Network", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CardNetwork.entries.forEach { item ->
          FilterChip(
            selected = network == item,
            onClick = { network = item },
            label = { Text(item.label) },
          )
        }
      }

      // Linked bank account dropdown
      val selectedAccountLabel = accounts.firstOrNull { it.id == linkedAccountId }
        ?.let { "${it.name} (${it.institution})" }
        ?: "None (Unlinked)"

      ExposedDropdownMenuBox(
        expanded = accountMenuExpanded,
        onExpandedChange = { accountMenuExpanded = it },
      ) {
        OutlinedTextField(
          value = selectedAccountLabel,
          onValueChange = {},
          readOnly = true,
          label = { Text("Linked Bank Account") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountMenuExpanded) },
          modifier = Modifier
            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            .fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = accountMenuExpanded,
          onDismissRequest = { accountMenuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text("None (Unlinked)") },
            onClick = {
              linkedAccountId = ""
              accountMenuExpanded = false
            },
          )
          accounts.forEach { acc ->
            DropdownMenuItem(
              text = { Text("${acc.name} · ${acc.institution} (${Formatters.formatRate(acc.apyRate)} APY)") },
              onClick = {
                linkedAccountId = acc.id
                accountMenuExpanded = false
              },
            )
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = balanceText,
          onValueChange = { balanceText = sanitizeDecimal(it) },
          label = { Text(if (cardType == CardType.CREDIT) "Balance owed" else "Tracked balance") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("card_balance_input"),
        )
        if (cardType == CardType.CREDIT) {
          OutlinedTextField(
            value = limitText,
            onValueChange = { limitText = sanitizeDecimal(it) },
            label = { Text("Credit limit") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("card_limit_input"),
          )
        }
      }

      OutlinedTextField(
        value = aprText,
        onValueChange = { aprText = sanitizeDecimal(it) },
        label = { Text(if (cardType == CardType.CREDIT) "Purchase APR %" else "Optional APY %") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("card_apr_input"),
      )

      Text("Interest Direction", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(InterestDirection.PAYING, InterestDirection.NONE, InterestDirection.EARNING).forEach { dir ->
          FilterChip(
            selected = direction == dir,
            onClick = { direction = dir },
            label = { Text(dir.label) },
          )
        }
      }

      if (cardType == CardType.CREDIT) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = closeDayText,
            onValueChange = { closeDayText = it.filter { ch -> ch.isDigit() }.take(2) },
            label = { Text("Close day (1–31)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = dueDayText,
            onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
            label = { Text("Due day (1–31)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Autopay enabled", style = MaterialTheme.typography.titleSmall)
          Switch(checked = autopay, onCheckedChange = { autopay = it })
        }
      }

      Text("Card Finish", style = MaterialTheme.typography.labelLarge)
      ThemeSwatchRow(selected = colorTheme, onSelect = { colorTheme = it })

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it.take(300) },
        label = { Text("Notes (optional)") },
        minLines = 2,
        maxLines = 3,
        modifier = Modifier.fillMaxWidth(),
      )

      if (errorText != null) {
        Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }

      Button(
        enabled = !isSaving,
        onClick = {
          val balance = balanceText.toDoubleOrNull() ?: 0.0
          val limit = if (cardType == CardType.CREDIT) (limitText.toDoubleOrNull() ?: 0.0) else 0.0
          val apr = aprText.toDoubleOrNull() ?: 0.0
          val closeDay = (closeDayText.toLongOrNull() ?: 15L).coerceIn(1L, 31L)
          val dueDay = (dueDayText.toLongOrNull() ?: 1L).coerceIn(1L, 31L)
          when {
            nickname.isBlank() -> errorText = "Please enter a card nickname."
            issuer.isBlank() -> errorText = "Please enter the card issuer."
            lastFour.isNotEmpty() && lastFour.length != 4 -> errorText = "Last 4 digits must be 4 numbers or blank."
            apr < 0.0 || apr > 100.0 -> errorText = "APR must be between 0% and 100%."
            balance < 0.0 || limit < 0.0 -> errorText = "Amounts must be non-negative."
            else -> {
              errorText = null
              onSave(
                (initial ?: PaymentCard()).copy(
                  nickname = nickname.trim(),
                  issuer = issuer.trim(),
                  cardType = cardType.name,
                  network = network.name,
                  lastFour = lastFour,
                  linkedAccountId = linkedAccountId,
                  balance = balance,
                  creditLimit = limit,
                  aprRate = apr,
                  interestDirection = direction.name,
                  statementCloseDay = closeDay,
                  dueDay = dueDay,
                  autopayEnabled = autopay,
                  colorTheme = colorTheme.name,
                  notes = notes.trim(),
                )
              )
            }
          }
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_card_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        } else {
          Text(if (initial == null) "Save Card" else "Update Card", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogInterestSheet(
  accounts: List<BankAccount>,
  cards: List<PaymentCard>,
  preselectedTargetType: EventTargetType? = null,
  preselectedTargetId: String? = null,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (InterestEvent) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var targetType by remember {
    mutableStateOf(
      preselectedTargetType ?: if (accounts.isNotEmpty()) EventTargetType.ACCOUNT else EventTargetType.CARD
    )
  }
  var selectedTargetId by remember {
    mutableStateOf(
      preselectedTargetId ?: when (targetType) {
        EventTargetType.ACCOUNT -> accounts.firstOrNull()?.id.orEmpty()
        EventTargetType.CARD -> cards.firstOrNull()?.id.orEmpty()
      }
    )
  }
  var direction by remember {
    mutableStateOf(if (targetType == EventTargetType.ACCOUNT) InterestDirection.EARNING else InterestDirection.PAYING)
  }
  var title by remember { mutableStateOf(if (direction == InterestDirection.EARNING) "Monthly Interest Earned" else "Monthly Finance Charge") }
  var amountText by remember { mutableStateOf("") }
  var rateText by remember {
    val initialRate = when (targetType) {
      EventTargetType.ACCOUNT -> accounts.firstOrNull { it.id == selectedTargetId }?.apyRate ?: 0.0
      EventTargetType.CARD -> cards.firstOrNull { it.id == selectedTargetId }?.aprRate ?: 0.0
    }
    mutableStateOf(if (initialRate > 0.0) initialRate.toString() else "")
  }
  var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
  var notes by remember { mutableStateOf("") }
  var targetMenuExpanded by remember { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val targets: List<Pair<String, String>> = when (targetType) {
    EventTargetType.ACCOUNT -> accounts.map { it.id to it.name }
    EventTargetType.CARD -> cards.map { it.id to it.nickname }
  }
  val selectedTargetName = targets.firstOrNull { it.first == selectedTargetId }?.second.orEmpty()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Log Interest Entry", style = MaterialTheme.typography.headlineMedium)

      if (accounts.isEmpty() && cards.isEmpty()) {
        Text(
          "Please add a bank account or card first so you can attach this interest entry to it.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Got it") }
        return@Column
      }

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = direction == InterestDirection.EARNING,
          onClick = {
            direction = InterestDirection.EARNING
            if (title == "Monthly Finance Charge") title = "Monthly Interest Earned"
          },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
        ) { Text("To You (Earned)") }
        SegmentedButton(
          selected = direction == InterestDirection.PAYING,
          onClick = {
            direction = InterestDirection.PAYING
            if (title == "Monthly Interest Earned") title = "Monthly Finance Charge"
          },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
        ) { Text("From You (Paid)") }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = targetType == EventTargetType.ACCOUNT,
          enabled = accounts.isNotEmpty(),
          onClick = {
            targetType = EventTargetType.ACCOUNT
            val first = accounts.firstOrNull()
            selectedTargetId = first?.id.orEmpty()
            rateText = first?.apyRate?.takeIf { it > 0.0 }?.toString().orEmpty()
          },
          label = { Text("Bank Account") },
        )
        FilterChip(
          selected = targetType == EventTargetType.CARD,
          enabled = cards.isNotEmpty(),
          onClick = {
            targetType = EventTargetType.CARD
            val first = cards.firstOrNull()
            selectedTargetId = first?.id.orEmpty()
            rateText = first?.aprRate?.takeIf { it > 0.0 }?.toString().orEmpty()
          },
          label = { Text("Payment Card") },
        )
      }

      ExposedDropdownMenuBox(
        expanded = targetMenuExpanded,
        onExpandedChange = { targetMenuExpanded = it },
      ) {
        OutlinedTextField(
          value = selectedTargetName.ifBlank { "Select target" },
          onValueChange = {},
          readOnly = true,
          label = { Text(targetType.label) },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetMenuExpanded) },
          modifier = Modifier
            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            .fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = targetMenuExpanded,
          onDismissRequest = { targetMenuExpanded = false },
        ) {
          targets.forEach { (id, label) ->
            DropdownMenuItem(
              text = { Text(label) },
              onClick = {
                selectedTargetId = id
                val rate = if (targetType == EventTargetType.ACCOUNT) {
                  accounts.firstOrNull { it.id == id }?.apyRate ?: 0.0
                } else {
                  cards.firstOrNull { it.id == id }?.aprRate ?: 0.0
                }
                rateText = if (rate > 0.0) rate.toString() else ""
                targetMenuExpanded = false
              },
            )
          }
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it.take(100) },
        label = { Text("Description") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("event_title_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = sanitizeDecimal(it) },
          label = { Text("Amount") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("event_amount_input"),
        )
        OutlinedTextField(
          value = rateText,
          onValueChange = { rateText = sanitizeDecimal(it) },
          label = { Text("Rate %") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(0.8f),
        )
      }

      OutlinedButton(
        onClick = { showDatePicker = true },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Text("Date: ${Formatters.formatDate(dateMillis)}")
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it.take(250) },
        label = { Text("Notes (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      if (errorText != null) {
        Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }

      Button(
        enabled = !isSaving,
        onClick = {
          val amount = amountText.toDoubleOrNull() ?: 0.0
          val rate = rateText.toDoubleOrNull() ?: 0.0
          when {
            selectedTargetId.isBlank() || selectedTargetName.isBlank() -> errorText = "Select an account or card."
            title.isBlank() -> errorText = "Enter a short description."
            amount <= 0.0 || amount > 10_000_000.0 -> errorText = "Enter an amount greater than 0."
            rate < 0.0 || rate > 100.0 -> errorText = "Enter a rate between 0% and 100%."
            else -> {
              errorText = null
              onSave(
                InterestEvent(
                  title = title.trim(),
                  amount = amount,
                  direction = direction.name,
                  targetType = targetType.name,
                  targetId = selectedTargetId,
                  targetName = selectedTargetName,
                  rateApplied = rate,
                  eventDateMillis = dateMillis,
                  notes = notes.trim(),
                )
              )
            }
          }
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_event_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        } else {
          Text("Log Entry", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
      }
    }
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(onClick = {
          pickerState.selectedDateMillis?.let { dateMillis = it }
          showDatePicker = false
        }) { Text("OK") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Composable
private fun PrivacyInlineBanner(text: String) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Shield,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  }
}

private fun sanitizeDecimal(input: String): String {
  var seenDot = false
  return buildString {
    for (ch in input) {
      when {
        ch.isDigit() -> append(ch)
        ch == '.' && !seenDot -> {
          seenDot = true
          append(ch)
        }
      }
    }
  }.take(12)
}
