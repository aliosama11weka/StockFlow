package com.example.stockflow.data

import com.example.stockflow.AppDao
import com.example.stockflow.Product
import com.example.stockflow.StockMovement
import com.example.stockflow.User
import com.example.stockflow.refreshSeedImages
import com.example.stockflow.seedDatabase
import kotlinx.coroutines.flow.Flow

class RoomProductRepository(private val dao: AppDao) : ProductRepository {

    override fun observeAll(): Flow<List<Product>> = dao.getAllProducts()

    override fun observeByCategory(category: String): Flow<List<Product>> =
        dao.getProductsByCategory(category)

    override fun observeFavorites(): Flow<List<Product>> = dao.getFavoriteProducts()

    override fun search(query: String): Flow<List<Product>> = dao.searchProducts(query)

    override fun observeById(id: Int): Flow<Product?> = dao.getProductById(id)

    override suspend fun getAllOnce(): List<Product> = dao.getAllProductsOnce()

    override suspend fun getByIdOnce(id: Int): Product? = dao.getProductByIdOnce(id)

    override suspend fun getCountOnce(): Int = dao.getProductCountOnce()

    override suspend fun isSkuTaken(sku: String, excludeId: Int): Boolean =
        dao.countProductsWithSku(sku, excludeId) > 0

    override suspend fun insert(product: Product): Long = dao.insertProduct(product)

    override suspend fun update(product: Product) = dao.updateProduct(product)

    override suspend fun delete(product: Product) = dao.deleteProduct(product)

    override suspend fun clearFavorites() = dao.clearFavorites()

    override suspend fun deleteAll() = dao.deleteAllProducts()

    override suspend fun seedDefaults() = seedDatabase(dao)

    override suspend fun refreshSeedImages() = refreshSeedImages(dao)
}

class RoomStockMovementRepository(private val dao: AppDao) : StockMovementRepository {

    override fun observeForProduct(productId: Int): Flow<List<StockMovement>> =
        dao.observeMovementsForProduct(productId)

    override fun observeRecent(limit: Int): Flow<List<StockMovement>> =
        dao.observeRecentMovements(limit)

    override suspend fun record(movement: StockMovement): Long =
        dao.insertStockMovement(movement)
}

class RoomUserRepository(private val dao: AppDao) : UserRepository {

    override suspend fun getUser(email: String): User? = dao.getUser(email)

    override suspend fun insertUser(user: User) = dao.insertUser(user)

    override suspend fun updateUser(user: User) = dao.updateUser(user)
}
