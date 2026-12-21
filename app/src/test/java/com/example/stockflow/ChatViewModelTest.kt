package com.example.stockflow

import com.example.stockflow.agent.AgentOrchestrator
import com.example.stockflow.agent.FakeLlmClient
import com.example.stockflow.agent.FakeProductRepository
import com.example.stockflow.agent.FakeStockMovementRepository
import com.example.stockflow.agent.LlmResponse
import com.example.stockflow.agent.StockAgentTools
import com.example.stockflow.agent.ToolCall
import com.example.stockflow.agent.ToolExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun sendMessage_appendsUserAndAssistantReplies() = runTest {
        val repo = FakeProductRepository()
        val executor = ToolExecutor(repo, FakeStockMovementRepository())
        val llm = FakeLlmClient { _, _, _ -> LlmResponse.Text("You have 0 products.") }
        val vm = ChatViewModel(AgentOrchestrator(llm, executor))

        vm.sendMessage("   ")
        assertTrue(vm.state.value.messages.isEmpty())

        vm.sendMessage("How many items do we have?")
        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals(2, state.messages.size)
        assertEquals(ChatSender.USER, state.messages[0].sender)
        assertEquals(ChatSender.ASSISTANT, state.messages[1].sender)
        assertEquals("You have 0 products.", state.messages[1].text)
    }

    @Test
    fun destructiveAction_exposesPendingConfirmationAndClearsOnDecision() = runTest {
        val product = Product(
            id = 5,
            name = "Slim Jeans",
            sku = "PT-005",
            category = "Pants",
            color = "Blue",
            size = "L",
            quantity = 3,
            sellingPrice = 780.0
        )
        val repo = FakeProductRepository(listOf(product))
        val executor = ToolExecutor(repo, FakeStockMovementRepository())

        var turn = 0
        val llm = FakeLlmClient { _, _, _ ->
            if (turn++ == 0) {
                LlmResponse.ToolCalls(
                    listOf(ToolCall(StockAgentTools.DELETE_PRODUCT, mapOf("sku" to "PT-005")))
                )
            } else {
                LlmResponse.Text("Deleted PT-005 cleanly.")
            }
        }
        val vm = ChatViewModel(AgentOrchestrator(llm, executor))

        vm.sendMessage("Delete PT-005")
        advanceUntilIdle()

        assertNotNull(vm.state.value.pendingConfirmation)
        vm.confirmPendingAction(approved = true)
        advanceUntilIdle()

        assertNull(vm.state.value.pendingConfirmation)
        assertNull(repo.getByIdOnce(5))
        assertEquals("Deleted PT-005 cleanly.", vm.state.value.messages.last().text)

        vm.clearChat()
        assertTrue(vm.state.value.messages.isEmpty())
    }
}
