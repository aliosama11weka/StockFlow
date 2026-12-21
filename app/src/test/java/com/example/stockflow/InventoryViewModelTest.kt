package com.example.stockflow

import android.app.Application
import com.example.stockflow.agent.FakeProductRepository
import com.example.stockflow.agent.FakeStockMovementRepository
import com.example.stockflow.data.ProductRepository
import com.example.stockflow.data.StockMovementRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mockApp: Application = mock()

    private val starter = listOf(
        Product(
            id = 1,
            name = "Classic Tee",
            sku = "TS-001",
            category = "T-Shirts",
            color = "White",
            size = "M",
            quantity = 10,
            sellingPrice = 300.0,
            isFavorite = false
        ),
        Product(
            id = 2,
            name = "Fleece Hoodie",
            sku = "HD-001",
            category = "Hoodies",
            color = "Black",
            size = "L",
            quantity = 3,
            sellingPrice = 900.0,
            isFavorite = true
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun stockInAndOut_updateProductAndRecordMovement() = runTest {
        val productRepo = FakeProductRepository(starter)
        val movementRepo = FakeStockMovementRepository()
        val vm = InventoryViewModel(mockApp, productRepo, movementRepo)

        assertTrue(vm.stockIn(starter[0], delta = 4, note = "Supplier drop"))
        advanceUntilIdle()
        assertEquals(14, productRepo.getByIdOnce(1)!!.quantity)
        assertEquals(StockMovementType.IN, movementRepo.recorded.first().type)

        assertFalse(vm.stockOut(starter[1], delta = 10))
        assertTrue(vm.stockOut(starter[1], delta = 2, note = "POS sale"))
        advanceUntilIdle()
        assertEquals(1, productRepo.getByIdOnce(2)!!.quantity)
        assertEquals(StockMovementType.OUT, movementRepo.recorded.first().type)
    }

    @Test
    fun toggleFavoriteClearFavoritesAndRestoreDefaults_delegateCorrectlyWithMockito() = runTest {
        val productRepo: ProductRepository = mock()
        val movementRepo: StockMovementRepository = mock()
        whenever(productRepo.observeAll()).thenReturn(flowOf(starter))
        whenever(productRepo.observeFavorites()).thenReturn(flowOf(listOf(starter[1])))
        whenever(movementRepo.observeRecent(30)).thenReturn(flowOf(emptyList()))

        val vm = InventoryViewModel(mockApp, productRepo, movementRepo)
        assertEquals(2, vm.allProducts.first { it.isNotEmpty() }.size)
        assertEquals(1, vm.favoriteProducts.first { it.isNotEmpty() }.size)

        vm.toggleFavorite(starter[0])
        advanceUntilIdle()
        verify(productRepo).update(starter[0].copy(isFavorite = true))

        vm.clearFavorites()
        advanceUntilIdle()
        verify(productRepo).clearFavorites()

        vm.restoreDefaults()
        advanceUntilIdle()
        verify(productRepo).deleteAll()
        verify(productRepo).seedDefaults()
    }

    @Test
    fun deleteProduct_callsRepositoryDelete() = runTest {
        val productRepo: ProductRepository = mock()
        val movementRepo: StockMovementRepository = mock()
        whenever(productRepo.observeAll()).thenReturn(flowOf(starter))
        whenever(productRepo.observeFavorites()).thenReturn(flowOf(emptyList()))
        whenever(movementRepo.observeRecent(30)).thenReturn(flowOf(emptyList()))

        val vm = InventoryViewModel(mockApp, productRepo, movementRepo)
        vm.deleteProduct(starter[0])
        advanceUntilIdle()
        verify(productRepo).delete(any())
    }
}
