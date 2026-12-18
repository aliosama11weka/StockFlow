package com.example.stockflow

object Validators {

    private const val MIN_PASSWORD_LENGTH = 6
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val SKU_REGEX = Regex("^[A-Z0-9][A-Z0-9_-]{1,23}$")

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Email is required"
            !EMAIL_REGEX.matches(trimmed) -> "Please enter a valid email address"
            else -> null
        }
    }

    fun validatePassword(password: String): String? = when {
        password.isEmpty() -> "Password is required"
        password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters"
        else -> null
    }

    fun validateProductName(name: String): String? =
        if (name.trim().isEmpty()) "Product name is required" else null

    fun validateSku(sku: String): String? {
        val normalized = sku.trim().uppercase()
        return when {
            normalized.isEmpty() -> "SKU is required"
            !SKU_REGEX.matches(normalized) -> "SKU must be 2-24 alphanumeric characters (A-Z, 0-9, -, _)"
            else -> null
        }
    }

    fun validateColor(color: String): String? =
        if (color.trim().isEmpty()) "Color is required" else null

    fun validateQuantity(quantityText: String): String? {
        val qty = quantityText.trim().toIntOrNull()
        return when {
            quantityText.trim().isEmpty() -> "Quantity is required"
            qty == null || qty < 0 -> "Quantity must be 0 or greater"
            else -> null
        }
    }

    fun validatePrice(priceText: String): String? {
        val price = priceText.trim().toDoubleOrNull()
        return when {
            priceText.trim().isEmpty() -> "Selling price is required"
            price == null || price <= 0.0 -> "Price must be greater than 0"
            else -> null
        }
    }

    fun validateStockDelta(currentQuantity: Int, delta: Int, isStockIn: Boolean): String? = when {
        delta <= 0 -> "Quantity change must be greater than 0"
        !isStockIn && delta > currentQuantity -> "Insufficient stock (available: $currentQuantity)"
        else -> null
    }
}
