package com.example.stockflow.agent

import com.example.stockflow.InventoryLogic
import com.example.stockflow.Product
import com.example.stockflow.ProductOptions
import com.example.stockflow.StockMovement
import com.example.stockflow.StockMovementType
import com.example.stockflow.Validators
import com.example.stockflow.data.ProductRepository
import com.example.stockflow.data.StockMovementRepository

class ToolExecutor(
    private val productRepository: ProductRepository,
    private val movementRepository: StockMovementRepository,
    private val onLowStockAlert: (Product) -> Unit = {}
) {

    suspend fun execute(call: ToolCall): String = when (call.name) {
        StockAgentTools.LIST_PRODUCTS -> listProducts(call.arguments)
        StockAgentTools.ADD_PRODUCT -> addProduct(call.arguments)
        StockAgentTools.ADJUST_STOCK -> adjustStock(call.arguments)
        StockAgentTools.UPDATE_PRICE -> updatePrice(call.arguments)
        StockAgentTools.TOGGLE_FAVORITE -> toggleFavorite(call.arguments)
        StockAgentTools.DELETE_PRODUCT -> deleteProduct(call.arguments)
        StockAgentTools.GET_INVENTORY_SUMMARY -> getInventorySummary()
        else -> "Error: Unknown tool '${call.name}'."
    }

    private suspend fun listProducts(args: Map<String, Any?>): String {
        val category = args.stringArg("category")?.trim()
        val lowOnly = args.boolArg("low_stock_only") ?: false
        var items = productRepository.getAllOnce()
        if (!category.isNullOrBlank() && !category.equals(ProductOptions.ALL_CATEGORIES, ignoreCase = true)) {
            items = items.filter { it.category.equals(category, ignoreCase = true) }
        }
        if (lowOnly) {
            items = items.filter { it.quantity <= ProductOptions.LOW_STOCK_LIMIT }
        }
        if (items.isEmpty()) {
            return "No matching products found."
        }
        return buildString {
            appendLine("Products (${items.size}):")
            for (p in items) {
                appendLine("- id=${p.id}, sku=${p.sku}: ${p.name} [${p.category}, ${p.color}, ${p.size}] qty=${p.quantity}, price=${InventoryLogic.formatCurrency(p.sellingPrice)}")
            }
        }.trim()
    }

    private suspend fun addProduct(args: Map<String, Any?>): String {
        val name = args.stringArg("name")?.trim().orEmpty()
        Validators.validateProductName(name)?.let { return "Error: $it" }

        val rawSku = args.stringArg("sku")?.trim()?.uppercase().orEmpty()
        Validators.validateSku(rawSku)?.let { return "Error: $it" }

        if (productRepository.isSkuTaken(rawSku, 0)) {
            return "Error: SKU '$rawSku' is already used."
        }

        val rawCategory = args.stringArg("category")?.trim().orEmpty()
        val category = ProductOptions.categories.firstOrNull { it.equals(rawCategory, ignoreCase = true) }
            ?: return "Error: Invalid category '$rawCategory'. Allowed: ${ProductOptions.categories.joinToString(", ")}."

        val color = args.stringArg("color")?.trim().orEmpty()
        Validators.validateColor(color)?.let { return "Error: $it" }

        val rawSize = args.stringArg("size")?.trim().orEmpty()
        val size = ProductOptions.sizes.firstOrNull { it.equals(rawSize, ignoreCase = true) }
            ?: return "Error: Invalid size '$rawSize'. Allowed: ${ProductOptions.sizes.joinToString(", ")}."

        val quantity = args.intArg("quantity") ?: return "Error: 'quantity' (integer >= 0) is required."
        if (quantity < 0) return "Error: Quantity must be 0 or greater."

        val price = args.doubleArg("selling_price") ?: return "Error: 'selling_price' (number > 0) is required."
        if (price <= 0.0) return "Error: Price must be greater than 0."

        val product = Product(
            name = name,
            sku = rawSku,
            category = category,
            color = color,
            size = size,
            quantity = quantity,
            sellingPrice = price
        )
        val newId = productRepository.insert(product)
        return "Added product '$name' (id=$newId, sku=$rawSku, qty=$quantity, price=${InventoryLogic.formatCurrency(price)})."
    }

    private suspend fun adjustStock(args: Map<String, Any?>): String {
        val product = resolveProduct(args) ?: return "Error: Product not found. Provide a valid sku or product_id."
        val rawType = args.stringArg("type")?.trim()?.uppercase()
            ?: return "Error: 'type' (IN or OUT) is required."
        if (rawType != StockMovementType.IN && rawType != StockMovementType.OUT) {
            return "Error: 'type' must be IN or OUT."
        }
        val qty = args.intArg("quantity") ?: return "Error: 'quantity' (integer > 0) is required."
        val isIn = rawType == StockMovementType.IN
        Validators.validateStockDelta(product.quantity, qty, isIn)?.let { return "Error: $it" }

        val updatedQty = if (isIn) product.quantity + qty else product.quantity - qty
        val updated = product.copy(quantity = updatedQty)
        productRepository.update(updated)

        val note = args.stringArg("note")?.trim().orEmpty().ifEmpty { "AI Assistant adjustment" }
        movementRepository.record(
            StockMovement(
                productId = product.id,
                sku = product.sku,
                productName = product.name,
                delta = qty,
                type = rawType,
                note = note
            )
        )
        if (!isIn && updatedQty <= ProductOptions.LOW_STOCK_LIMIT) {
            onLowStockAlert(updated)
        }
        return "Updated stock for '${product.name}' (${product.sku}): ${product.quantity} -> $updatedQty units ($rawType $qty)."
    }

    private suspend fun updatePrice(args: Map<String, Any?>): String {
        val product = resolveProduct(args) ?: return "Error: Product not found. Provide a valid sku or product_id."
        val newPrice = args.doubleArg("selling_price")
            ?: return "Error: 'selling_price' (number > 0) is required."
        if (newPrice <= 0.0) {
            return "Error: Selling price must be greater than 0."
        }
        productRepository.update(product.copy(sellingPrice = newPrice))
        return "Updated price for '${product.name}' (${product.sku}) to ${InventoryLogic.formatCurrency(newPrice)}."
    }

    private suspend fun toggleFavorite(args: Map<String, Any?>): String {
        val product = resolveProduct(args) ?: return "Error: Product not found. Provide a valid sku or product_id."
        val fav = args.boolArg("is_favorite") ?: return "Error: 'is_favorite' (boolean) is required."
        productRepository.update(product.copy(isFavorite = fav))
        return if (fav) "Marked '${product.name}' (${product.sku}) as favorite."
        else "Removed '${product.name}' (${product.sku}) from favorites."
    }

    private suspend fun deleteProduct(args: Map<String, Any?>): String {
        val product = resolveProduct(args) ?: return "Error: Product not found. Provide a valid sku or product_id."
        productRepository.delete(product)
        return "Deleted product '${product.name}' (sku=${product.sku}, id=${product.id})."
    }

    private suspend fun getInventorySummary(): String =
        InventoryLogic.buildInventoryReport(productRepository.getAllOnce())

    private suspend fun resolveProduct(args: Map<String, Any?>): Product? {
        val id = args.intArg("product_id")
        if (id != null) {
            productRepository.getByIdOnce(id)?.let { return it }
        }
        val sku = args.stringArg("sku")?.trim()?.uppercase()
        if (!sku.isNullOrBlank()) {
            return productRepository.getAllOnce().firstOrNull { it.sku.equals(sku, ignoreCase = true) }
        }
        return null
    }

    private fun Map<String, Any?>.stringArg(key: String): String? = this[key]?.toString()

    private fun Map<String, Any?>.intArg(key: String): Int? = when (val v = this[key]) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull()
        else -> null
    }

    private fun Map<String, Any?>.doubleArg(key: String): Double? = when (val v = this[key]) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull()
        else -> null
    }

    private fun Map<String, Any?>.boolArg(key: String): Boolean? = when (val v = this[key]) {
        is Boolean -> v
        is String -> v.lowercase().toBooleanStrictOrNull()
        else -> null
    }
}
