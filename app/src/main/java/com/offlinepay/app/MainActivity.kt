package com.offlinepay.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.offlinepay.app.ui.BankingServicesScreen
import com.offlinepay.app.ui.HomeScreen
import com.offlinepay.app.ui.OfflinePayTheme
import com.offlinepay.app.ui.PayFlowMode
import com.offlinepay.app.ui.PayTransferScreen
import com.offlinepay.app.ui.PaymentScreen
import com.offlinepay.app.ui.ScanScreen
import com.offlinepay.app.ui.WelcomeScreen
import com.offlinepay.app.ussd.OnboardingStore

class MainActivity : ComponentActivity() {
    private val viewModel: UssdViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            OfflinePayTheme {
                var screen by rememberSaveable {
                    mutableStateOf(if (OnboardingStore.isDone(this@MainActivity)) "home" else "welcome")
                }
                var payMode by rememberSaveable { mutableStateOf(PayFlowMode.MOBILE) }
                // Where the Pay flow was opened from, so Back returns there (Home or Services).
                var payOrigin by rememberSaveable { mutableStateOf("home") }
                val payment by viewModel.payment.collectAsStateWithLifecycle()
                // After process death the payment is gone; don't stay on a stale "pay" route.
                // Read the live value: the collected State can lag a frame behind setPayment().
                LaunchedEffect(screen) {
                    if (screen == "pay" && viewModel.payment.value == null) screen = "home"
                }
                // Leaving the payment screen drops the scanned payee details.
                fun leavePayment() {
                    viewModel.setPayment(null)
                    screen = "home"
                }
                BackHandler(enabled = screen != "home" && screen != "welcome") {
                    when (screen) {
                        "pay_flow" -> screen = payOrigin
                        "pay" -> leavePayment()
                        else -> screen = "home"
                    }
                }

                val p = payment
                when {
                    screen == "welcome" -> WelcomeScreen(
                        vm = viewModel,
                        onDone = { screen = "home" }
                    )
                    screen == "scan" -> ScanScreen(
                        onScanned = { viewModel.setPayment(it); screen = "pay" },
                        onBack = { screen = "home" }
                    )
                    screen == "pay" && p != null -> PaymentScreen(
                        payment = p,
                        vm = viewModel,
                        onBack = { leavePayment() }
                    )
                    screen == "services" -> BankingServicesScreen(
                        vm = viewModel,
                        onOpenPayFlow = { mode ->
                            payMode = mode
                            payOrigin = "services"
                            screen = "pay_flow"
                        },
                        onBack = { screen = "home" }
                    )
                    screen == "pay_flow" -> PayTransferScreen(
                        mode = payMode,
                        vm = viewModel,
                        onBack = { screen = payOrigin }
                    )
                    else -> HomeScreen(
                        vm = viewModel,
                        onScan = { screen = "scan" },
                        onOpenPayFlow = { mode ->
                            payMode = mode
                            payOrigin = "home"
                            screen = "pay_flow"
                        },
                        onOpenServices = { screen = "services" }
                    )
                }
            }
        }
    }
}
