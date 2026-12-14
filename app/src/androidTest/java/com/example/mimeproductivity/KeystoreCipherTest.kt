package com.example.mimeproductivity

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mimeproductivity.data.KeystoreCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

// Android Keystore only exists on a device, so this cannot be a local unit test.
@RunWith(AndroidJUnit4::class)
class KeystoreCipherTest {
    private val cipher = KeystoreCipher(alias = "test-token")

    @Test
    fun encryptsAndDecrypts() {
        val stored = cipher.encrypt("secret-token")

        assertNotEquals("secret-token", stored)
        assertEquals("secret-token", cipher.decrypt(stored))
    }

    @Test
    fun unreadableTextGivesNull() {
        assertNull(cipher.decrypt("bm90IGEgdG9rZW4gYXQgYWxsLi4u"))
    }
}
