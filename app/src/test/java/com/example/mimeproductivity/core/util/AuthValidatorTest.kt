package com.example.mimeproductivity.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {
    @Test
    fun name_needsThreeLetters() {
        assertEquals(FieldError.REQUIRED, AuthValidator.name("  "))
        assertEquals(FieldError.NAME_TOO_SHORT, AuthValidator.name("ab"))
        assertNull(AuthValidator.name("Budi"))
    }

    @Test
    fun phone_acceptsLeadingZeroAndRejectsOtherPrefixes() {
        assertNull(AuthValidator.phone("0812 3456 7890"))
        assertEquals("81234567890", AuthValidator.normalizePhone("0812-3456-7890"))
        assertEquals(FieldError.PHONE_INVALID, AuthValidator.phone("7123456789"))
        assertEquals(FieldError.PHONE_INVALID, AuthValidator.phone("81234"))
        assertEquals(FieldError.PHONE_INVALID, AuthValidator.phone("81234abc789"))
    }

    @Test
    fun newPassword_needsEightCharacters() {
        assertEquals(FieldError.PASSWORD_TOO_SHORT, AuthValidator.newPassword("1234567"))
        assertNull(AuthValidator.newPassword("12345678"))
    }
}
