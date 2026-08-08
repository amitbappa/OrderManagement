package com.thinking.foodorder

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

@AndroidEntryPoint
class FoodMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FoodAppRoot() }
    }
}

@Composable
private fun FoodAppRoot() {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFFD84315),
            secondary = Color(0xFFFF8A65),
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
