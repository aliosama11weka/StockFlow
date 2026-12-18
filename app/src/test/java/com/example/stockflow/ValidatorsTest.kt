package com.example.stockflow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun validateEmail_acceptsValidAndRejectsInvalid() {
        assertNull(Validators.validateEmail("owner@stockflow.app"))
        assertNotNull(Validators.validateEmail(""))
        assertNotNull(Validators.validateEmail("not-an-email"))
    }

    @Test
    fun validatePassword_requiresAtLeastSixCharacters() {
        assertNull(Validators.validatePassword("secret1"))
        assertNotNull(Validators.validatePassword(""))
        assertNotNull(Validators.validatePassword("12345"))
    }

    @Test
    fun validateProductName_requiresNonBlank() {
        assertNull(Validators.validateProductName("Oxford Shirt"))
        assertNotNull(Validators.validateProductName("   "))
    }

    @Test
    fun validateSku_checksFormatAndLength() {
        assertNull(Validators.validateSku("TS-WHT-01"))
        assertNull(Validators.validateSku("ts_01"))
        assertNotNull(Validators.validateSku(""))
        assertNotNull(Validators.validateSku("A"))
        assertNotNull(Validators.validateSku("BAD SKU!"))
    }

    @Test
    fun validateColorQuantityPriceAndStockDelta_enforceBounds() {
        assertNull(Validators.validateColor("Navy"))
        assertNotNull(Validators.validateColor(" "))

        assertNull(Validators.validateQuantity("0"))
        assertNull(Validators.validateQuantity("25"))
        assertNotNull(Validators.validateQuantity(""))
        assertNotNull(Validators.validateQuantity("-3"))

        assertNull(Validators.validatePrice("450.0"))
        assertNotNull(Validators.validatePrice("0"))
        assertNotNull(Validators.validatePrice("-10"))

        assertNull(Validators.validateStockDelta(currentQuantity = 5, delta = 3, isStockIn = false))
        assertNotNull(Validators.validateStockDelta(currentQuantity = 5, delta = 6, isStockIn = false))
        assertEquals("Quantity change must be greater than 0", Validators.validateStockDelta(5, 0, true))
    }
}
