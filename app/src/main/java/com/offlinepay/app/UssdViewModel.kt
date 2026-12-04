package com.offlinepay.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.offlinepay.app.data.TransactionRecord
import com.offlinepay.app.data.TransactionRepository
import com.offlinepay.app.qr.UpiPayment
import com.offlinepay.app.ussd.SimDecision
import com.offlinepay.app.ussd.SimOption
import com.offlinepay.app.ussd.UssdErrorKind
import com.offlinepay.app.ussd.UssdFeature
import com.offlinepay.app.ussd.UssdMenuItem
import com.offlinepay.app.ussd.UssdMenuParser
import com.offlinepay.app.ussd.UssdResponseHandler
import com.offlinepay.app.ussd.UssdResult
import com.offlinepay.app.ussd.UssdService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface UssdUiState {
    data object Idle : UssdUiState
    data object Loading : UssdUiState
    data class Menu(val rawText: String, val items: List<UssdMenuItem>, val balanceItem: UssdMenuItem?) : UssdUiState
    data class Error(val message: String) : UssdUiState
}

class UssdViewModel(app: Application) : AndroidViewModel(app) {
    private val ussdService = UssdService(app)
    private val txRepo = TransactionRepository()

    private val _state = MutableStateFlow<UssdUiState>(UssdUiState.Idle)
    val state: StateFlow<UssdUiState> = _state.asStateFlow()

    val sims: StateFlow<List<SimOption>> = ussdService.simManager.sims
    val selectedSub: StateFlow<Int?> = ussdService.simManager.selectedSub
    val lastTransaction: StateFlow<TransactionRecord?> = txRepo.lastStatus
    val transactions: StateFlow<List<TransactionRecord>> = txRepo.records

    private var timeoutJob: Job? = null
    private var requestId = 0

    private val _payment = MutableStateFlow<UpiPayment?>(null)
    val payment: StateFlow<UpiPayment?> = _payment.asStateFlow()
    fun setPayment(p: UpiPayment?) { _payment.value = p }

    /** Set once the app has automatically asked a dual-SIM user to pick, so it is not nagged on every screen change. */
    var simPromptShown = false

    fun refreshSims() = ussdService.simManager.refreshSims()

    /** Saves the bank-SIM choice. [remember] keeps it across restarts. */
    fun selectSim(sim: SimOption?, remember: Boolean = true) =
        ussdService.simManager.selectSim(sim, remember)

    /** True only when there are 2+ SIMs and none is remembered/valid. */
    fun needsSimChoice(): Boolean {
        refreshSims()
        return ussdService.simManager.decide() is SimDecision.Ask
    }

    fun hasCallPermission() = ussdService.simManager.hasCallPermission()

    fun hasPhoneStatePermission() = ussdService.simManager.hasPhoneStatePermission()

    fun onCallPermissionDenied() {
        _state.value = UssdUiState.Error(UssdResponseHandler.messageFor(UssdErrorKind.PERMISSION_DENIED))
    }

    fun recordTransactionInitiated(feature: UssdFeature, maskedTarget: String, amount: String?) {
        txRepo.recordInitiated(feature, maskedTarget, amount)
    }

    fun clearLastTransaction() = txRepo.clearLastStatus()

    fun openMenu() {
        if (_state.value is UssdUiState.Loading) return // ignore double taps
        refreshSims()
        val decision = ussdService.simManager.decide()
        if (decision is SimDecision.Ask) {
            _state.value = UssdUiState.Error("Select the SIM linked to your bank, then tap again.")
            return
        }
        val subscriptionId = (decision as? SimDecision.Use)?.sim?.subscriptionId
        val blocking = ussdService.checkPreconditions()
        if (blocking != null) {
            _state.value = UssdUiState.Error(UssdResponseHandler.messageFor(blocking))
            return
        }
        _state.value = UssdUiState.Loading
        val id = ++requestId
        timeoutJob?.cancel()
        timeoutJob = viewModelScope.launch {
            delay(TIMEOUT_MS)
            if (id == requestId && _state.value is UssdUiState.Loading) {
                requestId++ // ignore a late reply to this request; never auto-retry
                _state.value = UssdUiState.Error(UssdResponseHandler.messageFor(UssdErrorKind.TIMEOUT))
            }
        }
        ussdService.sendSingleStepRequest(UssdFeature.MAIN_MENU, subscriptionId) { result ->
            if (id != requestId) return@sendSingleStepRequest
            timeoutJob?.cancel()
            _state.value = when (result) {
                is UssdResult.Reply -> {
                    val items = UssdMenuParser.parse(result.text)
                    UssdUiState.Menu(result.text, items, UssdMenuParser.findBalance(items))
                }
                is UssdResult.Failure -> UssdUiState.Error(result.message)
            }
        }
    }

    fun reset() { _state.value = UssdUiState.Idle }

    private companion object { const val TIMEOUT_MS = 30_000L }
}
