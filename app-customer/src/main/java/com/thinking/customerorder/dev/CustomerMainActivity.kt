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

@AndroidEntryPoint
class CustomerMainActivity : ComponentActivity() {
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
