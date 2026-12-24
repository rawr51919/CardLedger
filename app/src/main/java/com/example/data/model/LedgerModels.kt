package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountType(val label: String, val shortLabel: String) {
  CHECKING("Checking", "Checking"),
  SAVINGS("Savings", "Savings"),
  HIGH_YIELD_SAVINGS("High-Yield Savings", "HYSA"),
  MONEY_MARKET("Money Market", "MMkt"),
  CD("Certificate of Deposit", "CD");

  companion object {
    fun fromRaw(raw: String?): AccountType =
      entries.firstOrNull { it.name == raw } ?: CHECKING
  }
}

enum class CardType(val label: String) {
  CREDIT("Credit"),
  DEBIT("Debit");

  companion object {
    fun fromRaw(raw: String?): CardType =
      entries.firstOrNull { it.name == raw } ?: CREDIT
  }
}

enum class CardNetwork(val label: String) {
  VISA("Visa"),
  MASTERCARD("Mastercard"),
  AMEX("Amex"),
  DISCOVER("Discover"),
  OTHER("Card");

  companion object {
    fun fromRaw(raw: String?): CardNetwork =
      entries.firstOrNull { it.name == raw } ?: VISA
  }
}

enum class InterestDirection(val label: String, val shortLabel: String) {
  EARNING("Interest to you", "To You"),
  PAYING("Interest from you", "From You"),
  NONE("No interest", "0%");

  companion object {
    fun fromRaw(raw: String?): InterestDirection =
      entries.firstOrNull { it.name == raw } ?: NONE
  }
}

enum class CompoundingFrequency(val label: String, val periodsPerYear: Int) {
  DAILY("Daily", 365),
  MONTHLY("Monthly", 12),
  QUARTERLY("Quarterly", 4),
  ANNUALLY("Annually", 1);

  companion object {
    fun fromRaw(raw: String?): CompoundingFrequency =
      entries.firstOrNull { it.name == raw } ?: MONTHLY
  }
}

enum class LedgerColorTheme(val label: String) {
  EMERALD("Emerald"),
  OBSIDIAN("Obsidian"),
  GOLD("Champagne"),
  OCEAN("Ocean"),
  BURGUNDY("Burgundy"),
  SLATE("Slate");

  companion object {
    fun fromRaw(raw: String?): LedgerColorTheme =
      entries.firstOrNull { it.name == raw } ?: EMERALD
  }
}

enum class EventTargetType(val label: String) {
  ACCOUNT("Bank Account"),
  CARD("Payment Card");

  companion object {
    fun fromRaw(raw: String?): EventTargetType =
      entries.firstOrNull { it.name == raw } ?: ACCOUNT
  }
}

@Keep
@IgnoreExtraProperties
data class BankAccount(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val institution: String = "",
  val accountType: String = AccountType.CHECKING.name,
  val balance: Double = 0.0,
  val apyRate: Double = 0.0,
  val interestDirection: String = InterestDirection.EARNING.name,
  val compoundingFrequency: String = CompoundingFrequency.MONTHLY.name,
  val colorTheme: String = LedgerColorTheme.EMERALD.name,
  val lastFour: String = "",
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: AccountType get() = AccountType.fromRaw(accountType)
  val parsedDirection: InterestDirection get() = InterestDirection.fromRaw(interestDirection)
  val parsedCompounding: CompoundingFrequency get() = CompoundingFrequency.fromRaw(compoundingFrequency)
  val parsedTheme: LedgerColorTheme get() = LedgerColorTheme.fromRaw(colorTheme)
}

@Keep
@IgnoreExtraProperties
data class PaymentCard(
  @DocumentId val id: String = "",
  val userId: String = "",
  val nickname: String = "",
  val issuer: String = "",
  val cardType: String = CardType.CREDIT.name,
  val network: String = CardNetwork.VISA.name,
  val lastFour: String = "",
  val linkedAccountId: String = "",
  val balance: Double = 0.0,
  val creditLimit: Double = 0.0,
  val aprRate: Double = 0.0,
  val interestDirection: String = InterestDirection.PAYING.name,
  val statementCloseDay: Long = 15L,
  val dueDay: Long = 1L,
  val autopayEnabled: Boolean = false,
  val colorTheme: String = LedgerColorTheme.OBSIDIAN.name,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedCardType: CardType get() = CardType.fromRaw(cardType)
  val parsedNetwork: CardNetwork get() = CardNetwork.fromRaw(network)
  val parsedDirection: InterestDirection get() = InterestDirection.fromRaw(interestDirection)
  val parsedTheme: LedgerColorTheme get() = LedgerColorTheme.fromRaw(colorTheme)
}

@Keep
@IgnoreExtraProperties
data class InterestEvent(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val amount: Double = 0.0,
  val direction: String = InterestDirection.EARNING.name,
  val targetType: String = EventTargetType.ACCOUNT.name,
  val targetId: String = "",
  val targetName: String = "",
  val rateApplied: Double = 0.0,
  val eventDateMillis: Long = 0L,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedDirection: InterestDirection get() = InterestDirection.fromRaw(direction)
  val parsedTargetType: EventTargetType get() = EventTargetType.fromRaw(targetType)
}

enum class CurrencyCode(val code: String, val symbol: String, val label: String) {
  USD("USD", "$", "US Dollar ($)"),
  EUR("EUR", "€", "Euro (€)"),
  GBP("GBP", "£", "British Pound (£)"),
  CAD("CAD", "C$", "Canadian Dollar (C$)");

  companion object {
    fun fromRaw(raw: String?): CurrencyCode =
      entries.firstOrNull { it.code == raw } ?: USD
  }
}

data class UserPreferences(
  val biometricLockEnabled: Boolean = true,
  val autoLockOnBackground: Boolean = true,
  val hideBalancesByDefault: Boolean = false,
  val currencyCode: CurrencyCode = CurrencyCode.USD,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
