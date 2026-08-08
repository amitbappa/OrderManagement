package com.thinking.orderapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.thinking.orderapplication.ui.navigation.AppNavHost
import com.thinking.orderapplication.ui.navigation.AppNavigationConfig
import com.thinking.orderapplication.ui.theme.OrderApplicationTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OrderApplicationTheme {
                AppNavHost(
                    AppNavigationConfig(
                        apiBaseUrl = BuildConfig.API_BASE_URL,
                        sandboxPaymentAllowed = BuildConfig.DEBUG,
                    ),
                )
            }
        }
    }
}
