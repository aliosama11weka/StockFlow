package com.example.stockflow

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var dao: AppDao

    @Before
    fun createDb() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.appDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun productAndStockMovementCascadeDelete_worksCorrectly() = runBlocking {
        val productId = dao.insertProduct(
            Product(
                name = "Classic Tee",
                sku = "TS-900",
                category = "T-Shirts",
                color = "White",
                size = "M",
                quantity = 12,
                sellingPrice = 250.0
            )
        ).toInt()

        dao.insertStockMovement(
            StockMovement(
                productId = productId,
                sku = "TS-900",
                productName = "Classic Tee",
                delta = 5,
                type = StockMovementType.IN,
                note = "Restock"
            )
        )

        val movementsBefore = dao.observeMovementsForProduct(productId).first()
        assertEquals(1, movementsBefore.size)

        val stored = dao.getProductByIdOnce(productId)
        assertNotNull(stored)
        dao.deleteProduct(stored!!)

        val movementsAfter = dao.observeMovementsForProduct(productId).first()
        assertTrue(movementsAfter.isEmpty())
    }

    @Test
    fun duplicateSkuInsert_isIgnoredDueToUniqueIndex() = runBlocking {
        val firstId = dao.insertProduct(
            Product(
                name = "Tee One",
                sku = "DUP-01",
                category = "T-Shirts",
                color = "Black",
                size = "L",
                quantity = 4,
                sellingPrice = 200.0
            )
        )
        val secondId = dao.insertProduct(
            Product(
                name = "Tee Two",
                sku = "DUP-01",
                category = "T-Shirts",
                color = "Blue",
                size = "M",
                quantity = 8,
                sellingPrice = 220.0
            )
        )
        assertTrue(firstId > 0)
        assertEquals(-1L, secondId)
    }

    @Test
    fun migration2To3_createsStockMovementsTablePreservingProducts() {
        val dbName = "migration_test_2_3.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `products` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `name` TEXT NOT NULL,
                            `sku` TEXT NOT NULL,
                            `category` TEXT NOT NULL,
                            `color` TEXT NOT NULL,
                            `size` TEXT NOT NULL,
                            `description` TEXT NOT NULL,
                            `quantity` INTEGER NOT NULL,
                            `sellingPrice` REAL NOT NULL,
                            `isFavorite` INTEGER NOT NULL,
                            `imageUri` TEXT
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_products_sku` ON `products` (`sku`)")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `users` (
                            `email` TEXT NOT NULL,
                            `password` TEXT NOT NULL,
                            PRIMARY KEY(`email`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT INTO `products` (`name`, `sku`, `category`, `color`, `size`, `description`, `quantity`, `sellingPrice`, `isFavorite`) VALUES ('Oxford Shirt', 'SH-100', 'Shirts', 'Blue', 'M', '', 7, 350.0, 0)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        helper.writableDatabase.use { v2 ->
            assertEquals(2, v2.version)
        }
        helper.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val loaded = runBlocking { migratedDb.appDao().getAllProductsOnce() }
            assertEquals(1, loaded.size)
            assertEquals("SH-100", loaded.first().sku)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
