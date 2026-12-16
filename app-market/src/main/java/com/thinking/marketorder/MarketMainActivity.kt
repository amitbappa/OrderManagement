package com.thinking.marketorder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.thinking.orderapplication.BuildConfig
import com.thinking.orderapplication.ui.navigation.AppNavHost
import com.thinking.orderapplication.ui.navigation.AppNavigationConfig
import dagger.hilt.android.AndroidEntryPoint
import com.razorpay.Checkout
import com.razorpay.PaymentResultWithDataListener
import com.razorpay.PaymentData
import org.json.JSONObject
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.ui.payment.RazorpayCheckoutHost
import com.thinking.orderapplication.config.OrderChannel

@AndroidEntryPoint
class MarketMainActivity : ComponentActivity(), RazorpayCheckoutHost, PaymentResultWithDataListener {
    private var success: ((String, String, String) -> Unit)? = null
    private var failure: ((Int, String) -> Unit)? = null
    override fun launchRazorpay(options: JSONObject, generation: SessionGeneration, onSuccess: (String, String, String) -> Unit, onFailure: (Int, String) -> Unit) {
        success = onSuccess
        failure = onFailure
        val keyId = options.optString("key")
        if (keyId.isBlank()) {
            onFailure(-1, "Razorpay checkout configuration is unavailable.")
            success = null
            failure = null
            return
        }
        Checkout().apply { setKeyID(keyId); open(this@MarketMainActivity, options) }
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
        Checkout.preload(applicationContext)
        enableEdgeToEdge()
        setContent { MarketAppRoot() }
    }
}

@Composable
private fun MarketAppRoot() {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF2E7D32),
            secondary = Color(0xFF66BB6A),
        ),
    ) {
        AppNavHost(
            AppNavigationConfig(
                apiBaseUrl = BuildConfig.API_BASE_URL,
                sandboxPaymentAllowed = BuildConfig.SANDBOX_PAYMENT_ALLOWED,
                channel = OrderChannel.MARKET,
            ),
        )
    }
}
