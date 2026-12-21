package com.example.stockflow

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import coil.load
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProductDetailsActivity : AppCompatActivity() {

    private lateinit var viewModel: InventoryViewModel
    private var currentProduct: Product? = null
    private val movementTimeFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_details)

        viewModel = ViewModelProvider(this, InventoryViewModel.Factory(application))[InventoryViewModel::class.java]
        val productId = intent.getIntExtra("PRODUCT_ID", 0)

        val imgProduct = findViewById<ImageView>(R.id.imgProductDetail)
        val tvName = findViewById<TextView>(R.id.tvDetailName)
        val tvSku = findViewById<TextView>(R.id.tvDetailSku)
        val tvCategory = findViewById<TextView>(R.id.tvDetailCategory)
        val tvColor = findViewById<TextView>(R.id.tvDetailColor)
        val tvSize = findViewById<TextView>(R.id.tvDetailSize)
        val tvDescription = findViewById<TextView>(R.id.tvDetailDescription)
        val tvPrice = findViewById<TextView>(R.id.tvDetailPrice)
        val tvStock = findViewById<TextView>(R.id.tvDetailStock)
        val tvMovementHistory = findViewById<TextView>(R.id.tvMovementHistory)
        val btnFavorite = findViewById<ImageButton>(R.id.btnDetailFavorite)
        val btnEdit = findViewById<ImageButton>(R.id.btnDetailEdit)
        val btnDelete = findViewById<ImageButton>(R.id.btnDetailDelete)
        val btnShare = findViewById<ImageButton>(R.id.btnDetailShare)
        val btnStockIn = findViewById<Button>(R.id.btnStockIn)
        val btnStockOut = findViewById<Button>(R.id.btnStockOut)
        val btnBack = findViewById<ImageButton>(R.id.btnDetailBack)

        btnBack.setOnClickListener { finish() }

        lifecycleScope.launch {
            viewModel.observeProduct(productId).collectLatest { product ->
                if (product == null) {
                    finish()
                    return@collectLatest
                }
                currentProduct = product

                tvName.text = product.name
                tvSku.text = "SKU: ${product.sku}"
                tvCategory.text = "Category: ${product.category}"
                tvColor.text = "Color: ${product.color}"
                tvSize.text = "Size: ${product.size}"
                tvDescription.text = product.description.ifEmpty { "No description" }
                tvPrice.text = InventoryLogic.formatCurrency(product.sellingPrice)

                when (InventoryLogic.stockStatus(product.quantity)) {
                    StockStatus.OUT_OF_STOCK -> {
                        tvStock.text = "Out of stock"
                        tvStock.setTextColor(0xFFC62828.toInt())
                    }
                    StockStatus.LOW_STOCK -> {
                        tvStock.text = "Low stock · ${product.quantity} left"
                        tvStock.setTextColor(0xFFE65100.toInt())
                    }
                    StockStatus.IN_STOCK -> {
                        tvStock.text = "${product.quantity} in stock"
                        tvStock.setTextColor(0xFF2E7D32.toInt())
                    }
                }

                btnFavorite.setImageResource(
                    if (product.isFavorite) android.R.drawable.btn_star_big_on
                    else android.R.drawable.btn_star_big_off
                )

                if (!product.imageUri.isNullOrEmpty()) {
                    imgProduct.load(product.imageUri) {
                        crossfade(true)
                        placeholder(android.R.drawable.ic_menu_gallery)
                        error(android.R.drawable.ic_menu_gallery)
                    }
                } else {
                    imgProduct.setImageResource(android.R.drawable.ic_menu_gallery)
                }
            }
        }

        lifecycleScope.launch {
            viewModel.observeMovementsForProduct(productId).collectLatest { movements ->
                tvMovementHistory.text = if (movements.isEmpty()) {
                    "No stock movements recorded yet."
                } else {
                    movements.take(8).joinToString("\n") { m ->
                        val sign = if (m.type == StockMovementType.IN) "+" else "-"
                        val notePart = if (m.note.isNotBlank()) " (${m.note})" else ""
                        "${movementTimeFormat.format(Date(m.timestamp))} · $sign${m.delta} units$notePart"
                    }
                }
            }
        }

        btnFavorite.setOnClickListener {
            currentProduct?.let { viewModel.toggleFavorite(it) }
        }

        btnEdit.setOnClickListener {
            currentProduct?.let { p ->
                val intent = Intent(this, AddEditProductActivity::class.java)
                intent.putExtra("PRODUCT_ID", p.id)
                startActivity(intent)
            }
        }

        btnDelete.setOnClickListener {
            currentProduct?.let { p ->
                AlertDialog.Builder(this)
                    .setTitle("Delete Product")
                    .setMessage("Are you sure you want to delete \"${p.name}\"?")
                    .setPositiveButton("Delete") { _, _ ->
                        viewModel.deleteProduct(p)
                        finish()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        btnShare.setOnClickListener {
            currentProduct?.let { p ->
                val intent = Intent(Intent.ACTION_SEND)
                intent.type = "text/plain"
                intent.putExtra(Intent.EXTRA_TEXT, InventoryLogic.buildProductShareText(p))
                startActivity(Intent.createChooser(intent, "Share product"))
            }
        }

        btnStockIn.setOnClickListener {
            currentProduct?.let { p ->
                viewModel.stockIn(p, delta = 1, note = "Quick stock in")
            }
        }

        btnStockOut.setOnClickListener {
            currentProduct?.let { p ->
                if (!viewModel.stockOut(p, delta = 1, note = "Quick stock out")) {
                    Toast.makeText(this, "Already out of stock", Toast.LENGTH_SHORT).show()
                } else if (p.quantity - 1 <= ProductOptions.LOW_STOCK_LIMIT) {
                    RestockScheduler.scheduleCheck(this)
                }
            }
        }
    }
}
