package com.offlinepay.app.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiQrParserTest {
    private fun ok(s: String) = (UpiQrParser.parse(s) as UpiParseResult.Ok).payment
    private fun bad(s: String) = assertTrue(s, UpiQrParser.parse(s) is UpiParseResult.Invalid)

    @Test fun parsesStaticQr() {
        val p = ok("upi://pay?pa=merchant@upi&pn=General%20Store&cu=INR")
        assertEquals("merchant@upi", p.payeeId)
        assertEquals("General Store", p.payeeName)
        assertEquals(null, p.amount)
    }

    @Test fun parsesFixedAmount() {
        val p = ok("upi://pay?pa=shop@okbank&pn=Shop&am=150.50&tr=ABC123")
        assertEquals("150.50", p.amount)
        assertEquals("ABC123", p.reference)
    }

    @Test fun rejectsNonUpi() {
        bad("https://example.com/pay?pa=a@b")
        bad("hello")
    }

    @Test fun rejectsMissingOrBadId() {
        bad("upi://pay?pn=Shop")
        bad("upi://pay?pa=nobank")
        bad("upi://pay?pa=a b@upi")
    }

    @Test fun treatsZeroAmountAsStaticQr() {
        val p = ok("upi://pay?pa=a1@upi&am=0")
        assertEquals(null, p.amount)
    }

    @Test fun rejectsBadAmountOrCurrency() {
        bad("upi://pay?pa=a1@upi&am=-5")
        bad("upi://pay?pa=a1@upi&am=1.234")
        bad("upi://pay?pa=a1@upi&am=abc")
        bad("upi://pay?pa=a1@upi&cu=USD")
    }

    @Test fun amountValidator() {
        assertTrue(UpiQrParser.isValidAmount("10"))
        assertTrue(UpiQrParser.isValidAmount("10.5"))
        assertTrue(!UpiQrParser.isValidAmount(""))
        assertTrue(!UpiQrParser.isValidAmount("0"))
        assertTrue(!UpiQrParser.isValidAmount("1.234"))
        assertTrue(!UpiQrParser.isValidAmount("."))
    }

    @Test fun rejectsDuplicateParameters() {
        bad("upi://pay?pa=a1@upi&pa=b2@upi")
    }

    @Test fun rejectsMalformedEncoding() {
        bad("upi://pay?pa=a1@upi&pn=%ZZ")
    }
}
