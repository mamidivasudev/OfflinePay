package com.offlinepay.app.ui

import com.offlinepay.app.qr.UpiPayment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiAppLauncherTest {

    @Test
    fun `buildUpiUriString encodes spaces, at-signs, and ampersands`() {
        val payment = UpiPayment(
            payeeId = "shop.name@okaxis",
            payeeName = "Tea & Coffee Shop",
            amount = "125.50",
            currency = "INR",
            reference = "REF123",
            note = "Bill & Tip 10%"
        )

        val uri = UpiAppLauncher.buildUpiUriString(payment)

        assertEquals(
            "upi://pay?pa=shop.name%40okaxis&pn=Tea%20%26%20Coffee%20Shop&am=125.50&cu=INR&tn=Bill%20%26%20Tip%2010%25",
            uri
        )
        assertFalse(uri.contains("pin="))
    }

    @Test
    fun `buildUpiUriString omits amount when blank or invalid`() {
        val blankAmount = UpiPayment(
            payeeId = "user@upi",
            payeeName = "Alice",
            amount = "   ",
            currency = "INR",
            reference = null,
            note = null
        )
        val zeroAmount = blankAmount.copy(amount = "0.00")

        val uriBlank = UpiAppLauncher.buildUpiUriString(blankAmount)
        val uriZero = UpiAppLauncher.buildUpiUriString(zeroAmount)

        assertEquals("upi://pay?pa=user%40upi&pn=Alice&cu=INR", uriBlank)
        assertFalse(uriBlank.contains("am="))
        assertFalse(uriZero.contains("am="))
        assertTrue(uriBlank.startsWith("upi://pay?"))
    }
}
