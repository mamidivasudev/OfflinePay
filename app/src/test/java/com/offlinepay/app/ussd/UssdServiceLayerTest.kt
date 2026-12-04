package com.offlinepay.app.ussd

import com.offlinepay.app.data.TransactionRepository
import com.offlinepay.app.data.TransactionStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UssdServiceLayerTest {

    @After
    fun tearDown() {
        UssdCodeRegistry.clearOverrides()
    }

    @Test fun registryReturnsExpectedUssdCodesAndEncodesHash() {
        assertEquals("*99*1*3#", UssdCodeRegistry.getCode(UssdFeature.SCAN_AND_PAY))
        assertEquals("*99*1*1#", UssdCodeRegistry.getCode(UssdFeature.PAY_MOBILE))
        assertEquals("*99*1*3#", UssdCodeRegistry.getCode(UssdFeature.PAY_UPI_ID))
        assertEquals("*99*1*5#", UssdCodeRegistry.getCode(UssdFeature.BANK_TRANSFER))
        assertEquals("*99*3#", UssdCodeRegistry.getCode(UssdFeature.CHECK_BALANCE))
        assertEquals("*99*6*1#", UssdCodeRegistry.getCode(UssdFeature.TRANSACTION_HISTORY))
        assertEquals("*99*2#", UssdCodeRegistry.getCode(UssdFeature.REQUEST_MONEY))
        assertEquals("*99*7#", UssdCodeRegistry.getCode(UssdFeature.MANAGE_UPI_PIN))
        assertEquals("*99*4#", UssdCodeRegistry.getCode(UssdFeature.BANKING_SETTINGS))
        assertEquals("*99#", UssdCodeRegistry.getCode(UssdFeature.MAIN_MENU))

        assertEquals("tel:*99%23", UssdCodeRegistry.encodeTelUri("*99#"))
        assertEquals("tel:*99*1*3%23", UssdCodeRegistry.encodeTelUri("*99*1*3#"))
    }

    @Test fun registrySupportsConfigurableOverrides() {
        UssdCodeRegistry.setOverride(UssdFeature.CHECK_BALANCE, "*99*99#")
        assertEquals("*99*99#", UssdCodeRegistry.getCode(UssdFeature.CHECK_BALANCE))
        UssdCodeRegistry.clearOverrides()
        assertEquals("*99*3#", UssdCodeRegistry.getCode(UssdFeature.CHECK_BALANCE))
    }

    @Test fun classifiesFailuresAndNeverMarksUnverifiedSessionAsSuccess() {
        val insufficient = UssdResponseHandler.classifyReplyText("Transaction failed: Insufficient balance")
        assertTrue(insufficient is UssdClassification.VerifiedFailure)
        assertEquals(UssdErrorKind.INSUFFICIENT_BALANCE, (insufficient as UssdClassification.VerifiedFailure).kind)

        val unsupported = UssdResponseHandler.classifyReplyText("Connection problem or invalid MMI code")
        assertEquals(UssdErrorKind.UNSUPPORTED_CODE, (unsupported as UssdClassification.VerifiedFailure).kind)

        val bankUnsupported = UssdResponseHandler.classifyReplyText("Service unavailable for this bank")
        assertEquals(UssdErrorKind.UNSUPPORTED_BANK, (bankUnsupported as UssdClassification.VerifiedFailure).kind)

        val genericClose = UssdResponseHandler.classifyReplyText("Session closed")
        assertTrue(genericClose is UssdClassification.StatusUnverified)
        assertEquals(
            "Status unverified — check your bank transaction history.",
            (genericClose as UssdClassification.StatusUnverified).message
        )
    }

    @Test fun checksOfflineReadinessOrder() {
        assertEquals(
            UssdErrorKind.AIRPLANE_MODE,
            NetworkReadiness(isAirplaneMode = true, hasSimCard = false, hasMobileNetwork = false).firstBlockingError
        )
        assertEquals(
            UssdErrorKind.NO_SIM,
            NetworkReadiness(isAirplaneMode = false, hasSimCard = false, hasMobileNetwork = false).firstBlockingError
        )
        assertEquals(
            UssdErrorKind.NO_MOBILE_NETWORK,
            NetworkReadiness(isAirplaneMode = false, hasSimCard = true, hasMobileNetwork = false).firstBlockingError
        )
        assertNull(
            NetworkReadiness(isAirplaneMode = false, hasSimCard = true, hasMobileNetwork = true).firstBlockingError
        )
    }

    @Test fun transactionRepositoryStartsAsInitiatedUnverified() {
        val repo = TransactionRepository()
        val rec = repo.recordInitiated(UssdFeature.BANK_TRANSFER, "••••••••9012", "500")
        assertEquals(TransactionStatus.INITIATED_UNVERIFIED, rec.status)
        assertEquals(UssdResponseHandler.UNVERIFIED_STATUS_MESSAGE, rec.statusMessage)
    }
}
