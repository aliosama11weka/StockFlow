package com.example.stockflow.data

import com.example.stockflow.Product
import com.example.stockflow.StockMovement
import com.example.stockflow.User
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun observeAll(): Flow<List<Product>>
    fun observeByCategory(category: String): Flow<List<Product>>
    fun observeFavorites(): Flow<List<Product>>
    fun search(query: String): Flow<List<Product>>
    fun observeById(id: Int): Flow<Product?>
    suspend fun getAllOnce(): List<Product>
    suspend fun getByIdOnce(id: Int): Product?
    suspend fun getCountOnce(): Int
    suspend fun isSkuTaken(sku: String, excludeId: Int): Boolean
    suspend fun insert(product: Product): Long
    suspend fun update(product: Product)
    suspend fun delete(product: Product)
    suspend fun clearFavorites()
    suspend fun deleteAll()
    suspend fun seedDefaults()
    suspend fun refreshSeedImages()
}

interface StockMovementRepository {
    fun observeForProduct(productId: Int): Flow<List<StockMovement>>
    fun observeRecent(limit: Int = 50): Flow<List<StockMovement>>
    suspend fun record(movement: StockMovement): Long
}

interface UserRepository {
    suspend fun getUser(email: String): User?
    suspend fun insertUser(user: User)
    suspend fun updateUser(user: User)
}
