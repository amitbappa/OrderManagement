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
import com.thinking.orderapplication.ui.payment.RazorpayCheckoutHost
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
    private var success: ((String, String, String) -> Unit)? = null
    private var failure: ((Int, String) -> Unit)? = null
    override fun launchRazorpay(options: JSONObject, onSuccess: (String, String, String) -> Unit, onFailure: (Int, String) -> Unit) {
        success = onSuccess
        failure = onFailure
        val keyId = options.optString("key")
        if (keyId.isBlank()) {
            onFailure(-1, "Razorpay checkout configuration is unavailable.")
            success = null
            failure = null
            return
        }
        Checkout().apply { setKeyID(keyId); open(this@CustomerMainActivity, options) }
    }
    override fun onPaymentSuccess(paymentId: String, data: PaymentData) { success?.invoke(paymentId, data.orderId.orEmpty(), data.signature.orEmpty()); success = null; failure = null }
    override fun onPaymentError(code: Int, response: String, data: PaymentData) {
        val message = if (code == Checkout.PAYMENT_CANCELED) {
            "Checkout cancelled. Refresh payment status before retrying."
        } else {
            "Razorpay checkout failed. Refresh payment status before retrying."
        }
        failure?.invoke(code, message)
        success = null
        failure = null
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        routeNotification(intent?.dataString)
        lifecycleScope.launch {
            tokenStorage.token.distinctUntilChanged().collect { authToken ->
                if (authToken.isNullOrBlank()) {
                    (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
                } else {
                    FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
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
        NotificationDeepLinkParser.parse(uri)?.let { (channel, orderId) ->
            notificationRouter.open(channel, orderId)
        }
    }
}
