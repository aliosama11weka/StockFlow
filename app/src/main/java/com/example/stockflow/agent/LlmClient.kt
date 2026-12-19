package com.example.stockflow.agent

sealed class LlmMessage {
    data class User(val text: String) : LlmMessage()
    data class ModelText(val text: String) : LlmMessage()
    data class ModelToolCalls(val calls: List<ToolCall>) : LlmMessage()
    data class ToolResult(
        val name: String,
        val result: String,
        val callId: String? = null
    ) : LlmMessage()
}

sealed class LlmResponse {
    data class Text(val content: String) : LlmResponse()
    data class ToolCalls(val calls: List<ToolCall>) : LlmResponse()
    data class Error(val message: String) : LlmResponse()
}

interface LlmClient {
    suspend fun generate(
        systemPrompt: String,
        messages: List<LlmMessage>,
        tools: List<ToolDefinition>
    ): LlmResponse
}
