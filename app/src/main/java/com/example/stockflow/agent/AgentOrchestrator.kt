package com.example.stockflow.agent

import java.time.Clock
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class PendingAction(
    val toolCall: ToolCall,
    val description: String,
    internal val remainingCalls: List<ToolCall> = emptyList(),
    internal val messages: List<LlmMessage> = emptyList(),
    internal val step: Int = 0
)

sealed class AgentResult {
    data class Text(val message: String) : AgentResult()
    data class NeedsConfirmation(val action: PendingAction) : AgentResult()
    data class Error(val message: String) : AgentResult()
}

class AgentOrchestrator(
    private val llmClient: LlmClient,
    private val toolExecutor: ToolExecutor,
    private val tools: List<ToolDefinition> = StockAgentTools.all,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val maxSteps: Int = DEFAULT_MAX_STEPS
) {

    suspend fun run(userMessage: String, history: List<LlmMessage> = emptyList()): AgentResult {
        if (userMessage.isBlank()) {
            return AgentResult.Error("Please enter a message.")
        }
        val messages = history.toMutableList().apply {
            add(LlmMessage.User(userMessage))
        }
        return runLoop(messages, startStep = 0)
    }

    suspend fun confirm(action: PendingAction, approved: Boolean): AgentResult {
        val messages = action.messages.toMutableList()
        val resultText = if (approved) {
            toolExecutor.execute(action.toolCall)
        } else {
            "User cancelled '${action.toolCall.name}'."
        }
        messages.add(LlmMessage.ToolResult(action.toolCall.name, resultText, callId = action.toolCall.id))

        for ((index, nextCall) in action.remainingCalls.withIndex()) {
            if (StockAgentTools.requiresConfirmation(nextCall.name)) {
                return AgentResult.NeedsConfirmation(
                    PendingAction(
                        toolCall = nextCall,
                        description = describeAction(nextCall),
                        remainingCalls = action.remainingCalls.drop(index + 1),
                        messages = messages.toList(),
                        step = action.step
                    )
                )
            }
            val nextResult = toolExecutor.execute(nextCall)
            messages.add(LlmMessage.ToolResult(nextCall.name, nextResult, callId = nextCall.id))
        }

        return runLoop(messages, startStep = action.step + 1)
    }

    private suspend fun runLoop(messages: MutableList<LlmMessage>, startStep: Int): AgentResult {
        val systemPrompt = buildSystemPrompt()

        for (step in startStep until maxSteps) {
            when (val response = llmClient.generate(systemPrompt, messages, tools)) {
                is LlmResponse.Text -> return AgentResult.Text(response.content)
                is LlmResponse.Error -> return AgentResult.Error(response.message)
                is LlmResponse.ToolCalls -> {
                    messages.add(LlmMessage.ModelToolCalls(response.calls))
                    for ((index, call) in response.calls.withIndex()) {
                        if (StockAgentTools.requiresConfirmation(call.name)) {
                            return AgentResult.NeedsConfirmation(
                                PendingAction(
                                    toolCall = call,
                                    description = describeAction(call),
                                    remainingCalls = response.calls.drop(index + 1),
                                    messages = messages.toList(),
                                    step = step
                                )
                            )
                        }
                        val result = toolExecutor.execute(call)
                        messages.add(LlmMessage.ToolResult(call.name, result, callId = call.id))
                    }
                }
            }
        }

        return AgentResult.Error("Reached maximum steps ($maxSteps) without a final response.")
    }

    internal fun buildSystemPrompt(): String {
        val now = ZonedDateTime.now(clock).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        return """
            You are StockFlow AI Assistant, an inventory management agent embedded in the StockFlow Android app.
            Current time: $now
            Currency: EGP
            Low stock threshold: 5 or fewer units.

            Use the provided tools to inspect products, summarize inventory, add new clothing items, perform Stock In / Stock Out movements, update prices, toggle favorites, and delete products.
            Never allow stock to go negative. Always verify SKUs or product IDs using list_products before updating or deleting if not provided.
            Be concise and confirm actions strictly based on tool results.
        """.trimIndent()
    }

    private fun describeAction(call: ToolCall): String = when (call.name) {
        StockAgentTools.DELETE_PRODUCT -> {
            val target = call.arguments["sku"] ?: call.arguments["product_id"]
            "Permanently delete product '$target' from inventory?"
        }
        else -> "Confirm executing '${call.name}' with ${call.arguments}?"
    }

    companion object {
        const val DEFAULT_MAX_STEPS = 5
    }
}
