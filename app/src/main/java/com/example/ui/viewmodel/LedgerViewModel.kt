package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.finance.InterestCalculator
import com.example.data.finance.LedgerSummary
import com.example.data.firestore.LedgerRepository
import com.example.data.firestore.friendlyFirestoreMessage
import com.example.data.model.BankAccount
import com.example.data.model.CurrencyCode
import com.example.data.model.InterestEvent
import com.example.data.model.PaymentCard
import com.example.data.model.UiState
import com.example.data.model.UserPreferences
import com.example.data.security.PreferencesStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LedgerDashboardData(
  val accounts: List<BankAccount> = emptyList(),
  val cards: List<PaymentCard> = emptyList(),
  val events: List<InterestEvent> = emptyList(),
  val summary: LedgerSummary = LedgerSummary(),
)

class LedgerViewModel(
  private val repository: LedgerRepository,
  private val preferencesStore: PreferencesStore,
  private val currentUserId: String,
) : ViewModel() {

  private companion object {
    const val TAG = "LedgerVM"
    const val STOP_TIMEOUT_MS = 5000L
  }

  // Two-tier Flow error unwrapping per Firestore invariants
  private val accountsState: StateFlow<UiState<List<BankAccount>>> =
    repository.observeAccounts(currentUserId)
      .map<List<BankAccount>, UiState<List<BankAccount>>> { UiState.Success(it) }
      .catch { error -> emit(unwrapToError(error, "Failed to load bank accounts")) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

  private val cardsState: StateFlow<UiState<List<PaymentCard>>> =
    repository.observeCards(currentUserId)
      .map<List<PaymentCard>, UiState<List<PaymentCard>>> { UiState.Success(it) }
      .catch { error -> emit(unwrapToError(error, "Failed to load cards")) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

  private val eventsState: StateFlow<UiState<List<InterestEvent>>> =
    repository.observeInterestEvents(currentUserId)
      .map<List<InterestEvent>, UiState<List<InterestEvent>>> { UiState.Success(it) }
      .catch { error -> emit(unwrapToError(error, "Failed to load interest history")) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

  val dashboardState: StateFlow<UiState<LedgerDashboardData>> =
    combine(accountsState, cardsState, eventsState) { accState, cardState, eventState ->
      when {
        accState is UiState.Error -> UiState.Error(accState.message)
        cardState is UiState.Error -> UiState.Error(cardState.message)
        eventState is UiState.Error -> UiState.Error(eventState.message)
        accState is UiState.Success && cardState is UiState.Success && eventState is UiState.Success -> {
          val summary = InterestCalculator.computeSummary(accState.data, cardState.data, eventState.data)
          UiState.Success(
            LedgerDashboardData(
              accounts = accState.data,
              cards = cardState.data,
              events = eventState.data,
              summary = summary,
            )
          )
        }
        else -> UiState.Loading
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

  val preferences: StateFlow<UserPreferences> = preferencesStore.preferencesFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserPreferences())

  private val _balancesMasked = MutableStateFlow(false)
  val balancesMasked: StateFlow<Boolean> = _balancesMasked.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  init {
    viewModelScope.launch {
      preferencesStore.preferencesFlow.collect { prefs ->
        _balancesMasked.value = prefs.hideBalancesByDefault
      }
    }
  }

  private fun unwrapToError(error: Throwable, fallback: String): UiState.Error {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val root = firestoreError ?: error
    Log.w(TAG, fallback, root)
    return UiState.Error(friendlyFirestoreMessage(root).ifBlank { fallback })
  }

  fun toggleBalancesMasked() {
    _balancesMasked.value = !_balancesMasked.value
  }

  fun setBiometricLockEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesStore.setBiometricLockEnabled(enabled) }
  }

  fun setAutoLockOnBackground(enabled: Boolean) {
    viewModelScope.launch { preferencesStore.setAutoLockOnBackground(enabled) }
  }

  fun setHideBalancesByDefault(hidden: Boolean) {
    viewModelScope.launch {
      preferencesStore.setHideBalancesByDefault(hidden)
      _balancesMasked.value = hidden
    }
  }

  fun setCurrencyCode(code: CurrencyCode) {
    viewModelScope.launch { preferencesStore.setCurrencyCode(code) }
  }

  fun saveAccount(account: BankAccount, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveAccount(account)
      _isSaving.value = false
      result.fold(
        onSuccess = {
          _messages.tryEmit(if (account.id.isBlank()) "Bank account added" else "Account updated")
          onComplete(true)
        },
        onFailure = { e ->
          _messages.tryEmit(friendlyFirestoreMessage(e))
          onComplete(false)
        }
      )
    }
  }

  fun deleteAccount(account: BankAccount, linkedCards: List<PaymentCard>, onComplete: () -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteAccountAndUnlinkCards(account.id, linkedCards)
      _isSaving.value = false
      result.fold(
        onSuccess = {
          val msg = if (linkedCards.isNotEmpty()) {
            "Account deleted & ${linkedCards.size} card(s) unlinked"
          } else {
            "Account deleted"
          }
          _messages.tryEmit(msg)
          onComplete()
        },
        onFailure = { e -> _messages.tryEmit(friendlyFirestoreMessage(e)) }
      )
    }
  }

  fun saveCard(card: PaymentCard, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveCard(card)
      _isSaving.value = false
      result.fold(
        onSuccess = {
          _messages.tryEmit(if (card.id.isBlank()) "Card added" else "Card updated")
          onComplete(true)
        },
        onFailure = { e ->
          _messages.tryEmit(friendlyFirestoreMessage(e))
          onComplete(false)
        }
      )
    }
  }

  fun deleteCard(cardId: String, onComplete: () -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteCard(cardId)
      _isSaving.value = false
      result.fold(
        onSuccess = {
          _messages.tryEmit("Card removed")
          onComplete()
        },
        onFailure = { e -> _messages.tryEmit(friendlyFirestoreMessage(e)) }
      )
    }
  }

  fun logInterestEvent(event: InterestEvent, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.logInterestEvent(event)
      _isSaving.value = false
      result.fold(
        onSuccess = {
          _messages.tryEmit("Interest entry logged")
          onComplete(true)
        },
        onFailure = { e ->
          _messages.tryEmit(friendlyFirestoreMessage(e))
          onComplete(false)
        }
      )
    }
  }

  fun deleteInterestEvent(eventId: String) {
    viewModelScope.launch {
      val result = repository.deleteInterestEvent(eventId)
      result.fold(
        onSuccess = { _messages.tryEmit("Entry deleted") },
        onFailure = { e -> _messages.tryEmit(friendlyFirestoreMessage(e)) }
      )
    }
  }
}
