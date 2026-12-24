package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.AdvisorActionItem
import com.example.data.ai.PortfolioInsightReport
import com.example.data.model.CurrencyCode
import com.example.ui.theme.CardLedgerThemeExtras
import com.example.ui.theme.FinancialNumberStyle
import com.example.ui.viewmodel.AdvisorChatMessage
import com.example.ui.viewmodel.AiAdvisorViewModel
import com.example.ui.viewmodel.InsightUiState
import com.example.ui.viewmodel.LedgerDashboardData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAdvisorScreen(
  data: LedgerDashboardData,
  currency: CurrencyCode,
  viewModel: AiAdvisorViewModel,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val insightState by viewModel.insightState.collectAsStateWithLifecycle()
  val messages by viewModel.messages.collectAsStateWithLifecycle()
  val isChatBusy by viewModel.isChatBusy.collectAsStateWithLifecycle()
  val chatError by viewModel.chatError.collectAsStateWithLifecycle()

  var draft by remember { mutableStateOf("") }
  val listState = rememberLazyListState()
  val extras = CardLedgerThemeExtras.colors

  LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1)
    }
  }

  val sendAction = {
    val text = draft.trim()
    if (text.isNotEmpty() && !isChatBusy) {
      draft = ""
      viewModel.sendQuestion(text, data, currency)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = extras.champagne,
              modifier = Modifier.size(20.dp),
            )
            Text("Interest Advisor")
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("ai_advisor_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (messages.isNotEmpty()) {
            IconButton(
              onClick = { viewModel.clearChat() },
              modifier = Modifier.testTag("ai_advisor_clear_chat"),
            ) {
              Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear conversation")
            }
          }
        },
      )
    },
    bottomBar = {
      Surface(
        tonalElevation = 3.dp,
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .imePadding(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (messages.isEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(
                "Which card costs me the most?",
                "How much can I earn moving cash to HYSA?",
                "Avalanche vs snowball for my cards",
              ).forEach { suggestion ->
                SuggestionChip(
                  onClick = {
                    if (!isChatBusy) viewModel.sendQuestion(suggestion, data, currency)
                  },
                  label = { Text(suggestion, maxLines = 1) },
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = draft,
              onValueChange = { draft = it.take(400) },
              placeholder = { Text("Ask about your rates, cards, or payoff…") },
              singleLine = false,
              maxLines = 3,
              shape = RoundedCornerShape(22.dp),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
              keyboardActions = KeyboardActions(onSend = { sendAction() }),
              modifier = Modifier
                .weight(1f)
                .testTag("ai_question_input"),
            )
            FilledIconButton(
              onClick = sendAction,
              enabled = draft.isNotBlank() && !isChatBusy,
              modifier = Modifier
                .size(50.dp)
                .testTag("ai_send_button"),
            ) {
              if (isChatBusy) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send question")
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Structured Portfolio Insight Card
      item {
        PortfolioInsightCard(
          state = insightState,
          onAnalyze = { viewModel.analyzePortfolio(data, currency) },
        )
      }

      if (messages.isNotEmpty()) {
        item {
          Text(
            text = "Conversation",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        items(messages, key = { it.id }) { msg ->
          ChatBubble(message = msg)
        }
      }

      if (chatError != null) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = extras.payingContainer,
          ) {
            Text(
              text = chatError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = extras.paying,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      item {
        Text(
          text = "Estimates are generated from your tracked balances and rates (no last-4 digits or credentials sent) and are for educational purposes only.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      item { Spacer(Modifier.height(8.dp)) }
    }
  }
}

@Composable
private fun PortfolioInsightCard(
  state: InsightUiState,
  onAnalyze: () -> Unit,
) {
  val extras = CardLedgerThemeExtras.colors

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(Brush.linearGradient(listOf(extras.heroStart, extras.heroEnd)))
      .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
      .padding(18.dp),
  ) {
    when (state) {
      InsightUiState.Idle -> {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0xFFE5C878).copy(alpha = 0.22f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFE5C878),
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = "Smart Interest Brief",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
            )
          }
          Text(
            text = "Analyze your bank APY yields, credit APR costs, and utilization to get ranked next steps tailored to your ledger.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFC5DBD3),
          )
          Button(
            onClick = onAnalyze,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFF34D399),
              contentColor = Color(0xFF032118),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("analyze_portfolio_button"),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Analyze My Interest Flow", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          }
        }
      }

      InsightUiState.Loading -> {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            color = Color(0xFF6EE7B7),
            strokeWidth = 2.5.dp,
          )
          Column {
            Text(
              "Analyzing your balances & rates…",
              style = MaterialTheme.typography.titleSmall,
              color = Color.White,
            )
            Text(
              "Comparing earning APY against card APR costs",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFB3CBC2),
            )
          }
        }
      }

      is InsightUiState.Error -> {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Couldn't complete analysis",
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFFFBAC2),
          )
          Text(
            text = state.message,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
          )
          Button(
            onClick = onAnalyze,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color.White.copy(alpha = 0.16f),
              contentColor = Color.White,
            ),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Try Again")
          }
        }
      }

      is InsightUiState.Success -> {
        InsightReportContent(report = state.report, onRefresh = onAnalyze)
      }
    }
  }
}

@Composable
private fun InsightReportContent(
  report: PortfolioInsightReport,
  onRefresh: () -> Unit,
) {
  val verdictColor = when (report.verdict) {
    "POSITIVE" -> Color(0xFF6EE7B7)
    "NEGATIVE" -> Color(0xFFFFA5B0)
    else -> Color(0xFFE5C878)
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(verdictColor.copy(alpha = 0.18f))
          .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        Text(
          text = report.verdict.replace('_', ' '),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = verdictColor,
        )
      }
      IconButton(onClick = onRefresh) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = "Refresh analysis",
          tint = Color.White.copy(alpha = 0.85f),
        )
      }
    }

    Text(
      text = report.headline,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
      color = Color.White,
    )

    report.priorityActions.forEach { action ->
      ActionItemCard(action)
    }

    if (report.watchouts.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Watchouts",
          style = MaterialTheme.typography.labelMedium,
          color = Color(0xFFE5C878),
        )
        report.watchouts.forEach { item ->
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = Color(0xFFE5C878),
              modifier = Modifier
                .padding(top = 2.dp)
                .size(14.dp),
            )
            Text(
              text = item,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.86f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ActionItemCard(action: AdvisorActionItem) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = Color.Black.copy(alpha = 0.24f),
    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = action.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
          modifier = Modifier.weight(1f),
        )
        if (action.estimatedMonthlyImpact.isNotBlank()) {
          Spacer(Modifier.width(8.dp))
          Text(
            text = action.estimatedMonthlyImpact,
            style = FinancialNumberStyle.copy(fontSize = 11.5.sp),
            color = Color(0xFF6EE7B7),
          )
        }
      }
      Text(
        text = action.rationale,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFFC5DBD3),
      )
    }
  }
}

@Composable
private fun ChatBubble(message: AdvisorChatMessage) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (message.isUser) 18.dp else 4.dp,
        bottomEnd = if (message.isUser) 4.dp else 18.dp,
      ),
      color = if (message.isUser) {
        MaterialTheme.colorScheme.primary
      } else {
        MaterialTheme.colorScheme.surface
      },
      border = if (message.isUser) null else {
        androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      },
      modifier = Modifier.widthIn(max = 310.dp),
    ) {
      Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
        if (message.text.isBlank() && message.isStreaming) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
          Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (message.isUser) {
              MaterialTheme.colorScheme.onPrimary
            } else {
              MaterialTheme.colorScheme.onSurface
            },
          )
        }
      }
    }
  }
}
