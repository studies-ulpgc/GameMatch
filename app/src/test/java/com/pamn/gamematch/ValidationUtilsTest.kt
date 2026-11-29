package com.pamn.gamematch

import com.pamn.gamematch.utils.ValidationUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationUtilsTest {

    @Test
    fun `isBirthYearValid acepta anos dentro del rango y rechaza extremos`() {
        assertTrue(ValidationUtils.isBirthYearValid("2000", 1906, 2018))
        assertTrue(ValidationUtils.isBirthYearValid("1906", 1906, 2018))
        assertTrue(ValidationUtils.isBirthYearValid("2018", 1906, 2018))
        assertFalse(ValidationUtils.isBirthYearValid("1890", 1906, 2018))
        assertFalse(ValidationUtils.isBirthYearValid("2025", 1906, 2018))
        assertFalse(ValidationUtils.isBirthYearValid("abcd", 1906, 2018))
        assertFalse(ValidationUtils.isBirthYearValid("", 1906, 2018))
    }

    @Test
    fun `isBirthYearPrefixValid valida entrada progresiva de 1 a 4 digitos`() {
        assertTrue(ValidationUtils.isBirthYearPrefixValid("", 1906, 2018))
        assertTrue(ValidationUtils.isBirthYearPrefixValid("2", 1906, 2018))
        assertTrue(ValidationUtils.isBirthYearPrefixValid("20", 1906, 2018))
        assertTrue(ValidationUtils.isBirthYearPrefixValid("200", 1906, 2018))
        assertTrue(ValidationUtils.isBirthYearPrefixValid("2002", 1906, 2018))
        assertFalse(ValidationUtils.isBirthYearPrefixValid("9", 1906, 2018))
        assertFalse(ValidationUtils.isBirthYearPrefixValid("2025", 1906, 2018))
        assertFalse(ValidationUtils.isBirthYearPrefixValid("20025", 1906, 2018))
    }

    @Test
    fun `isValidEmail y isValidUsername validan formatos correctamente`() {
        assertTrue(ValidationUtils.isValidEmail("gamer@ulpgc.es"))
        assertFalse(ValidationUtils.isValidEmail("correo-sin-arroba"))
        assertFalse(ValidationUtils.isValidEmail(""))

        assertTrue(ValidationUtils.isValidUsername("DacilGamer"))
        assertFalse(ValidationUtils.isValidUsername("   "))
    }
}