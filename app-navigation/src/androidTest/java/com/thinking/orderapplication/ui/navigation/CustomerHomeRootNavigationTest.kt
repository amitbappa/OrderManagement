package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.thinking.orderapplication.config.OrderChannel
import org.junit.Rule
import org.junit.Test

class CustomerHomeRootNavigationTest {
    @get:Rule val rule = createComposeRule()

    @Test fun explicitHomeTabReturnsToRootFromEachConnectedScreenAndAfterOrders() {
        rule.setContent {
            MaterialTheme {
                val nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                CustomerScaffold(
                    showBottomBar = true,
                    selectedDestination = if (entry?.destination?.route == CustomerRoute.ACCOUNT_ORDERS)
                        CustomerBottomDestination.ORDERS else CustomerBottomDestination.HOME,
                    onDestination = { nav.selectCustomerBottomTab(it) },
                    cartCount = 0,
                ) { padding ->
                    NavHost(nav, startDestination = CustomerGraph.MAIN, modifier = Modifier.padding(padding)) {
                        navigation(startDestination = CustomerRoute.HOME, route = CustomerGraph.MAIN) {
                            composable(CustomerRoute.HOME) {
                                var selectedCategory by rememberSaveable { mutableStateOf("All") }
                                Column {
                                    Text("FOOD Home root")
                                    Text("Selected category $selectedCategory")
                                    Button(onClick = { selectedCategory = "Biryani" }) { Text("Select Biryani") }
                                    Button(onClick = { nav.navigate(CustomerRoute.stores(OrderChannel.FOOD)) }) { Text("Open listing") }
                                }
                            }
                            composable(CustomerRoute.STORES) {
                                Button(onClick = { nav.navigate(CustomerRoute.storeCatalog(OrderChannel.FOOD, 1)) }) { Text("Open menu") }
                            }
                            composable(CustomerRoute.STORE_CATALOG) {
                                Button(onClick = { nav.navigate(CustomerRoute.product(OrderChannel.FOOD, 1)) }) { Text("Open product") }
                            }
                            composable(CustomerRoute.PRODUCT) { Text("Product Details child") }
                            composable(CustomerRoute.ACCOUNT_ORDERS) { Text("Orders root") }
                        }
                    }
                }
            }
        }

        fun tap(label: String) = rule.onNodeWithText(label).performClick()
        fun openProduct() {
            tap("Open listing")
            tap("Open menu")
            tap("Open product")
            rule.onNodeWithText("Product Details child").assertIsDisplayed()
        }
        fun assertHome() {
            rule.onNodeWithText("FOOD Home root").assertIsDisplayed()
            rule.onNodeWithText("Selected category Biryani").assertIsDisplayed()
        }

        tap("Select Biryani")
        openProduct()
        tap("Orders")
        rule.onNodeWithText("Orders root").assertIsDisplayed()
        tap("Home")
        assertHome()
        tap("Home")
        assertHome()

        tap("Open listing")
        tap("Home")
        assertHome()

        tap("Open listing")
        tap("Open menu")
        tap("Home")
        assertHome()

        openProduct()
        tap("Home")
        assertHome()
    }
    @Test fun contextualUpdatesReturnsToItsSourceAndExplicitHomeStillReturnsToRoot() {
        rule.setContent {
            MaterialTheme {
                val nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                val selected = if (entry?.destination?.route == CustomerRoute.SEARCH) CustomerBottomDestination.SEARCH
                    else CustomerBottomDestination.HOME
                CustomerScaffold(true, selected, { nav.selectCustomerBottomTab(it, selected) }) { padding ->
                    NavHost(nav, startDestination = CustomerGraph.MAIN, modifier = Modifier.padding(padding)) {
                        navigation(startDestination = CustomerRoute.HOME, route = CustomerGraph.MAIN) {
                            composable(CustomerRoute.HOME) {
                                Button(onClick = { nav.navigate(CustomerRoute.stores(OrderChannel.MARKET)) }) { Text("Open MARKET stores") }
                            }
                            composable(CustomerRoute.STORES) {
                                var remembered by rememberSaveable { mutableStateOf(false) }
                                Column {
                                    Text(if (remembered) "Restored store selection" else "Store selection")
                                    Button(onClick = { remembered = true }) { Text("Choose store") }
                                    Button(onClick = { nav.openContextualUpdates(CustomerBottomDestination.HOME) }) { Text("Open Updates") }
                                }
                            }
                            composable(CustomerRoute.NOTIFICATIONS) {
                                Column {
                                    Text("Updates inbox")
                                    Button(onClick = { nav.popBackStack() }) { Text("Inbox Back") }
                                }
                            }
                            composable(CustomerRoute.SEARCH) { Text("Search root") }
                        }
                    }
                }
            }
        }
        fun tap(label: String) = rule.onNodeWithText(label).performClick()
        tap("Open MARKET stores")
        tap("Choose store")
        tap("Open Updates")
        rule.onNodeWithText("Updates inbox").assertIsDisplayed()
        tap("Inbox Back")
        rule.onNodeWithText("Restored store selection").assertIsDisplayed()
        tap("Open Updates")
        tap("Home")
        rule.onNodeWithText("Open MARKET stores").assertIsDisplayed()
    }
}
