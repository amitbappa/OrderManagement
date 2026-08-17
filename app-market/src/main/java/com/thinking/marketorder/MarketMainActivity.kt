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
import com.thinking.orderapplication.ui.payment.RazorpayCheckoutHost

@AndroidEntryPoint
class MarketMainActivity : ComponentActivity(), RazorpayCheckoutHost, PaymentResultWithDataListener {
    private var success: ((String, String, String) -> Unit)? = null
    private var failure: ((Int, String) -> Unit)? = null
    override fun launchRazorpay(options: JSONObject, onSuccess: (String, String, String) -> Unit, onFailure: (Int, String) -> Unit) { success = onSuccess; failure = onFailure; Checkout().open(this, options) }
    override fun onPaymentSuccess(paymentId: String, data: PaymentData) { success?.invoke(paymentId, data.orderId.orEmpty(), data.signature.orEmpty()); success = null; failure = null }
    override fun onPaymentError(code: Int, response: String, data: PaymentData) { failure?.invoke(code, response); success = null; failure = null }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                sandboxPaymentAllowed = BuildConfig.DEBUG,
            ),
        )
    }
}
