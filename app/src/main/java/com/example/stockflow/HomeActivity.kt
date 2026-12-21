package com.example.stockflow

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.stockflow.data.ProductRepository
import com.example.stockflow.data.RoomProductRepository
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {

    private lateinit var productRepo: ProductRepository
    private lateinit var viewModel: InventoryViewModel
    private lateinit var adapter: ProductAdapter
    private var selectedCategory = ProductOptions.ALL_CATEGORIES
    private var productsJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val dao = AppDatabase.getDatabase(this).appDao()
        productRepo = RoomProductRepository(dao)
        viewModel = ViewModelProvider(this, InventoryViewModel.Factory(application))[InventoryViewModel::class.java]

        lifecycleScope.launch(Dispatchers.IO) { productRepo.refreshSeedImages() }

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerViewProducts)
        val chipGroup = findViewById<ChipGroup>(R.id.chipGroupCategories)
        val searchInput = findViewById<TextInputEditText>(R.id.editTextSearch)
        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAddProduct)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        adapter = ProductAdapter(
            onItemClick = { product ->
                val intent = Intent(this, ProductDetailsActivity::class.java)
                intent.putExtra("PRODUCT_ID", product.id)
                startActivity(intent)
            },
            onFavoriteClick = { product ->
                viewModel.toggleFavorite(product)
            }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        val categories = listOf(ProductOptions.ALL_CATEGORIES) + ProductOptions.categories
        categories.forEach { cat ->
            val chip = Chip(this)
            chip.text = cat
            chip.isCheckable = true
            chip.isChecked = cat == ProductOptions.ALL_CATEGORIES
            chip.setChipBackgroundColorResource(R.color.chip_bg)
            chip.setTextColor(getColorStateList(R.color.chip_text))
            chip.isCheckedIconVisible = false
            chip.chipStrokeWidth = 0f
            chipGroup.addView(chip)
        }

        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val chip = group.findViewById<Chip>(checkedIds[0])
                selectedCategory = chip?.text?.toString() ?: ProductOptions.ALL_CATEGORIES
                loadProducts(searchInput.text?.toString() ?: "")
            }
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                loadProducts(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        fabAdd.setOnClickListener {
            startActivity(Intent(this, AddEditProductActivity::class.java))
        }

        bottomNav.selectedItemId = R.id.nav_home
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_search -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                    false
                }
                R.id.nav_favorites -> {
                    startActivity(Intent(this, FavoritesActivity::class.java))
                    false
                }
                R.id.nav_ai -> {
                    startActivity(Intent(this, ChatActivity::class.java))
                    false
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    false
                }
                else -> false
            }
        }

        loadProducts("")
    }

    override fun onResume() {
        super.onResume()
        loadProducts(
            findViewById<TextInputEditText>(R.id.editTextSearch).text?.toString() ?: ""
        )
    }

    private fun loadProducts(query: String) {
        productsJob?.cancel()
        productsJob = lifecycleScope.launch {
            val flow = when {
                query.isNotBlank() -> productRepo.search(query)
                selectedCategory == ProductOptions.ALL_CATEGORIES -> productRepo.observeAll()
                else -> productRepo.observeByCategory(selectedCategory)
            }
            flow.collectLatest { products ->
                adapter.submitList(products)
            }
        }
    }
}
