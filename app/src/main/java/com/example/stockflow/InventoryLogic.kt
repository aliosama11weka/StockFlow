package com.example.stockflow

import java.util.Locale

enum class StockStatus {
    OUT_OF_STOCK,
    LOW_STOCK,
    IN_STOCK
}

data class InventoryStats(
    val totalProducts: Int = 0,
    val favoriteCount: Int = 0,
    val totalUnits: Int = 0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val inventoryValue: Double = 0.0
)

object InventoryLogic {

    fun stockStatus(quantity: Int, lowLimit: Int = ProductOptions.LOW_STOCK_LIMIT): StockStatus = when {
        quantity <= 0 -> StockStatus.OUT_OF_STOCK
        quantity <= lowLimit -> StockStatus.LOW_STOCK
        else -> StockStatus.IN_STOCK
    }

    fun stockBadgeLabel(quantity: Int, lowLimit: Int = ProductOptions.LOW_STOCK_LIMIT): String = when (stockStatus(quantity, lowLimit)) {
        StockStatus.OUT_OF_STOCK -> "Out of stock"
        StockStatus.LOW_STOCK -> "Low · $quantity left"
        StockStatus.IN_STOCK -> "$quantity in stock"
    }

    fun canStockOut(currentQuantity: Int, amount: Int = 1): Boolean =
        amount > 0 && currentQuantity >= amount

    fun computeStats(products: List<Product>, lowLimit: Int = ProductOptions.LOW_STOCK_LIMIT): InventoryStats =
        InventoryStats(
            totalProducts = products.size,
            favoriteCount = products.count { it.isFavorite },
            totalUnits = products.sumOf { it.quantity },
            lowStockCount = products.count { it.quantity in 1..lowLimit },
            outOfStockCount = products.count { it.quantity <= 0 },
            inventoryValue = products.sumOf { it.quantity * it.sellingPrice }
        )

    fun formatCurrency(amount: Double): String =
        "${ProductOptions.CURRENCY} ${String.format(Locale.US, "%,.2f", amount)}"

    fun buildProductShareText(product: Product): String = """
        StockFlow Product
        Name: ${product.name}
        SKU: ${product.sku}
        Category: ${product.category} · ${product.color} · Size ${product.size}
        Stock: ${product.quantity} units
        Price: ${formatCurrency(product.sellingPrice)}
    """.trimIndent()

    fun buildInventoryReport(products: List<Product>, lowLimit: Int = ProductOptions.LOW_STOCK_LIMIT): String {
        val out = products.filter { it.quantity <= 0 }
        val low = products.filter { it.quantity in 1..lowLimit }
        val stats = computeStats(products, lowLimit)
        return buildString {
            appendLine("StockFlow Inventory Report")
            appendLine("Products: ${stats.totalProducts}  |  Units: ${stats.totalUnits}")
            appendLine("Inventory value: ${formatCurrency(stats.inventoryValue)}")
            appendLine()
            appendLine("Out of stock (${out.size}):")
            if (out.isEmpty()) appendLine("- none") else out.forEach { appendLine("- ${it.name} (${it.sku})") }
            appendLine()
            appendLine("Low stock (${low.size}):")
            if (low.isEmpty()) appendLine("- none") else low.forEach { appendLine("- ${it.name} (${it.sku}): ${it.quantity} left") }
        }.trim()
    }
}
