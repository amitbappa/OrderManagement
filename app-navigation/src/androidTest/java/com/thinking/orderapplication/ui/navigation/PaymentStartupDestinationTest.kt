package com.thinking.orderapplication.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PaymentStartupDestinationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun movingToAnotherDestinationAndBackInvalidatesTheOriginalRecovery() {
        lateinit var controller: NavHostController
        val startup = PaymentStartupDestination()
        compose.setContent {
            controller = rememberNavController()
            NavHost(controller, startDestination = "orders") {
                composable("orders") { Text("Orders") }
                composable("tracking") { Text("Tracking") }
            }
        }
        compose.runOnIdle {
            controller.addOnDestinationChangedListener(NavController.OnDestinationChangedListener { nav, _, _ ->
                nav.currentBackStackEntry?.let(startup::observe)
            })
            val original = requireNotNull(startup.destination)
            assertTrue(startup.isCurrent(original, controller.currentBackStackEntry))
            controller.navigate("tracking")
            controller.popBackStack()
            assertSame(original, controller.currentBackStackEntry)
            assertFalse(startup.isCurrent(original, controller.currentBackStackEntry))
        }
    }
}
