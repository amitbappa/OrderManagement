package com.thinking.orderapplication.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.test.espresso.Espresso.pressBack
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus
import com.thinking.orderapplication.ui.payment.PaymentScreen
import com.thinking.orderapplication.ui.payment.PaymentUiState
import com.thinking.orderapplication.ui.payment.PaymentViewModel
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PaymentBackNavigationTest {
    @get:Rule val rule = createComposeRule()

    private lateinit var nav: NavHostController
    private val orderId = 303L
    private val paymentId = 909L
    private val returnMessage = "Payment is still pending. You can resume it from Checkout."
    private val channelArg = navArgument(ORDER_CHANNEL_ROUTE_ARGUMENT) { type = NavType.StringType }
    private val orderArg = navArgument(CustomerRoute.ORDER_ID) { type = NavType.LongType }
    private val paymentIdArg = navArgument(PaymentViewModel.RECOVERED_PAYMENT_ID_KEY) {
        type = NavType.LongType
        defaultValue = -1L
    }

    @Test fun foodPendingToolbarBackReturnsToOriginalDetailsAndCanReopen() {
        showCombined(OrderChannel.FOOD, PaymentStatus.PENDING)
        val details = openFromDetails(OrderChannel.FOOD)

        rule.onNodeWithText("Awaiting payment").assertIsDisplayed()
        rule.onNodeWithText("Back").performClick()
        assertDetails(details)

        navigate(CustomerRoute.payment(OrderChannel.FOOD, orderId))
        rule.onNodeWithText("Reference: PAY-909").assertIsDisplayed()
        pressBack()
        assertDetails(details)
    }

    @Test fun marketFailedSystemBackReturnsToDetailsAfterRestoringSavedNavigation() {
        val restoration = showCombined(OrderChannel.MARKET, PaymentStatus.FAILED)
        val details = openFromDetails(OrderChannel.MARKET)
        restoration.emulateSavedInstanceStateRestore()

        rule.onNodeWithText("Payment failed").assertIsDisplayed()
        pressBack()
        assertDetails(details)
        navigate(CustomerRoute.payment(OrderChannel.MARKET, orderId))
        rule.onNodeWithText("Back").performClick()
        assertDetails(details)
    }

    @Test fun automaticRecoveryLeavesForOrdersWithoutRestoringThePaymentTab() {
        val restoration = showCombined(OrderChannel.FOOD, PaymentStatus.PENDING)
        navigate(CustomerRoute.payment(OrderChannel.FOOD, orderId, paymentId))
        restoration.emulateSavedInstanceStateRestore()

        rule.onNodeWithText("Back").performClick()
        rule.onNodeWithText("Orders destination").assertIsDisplayed()
        rule.onNodeWithText("Awaiting payment").assertDoesNotExist()
    }

    @Test fun checkoutOriginKeepsTheSameEntryAndPendingPaymentMessage() {
        showCombined(OrderChannel.MARKET, PaymentStatus.PENDING)
        navigate(CustomerRoute.checkout(OrderChannel.MARKET))
        val checkout = rule.runOnIdle { checkNotNull(nav.currentBackStackEntry).id }
        navigate(CustomerRoute.payment(OrderChannel.MARKET, orderId))
        pressBack()

        rule.onNodeWithText("Checkout destination").assertIsDisplayed()
        rule.runOnIdle {
            val entry = checkNotNull(nav.currentBackStackEntry)
            assertEquals(checkout, entry.id)
            assertEquals(returnMessage, entry.savedStateHandle.get<String>(PAYMENT_RETURN_MESSAGE))
        }
    }

    @Test fun wrongChannelAndOrderCannotBeUsedAsTheOrigin() {
        showCombined(OrderChannel.FOOD, PaymentStatus.FAILED)
        navigate(CustomerRoute.orderDetails(OrderChannel.MARKET, orderId + 1))
        navigate(CustomerRoute.payment(OrderChannel.FOOD, orderId))

        pressBack()
        rule.onNodeWithText("Orders destination").assertIsDisplayed()
    }

    @Test fun fixedChannelReturnsToSavedDetailsAndAutomaticRecoveryReturnsToOrders() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = AppRoute.STORES) {
                composable(AppRoute.STORES) { Text("Stores destination") }
                composable(AppRoute.ORDERS) { Text("Orders destination") }
                composable(AppRoute.ORDER_DETAILS, listOf(orderArg)) { Text("Details destination") }
                composable(AppRoute.PAYMENT, listOf(orderArg, paymentIdArg)) { entry ->
                    PaymentContent(OrderChannel.MARKET, PaymentStatus.FAILED) { nav.leaveFixedChannelPayment(entry) }
                }
            }
        }
        navigate(AppRoute.ORDERS)
        navigate(AppRoute.orderDetails(orderId))
        navigate(AppRoute.payment(orderId))
        restoration.emulateSavedInstanceStateRestore()
        pressBack()
        rule.onNodeWithText("Details destination").assertIsDisplayed()

        navigate(AppRoute.payment(orderId, paymentId))
        rule.onNodeWithText("Back").performClick()
        rule.onNodeWithText("Orders destination").assertIsDisplayed()
    }

    private fun showCombined(channel: OrderChannel, status: PaymentStatus): StateRestorationTester =
        StateRestorationTester(rule).also { restoration ->
            restoration.setContent {
                nav = rememberNavController()
                NavHost(nav, startDestination = CustomerGraph.MAIN) {
                    navigation(startDestination = CustomerRoute.HOME, route = CustomerGraph.MAIN) {
                        composable(CustomerRoute.HOME) { Text("Home destination") }
                        composable(CustomerRoute.ACCOUNT_ORDERS) { Text("Orders destination") }
                        navigation(startDestination = CustomerRoute.ORDER_DETAILS, route = CustomerGraph.ORDER) {
                            composable(
                                CustomerRoute.ORDER_DETAILS,
                                listOf(channelArg, orderArg, navArgument(CustomerRoute.ORIGIN) {
                                    type = NavType.StringType
                                    defaultValue = CustomerNavigationOrigin.ORDERS.name
                                }),
                            ) {
                                Text("Details destination")
                            }
                        }
                        navigation(startDestination = CustomerRoute.CHECKOUT, route = CustomerGraph.PURCHASE) {
                            composable(CustomerRoute.CHECKOUT, listOf(channelArg)) { Text("Checkout destination") }
                            composable(
                                CustomerRoute.PAYMENT,
                                listOf(channelArg, orderArg, paymentIdArg, navArgument(CustomerRoute.RECOVERED) {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }),
                            ) { entry ->
                                PaymentContent(channel, status) { nav.leaveCustomerPayment(entry, returnMessage) }
                            }
                        }
                    }
                }
            }
        }

    @Composable
    private fun PaymentContent(channel: OrderChannel, status: PaymentStatus, onBack: () -> Unit) {
        PaymentScreen(
            state = PaymentUiState(
                isLoading = false,
                payment = Payment(
                    id = paymentId, paymentReference = "PAY-909", amount = BigDecimal.TEN,
                    method = PaymentMethod.RAZORPAY, currency = "INR", status = status,
                    orderId = orderId, orderNumber = "ORD-303", orderStatus = "CREATED",
                    createdAt = null, updatedAt = null,
                ),
            ),
            onBack = onBack, onOrderDetails = {}, onSelect = {}, onProcess = {},
            onRefresh = {}, onRetry = {}, onRazorpay = {}, razorpayAvailable = false,
            sandboxPaymentAllowed = false, bazaarillaChannel = channel,
        )
    }

    private fun navigate(route: String) = rule.runOnIdle { nav.navigate(route) }

    private fun openFromDetails(channel: OrderChannel): String {
        navigate(CustomerRoute.ACCOUNT_ORDERS)
        navigate(CustomerRoute.orderDetails(channel, orderId))
        val details = rule.runOnIdle { checkNotNull(nav.currentBackStackEntry).id }
        navigate(CustomerRoute.payment(channel, orderId))
        return details
    }

    private fun assertDetails(id: String) {
        rule.onNodeWithText("Details destination").assertIsDisplayed()
        rule.onNodeWithText("Payment").assertDoesNotExist()
        rule.runOnIdle { assertEquals(id, nav.currentBackStackEntry?.id) }
    }
}
