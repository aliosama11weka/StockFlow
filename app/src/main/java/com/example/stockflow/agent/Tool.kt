package com.example.stockflow.agent

data class ToolParameter(
    val type: String,
    val description: String,
    val enumValues: List<String>? = null
)

data class ToolDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, ToolParameter> = emptyMap(),
    val required: List<String> = emptyList(),
    val requiresConfirmation: Boolean = false
)

data class ToolCall(
    val name: String,
    val arguments: Map<String, Any?> = emptyMap(),
    val id: String? = null,
    val thoughtSignature: String? = null
)

object StockAgentTools {

    const val LIST_PRODUCTS = "list_products"
    const val ADD_PRODUCT = "add_product"
    const val ADJUST_STOCK = "adjust_stock"
    const val UPDATE_PRICE = "update_price"
    const val TOGGLE_FAVORITE = "toggle_favorite"
    const val DELETE_PRODUCT = "delete_product"
    const val GET_INVENTORY_SUMMARY = "get_inventory_summary"

    val all: List<ToolDefinition> = listOf(
        ToolDefinition(
            name = LIST_PRODUCTS,
            description = "List clothing inventory products, optionally filtered by category or low_stock_only.",
            parameters = mapOf(
                "category" to ToolParameter(
                    type = "string",
                    description = "Optional category name (T-Shirts, Shirts, Hoodies, Pants, Jackets, Accessories)."
                ),
                "low_stock_only" to ToolParameter(
                    type = "boolean",
                    description = "If true, only return low-stock or out-of-stock products."
                )
            )
        ),
        ToolDefinition(
            name = ADD_PRODUCT,
            description = "Add a new clothing product to StockFlow inventory.",
            parameters = mapOf(
                "name" to ToolParameter(type = "string", description = "Product name."),
                "sku" to ToolParameter(type = "string", description = "Unique product SKU code (e.g., TS-004)."),
                "category" to ToolParameter(
                    type = "string",
                    description = "Clothing category.",
                    enumValues = listOf("T-Shirts", "Shirts", "Hoodies", "Pants", "Jackets", "Accessories")
                ),
                "color" to ToolParameter(type = "string", description = "Garment color."),
                "size" to ToolParameter(
                    type = "string",
                    description = "Garment size.",
                    enumValues = listOf("XS", "S", "M", "L", "XL", "XXL", "One Size")
                ),
                "quantity" to ToolParameter(type = "integer", description = "Initial stock quantity (>= 0)."),
                "selling_price" to ToolParameter(type = "number", description = "Selling price in EGP (> 0).")
            ),
            required = listOf("name", "sku", "category", "color", "size", "quantity", "selling_price")
        ),
        ToolDefinition(
            name = ADJUST_STOCK,
            description = "Perform a Stock In or Stock Out movement for a product by SKU or product_id.",
            parameters = mapOf(
                "sku" to ToolParameter(type = "string", description = "Product SKU code (e.g., TS-001)."),
                "product_id" to ToolParameter(type = "integer", description = "Numeric product ID if SKU is omitted."),
                "type" to ToolParameter(
                    type = "string",
                    description = "Movement type: IN to add units, OUT to subtract units.",
                    enumValues = listOf("IN", "OUT")
                ),
                "quantity" to ToolParameter(type = "integer", description = "Number of units to adjust (> 0)."),
                "note" to ToolParameter(type = "string", description = "Optional reason or note.")
            ),
            required = listOf("type", "quantity")
        ),
        ToolDefinition(
            name = UPDATE_PRICE,
            description = "Update the selling price (in EGP) of an existing product by SKU or product_id.",
            parameters = mapOf(
                "sku" to ToolParameter(type = "string", description = "Product SKU code."),
                "product_id" to ToolParameter(type = "integer", description = "Numeric product ID."),
                "selling_price" to ToolParameter(type = "number", description = "New selling price in EGP (> 0).")
            ),
            required = listOf("selling_price")
        ),
        ToolDefinition(
            name = TOGGLE_FAVORITE,
            description = "Mark or unmark a product as favorite.",
            parameters = mapOf(
                "sku" to ToolParameter(type = "string", description = "Product SKU code."),
                "product_id" to ToolParameter(type = "integer", description = "Numeric product ID."),
                "is_favorite" to ToolParameter(type = "boolean", description = "Favorite state.")
            ),
            required = listOf("is_favorite")
        ),
        ToolDefinition(
            name = DELETE_PRODUCT,
            description = "Permanently delete a product by SKU or product_id. Requires user confirmation.",
            parameters = mapOf(
                "sku" to ToolParameter(type = "string", description = "Product SKU code."),
                "product_id" to ToolParameter(type = "integer", description = "Numeric product ID.")
            ),
            requiresConfirmation = true
        ),
        ToolDefinition(
            name = GET_INVENTORY_SUMMARY,
            description = "Get live inventory metrics: total products, total units, total value in EGP, low-stock and out-of-stock items."
        )
    )

    private val byName: Map<String, ToolDefinition> = all.associateBy { it.name }

    fun find(name: String): ToolDefinition? = byName[name]

    fun requiresConfirmation(name: String): Boolean = byName[name]?.requiresConfirmation == true
}
