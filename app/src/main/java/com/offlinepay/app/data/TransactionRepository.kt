package com.offlinepay.app.data

import com.offlinepay.app.ussd.UssdFeature
import com.offlinepay.app.ussd.UssdResponseHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TransactionStatus {
    INITIATED_UNVERIFIED,
    FAILED,
    CANCELLED
}

data class TransactionRecord(
    val id: Long,
    val feature: UssdFeature,
    val maskedTarget: String,
    val amount: String?,
    val status: TransactionStatus,
    val statusMessage: String,
    val timestampMs: Long
)

/**
 * In-memory repository for initiated USSD banking actions.
 *
 * Security rules:
 * - Never stores UPI PINs, debit card details, or unmasked bank account numbers.
 * - Never marks a transaction successful just because a USSD session started or closed.
 * - Never auto-retries payment transactions.
 */
class TransactionRepository {
    private val _records = MutableStateFlow<List<TransactionRecord>>(emptyList())
    val records: StateFlow<List<TransactionRecord>> = _records.asStateFlow()

    private val _lastStatus = MutableStateFlow<TransactionRecord?>(null)
    val lastStatus: StateFlow<TransactionRecord?> = _lastStatus.asStateFlow()

    private var nextId = 1L

    fun recordInitiated(
        feature: UssdFeature,
        maskedTarget: String,
        amount: String? = null
    ): TransactionRecord {
        val record = TransactionRecord(
            id = nextId++,
            feature = feature,
            maskedTarget = maskedTarget,
            amount = amount,
            status = TransactionStatus.INITIATED_UNVERIFIED,
            statusMessage = UssdResponseHandler.UNVERIFIED_STATUS_MESSAGE,
            timestampMs = System.currentTimeMillis()
        )
        _lastStatus.value = record
        _records.value = (listOf(record) + _records.value).take(20)
        return record
    }

    fun markFailed(id: Long, message: String) {
        updateStatus(id, TransactionStatus.FAILED, message)
    }

    fun markCancelled(id: Long) {
        updateStatus(id, TransactionStatus.CANCELLED, UssdResponseHandler.UNVERIFIED_STATUS_MESSAGE)
    }

    fun clearLastStatus() {
        _lastStatus.value = null
    }

    private fun updateStatus(id: Long, status: TransactionStatus, message: String) {
        _records.value = _records.value.map {
            if (it.id == id) it.copy(status = status, statusMessage = message) else it
        }
        val current = _lastStatus.value
        if (current != null && current.id == id) {
            _lastStatus.value = current.copy(status = status, statusMessage = message)
        }
    }
}
