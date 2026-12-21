package com.example.stockflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.stockflow.data.ProductRepository
import com.example.stockflow.data.RoomProductRepository
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : AppCompatActivity() {

    private lateinit var productRepo: ProductRepository
    private lateinit var viewModel: InventoryViewModel

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                RestockScheduler.scheduleCheck(this)
                Toast.makeText(this, R.string.restock_check_scheduled, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val dao = AppDatabase.getDatabase(this).appDao()
        productRepo = RoomProductRepository(dao)
        viewModel = ViewModelProvider(this, InventoryViewModel.Factory(application))[InventoryViewModel::class.java]
        val session = SessionManager(this)

        findViewById<TextView>(R.id.tvLoggedInAs).text =
            "Logged in as: ${session.getUserEmail() ?: "Unknown"}"
        findViewById<TextView>(R.id.tvLowStockCaption).text =
            "Items with ${ProductOptions.LOW_STOCK_LIMIT} or fewer units left"

        val tvTotalProducts = findViewById<TextView>(R.id.tvTotalProducts)
        val tvFavoriteProducts = findViewById<TextView>(R.id.tvFavoriteProducts)
        val tvTotalUnits = findViewById<TextView>(R.id.tvTotalUnits)
        val tvLowStock = findViewById<TextView>(R.id.tvLowStock)
        val tvOutOfStock = findViewById<TextView>(R.id.tvOutOfStock)
        val tvInventoryValue = findViewById<TextView>(R.id.tvInventoryValue)

        lifecycleScope.launch {
            viewModel.stats.collectLatest { stats ->
                tvTotalProducts.text = stats.totalProducts.toString()
                tvFavoriteProducts.text = stats.favoriteCount.toString()
                tvTotalUnits.text = stats.totalUnits.toString()
                tvLowStock.text = stats.lowStockCount.toString()
                tvOutOfStock.text = stats.outOfStockCount.toString()
                tvInventoryValue.text = "${ProductOptions.CURRENCY} ${String.format("%,.0f", stats.inventoryValue)}"
            }
        }

        findViewById<View>(R.id.rowShareReport).setOnClickListener { shareReport() }

        findViewById<View>(R.id.rowClearFavorites).setOnClickListener {
            viewModel.clearFavorites()
            Toast.makeText(this, "Favorites cleared", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.rowRestoreDefaults).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Restore default products")
                .setMessage("This deletes every product (including ones you added) and re-adds the 18 starter products. Continue?")
                .setPositiveButton("Restore") { _, _ ->
                    viewModel.restoreDefaults()
                    Toast.makeText(this, "Default products restored", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        findViewById<View>(R.id.rowOpenAiAssistant).setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        findViewById<View>(R.id.rowCheckRestockAlert).setOnClickListener {
            triggerRestockCheckWithPermission()
        }

        findViewById<View>(R.id.rowOpenFlutterApp).setOnClickListener {
            openFlutterCompanion()
        }

        findViewById<TextView>(R.id.tvLogout).setOnClickListener {
            session.logout()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNav.selectedItemId = R.id.nav_settings
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { startActivity(Intent(this, HomeActivity::class.java)); false }
                R.id.nav_search -> { startActivity(Intent(this, SearchActivity::class.java)); false }
                R.id.nav_favorites -> { startActivity(Intent(this, FavoritesActivity::class.java)); false }
                R.id.nav_ai -> { startActivity(Intent(this, ChatActivity::class.java)); false }
                R.id.nav_settings -> true
                else -> false
            }
        }
    }

    private fun triggerRestockCheckWithPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        RestockScheduler.scheduleCheck(this)
        Toast.makeText(this, R.string.restock_check_scheduled, Toast.LENGTH_SHORT).show()
    }

    private fun openFlutterCompanion() {
        val launchIntent = packageManager.getLaunchIntentForPackage("com.example.stockflow_flutter")
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, R.string.flutter_not_installed, Toast.LENGTH_LONG).show()
        }
    }

    private fun shareReport() {
        lifecycleScope.launch(Dispatchers.IO) {
            val products = productRepo.getAllOnce()
            val report = InventoryLogic.buildInventoryReport(products)
            withContext(Dispatchers.Main) {
                val send = Intent(Intent.ACTION_SEND)
                send.type = "text/plain"
                send.putExtra(Intent.EXTRA_TEXT, report)
                startActivity(Intent.createChooser(send, "Share inventory report"))
            }
        }
    }
}
