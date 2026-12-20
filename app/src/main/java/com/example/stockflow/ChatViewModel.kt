package com.example.stockflow

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.stockflow.agent.AgentOrchestrator
import com.example.stockflow.agent.AgentResult
import com.example.stockflow.agent.GeminiClient
import com.example.stockflow.agent.LlmMessage
import com.example.stockflow.agent.PendingAction
import com.example.stockflow.agent.ToolExecutor
import com.example.stockflow.data.RoomProductRepository
import com.example.stockflow.data.RoomStockMovementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ChatSender {
    USER,
    ASSISTANT,
    ERROR
}

data class ChatMessage(
    val id: Long,
    val sender: ChatSender,
    val text: String
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val pendingConfirmation: PendingAction? = null,
    val errorMessage: String? = null
)

class ChatViewModel(
    private val orchestrator: AgentOrchestrator,
    private val historyLimit: Int = 20
) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private val llmHistory = mutableListOf<LlmMessage>()
    private var nextMessageId = 1L

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _state.value.isLoading || _state.value.pendingConfirmation != null) {
            return
        }

        val userMsg = ChatMessage(id = nextMessageId++, sender = ChatSender.USER, text = text)
        val historySnapshot = llmHistory.takeLast(historyLimit)
        _state.update {
            it.copy(
                messages = it.messages + userMsg,
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val result = orchestrator.run(text, historySnapshot)
            handleAgentResult(result, pendingUserText = text)
        }
    }

    fun confirmPendingAction(approved: Boolean) {
        val action = _state.value.pendingConfirmation ?: return
        _state.update {
            it.copy(
                isLoading = true,
                pendingConfirmation = null,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val result = orchestrator.confirm(action, approved)
            handleAgentResult(result, pendingUserText = null)
        }
    }

    fun clearChat() {
        llmHistory.clear()
        _state.value = ChatUiState()
    }

    private fun handleAgentResult(result: AgentResult, pendingUserText: String?) {
        when (result) {
            is AgentResult.Text -> {
                if (pendingUserText != null) {
                    llmHistory.add(LlmMessage.User(pendingUserText))
                }
                llmHistory.add(LlmMessage.ModelText(result.message))
                val replyMsg = ChatMessage(
                    id = nextMessageId++,
                    sender = ChatSender.ASSISTANT,
                    text = result.message
                )
                _state.update {
                    it.copy(
                        messages = it.messages + replyMsg,
                        isLoading = false,
                        pendingConfirmation = null,
                        errorMessage = null
                    )
                }
            }

            is AgentResult.NeedsConfirmation -> {
                if (pendingUserText != null) {
                    llmHistory.add(LlmMessage.User(pendingUserText))
                }
                _state.update {
                    it.copy(
                        isLoading = false,
                        pendingConfirmation = result.action
                    )
                }
            }

            is AgentResult.Error -> {
                val errorMsg = ChatMessage(
                    id = nextMessageId++,
                    sender = ChatSender.ERROR,
                    text = result.message
                )
                _state.update {
                    it.copy(
                        messages = it.messages + errorMsg,
                        isLoading = false,
                        pendingConfirmation = null,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    class Factory(
        private val app: Application,
        private val apiKey: String = BuildConfig.GEMINI_API_KEY
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
                val dao = AppDatabase.getDatabase(app).appDao()
                val executor = ToolExecutor(
                    productRepository = RoomProductRepository(dao),
                    movementRepository = RoomStockMovementRepository(dao),
                    onLowStockAlert = { RestockScheduler.scheduleCheck(app, delaySeconds = 1L) }
                )
                val orchestrator = AgentOrchestrator(
                    llmClient = GeminiClient(apiKey = apiKey),
                    toolExecutor = executor
                )
                return ChatViewModel(orchestrator) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
