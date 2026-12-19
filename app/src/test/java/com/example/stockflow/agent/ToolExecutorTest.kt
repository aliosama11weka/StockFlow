package com.example.stockflow.agent

import com.example.stockflow.Product
import com.example.stockflow.StockMovementType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolExecutorTest {

    private fun seedProducts(): List<Product> = listOf(
        Product(
            id = 1,
            name = "Classic Tee",
            sku = "TS-001",
            category = "T-Shirts",
            color = "White",
            size = "M",
            quantity = 6,
            sellingPrice = 350.0,
            isFavorite = false
        ),
        Product(
            id = 2,
            name = "Winter Parka",
            sku = "JK-002",
            category = "Jackets",
            color = "Olive",
            size = "L",
            quantity = 2,
            sellingPrice = 1600.0,
            isFavorite = true
        )
    )

    @Test
    fun listProducts_filtersByCategoryAndLowStock() = runTest {
        val repo = FakeProductRepository(seedProducts())
        val executor = ToolExecutor(repo, FakeStockMovementRepository())

        val lowStockOnly = executor.execute(
            ToolCall(StockAgentTools.LIST_PRODUCTS, mapOf("low_stock_only" to true))
        )
        assertTrue(lowStockOnly.contains("Winter Parka"))
        assertFalse(lowStockOnly.contains("Classic Tee"))

        val tShirts = executor.execute(
            ToolCall(StockAgentTools.LIST_PRODUCTS, mapOf("category" to "T-Shirts"))
        )
        assertTrue(tShirts.contains("Classic Tee"))
        assertFalse(tShirts.contains("Winter Parka"))
    }

    @Test
    fun addProduct_createsValidItemAndRejectsDuplicateSku() = runTest {
        val repo = FakeProductRepository(seedProducts())
        val executor = ToolExecutor(repo, FakeStockMovementRepository())

        val created = executor.execute(
            ToolCall(
                StockAgentTools.ADD_PRODUCT,
                mapOf(
                    "name" to "Linen Shirt",
                    "sku" to "SH-010",
                    "category" to "Shirts",
                    "color" to "Beige",
                    "size" to "L",
                    "quantity" to 10,
                    "selling_price" to 620.0
                )
            )
        )
        assertTrue(created.startsWith("Added product 'Linen Shirt'"))
        assertEquals(3, repo.getCountOnce())

        val duplicate = executor.execute(
            ToolCall(
                StockAgentTools.ADD_PRODUCT,
                mapOf(
                    "name" to "Duplicate Shirt",
                    "sku" to "TS-001",
                    "category" to "T-Shirts",
                    "color" to "White",
                    "size" to "M",
                    "quantity" to 4,
                    "selling_price" to 300.0
                )
            )
        )
        assertTrue(duplicate.startsWith("Error: SKU 'TS-001'"))
    }

    @Test
    fun adjustStock_recordsMovementTriggersLowStockCallbackAndGuardsOverdraft() = runTest {
        val repo = FakeProductRepository(seedProducts())
        val movementRepo = FakeStockMovementRepository()
        val alerts = mutableListOf<String>()
        val executor = ToolExecutor(repo, movementRepo) { alerts.add(it.sku) }

        val outRes = executor.execute(
            ToolCall(
                StockAgentTools.ADJUST_STOCK,
                mapOf("sku" to "TS-001", "type" to StockMovementType.OUT, "quantity" to 3, "note" to "Order #14")
            )
        )
        assertTrue(outRes.contains("6 -> 3 units"))
        assertEquals(listOf("TS-001"), alerts)
        assertEquals(1, movementRepo.recorded.size)
        assertEquals(StockMovementType.OUT, movementRepo.recorded.first().type)

        val overdraft = executor.execute(
            ToolCall(
                StockAgentTools.ADJUST_STOCK,
                mapOf("sku" to "TS-001", "type" to StockMovementType.OUT, "quantity" to 10)
            )
        )
        assertTrue(overdraft.startsWith("Error: Insufficient stock"))
    }

    @Test
    fun updatePriceToggleFavoriteAndDelete_updateRepository() = runTest {
        val repo = FakeProductRepository(seedProducts())
        val executor = ToolExecutor(repo, FakeStockMovementRepository())

        val priceMsg = executor.execute(
            ToolCall(StockAgentTools.UPDATE_PRICE, mapOf("sku" to "TS-001", "selling_price" to 399.0))
        )
        assertTrue(priceMsg.contains("Updated price"))
        assertEquals(399.0, repo.getByIdOnce(1)!!.sellingPrice, 0.001)

        val favMsg = executor.execute(
            ToolCall(StockAgentTools.TOGGLE_FAVORITE, mapOf("product_id" to 1, "is_favorite" to true))
        )
        assertTrue(favMsg.contains("Marked"))
        assertTrue(repo.getByIdOnce(1)!!.isFavorite)

        val delMsg = executor.execute(
            ToolCall(StockAgentTools.DELETE_PRODUCT, mapOf("sku" to "JK-002"))
        )
        assertTrue(delMsg.contains("Deleted product 'Winter Parka'"))
        assertEquals(1, repo.getCountOnce())
    }
}
