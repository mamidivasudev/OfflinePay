package com.offlinepay.app.validation

import com.offlinepay.app.qr.UpiQrParser

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val message: String) : ValidationResult

    val isValid: Boolean get() = this is Valid
    val errorOrNull: String? get() = (this as? Invalid)?.message
}

/**
 * Pure-Kotlin local validators for OfflinePay inputs.
 * Never logs or persists sensitive banking credentials.
 */
object InputValidator {
    private val indianMobileRegex = Regex("^[6-9]\\d{9}$")
    private val upiIdRegex = Regex("^[A-Za-z0-9._-]{2,256}@[A-Za-z][A-Za-z0-9]{1,63}$")
    private val accountNumberRegex = Regex("^\\d{9,18}$")
    private val ifscRegex = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")

    fun normalizeMobile(input: String): String {
        val digits = input.filter { it.isDigit() }
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits
        }
    }

    fun validateMobileNumber(input: String): ValidationResult {
        val normalized = normalizeMobile(input)
        return if (indianMobileRegex.matches(normalized)) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid("Enter a valid 10-digit Indian mobile number.")
        }
    }

    fun validateUpiId(input: String): ValidationResult {
        val trimmed = input.trim()
        return if (upiIdRegex.matches(trimmed)) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid("Enter a valid UPI ID (e.g. name@bank).")
        }
    }

    fun validateAmount(input: String): ValidationResult {
        val trimmed = input.trim()
        return if (UpiQrParser.isValidAmount(trimmed)) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid("Enter a valid amount (up to 2 decimal places).")
        }
    }

    fun validateAccountNumber(input: String): ValidationResult {
        val digits = input.trim()
        return if (accountNumberRegex.matches(digits)) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid("Account number must be 9 to 18 digits.")
        }
    }

    fun validateConfirmAccountNumber(account: String, confirm: String): ValidationResult {
        if (confirm.isBlank()) return ValidationResult.Invalid("Re-enter the account number to confirm.")
        return if (account.trim() == confirm.trim()) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid("Account numbers do not match.")
        }
    }

    fun validateIfsc(input: String): ValidationResult {
        val normalized = input.trim().uppercase()
        return if (ifscRegex.matches(normalized)) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid("Enter a valid 11-character IFSC (e.g. SBIN0001234).")
        }
    }

    /** Masks sensitive account numbers so only the last 4 digits remain visible. */
    fun maskAccountNumber(account: String): String {
        val clean = account.trim()
        if (clean.length <= 4) return "••••"
        return "•".repeat(clean.length - 4) + clean.takeLast(4)
    }
}
