package com.example.stockflow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InventoryLogicTest {

    private val sampleProducts = listOf(
        Product(
            id = 1,
            name = "Classic Tee",
            sku = "TS-001",
            category = "T-Shirts",
            color = "White",
            size = "M",
            quantity = 12,
            sellingPrice = 300.0,
            isFavorite = true
        ),
        Product(
            id = 2,
            name = "Fleece Hoodie",
            sku = "HD-001",
            category = "Hoodies",
            color = "Black",
            size = "L",
            quantity = 3,
            sellingPrice = 800.0,
            isFavorite = false
        ),
        Product(
            id = 3,
            name = "Denim Jacket",
            sku = "JK-001",
            category = "Jackets",
            color = "Indigo",
            size = "XL",
            quantity = 0,
            sellingPrice = 1500.0,
            isFavorite = true
        )
    )

    @Test
    fun stockStatusAndBadges_reflectThresholds() {
        assertEquals(StockStatus.OUT_OF_STOCK, InventoryLogic.stockStatus(0))
        assertEquals(StockStatus.LOW_STOCK, InventoryLogic.stockStatus(5))
        assertEquals(StockStatus.IN_STOCK, InventoryLogic.stockStatus(6))

        assertEquals("Out of stock", InventoryLogic.stockBadgeLabel(0))
        assertEquals("Low · 3 left", InventoryLogic.stockBadgeLabel(3))
        assertEquals("12 in stock", InventoryLogic.stockBadgeLabel(12))
    }

    @Test
    fun canStockOut_blocksOverdraftAndNonPositive() {
        assertTrue(InventoryLogic.canStockOut(currentQuantity = 4, amount = 4))
        assertFalse(InventoryLogic.canStockOut(currentQuantity = 4, amount = 5))
        assertFalse(InventoryLogic.canStockOut(currentQuantity = 4, amount = 0))
    }

    @Test
    fun computeStatsAndReport_summarizeInventoryCorrectly() {
        val stats = InventoryLogic.computeStats(sampleProducts)
        assertEquals(3, stats.totalProducts)
        assertEquals(2, stats.favoriteCount)
        assertEquals(15, stats.totalUnits)
        assertEquals(1, stats.lowStockCount)
        assertEquals(1, stats.outOfStockCount)
        assertEquals(6000.0, stats.inventoryValue, 0.001)

        val report = InventoryLogic.buildInventoryReport(sampleProducts)
        assertTrue(report.contains("Out of stock (1):"))
        assertTrue(report.contains("Denim Jacket (JK-001)"))
        assertTrue(report.contains("Low stock (1):"))
        assertTrue(report.contains("Fleece Hoodie (HD-001): 3 left"))
    }
}
