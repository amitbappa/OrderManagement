package com.thinking.customerorder.dev

import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import com.thinking.orderapplication.ui.navigation.CustomerNavHost
import com.thinking.orderapplication.ui.navigation.CustomerNavigationConfig
import dagger.hilt.android.AndroidEntryPoint
import com.razorpay.Checkout
import com.razorpay.PaymentResultWithDataListener
import com.razorpay.PaymentData
import org.json.JSONObject
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.ui.payment.RazorpayCheckoutHost
import com.thinking.orderapplication.ui.payment.RazorpayResultRouter
import androidx.lifecycle.lifecycleScope
import com.google.firebase.messaging.FirebaseMessaging
import com.thinking.customerorder.dev.notifications.NotificationDeepLinkParser
import com.thinking.customerorder.dev.notifications.NotificationTokenRegistrar
import com.thinking.orderapplication.data.local.TokenStorage
import com.thinking.orderapplication.ui.navigation.CustomerNotificationRouter
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CustomerMainActivity : ComponentActivity(), RazorpayCheckoutHost, PaymentResultWithDataListener {
    @Inject lateinit var notificationRouter: CustomerNotificationRouter
    @Inject lateinit var notificationTokenRegistrar: NotificationTokenRegistrar
    @Inject lateinit var tokenStorage: TokenStorage
    @Inject lateinit var accountSession: AccountSession
    @Inject lateinit var razorpayResults: RazorpayResultRouter
    private var providerGeneration: SessionGeneration? = null
    private var providerOrder: String? = null

    override fun launchRazorpay(options: JSONObject, generation: SessionGeneration, onSuccess: (String, String, String) -> Unit, onFailure: (Int, String) -> Unit) {
        val keyId = options.optString("key")
        if (keyId.isBlank()) {
            razorpayResults.failure(generation, -1, "Razorpay checkout configuration is unavailable.")
            return
        }
        providerGeneration = generation
        providerOrder = options.optString("order_id")
        Checkout().apply { setKeyID(keyId); open(this@CustomerMainActivity, options) }
    }
    override fun onPaymentSuccess(paymentId: String, data: PaymentData) {
        val generation = takeProviderGeneration(data.orderId) ?: return
        lifecycleScope.launch {
            accountSession.publishIfCurrent(generation) {
                razorpayResults.success(generation, paymentId, data.orderId.orEmpty(), data.signature.orEmpty())
            }
        }
    }
    override fun onPaymentError(code: Int, response: String, data: PaymentData) {
        val message = if (code == Checkout.PAYMENT_CANCELED) {
            "Checkout cancelled. Refresh payment status before retrying."
        } else {
            "Razorpay checkout failed. Refresh payment status before retrying."
        }
        val generation = takeProviderGeneration(data.orderId) ?: return
        lifecycleScope.launch {
            accountSession.publishIfCurrent(generation) {
                razorpayResults.failure(generation, code, message, data.orderId)
            }
        }
    }
    private fun takeProviderGeneration(callbackOrder: String?): SessionGeneration? {
        if (!callbackOrder.isNullOrBlank() && callbackOrder != providerOrder) return null
        val generation = providerGeneration
        providerGeneration = null
        providerOrder = null
        return generation
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("providerSessionGeneration", providerGeneration?.id)
        outState.putString("providerOrder", providerOrder)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        providerGeneration = savedInstanceState?.getString("providerSessionGeneration")?.let(::SessionGeneration)
        providerOrder = savedInstanceState?.getString("providerOrder")
        routeNotification(intent?.dataString)
        lifecycleScope.launch {
            tokenStorage.token.distinctUntilChanged().collect { authToken ->
                if (authToken.isNullOrBlank()) {
                    (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
                } else {
                    if (!BuildConfig.SUPPLY_TAX_QA) FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                        lifecycleScope.launch { notificationTokenRegistrar.registerIfAuthenticated(token) }
                    }
                }
            }
        }
        Checkout.preload(applicationContext)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                CustomerNavHost(
                    CustomerNavigationConfig(
                        applicationName = BuildConfig.APPLICATION_NAME,
                        apiBaseUrl = BuildConfig.API_BASE_URL,
                        sandboxPaymentAllowed = BuildConfig.SANDBOX_PAYMENT_ALLOWED,
                        sellerOnboardingUrl = BuildConfig.SELLER_ONBOARDING_URL,
                    ),
                    notificationRouter = notificationRouter,
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeNotification(intent.dataString)
    }

    private fun routeNotification(uri: String?) {
        NotificationDeepLinkParser.parse(uri)?.let { target ->
            lifecycleScope.launch { notificationRouter.open(target) }
        }
    }
}
