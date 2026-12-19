package com.example.stockflow.agent

import com.example.stockflow.Product
import com.example.stockflow.StockMovement
import com.example.stockflow.data.ProductRepository
import com.example.stockflow.data.StockMovementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeProductRepository(
    initialProducts: List<Product> = emptyList()
) : ProductRepository {

    private val productsFlow = MutableStateFlow(initialProducts)
    private var nextId = (initialProducts.maxOfOrNull { it.id } ?: 0) + 1
    var seedCallCount = 0

    override fun observeAll(): Flow<List<Product>> = productsFlow

    override fun observeByCategory(category: String): Flow<List<Product>> =
        productsFlow.map { list -> list.filter { it.category == category } }

    override fun observeFavorites(): Flow<List<Product>> =
        productsFlow.map { list -> list.filter { it.isFavorite } }

    override fun search(query: String): Flow<List<Product>> =
        productsFlow.map { list ->
            list.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.sku.contains(query, ignoreCase = true)
            }
        }

    override fun observeById(id: Int): Flow<Product?> =
        productsFlow.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getAllOnce(): List<Product> = productsFlow.value

    override suspend fun getByIdOnce(id: Int): Product? =
        productsFlow.value.firstOrNull { it.id == id }

    override suspend fun getCountOnce(): Int = productsFlow.value.size

    override suspend fun isSkuTaken(sku: String, excludeId: Int): Boolean =
        productsFlow.value.any { it.sku.equals(sku, ignoreCase = true) && it.id != excludeId }

    override suspend fun insert(product: Product): Long {
        val assigned = if (product.id == 0) product.copy(id = nextId++) else product
        productsFlow.value = productsFlow.value + assigned
        return assigned.id.toLong()
    }

    override suspend fun update(product: Product) {
        productsFlow.value = productsFlow.value.map { if (it.id == product.id) product else it }
    }

    override suspend fun delete(product: Product) {
        productsFlow.value = productsFlow.value.filterNot { it.id == product.id }
    }

    override suspend fun clearFavorites() {
        productsFlow.value = productsFlow.value.map { it.copy(isFavorite = false) }
    }

    override suspend fun deleteAll() {
        productsFlow.value = emptyList()
    }

    override suspend fun seedDefaults() {
        seedCallCount++
    }

    override suspend fun refreshSeedImages() {}
}

class FakeStockMovementRepository : StockMovementRepository {
    private val movementsFlow = MutableStateFlow<List<StockMovement>>(emptyList())
    private var nextId = 1

    val recorded: List<StockMovement>
        get() = movementsFlow.value

    override fun observeForProduct(productId: Int): Flow<List<StockMovement>> =
        movementsFlow.map { list -> list.filter { it.productId == productId } }

    override fun observeRecent(limit: Int): Flow<List<StockMovement>> =
        movementsFlow.map { list -> list.take(limit) }

    override suspend fun record(movement: StockMovement): Long {
        val stored = if (movement.id == 0) movement.copy(id = nextId++) else movement
        movementsFlow.value = listOf(stored) + movementsFlow.value
        return stored.id.toLong()
    }
}

class FakeLlmClient(
    private val handler: suspend (
        systemPrompt: String,
        messages: List<LlmMessage>,
        tools: List<ToolDefinition>
    ) -> LlmResponse
) : LlmClient {
    val calls = mutableListOf<List<LlmMessage>>()

    override suspend fun generate(
        systemPrompt: String,
        messages: List<LlmMessage>,
        tools: List<ToolDefinition>
    ): LlmResponse {
        calls.add(messages.toList())
        return handler(systemPrompt, messages, tools)
    }
}
