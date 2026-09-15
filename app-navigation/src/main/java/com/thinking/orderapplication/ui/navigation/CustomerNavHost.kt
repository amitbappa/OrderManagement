package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.ui.address.AddressEditorRoute
import com.thinking.orderapplication.ui.address.AddressEditorViewModel
import com.thinking.orderapplication.ui.address.AddressManagementRoute
import com.thinking.orderapplication.ui.auth.login.LoginRoute
import com.thinking.orderapplication.ui.auth.register.RegisterRoute
import com.thinking.orderapplication.ui.cart.CartRoute
import com.thinking.orderapplication.ui.checkout.CheckoutRoute
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import com.thinking.orderapplication.ui.order.details.OrderDetailsRoute
import com.thinking.orderapplication.ui.order.history.OrderHistoryRoute
import com.thinking.orderapplication.ui.product.details.ProductDetailsRoute
import com.thinking.orderapplication.ui.product.list.ProductListRoute
import com.thinking.orderapplication.ui.profile.ProfileRoute
import com.thinking.orderapplication.ui.review.ReviewsSectionRoute
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogRoute
import com.thinking.orderapplication.ui.store.list.StoreListRoute
import com.thinking.orderapplication.ui.wishlist.WishlistButtonRoute
import com.thinking.orderapplication.ui.wishlist.WishlistRoute
import com.thinking.orderapplication.ui.order.history.OrderHistoryViewModel
import com.thinking.orderapplication.ui.wishlist.WishlistViewModel
import com.thinking.orderapplication.ui.payment.PaymentRoute
import com.thinking.orderapplication.ui.notifications.NotificationBellRoute
import com.thinking.orderapplication.ui.notifications.NotificationInboxRoute

@Composable
fun CustomerNavHost(
    config: CustomerNavigationConfig,
    notificationRouter: CustomerNotificationRouter,
    sessionViewModel: SessionViewModel = hiltViewModel(),
    customerNavigationViewModel: CustomerNavigationViewModel = hiltViewModel(),
) {
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val activeChannel by customerNavigationViewModel.activeChannel.collectAsStateWithLifecycle()
    val restorationComplete by customerNavigationViewModel.restorationComplete.collectAsStateWithLifecycle()
    val notificationDestination by notificationRouter.destination.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    if (sessionState == SessionState.Loading || !restorationComplete) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val navController = rememberNavController()

    var initialSessionObserved by remember { mutableStateOf(false) }
    LaunchedEffect(sessionState) {
        if (!initialSessionObserved) {
            initialSessionObserved = true
        } else {
            navController.navigate(customerRootDestination(sessionState)) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(Unit) {
        customerNavigationViewModel.navigationCommands.collect { command ->
            when (command) {
                is ChannelNavigationCommand.ResetChannelSubtree -> navController.navigate(CustomerRoute.stores(command.channel)) {
                    popUpTo(CustomerRoute.HOME) { inclusive = false }
                    launchSingleTop = true
                }
                ChannelNavigationCommand.ShowHome -> navController.navigate(CustomerRoute.HOME) {
                    popUpTo(CustomerRoute.HOME) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }
    LaunchedEffect(sessionState, notificationDestination) {
        val destination = notificationDestination ?: return@LaunchedEffect
        if (sessionState == SessionState.SignedIn) {
            navController.navigate(CustomerRoute.orderDetails(destination.channel, destination.orderId)) {
                launchSingleTop = true
            }
            notificationRouter.consume(destination)
        }
    }

    NavHost(navController, startDestination = customerRootDestination(sessionState)) {
        composable(CustomerRoute.LOGIN) {
            LoginRoute(
                onLoginSuccess = { navController.navigate(CustomerRoute.HOME) { popUpTo(CustomerRoute.LOGIN) { inclusive = true } } },
                onRegisterClick = { navController.navigate(CustomerRoute.REGISTER) },
            )
        }
        composable(CustomerRoute.REGISTER) {
            RegisterRoute(
                onRegistrationSuccess = { navController.navigate(CustomerRoute.LOGIN) { popUpTo(CustomerRoute.REGISTER) { inclusive = true } } },
                onLoginClick = navController::popBackStack,
            )
        }
        composable(CustomerRoute.HOME) {
            CustomerHomeRoute(
                applicationName = config.applicationName,
                lastSelectedChannel = activeChannel,
                onSelectChannel = customerNavigationViewModel::select,
                onProfile = { navController.navigate(CustomerRoute.PROFILE) },
                onOrders = { navController.navigate(CustomerRoute.ACCOUNT_ORDERS) },
                onWishlist = { navController.navigate(CustomerRoute.ACCOUNT_WISHLIST) },
                notificationsContent = {
                    NotificationBellRoute(onClick = { navController.navigate(CustomerRoute.NOTIFICATIONS) })
                },
                onLogout = sessionViewModel::logout,
            )
        }
        composable(CustomerRoute.STORES, channelArguments()) { entry ->
            val channel = entry.requireChannel()
            if (!entry.channelMatches(activeChannel, navController)) return@composable
            StoreListRoute(
                imageBaseUrl = config.apiBaseUrl,
                onStoreClick = { navController.navigate(CustomerRoute.storeCatalog(channel, it)) },
                onLegacyProducts = { navController.navigate(CustomerRoute.products(channel)) },
                onCartClick = { navController.navigate(CustomerRoute.cart(channel)) },
                onProfileClick = { navController.navigate(CustomerRoute.PROFILE) },
                onLogout = sessionViewModel::logout,
            )
        }
        composable(CustomerRoute.STORE_CATALOG, channelArguments() + navArgument(CustomerRoute.STORE_ID) { type = NavType.LongType }) { entry ->
            val channel = entry.requireChannel()
            if (!entry.channelMatches(activeChannel, navController)) return@composable
            StoreCatalogRoute(config.apiBaseUrl, navController::popBackStack, { navController.navigate(CustomerRoute.product(channel, it)) }, { navController.navigate(CustomerRoute.cart(channel)) })
        }
        composable(CustomerRoute.PRODUCTS, channelArguments()) { entry ->
            val channel = entry.requireChannel()
            if (!entry.channelMatches(activeChannel, navController)) return@composable
            ProductListRoute(config.apiBaseUrl, { navController.navigate(CustomerRoute.product(channel, it)) }, sessionViewModel::logout, { navController.navigate(CustomerRoute.cart(channel)) }, { navController.navigate(CustomerRoute.orders(channel)) }, { navController.navigate(CustomerRoute.wishlist(channel)) }, { navController.navigate(CustomerRoute.PROFILE) })
        }
        composable(CustomerRoute.PRODUCT, channelArguments() + listOf(
            navArgument(CustomerRoute.PRODUCT_ID) { type = NavType.LongType },
            navArgument(CustomerRoute.VARIANT_ID) { type = NavType.LongType; defaultValue = -1L },
        )) { entry ->
            val channel = entry.requireChannel()
            if (!entry.channelMatches(activeChannel, navController)) return@composable
            ProductDetailsRoute(config.apiBaseUrl, navController::popBackStack, { navController.navigate(CustomerRoute.cart(channel)) }, { navController.navigate(CustomerRoute.wishlist(channel)) },
                wishlistContent = { variant, open -> WishlistButtonRoute(variant, open) }, reviewsContent = { ReviewsSectionRoute() })
        }
        composable(CustomerRoute.CART, channelArguments()) { entry ->
            val channel = entry.requireChannel()
            if (!entry.channelMatches(activeChannel, navController)) return@composable
            CartRoute({ navController.navigate(CustomerRoute.stores(channel)) { popUpTo(CustomerRoute.stores(channel)) { inclusive = false } } }, { navController.navigate(CustomerRoute.checkout(channel)) })
        }
        composable(CustomerRoute.CHECKOUT, channelArguments()) { entry ->
            val channel = entry.requireChannel()
            if (!entry.channelMatches(activeChannel, navController)) return@composable
            CheckoutRoute(
                navController::popBackStack,
                { orderId, paymentMethod ->
                    navController.navigate(customerCheckoutDestination(channel, orderId, paymentMethod))
                },
                { navController.navigate(CustomerRoute.ADDRESSES) },
            )
        }
        composable(CustomerRoute.WISHLIST, channelArguments()) { entry ->
            val channel = entry.requireChannel()
            if (!entry.channelMatches(activeChannel, navController)) return@composable
            WishlistRoute(navController::popBackStack, { navController.navigate(CustomerRoute.stores(channel)) }, { item -> navController.navigate(CustomerRoute.product(channel, item.productId, item.selectedVariantId)) }, { navController.navigate(CustomerRoute.cart(channel)) })
        }
        composable(CustomerRoute.ORDERS, channelArguments()) { entry ->
            val channel = entry.requireChannel()
            if (!entry.channelMatches(activeChannel, navController)) return@composable
            OrderHistoryRoute(navController::popBackStack, { order -> navController.navigate(CustomerRoute.orderDetails(order.orderChannel, order.id)) }, { navController.navigate(CustomerRoute.HOME) })
        }
        composable(
            CustomerRoute.ACCOUNT_ORDERS,
            listOf(navArgument(OrderHistoryViewModel.UNIFIED_ARGUMENT) { type = NavType.BoolType; defaultValue = true }),
        ) {
            OrderHistoryRoute(
                navController::popBackStack,
                { order -> navController.navigate(CustomerRoute.orderDetails(order.orderChannel, order.id)) },
                { navController.navigate(CustomerRoute.HOME) },
            )
        }
        composable(
            CustomerRoute.ACCOUNT_WISHLIST,
            listOf(navArgument(WishlistViewModel.UNIFIED_ARGUMENT) { type = NavType.BoolType; defaultValue = true }),
        ) {
            WishlistRoute(
                navController::popBackStack,
                { navController.navigate(CustomerRoute.HOME) },
                { item -> customerNavigationViewModel.activateCommerceChannel(item.orderChannel) {
                    navController.navigate(CustomerRoute.product(item.orderChannel, item.productId, item.selectedVariantId)) {
                        popUpTo(CustomerRoute.HOME) { inclusive = false }
                    }
                } },
                { channel -> if (channel != null) customerNavigationViewModel.activateCommerceChannel(channel) {
                    navController.navigate(CustomerRoute.cart(channel)) { popUpTo(CustomerRoute.HOME) { inclusive = false } }
                } },
            )
        }
        composable(CustomerRoute.NOTIFICATIONS) {
            NotificationInboxRoute(
                onBack = navController::popBackStack,
                onOrder = { notification ->
                    val channel = notification.orderChannel
                    val orderId = notification.orderId
                    if (channel != null && orderId != null) {
                        navController.navigate(CustomerRoute.orderDetails(channel, orderId))
                    } else {
                        navController.navigate(CustomerRoute.PROFILE)
                    }
                },
            )
        }
        composable(CustomerRoute.ORDER_DETAILS, channelArguments() + navArgument(CustomerRoute.ORDER_ID) { type = NavType.LongType }) { entry ->
            val channel = entry.requireChannel()
            OrderDetailsRoute(
                onBack = navController::popBackStack,
                showResumePayment = true,
                onResumePayment = { navController.navigate(CustomerRoute.payment(channel, it)) },
            )
        }
        composable(CustomerRoute.PAYMENT, channelArguments() + navArgument(CustomerRoute.ORDER_ID) { type = NavType.LongType }) { entry ->
            val channel = entry.requireChannel()
            PaymentRoute(
                onBack = navController::popBackStack,
                onBackAfterSuccess = { navController.openCustomerOrdersAfterPayment() },
                onOrderDetails = { navController.navigate(CustomerRoute.orderDetails(channel, it)) },
                onOrderDetailsAfterSuccess = { navController.trackCustomerOrderAfterPayment(channel, it) },
                onSuccess = { navController.trackCustomerOrderAfterPayment(channel, it) },
                sandboxPaymentAllowed = config.sandboxPaymentAllowed,
            )
        }
        composable(CustomerRoute.PROFILE) {
            ProfileRoute(navController::popBackStack, { navController.navigate(CustomerRoute.ADDRESSES) }, { navController.navigate(CustomerRoute.HOME) }, { navController.navigate(CustomerRoute.HOME) }, sessionViewModel::logout,
                onBecomeSeller = config.sellerOnboardingUrl.takeIf(String::isNotBlank)?.let { url -> ({ uriHandler.openUri(url) }) })
        }
        composable(CustomerRoute.ADDRESSES) {
            AddressManagementRoute(navController::popBackStack, { navController.navigate(CustomerRoute.addressEditor()) }, { navController.navigate(CustomerRoute.addressEditor(it)) })
        }
        composable(CustomerRoute.ADDRESS_EDITOR, listOf(navArgument(CustomerRoute.ADDRESS_ID) { type = NavType.LongType; defaultValue = AddressEditorViewModel.NEW_ADDRESS_ID })) {
            AddressEditorRoute(
                onBack = navController::popBackStack,
                onSaved = { navController.popBackStack() },
            )
        }
    }
}

data class CustomerNavigationConfig(
    val applicationName: String,
    val apiBaseUrl: String,
    val sandboxPaymentAllowed: Boolean,
    val sellerOnboardingUrl: String = "",
)

internal object CustomerRoute {
    const val LOGIN = "customer/login"; const val REGISTER = "customer/register"; const val HOME = "customer/home"
    const val STORE_ID = "storeId"; const val PRODUCT_ID = "productId"; const val VARIANT_ID = "initialVariantId"; const val ORDER_ID = "orderId"; const val ADDRESS_ID = "addressId"
    const val STORES = "customer/stores/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val STORE_CATALOG = "$STORES/{$STORE_ID}"
    const val PRODUCTS = "customer/products/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val PRODUCT = "$PRODUCTS/{$PRODUCT_ID}?$VARIANT_ID={$VARIANT_ID}"
    const val CART = "customer/cart/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val CHECKOUT = "customer/checkout/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val WISHLIST = "customer/wishlist/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val ORDERS = "customer/orders/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val ORDER_DETAILS = "customer/order/{$ORDER_CHANNEL_ROUTE_ARGUMENT}/{$ORDER_ID}"
    const val PAYMENT = "customer/payment/{$ORDER_CHANNEL_ROUTE_ARGUMENT}/{$ORDER_ID}"
    const val PROFILE = "customer/profile"; const val ADDRESSES = "customer/addresses"; const val ADDRESS_EDITOR = "customer/address-editor?$ADDRESS_ID={$ADDRESS_ID}"
    const val ACCOUNT_ORDERS = "customer/account/orders?unifiedAccountExperience=true"
    const val ACCOUNT_WISHLIST = "customer/account/wishlist?unifiedAccountExperience=true"
    const val NOTIFICATIONS = "customer/account/notifications"
    fun stores(c: OrderChannel) = "customer/stores/${c.name}"
    fun storeCatalog(c: OrderChannel, id: Long) = "${stores(c)}/$id"
    fun products(c: OrderChannel) = "customer/products/${c.name}"
    fun product(c: OrderChannel, id: Long, variant: Long? = null) = "${products(c)}/$id" + (variant?.let { "?$VARIANT_ID=$it" } ?: "")
    fun cart(c: OrderChannel) = "customer/cart/${c.name}"
    fun checkout(c: OrderChannel) = "customer/checkout/${c.name}"
    fun wishlist(c: OrderChannel) = "customer/wishlist/${c.name}"
    fun orders(c: OrderChannel) = "customer/orders/${c.name}"
    fun orderDetails(c: OrderChannel, id: Long) = "customer/order/${c.name}/$id"
    fun payment(c: OrderChannel, id: Long) = "customer/payment/${c.name}/$id"
    fun addressEditor(id: Long = -1) = "customer/address-editor?$ADDRESS_ID=$id"
}

private fun channelArguments() = listOf(navArgument(ORDER_CHANNEL_ROUTE_ARGUMENT) { type = NavType.StringType })

private fun androidx.navigation.NavHostController.openCustomerOrdersAfterPayment() {
    navigate(CustomerRoute.ACCOUNT_ORDERS) {
        popUpTo(CustomerRoute.HOME) { inclusive = false }
        launchSingleTop = true
    }
}

private fun androidx.navigation.NavHostController.trackCustomerOrderAfterPayment(channel: OrderChannel, orderId: Long) {
    openCustomerOrdersAfterPayment()
    navigate(CustomerRoute.orderDetails(channel, orderId)) { launchSingleTop = true }
}

private fun androidx.navigation.NavBackStackEntry.requireChannel(): OrderChannel =
    requireNotNull(arguments?.getString(ORDER_CHANNEL_ROUTE_ARGUMENT)?.let { runCatching { OrderChannel.valueOf(it) }.getOrNull() })

@Composable
private fun androidx.navigation.NavBackStackEntry.channelMatches(
    activeChannel: OrderChannel?,
    navController: androidx.navigation.NavHostController,
): Boolean {
    val matches = resolveRestoredChannel(activeChannel, requireChannel()) != null
    if (!matches) {
        LaunchedEffect(destination.route, activeChannel) {
            navController.navigate(CustomerRoute.HOME) {
                popUpTo(CustomerRoute.HOME) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    return matches
}

internal fun customerRootDestination(state: SessionState): String = when (state) {
    SessionState.SignedIn -> CustomerRoute.HOME
    SessionState.Loading, SessionState.SignedOut -> CustomerRoute.LOGIN
}

internal fun customerCheckoutDestination(channel: OrderChannel, orderId: Long, paymentMethod: PaymentMethod): String =
    if (paymentMethod == PaymentMethod.CASH_ON_DELIVERY) {
        CustomerRoute.orderDetails(channel, orderId)
    } else {
        CustomerRoute.payment(channel, orderId)
    }
