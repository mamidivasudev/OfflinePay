package com.offlinepay.app.ussd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UssdMenuParserTest {
    @Test fun parsesNumberedLines() {
        val items = UssdMenuParser.parse("Welcome to *99#\n1. Send Money\n2) Request Money\n3 - Check Balance")
        assertEquals(listOf("1", "2", "3"), items.map { it.number })
        assertEquals("Check Balance", items[2].label)
    }

    @Test fun findsBalanceFromLiveNumbering() {
        val items = UssdMenuParser.parse("1. Pay\n4. Account BALANCE\n5. Profile")
        assertEquals("4", UssdMenuParser.findBalance(items)?.number)
    }

    @Test fun noBalanceOption() {
        val items = UssdMenuParser.parse("Enter bank name or IFSC")
        assertEquals(0, items.size)
        assertNull(UssdMenuParser.findBalance(items))
    }

    @Test fun ignoresNonMenuText() {
        val items = UssdMenuParser.parse("Balance is Rs 100.50\n1. OK")
        assertEquals(1, items.size)
        assertNotNull(items.firstOrNull())
    }
}
