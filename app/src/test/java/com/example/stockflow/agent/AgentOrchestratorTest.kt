package com.example.stockflow.agent

import com.example.stockflow.Product
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class AgentOrchestratorTest {

    private val fixedClock: Clock = Clock.fixed(Instant.parse("2026-06-15T10:00:00Z"), ZoneOffset.UTC)

    private fun sampleRepo(): FakeProductRepository = FakeProductRepository(
        listOf(
            Product(
                id = 1,
                name = "Classic Tee",
                sku = "TS-001",
                category = "T-Shirts",
                color = "White",
                size = "M",
                quantity = 5,
                sellingPrice = 350.0
            )
        )
    )

    @Test
    fun run_executesToolCallThenReturnsModelSummary() = runTest {
        val repo = sampleRepo()
        val movementRepo = FakeStockMovementRepository()
        val executor = ToolExecutor(repo, movementRepo)

        var step = 0
        val llm = FakeLlmClient { _, _, _ ->
            if (step++ == 0) {
                LlmResponse.ToolCalls(
                    listOf(
                        ToolCall(
                            StockAgentTools.ADJUST_STOCK,
                            mapOf("sku" to "TS-001", "type" to "IN", "quantity" to 4)
                        )
                    )
                )
            } else {
                LlmResponse.Text("Added 4 units to TS-001. Total is now 9.")
            }
        }

        val orchestrator = AgentOrchestrator(llm, executor, clock = fixedClock)
        val result = orchestrator.run("Add 4 units to TS-001")

        assertTrue(result is AgentResult.Text)
        assertEquals("Added 4 units to TS-001. Total is now 9.", (result as AgentResult.Text).message)
        assertEquals(9, repo.getByIdOnce(1)!!.quantity)
        assertEquals(1, movementRepo.recorded.size)
    }

    @Test
    fun deleteProduct_requiresConfirmationAndHonorsApproveOrCancel() = runTest {
        val repo = sampleRepo()
        val executor = ToolExecutor(repo, FakeStockMovementRepository())

        var turn = 0
        val llm = FakeLlmClient { _, _, _ ->
            if (turn++ == 0) {
                LlmResponse.ToolCalls(
                    listOf(ToolCall(StockAgentTools.DELETE_PRODUCT, mapOf("sku" to "TS-001")))
                )
            } else {
                LlmResponse.Text("Completed request.")
            }
        }

        val orchestrator = AgentOrchestrator(llm, executor, clock = fixedClock)
        val first = orchestrator.run("Delete TS-001")
        assertTrue(first is AgentResult.NeedsConfirmation)
        val pending = (first as AgentResult.NeedsConfirmation).action

        val cancelled = orchestrator.confirm(pending, approved = false)
        assertTrue(cancelled is AgentResult.Text)
        assertNotNull(repo.getByIdOnce(1))

        turn = 0
        val second = orchestrator.run("Delete TS-001")
        val pendingApprove = (second as AgentResult.NeedsConfirmation).action
        val approved = orchestrator.confirm(pendingApprove, approved = true)
        assertTrue(approved is AgentResult.Text)
        assertNull(repo.getByIdOnce(1))
    }

    @Test
    fun run_returnsErrorWhenMaxStepsExceeded() = runTest {
        val executor = ToolExecutor(sampleRepo(), FakeStockMovementRepository())
        val infiniteToolsLlm = FakeLlmClient { _, _, _ ->
            LlmResponse.ToolCalls(listOf(ToolCall(StockAgentTools.GET_INVENTORY_SUMMARY)))
        }
        val orchestrator = AgentOrchestrator(infiniteToolsLlm, executor, clock = fixedClock, maxSteps = 2)

        val result = orchestrator.run("Loop")
        assertTrue(result is AgentResult.Error)
    }
}
