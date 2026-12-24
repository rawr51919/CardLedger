package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.LedgerAiService
import com.example.data.ai.PortfolioInsightReport
import com.example.data.model.CurrencyCode
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AiAdvisorVM"

sealed interface InsightUiState {
  data object Idle : InsightUiState
  data object Loading : InsightUiState
  data class Success(val report: PortfolioInsightReport) : InsightUiState
  data class Error(val message: String) : InsightUiState
}

data class AdvisorChatMessage(
  val id: String,
  val isUser: Boolean,
  val text: String,
  val isStreaming: Boolean = false,
)

class AiAdvisorViewModel(
  private val aiService: LedgerAiService = LedgerAiService(),
) : ViewModel() {

  private val _insightState = MutableStateFlow<InsightUiState>(InsightUiState.Idle)
  val insightState: StateFlow<InsightUiState> = _insightState.asStateFlow()

  private val _messages = MutableStateFlow<List<AdvisorChatMessage>>(emptyList())
  val messages: StateFlow<List<AdvisorChatMessage>> = _messages.asStateFlow()

  private val _isChatBusy = MutableStateFlow(false)
  val isChatBusy: StateFlow<Boolean> = _isChatBusy.asStateFlow()

  private val _chatError = MutableStateFlow<String?>(null)
  val chatError: StateFlow<String?> = _chatError.asStateFlow()

  private val rawHistory = mutableListOf<Content>()
  private var messageSeq = 0L

  fun analyzePortfolio(data: LedgerDashboardData, currency: CurrencyCode) {
    if (_insightState.value is InsightUiState.Loading) return
    viewModelScope.launch {
      _insightState.value = InsightUiState.Loading
      try {
        val report = aiService.generatePortfolioInsight(data, currency)
        _insightState.value = InsightUiState.Success(report)
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Portfolio insight timed out after fallback", e)
        _insightState.value = InsightUiState.Error("Analysis timed out. Please try again.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Portfolio insight failed", e)
        _insightState.value = InsightUiState.Error(
          e.localizedMessage ?: "Couldn't generate AI insights right now."
        )
      }
    }
  }

  fun sendQuestion(question: String, data: LedgerDashboardData, currency: CurrencyCode) {
    val trimmed = question.trim()
    if (trimmed.isEmpty() || _isChatBusy.value) return

    val userMsgId = "u_${++messageSeq}"
    val modelMsgId = "m_${++messageSeq}"
    _chatError.value = null
    _isChatBusy.value = true
    _messages.value = _messages.value +
      AdvisorChatMessage(id = userMsgId, isUser = true, text = trimmed) +
      AdvisorChatMessage(id = modelMsgId, isUser = false, text = "", isStreaming = true)

    viewModelScope.launch {
      try {
        val reply = aiService.streamChatReply(
          data = data,
          currency = currency,
          history = rawHistory.toList(),
          userMessage = trimmed,
          onPartialText = { partial ->
            _messages.value = _messages.value.map { msg ->
              if (msg.id == modelMsgId) msg.copy(text = partial, isStreaming = true) else msg
            }
          }
        )
        if (reply.isNotBlank()) {
          rawHistory.add(content("user") { text(trimmed) })
          rawHistory.add(content("model") { text(reply) })
          _messages.value = _messages.value.map { msg ->
            if (msg.id == modelMsgId) msg.copy(text = reply, isStreaming = false) else msg
          }
        } else {
          removeStreamingPlaceholder(modelMsgId)
          _chatError.value = "The model returned an empty response. Please try again."
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Advisor chat timed out after fallback", e)
        removeStreamingPlaceholder(modelMsgId)
        _chatError.value = "Response timed out. Please try again."
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Advisor chat failed", e)
        removeStreamingPlaceholder(modelMsgId)
        _chatError.value = e.localizedMessage ?: "Couldn't reach Gemini right now."
      } finally {
        _isChatBusy.value = false
      }
    }
  }

  private fun removeStreamingPlaceholder(modelMsgId: String) {
    _messages.value = _messages.value.filterNot { it.id == modelMsgId && it.text.isBlank() }
      .map { msg -> if (msg.id == modelMsgId) msg.copy(isStreaming = false) else msg }
  }

  fun clearChat() {
    rawHistory.clear()
    _messages.value = emptyList()
    _chatError.value = null
  }
}
