package com.example.stockflow

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun hash_usesSaltedPbkdf2AndVerifiesMatchingPassword() {
        val hash1 = PasswordHasher.hash("study123")
        val hash2 = PasswordHasher.hash("study123")

        assertTrue(PasswordHasher.isHashed(hash1))
        assertNotEquals(hash1, hash2)
        assertTrue(PasswordHasher.verify("study123", hash1))
        assertFalse(PasswordHasher.verify("wrongpass", hash1))
    }

    @Test
    fun verify_supportsLegacyPlaintextAndRejectsMalformedHash() {
        assertFalse(PasswordHasher.isHashed("legacyPlain"))
        assertTrue(PasswordHasher.verify("legacyPlain", "legacyPlain"))
        assertFalse(PasswordHasher.verify("other", "legacyPlain"))
        assertFalse(PasswordHasher.verify("secret", "pbkdf2:not-a-valid-format"))
    }
}
