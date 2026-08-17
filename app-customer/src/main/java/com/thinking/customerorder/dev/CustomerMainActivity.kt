package com.thinking.customerorder.dev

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

@AndroidEntryPoint
class CustomerMainActivity : ComponentActivity(), RazorpayCheckoutHost, PaymentResultWithDataListener {
    private var success: ((String, String, String) -> Unit)? = null
    private var failure: ((Int, String) -> Unit)? = null
    override fun launchRazorpay(options: JSONObject, onSuccess: (String, String, String) -> Unit, onFailure: (Int, String) -> Unit) { success = onSuccess; failure = onFailure; Checkout().open(this, options) }
    override fun onPaymentSuccess(paymentId: String, data: PaymentData) { success?.invoke(paymentId, data.orderId.orEmpty(), data.signature.orEmpty()); success = null; failure = null }
    override fun onPaymentError(code: Int, response: String, data: PaymentData) { failure?.invoke(code, response); success = null; failure = null }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                CustomerNavHost(
                    CustomerNavigationConfig(
                        applicationName = BuildConfig.APPLICATION_NAME,
                        apiBaseUrl = BuildConfig.API_BASE_URL,
                        sandboxPaymentAllowed = BuildConfig.DEBUG,
                    ),
                )
            }
        }
    }
}
