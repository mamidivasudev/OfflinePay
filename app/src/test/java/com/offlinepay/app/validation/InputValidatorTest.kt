package com.offlinepay.app.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputValidatorTest {

    @Test fun validatesIndianMobileNumbers() {
        assertTrue(InputValidator.validateMobileNumber("9876543210").isValid)
        assertTrue(InputValidator.validateMobileNumber("+91 9876543210").isValid)
        assertTrue(InputValidator.validateMobileNumber("09876543210").isValid)
        assertFalse(InputValidator.validateMobileNumber("5123456789").isValid)
        assertFalse(InputValidator.validateMobileNumber("98765").isValid)
        assertFalse(InputValidator.validateMobileNumber("9876543210123").isValid)
    }

    @Test fun validatesUpiIds() {
        assertTrue(InputValidator.validateUpiId("shop.owner@okicici").isValid)
        assertTrue(InputValidator.validateUpiId("7671822882@axl").isValid)
        assertFalse(InputValidator.validateUpiId("nobank").isValid)
        assertFalse(InputValidator.validateUpiId("a@b").isValid)
        assertFalse(InputValidator.validateUpiId("bad id@upi").isValid)
    }

    @Test fun validatesIfscCodes() {
        assertTrue(InputValidator.validateIfsc("SBIN0001234").isValid)
        assertTrue(InputValidator.validateIfsc("hdfc0000123").isValid)
        assertFalse(InputValidator.validateIfsc("SBIN1001234").isValid) // 5th char must be 0
        assertFalse(InputValidator.validateIfsc("SBIN00012").isValid)
    }

    @Test fun validatesAccountAndConfirmMatch() {
        assertTrue(InputValidator.validateAccountNumber("123456789012").isValid)
        assertFalse(InputValidator.validateAccountNumber("12345").isValid)
        assertTrue(InputValidator.validateConfirmAccountNumber("123456789012", "123456789012").isValid)
        assertFalse(InputValidator.validateConfirmAccountNumber("123456789012", "123456789013").isValid)
    }

    @Test fun masksSensitiveAccountNumbers() {
        assertEquals("••••••••9012", InputValidator.maskAccountNumber("123456789012"))
        assertEquals("••••", InputValidator.maskAccountNumber("1234"))
    }
}
