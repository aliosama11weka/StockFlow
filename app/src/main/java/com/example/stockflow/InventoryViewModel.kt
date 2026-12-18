package com.example.stockflow

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.stockflow.data.ProductRepository
import com.example.stockflow.data.RoomProductRepository
import com.example.stockflow.data.RoomStockMovementRepository
import com.example.stockflow.data.StockMovementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InventoryViewModel(
    app: Application,
    private val productRepository: ProductRepository,
    private val movementRepository: StockMovementRepository
) : AndroidViewModel(app) {

    val allProducts: StateFlow<List<Product>> =
        productRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteProducts: StateFlow<List<Product>> =
        productRepository.observeFavorites()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<InventoryStats> =
        allProducts.map { InventoryLogic.computeStats(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InventoryStats())

    val recentMovements: StateFlow<List<StockMovement>> =
        movementRepository.observeRecent(30)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeProduct(productId: Int): Flow<Product?> =
        productRepository.observeById(productId)

    fun observeMovementsForProduct(productId: Int): Flow<List<StockMovement>> =
        movementRepository.observeForProduct(productId)

    fun toggleFavorite(product: Product) {
        viewModelScope.launch {
            productRepository.update(product.copy(isFavorite = !product.isFavorite))
        }
    }

    fun stockIn(product: Product, delta: Int = 1, note: String = "Manual restock"): Boolean {
        if (delta <= 0) return false
        viewModelScope.launch {
            productRepository.update(product.copy(quantity = product.quantity + delta))
            movementRepository.record(
                StockMovement(
                    productId = product.id,
                    sku = product.sku,
                    productName = product.name,
                    delta = delta,
                    type = StockMovementType.IN,
                    note = note
                )
            )
        }
        return true
    }

    fun stockOut(product: Product, delta: Int = 1, note: String = "Manual sale"): Boolean {
        if (!InventoryLogic.canStockOut(product.quantity, delta)) return false
        viewModelScope.launch {
            productRepository.update(product.copy(quantity = product.quantity - delta))
            movementRepository.record(
                StockMovement(
                    productId = product.id,
                    sku = product.sku,
                    productName = product.name,
                    delta = delta,
                    type = StockMovementType.OUT,
                    note = note
                )
            )
        }
        return true
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            productRepository.delete(product)
        }
    }

    fun clearFavorites() {
        viewModelScope.launch {
            productRepository.clearFavorites()
        }
    }

    fun restoreDefaults() {
        viewModelScope.launch {
            productRepository.deleteAll()
            productRepository.seedDefaults()
        }
    }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(InventoryViewModel::class.java)) {
                val dao = AppDatabase.getDatabase(app).appDao()
                return InventoryViewModel(
                    app = app,
                    productRepository = RoomProductRepository(dao),
                    movementRepository = RoomStockMovementRepository(dao)
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
