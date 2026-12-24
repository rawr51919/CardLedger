package com.example

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.firestore.LedgerRepository
import com.example.data.model.BankAccount
import com.example.data.model.EventTargetType
import com.example.data.model.PaymentCard
import com.example.data.model.UiState
import com.example.data.security.BiometricHelper
import com.example.data.security.BiometricStatus
import com.example.data.security.PreferencesStore
import com.example.data.security.configureAppCheck
import com.example.data.security.findFragmentActivity
import com.example.ui.screens.AccountDetailScreen
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AiAdvisorScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.CardDetailScreen
import com.example.ui.screens.CardsScreen
import com.example.ui.screens.InterestHubScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.sheets.AccountEditorSheet
import com.example.ui.sheets.CardEditorSheet
import com.example.ui.sheets.LogInterestSheet
import com.example.ui.theme.CardLedgerTheme
import com.example.ui.viewmodel.AiAdvisorViewModel
import com.example.ui.viewmodel.LedgerDashboardData
import com.example.ui.viewmodel.LedgerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class LedgerTab(
  val label: String,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
) {
  OVERVIEW("Overview", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
  CARDS("Cards", Icons.Rounded.CreditCard, Icons.Outlined.CreditCard),
  ACCOUNTS("Accounts", Icons.Rounded.AccountBalance, Icons.Outlined.AccountBalance),
  INTEREST("Interest", Icons.Rounded.Insights, Icons.Outlined.Insights),
}

private sealed interface ActiveSheet {
  data object None : ActiveSheet
  data class EditAccount(val account: BankAccount?) : ActiveSheet
  data class EditCard(val card: PaymentCard?) : ActiveSheet
  data class LogInterest(
    val targetType: EventTargetType? = null,
    val targetId: String? = null,
  ) : ActiveSheet
}

private sealed interface SecondaryDestination {
  data object None : SecondaryDestination
  data class CardDetail(val cardId: String) : SecondaryDestination
  data class AccountDetail(val accountId: String) : SecondaryDestination
  data object Settings : SecondaryDestination
  data object AiAdvisor : SecondaryDestination
}

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      CardLedgerTheme {
        CardLedgerAppRoot()
      }
    }
  }
}

@Composable
private fun CardLedgerAppRoot() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    key(user.uid) {
      val viewModel: LedgerViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) {
              "APPLICATION_KEY missing from CreationExtras"
            }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            LedgerViewModel(
              repository = LedgerRepository(db),
              preferencesStore = PreferencesStore(app),
              currentUserId = user.uid,
            )
          }
        }
      )
      val aiAdvisorViewModel: AiAdvisorViewModel = viewModel(
        key = "ai_${user.uid}",
        factory = viewModelFactory {
          initializer { AiAdvisorViewModel() }
        }
      )
      AuthenticatedVaultShell(
        userEmail = user.email,
        viewModel = viewModel,
        aiAdvisorViewModel = aiAdvisorViewModel,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedVaultShell(
  userEmail: String?,
  viewModel: LedgerViewModel,
  aiAdvisorViewModel: AiAdvisorViewModel,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val preferences by viewModel.preferences.collectAsStateWithLifecycle()
  val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val balancesMasked by viewModel.balancesMasked.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

  var biometricStatus by remember { mutableStateOf(BiometricHelper.checkAvailability(context)) }
  var isVaultUnlocked by remember { mutableStateOf(false) }
  var lockErrorMessage by remember { mutableStateOf<String?>(null) }
  var lastStoppedAt by remember { mutableLongStateOf(0L) }
  var hasPromptedOnce by remember { mutableStateOf(false) }

  val triggerBiometricPrompt = remember(context) {
    {
      lockErrorMessage = null
      val activity = context.findFragmentActivity()
      val status = BiometricHelper.checkAvailability(context)
      biometricStatus = status
      if (status != BiometricStatus.AVAILABLE || activity == null) {
        lockErrorMessage = "No enrolled biometric or screen lock found on this device."
      } else {
        BiometricHelper.promptUnlock(
          activity = activity,
          onSuccess = {
            lockErrorMessage = null
            isVaultUnlocked = true
          },
          onError = { msg -> lockErrorMessage = msg },
          onCancelled = { lockErrorMessage = "Verification cancelled. Tap Unlock Vault to retry." },
        )
      }
    }
  }

  // Unlock automatically if user explicitly disabled biometric lock
  LaunchedEffect(preferences.biometricLockEnabled) {
    biometricStatus = BiometricHelper.checkAvailability(context)
    if (!preferences.biometricLockEnabled) {
      isVaultUnlocked = true
    } else if (!hasPromptedOnce && !isVaultUnlocked && biometricStatus == BiometricStatus.AVAILABLE) {
      hasPromptedOnce = true
      triggerBiometricPrompt()
    }
  }

  // Auto-lock on background return (with 2.5s grace period so biometric sheet doesn't re-lock itself)
  DisposableEffect(lifecycleOwner, preferences.biometricLockEnabled, preferences.autoLockOnBackground) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_STOP -> {
          lastStoppedAt = SystemClock.elapsedRealtime()
        }
        Lifecycle.Event.ON_START -> {
          biometricStatus = BiometricHelper.checkAvailability(context)
          val elapsed = if (lastStoppedAt > 0L) SystemClock.elapsedRealtime() - lastStoppedAt else 0L
          if (preferences.biometricLockEnabled && preferences.autoLockOnBackground && elapsed > 2500L) {
            isVaultUnlocked = false
            lockErrorMessage = null
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  if (!isVaultUnlocked && preferences.biometricLockEnabled) {
    BiometricLockScreen(
      userEmail = userEmail,
      biometricStatus = biometricStatus,
      errorMessage = lockErrorMessage,
      onUnlockClick = triggerBiometricPrompt,
      onContinueWithoutLock = { isVaultUnlocked = true },
      onSignOutClick = {
        signOutUser(credentialManager = credentialManager, scope = scope)
      },
    )
    return
  }

  var currentTab by remember { mutableStateOf(LedgerTab.OVERVIEW) }
  var secondaryDestination by remember { mutableStateOf<SecondaryDestination>(SecondaryDestination.None) }
  var activeSheet by remember { mutableStateOf<ActiveSheet>(ActiveSheet.None) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.messages.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  val loadedData = (dashboardState as? UiState.Success)?.data ?: LedgerDashboardData()

  // Handle secondary screens first
  when (val dest = secondaryDestination) {
    is SecondaryDestination.AiAdvisor -> {
      AiAdvisorScreen(
        data = loadedData,
        currency = preferences.currencyCode,
        viewModel = aiAdvisorViewModel,
        onBack = { secondaryDestination = SecondaryDestination.None },
      )
    }

    is SecondaryDestination.Settings -> {
      SettingsScreen(
        userEmail = userEmail,
        preferences = preferences,
        biometricStatus = biometricStatus,
        onBack = { secondaryDestination = SecondaryDestination.None },
        onToggleBiometric = { viewModel.setBiometricLockEnabled(it) },
        onToggleAutoLock = { viewModel.setAutoLockOnBackground(it) },
        onToggleHideBalances = { viewModel.setHideBalancesByDefault(it) },
        onSelectCurrency = { viewModel.setCurrencyCode(it) },
        onLockNow = {
          secondaryDestination = SecondaryDestination.None
          lockErrorMessage = null
          isVaultUnlocked = false
        },
        onSignOut = {
          signOutUser(credentialManager = credentialManager, scope = scope)
        },
      )
    }

    is SecondaryDestination.CardDetail -> {
      val card = loadedData.cards.firstOrNull { it.id == dest.cardId }
      if (card == null) {
        secondaryDestination = SecondaryDestination.None
      } else {
        val linkedAccount = loadedData.accounts.firstOrNull { it.id == card.linkedAccountId }
        CardDetailScreen(
          card = card,
          linkedAccount = linkedAccount,
          events = loadedData.events,
          currency = preferences.currencyCode,
          masked = balancesMasked,
          onBack = { secondaryDestination = SecondaryDestination.None },
          onEdit = { activeSheet = ActiveSheet.EditCard(card) },
          onDelete = {
            viewModel.deleteCard(card.id) {
              secondaryDestination = SecondaryDestination.None
            }
          },
          onLogInterest = {
            activeSheet = ActiveSheet.LogInterest(EventTargetType.CARD, card.id)
          },
          onOpenLinkedAccount = { acc ->
            secondaryDestination = SecondaryDestination.AccountDetail(acc.id)
          },
          onDeleteEvent = { ev -> viewModel.deleteInterestEvent(ev.id) },
        )
      }
    }

    is SecondaryDestination.AccountDetail -> {
      val account = loadedData.accounts.firstOrNull { it.id == dest.accountId }
      if (account == null) {
        secondaryDestination = SecondaryDestination.None
      } else {
        val linkedCards = loadedData.cards.filter { it.linkedAccountId == account.id }
        AccountDetailScreen(
          account = account,
          linkedCards = linkedCards,
          events = loadedData.events,
          currency = preferences.currencyCode,
          masked = balancesMasked,
          onBack = { secondaryDestination = SecondaryDestination.None },
          onEdit = { activeSheet = ActiveSheet.EditAccount(account) },
          onDelete = {
            viewModel.deleteAccount(account, linkedCards) {
              secondaryDestination = SecondaryDestination.None
            }
          },
          onLogInterest = {
            activeSheet = ActiveSheet.LogInterest(EventTargetType.ACCOUNT, account.id)
          },
          onOpenCard = { card ->
            secondaryDestination = SecondaryDestination.CardDetail(card.id)
          },
          onDeleteEvent = { ev -> viewModel.deleteInterestEvent(ev.id) },
        )
      }
    }

    SecondaryDestination.None -> {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        val primaryContent: @Composable () -> Unit = {
          Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
              TopAppBar(
                title = {
                  Text(
                    text = if (currentTab == LedgerTab.OVERVIEW) "CardLedger" else currentTab.label,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                  )
                },
                actions = {
                  IconButton(
                    onClick = { secondaryDestination = SecondaryDestination.AiAdvisor },
                    modifier = Modifier.testTag("open_ai_advisor_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.AutoAwesome,
                      contentDescription = "AI Interest Advisor",
                    )
                  }
                  IconButton(
                    onClick = { viewModel.toggleBalancesMasked() },
                    modifier = Modifier.testTag("toggle_privacy_eye"),
                  ) {
                    Icon(
                      imageVector = if (balancesMasked) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                      contentDescription = if (balancesMasked) "Show balances" else "Hide balances",
                    )
                  }
                  if (preferences.biometricLockEnabled) {
                    IconButton(
                      onClick = {
                        lockErrorMessage = null
                        isVaultUnlocked = false
                      },
                      modifier = Modifier.testTag("lock_vault_action"),
                    ) {
                      Icon(Icons.Rounded.Lock, contentDescription = "Lock vault")
                    }
                  }
                  IconButton(
                    onClick = { secondaryDestination = SecondaryDestination.Settings },
                    modifier = Modifier.testTag("open_settings_button"),
                  ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Security and settings")
                  }
                },
              )
            },
            bottomBar = {
              if (!isWide) {
                NavigationBar(
                  windowInsets = WindowInsets.navigationBars,
                ) {
                  LedgerTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                      selected = selected,
                      onClick = { currentTab = tab },
                      icon = {
                        Icon(
                          imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                          contentDescription = tab.label,
                        )
                      },
                      label = { Text(tab.label) },
                      modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                    )
                  }
                }
              }
            },
            floatingActionButton = {
              when (currentTab) {
                LedgerTab.CARDS -> FloatingActionButton(
                  onClick = { activeSheet = ActiveSheet.EditCard(null) },
                  modifier = Modifier.testTag("fab_add_card"),
                ) { Icon(Icons.Rounded.Add, contentDescription = "Add card") }

                LedgerTab.ACCOUNTS -> FloatingActionButton(
                  onClick = { activeSheet = ActiveSheet.EditAccount(null) },
                  modifier = Modifier.testTag("fab_add_account"),
                ) { Icon(Icons.Rounded.Add, contentDescription = "Add bank account") }

                LedgerTab.INTEREST -> FloatingActionButton(
                  onClick = { activeSheet = ActiveSheet.LogInterest() },
                  modifier = Modifier.testTag("fab_log_interest"),
                ) { Icon(Icons.Rounded.Add, contentDescription = "Log interest") }

                LedgerTab.OVERVIEW -> Unit
              }
            },
          ) { innerPadding ->
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
              contentAlignment = Alignment.TopCenter,
            ) {
              when (val state = dashboardState) {
                UiState.Loading -> {
                  Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(34.dp))
                    Text("Syncing your ledger…", style = MaterialTheme.typography.bodyMedium)
                  }
                }

                is UiState.Error -> {
                  Column(
                    modifier = Modifier
                      .align(Alignment.Center)
                      .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text("Couldn't sync ledger", style = MaterialTheme.typography.titleLarge)
                    Text(
                      state.message,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                is UiState.Success -> {
                  AnimatedContent(
                    targetState = currentTab,
                    label = "tab_content",
                    modifier = Modifier.widthIn(max = 760.dp),
                  ) { tab ->
                    when (tab) {
                      LedgerTab.OVERVIEW -> OverviewScreen(
                        data = state.data,
                        currency = preferences.currencyCode,
                        masked = balancesMasked,
                        onAddCard = { activeSheet = ActiveSheet.EditCard(null) },
                        onAddAccount = { activeSheet = ActiveSheet.EditAccount(null) },
                        onLogInterest = { activeSheet = ActiveSheet.LogInterest() },
                        onOpenCard = { card -> secondaryDestination = SecondaryDestination.CardDetail(card.id) },
                        onOpenAccount = { acc -> secondaryDestination = SecondaryDestination.AccountDetail(acc.id) },
                        onOpenInterestTab = { currentTab = LedgerTab.INTEREST },
                        onOpenAiAdvisor = { secondaryDestination = SecondaryDestination.AiAdvisor },
                      )

                      LedgerTab.CARDS -> CardsScreen(
                        cards = state.data.cards,
                        accounts = state.data.accounts,
                        currency = preferences.currencyCode,
                        masked = balancesMasked,
                        onAddCard = { activeSheet = ActiveSheet.EditCard(null) },
                        onCardClick = { card -> secondaryDestination = SecondaryDestination.CardDetail(card.id) },
                      )

                      LedgerTab.ACCOUNTS -> AccountsScreen(
                        accounts = state.data.accounts,
                        cards = state.data.cards,
                        currency = preferences.currencyCode,
                        masked = balancesMasked,
                        onAddAccount = { activeSheet = ActiveSheet.EditAccount(null) },
                        onAccountClick = { acc -> secondaryDestination = SecondaryDestination.AccountDetail(acc.id) },
                        onCardClick = { card -> secondaryDestination = SecondaryDestination.CardDetail(card.id) },
                      )

                      LedgerTab.INTEREST -> InterestHubScreen(
                        data = state.data,
                        currency = preferences.currencyCode,
                        masked = balancesMasked,
                        onLogInterest = { activeSheet = ActiveSheet.LogInterest() },
                        onDeleteEvent = { ev -> viewModel.deleteInterestEvent(ev.id) },
                      )
                    }
                  }
                }
              }
            }
          }
        }

        if (isWide) {
          Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
              modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
              LedgerTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label) },
                )
              }
            }
            Box(modifier = Modifier.weight(1f)) {
              primaryContent()
            }
          }
        } else {
          primaryContent()
        }
      }
    }
  }

  // Modal Sheets
  when (val sheet = activeSheet) {
    ActiveSheet.None -> Unit
    is ActiveSheet.EditAccount -> AccountEditorSheet(
      initial = sheet.account,
      isSaving = isSaving,
      onDismiss = { activeSheet = ActiveSheet.None },
      onSave = { account ->
        viewModel.saveAccount(account) { success ->
          if (success) activeSheet = ActiveSheet.None
        }
      },
    )

    is ActiveSheet.EditCard -> CardEditorSheet(
      initial = sheet.card,
      accounts = loadedData.accounts,
      isSaving = isSaving,
      onDismiss = { activeSheet = ActiveSheet.None },
      onSave = { card ->
        viewModel.saveCard(card) { success ->
          if (success) activeSheet = ActiveSheet.None
        }
      },
    )

    is ActiveSheet.LogInterest -> LogInterestSheet(
      accounts = loadedData.accounts,
      cards = loadedData.cards,
      preselectedTargetType = sheet.targetType,
      preselectedTargetId = sheet.targetId,
      isSaving = isSaving,
      onDismiss = { activeSheet = ActiveSheet.None },
      onSave = { event ->
        viewModel.logInterestEvent(event) { success ->
          if (success) activeSheet = ActiveSheet.None
        }
      },
    )
  }
}
