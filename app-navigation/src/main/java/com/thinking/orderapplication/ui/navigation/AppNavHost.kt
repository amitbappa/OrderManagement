package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.thinking.orderapplication.ui.auth.login.LoginRoute
import com.thinking.orderapplication.ui.auth.register.RegisterRoute
import com.thinking.orderapplication.ui.cart.CartRoute
import com.thinking.orderapplication.ui.checkout.CheckoutRoute
import com.thinking.orderapplication.ui.checkout.CheckoutViewModel
import com.thinking.orderapplication.ui.checkout.OrderConfirmationRoute
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.ui.order.details.OrderDetailsRoute
import com.thinking.orderapplication.ui.order.details.OrderTrackingRoute
import com.thinking.orderapplication.ui.order.details.OrderReceiptRoute
import com.thinking.orderapplication.ui.order.details.IssueCreationRoute
import com.thinking.orderapplication.ui.order.details.IssueDetailsRoute
import com.thinking.orderapplication.ui.order.details.RefundDetailsRoute
import com.thinking.orderapplication.ui.order.details.REFUND_ISSUE_ID
import com.thinking.orderapplication.ui.order.details.SUPPORT_ORDER_ID
import com.thinking.orderapplication.ui.order.history.OrderHistoryRoute
import com.thinking.orderapplication.ui.product.details.ProductDetailsRoute
import com.thinking.orderapplication.ui.review.ReviewsSectionRoute
import com.thinking.orderapplication.ui.wishlist.WishlistButtonRoute
import com.thinking.orderapplication.ui.product.list.ProductListRoute
import com.thinking.orderapplication.ui.wishlist.WishlistRoute
import com.thinking.orderapplication.ui.profile.ProfileRoute
import com.thinking.orderapplication.ui.address.AddressManagementRoute
import com.thinking.orderapplication.ui.address.AddressEditorRoute
import com.thinking.orderapplication.ui.address.AddressEditorViewModel
import com.thinking.orderapplication.ui.payment.PaymentRoute
import com.thinking.orderapplication.ui.payment.PaymentViewModel
import com.thinking.orderapplication.ui.payment.PaymentRecoveryViewModel
import com.thinking.orderapplication.ui.store.list.StoreListRoute
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogRoute

@Composable
fun AppNavHost(
    config: AppNavigationConfig,
    sessionViewModel: SessionViewModel = hiltViewModel(),
    paymentRecoveryViewModel: PaymentRecoveryViewModel = hiltViewModel(),
) {
    val restoredSession by sessionViewModel.homeSession.collectAsStateWithLifecycle()
    val homeSession = restoredSession
    if (homeSession == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val sessionId = homeSession.id
    val sessionState = if (sessionId == null) SessionState.SignedOut else SessionState.SignedIn

    var observedSession by rememberSaveable { mutableStateOf(sessionId) }
    LaunchedEffect(sessionId) {
        if (observedSession != sessionId) {
            navController.navigate(sessionState.rootDestination()) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
            observedSession = sessionId
        }
    }

    RestoreOwnedPayment(navController, sessionId, paymentRecoveryViewModel, AppRoute.PAYMENT, config.channel) { payment, _ ->
        navController.navigate(AppRoute.payment(payment.ids.orderId, payment.ids.paymentId)) {
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = sessionState.rootDestination(),
    ) {
        composable(AppRoute.LOGIN) {
            LoginRoute(
                onLoginSuccess = {
                    navController.navigate(AppRoute.STORES) {
                        popUpTo(AppRoute.LOGIN) { inclusive = true }
                    }
                },
                onRegisterClick = { navController.navigate(AppRoute.REGISTER) },
            )
        }
        composable(AppRoute.REGISTER) {
            RegisterRoute(
                onRegistrationSuccess = {
                    navController.navigate(AppRoute.LOGIN) {
                        popUpTo(AppRoute.REGISTER) { inclusive = true }
                    }
                },
                onLoginClick = { navController.popBackStack() },
            )
        }
        composable(AppRoute.STORES) {
            StoreListRoute(
                imageBaseUrl = config.apiBaseUrl,
                onStoreClick = { navController.navigate(AppRoute.storeCatalog(it)) },
                onLegacyProducts = { navController.navigate(AppRoute.PRODUCTS) },
                onCartClick = { navController.navigate(AppRoute.CART) },
                onProfileClick = { navController.navigate(AppRoute.PROFILE) },
                onLogout = sessionViewModel::logout,
            )
        }
        composable(
            route = AppRoute.STORE_CATALOG,
            arguments = listOf(navArgument(AppRoute.STORE_ID_ARGUMENT) { type = NavType.LongType }),
        ) {
            StoreCatalogRoute(
                imageBaseUrl = config.apiBaseUrl,
                onBack = navController::popBackStack,
                onProductClick = { navController.navigate(AppRoute.productDetails(it)) },
                onCartClick = { navController.navigate(AppRoute.CART) },
            )
        }
        composable(AppRoute.PRODUCTS) {
            ProductListRoute(
                imageBaseUrl = config.apiBaseUrl,
                onProductClick = { productId ->
                    navController.navigate(AppRoute.productDetails(productId))
                },
                onLogout = sessionViewModel::logout,
                onCartClick = { navController.navigate(AppRoute.CART) },
                onOrdersClick = { navController.navigate(AppRoute.ORDERS) },
                onWishlistClick = { navController.navigate(AppRoute.WISHLIST) },
                onProfileClick = { navController.navigate(AppRoute.PROFILE) },
            )
        }
        composable(
            route = AppRoute.PRODUCT_DETAILS,
            arguments = AppRoute.productDetailsArguments(),
        ) {
            ProductDetailsRoute(
                imageBaseUrl = config.apiBaseUrl,
                onBack = navController::popBackStack,
                onViewCart = { navController.navigate(AppRoute.CART) },
                onOpenWishlist = { navController.navigate(AppRoute.WISHLIST) },
                wishlistContent = { selectedVariantId, onOpenWishlist ->
                    WishlistButtonRoute(
                        selectedVariantId = selectedVariantId,
                        onOpenWishlist = onOpenWishlist,
                    )
                },
                reviewsContent = { ReviewsSectionRoute() },
            )
        }
        composable(AppRoute.CART) {
            CartRoute(
                onBackToProducts = {
                    navController.navigate(AppRoute.STORES) {
                        popUpTo(AppRoute.STORES) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onCheckout = { navController.navigate(AppRoute.CHECKOUT) },
            )
        }
        composable(AppRoute.CHECKOUT) {
            CheckoutRoute(
                onBack = navController::popBackStack,
                onOrderCreated = { event ->
                    if (event.paymentMethod == PaymentMethod.CASH_ON_DELIVERY || event.newOrderCreatedInProcess) {
                        navController.navigate(checkoutSuccessDestination(event.orderId, event.paymentMethod)) {
                            launchSingleTop = true
                        }
                        if (event.paymentMethod != PaymentMethod.CASH_ON_DELIVERY) {
                            navController.currentBackStackEntry?.let { paymentRecoveryViewModel.authorizeNewPayment(it.id) }
                        }
                    }
                },
                onResumePayment = {
                    navController.navigate(AppRoute.payment(it)) { launchSingleTop = true }
                    navController.currentBackStackEntry?.let { entry -> paymentRecoveryViewModel.authorizeNewPayment(entry.id) }
                },
                onManageAddresses = { navController.navigate(AppRoute.ADDRESSES) },
            )
        }
        composable(AppRoute.ORDER_CONFIRMATION) { backStackEntry ->
            val checkoutEntry = remember(backStackEntry) {
                navController.getBackStackEntry(AppRoute.CHECKOUT)
            }
            val checkoutViewModel: CheckoutViewModel = hiltViewModel(checkoutEntry)
            OrderConfirmationRoute(
                viewModel = checkoutViewModel,
                onViewOrder = { orderId ->
                    navController.navigate(AppRoute.orderDetails(orderId))
                },
                onContinueShopping = {
                    navController.navigate(AppRoute.STORES) {
                        popUpTo(AppRoute.CHECKOUT) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(AppRoute.ORDERS) {
            OrderHistoryRoute(
                onBack = navController::popBackStack,
                onOrderClick = { order ->
                    navController.navigate(AppRoute.orderDetails(order.id))
                },
                onContinueShopping = {
                    navController.navigate(AppRoute.STORES) {
                        popUpTo(AppRoute.STORES) { inclusive = false }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(
            route = AppRoute.ORDER_DETAILS,
            arguments = listOf(
                navArgument(AppRoute.ORDER_ID_ARGUMENT) {
                    type = NavType.LongType
                },
            ),
        ) { entry ->
            val orderId = checkNotNull(entry.arguments).getLong(AppRoute.ORDER_ID_ARGUMENT)
            OrderDetailsRoute(
                onBack = navController::popBackStack,
                showResumePayment = true,
                onResumePayment = { navController.navigate(AppRoute.payment(it)) { launchSingleTop = true } },
                onTracking = { navController.navigate(AppRoute.orderTracking(it)) },
                onReceipt = { navController.navigate(AppRoute.orderReceipt(it)) },
                onReportIssue = { navController.navigate(AppRoute.issueCreation(it)) },
                onIssueDetails = { navController.navigate(AppRoute.issueDetails(it, orderId)) },
                onRefundDetails = { navController.navigate(AppRoute.refundDetails(it, orderId)) },
            )
        }
        composable(AppRoute.ORDER_TRACKING,
            listOf(navArgument(AppRoute.ORDER_ID_ARGUMENT) { type = NavType.LongType })) {
            OrderTrackingRoute(onBack = navController::popBackStack)
        }
        composable(AppRoute.ORDER_RECEIPT,
            listOf(navArgument(AppRoute.ORDER_ID_ARGUMENT) { type = NavType.LongType })) {
            OrderReceiptRoute(onBack = navController::popBackStack)
        }
        composable(AppRoute.ISSUE_CREATE,
            listOf(navArgument(AppRoute.ORDER_ID_ARGUMENT) { type = NavType.LongType })) { entry ->
            val orderId = checkNotNull(entry.arguments).getLong(AppRoute.ORDER_ID_ARGUMENT)
            IssueCreationRoute(onBack = navController::popBackStack, onCreated = { issueId ->
                navController.navigate(AppRoute.issueDetails(issueId, orderId)) {
                    popUpTo(AppRoute.ISSUE_CREATE) { inclusive = true }
                }
            })
        }
        composable(AppRoute.ISSUE_DETAILS,
            listOf(navArgument(AppRoute.ISSUE_ID_ARGUMENT) { type = NavType.LongType },
                navArgument(SUPPORT_ORDER_ID) { type = NavType.LongType; defaultValue = -1L })) { entry ->
            val args = checkNotNull(entry.arguments)
            IssueDetailsRoute(onBack = navController::popBackStack,
                onRefund = { navController.navigate(AppRoute.refundDetails(it, args.getLong(SUPPORT_ORDER_ID), args.getLong(AppRoute.ISSUE_ID_ARGUMENT))) })
        }
        composable(AppRoute.REFUND_DETAILS,
            listOf(navArgument(AppRoute.REFUND_ID_ARGUMENT) { type = NavType.LongType },
                navArgument(SUPPORT_ORDER_ID) { type = NavType.LongType; defaultValue = -1L },
                navArgument(REFUND_ISSUE_ID) { type = NavType.LongType; defaultValue = -1L })) {
            RefundDetailsRoute(onBack = navController::popBackStack)
        }
        composable(
            route = AppRoute.PAYMENT,
            arguments = listOf(
                navArgument(AppRoute.ORDER_ID_ARGUMENT) { type = NavType.LongType },
                navArgument(PaymentViewModel.RECOVERED_PAYMENT_ID_KEY) {
                    type = NavType.LongType
                    defaultValue = -1L
                },
            ),
        ) { entry ->
            PaymentRoute(
                onBack = { navController.leaveFixedChannelPayment(entry) },
                onBackAfterSuccess = { navController.openOrdersAfterPayment() },
                onOrderDetails = {
                    navController.popBackStack()
                    val origin = navController.currentBackStackEntry
                    if (origin?.destination?.route != AppRoute.ORDER_DETAILS ||
                        origin.arguments?.getLong(AppRoute.ORDER_ID_ARGUMENT) != it
                    ) {
                        navController.navigate(AppRoute.orderDetails(it)) { launchSingleTop = true }
                    }
                },
                onOrderDetailsAfterSuccess = { navController.trackOrderAfterPayment(it) },
                onSuccess = { navController.trackOrderAfterPayment(it) },
                onCheckoutInterrupted = { navController.leaveFixedChannelPayment(entry) },
                onLeavingPayment = { navController.currentBackStackEntry == entry },
                isCurrentPayment = { navController.currentBackStackEntry == entry },
                consumeNewPaymentAuthorization = { paymentRecoveryViewModel.consumeNewPaymentAuthorization(entry.id) },
                sandboxPaymentAllowed = config.sandboxPaymentAllowed,
            )
        }
        composable(AppRoute.WISHLIST) {
            WishlistRoute(
                onBack = navController::popBackStack,
                onContinueShopping = {
                    navController.navigate(AppRoute.STORES) {
                        popUpTo(AppRoute.STORES) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onProductClick = { item ->
                    navController.navigate(AppRoute.productDetails(item.productId, item.selectedVariantId))
                },
                onViewCart = { navController.navigate(AppRoute.CART) },
            )
        }
        composable(AppRoute.PROFILE) {
            ProfileRoute(
                onBack = navController::popBackStack,
                onAddresses = { navController.navigate(AppRoute.ADDRESSES) },
                onOrders = { navController.navigate(AppRoute.ORDERS) },
                onWishlist = { navController.navigate(AppRoute.WISHLIST) },
                onLogout = sessionViewModel::logout,
            )
        }
        composable(AppRoute.ADDRESSES) {
            AddressManagementRoute(
                onBack = navController::popBackStack,
                onAdd = { navController.navigate(AppRoute.addressEditor()) },
                onEdit = { navController.navigate(AppRoute.addressEditor(it)) },
            )
        }
        composable(
            route = AppRoute.ADDRESS_EDITOR,
            arguments = listOf(navArgument(AppRoute.ADDRESS_ID_ARGUMENT) {
                type = NavType.LongType
                defaultValue = AddressEditorViewModel.NEW_ADDRESS_ID
            }),
        ) {
            AddressEditorRoute(
                onBack = navController::popBackStack,
                onSaved = { navController.popBackStack() },
            )
        }
    }
}

data class AppNavigationConfig(
    val apiBaseUrl: String,
    val sandboxPaymentAllowed: Boolean,
    val channel: OrderChannel,
)

internal fun checkoutSuccessDestination(orderId: Long, paymentMethod: PaymentMethod): String =
    if (paymentMethod == PaymentMethod.CASH_ON_DELIVERY) {
        AppRoute.ORDER_CONFIRMATION
    } else {
        AppRoute.payment(orderId)
    }

internal fun NavHostController.leaveFixedChannelPayment(paymentEntry: NavBackStackEntry) {
    if (currentBackStackEntry != paymentEntry) return
    val recovered = (paymentEntry.arguments?.getLong(PaymentViewModel.RECOVERED_PAYMENT_ID_KEY) ?: -1L) > 0
    if (!recovered) {
        val origin = previousBackStackEntry
        val returnsToDetails = origin?.destination?.route == AppRoute.ORDER_DETAILS &&
            origin.arguments?.getLong(AppRoute.ORDER_ID_ARGUMENT) ==
            paymentEntry.arguments?.getLong(AppRoute.ORDER_ID_ARGUMENT)
        if ((returnsToDetails || origin?.destination?.route == AppRoute.CHECKOUT) && popBackStack()) return
    }
    openOrdersAfterPayment()
}

private fun NavHostController.openOrdersAfterPayment() {
    navigate(AppRoute.ORDERS) {
        popUpTo(AppRoute.STORES) { inclusive = false }
        launchSingleTop = true
    }
}

private fun NavHostController.trackOrderAfterPayment(orderId: Long) {
    openOrdersAfterPayment()
    navigate(AppRoute.orderDetails(orderId)) { launchSingleTop = true }
}

internal fun SessionState.rootDestination(): String = when (this) {
    SessionState.SignedIn -> AppRoute.STORES
    SessionState.Loading, SessionState.SignedOut -> AppRoute.LOGIN
}
