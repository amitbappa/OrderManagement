package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.MarketCheckoutScope
import com.thinking.orderapplication.domain.notification.AppNotification
import com.thinking.orderapplication.ui.address.AddressEditorRoute
import com.thinking.orderapplication.ui.address.AddressEditorViewModel
import com.thinking.orderapplication.ui.address.AddressListViewModel
import com.thinking.orderapplication.ui.address.AddressManagementRoute
import com.thinking.orderapplication.ui.auth.login.LoginRoute
import com.thinking.orderapplication.ui.auth.register.RegisterRoute
import com.thinking.orderapplication.ui.cart.CartBadgeViewModel
import com.thinking.orderapplication.ui.cart.CartRoute
import com.thinking.orderapplication.ui.checkout.CheckoutRoute
import com.thinking.orderapplication.ui.home.HomeMenuActions
import com.thinking.orderapplication.ui.notifications.NotificationInboxRoute
import com.thinking.orderapplication.ui.order.details.IssueCreationRoute
import com.thinking.orderapplication.ui.order.details.IssueDetailsRoute
import com.thinking.orderapplication.ui.order.details.OrderDetailsRoute
import com.thinking.orderapplication.ui.order.details.OrderReceiptRoute
import com.thinking.orderapplication.ui.order.details.OrderTrackingRoute
import com.thinking.orderapplication.ui.order.details.RefundDetailsRoute
import com.thinking.orderapplication.ui.order.details.REFUND_ISSUE_ID
import com.thinking.orderapplication.ui.order.details.SUPPORT_ORDER_ID
import com.thinking.orderapplication.ui.order.history.OrderHistoryRoute
import com.thinking.orderapplication.ui.order.history.OrderHistoryViewModel
import com.thinking.orderapplication.ui.payment.PaymentRecoveryViewModel
import com.thinking.orderapplication.ui.payment.PaymentRoute
import com.thinking.orderapplication.ui.payment.PaymentViewModel
import com.thinking.orderapplication.ui.product.details.ProductDetailsRoute
import com.thinking.orderapplication.ui.product.list.ProductListRoute
import com.thinking.orderapplication.ui.profile.ProfileRoute
import com.thinking.orderapplication.ui.review.ReviewsSectionRoute
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogRoute
import com.thinking.orderapplication.ui.store.list.StoreListRoute
import com.thinking.orderapplication.ui.wishlist.WishlistButtonRoute
import com.thinking.orderapplication.ui.wishlist.WishlistRoute
import com.thinking.orderapplication.ui.wishlist.WishlistViewModel

@Composable
fun CustomerNavHost(
    config: CustomerNavigationConfig,
    notificationRouter: CustomerNotificationRouter,
    sessionViewModel: SessionViewModel = hiltViewModel(),
    customerNavigationViewModel: CustomerNavigationViewModel = hiltViewModel(),
    paymentRecoveryViewModel: PaymentRecoveryViewModel = hiltViewModel(),
    cartBadgeViewModel: CartBadgeViewModel = hiltViewModel(),
) {
    val restoredSession by sessionViewModel.homeSession.collectAsStateWithLifecycle()
    val activeChannel by customerNavigationViewModel.activeChannel.collectAsStateWithLifecycle()
    val restorationComplete by customerNavigationViewModel.restorationComplete.collectAsStateWithLifecycle()
    val notificationDestination by notificationRouter.destination.collectAsStateWithLifecycle()
    val cartItemCount by cartBadgeViewModel.itemCount.collectAsStateWithLifecycle()
    val preferredCartChannel by cartBadgeViewModel.preferredChannel.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val homeSession = restoredSession
    if (homeSession == null || !restorationComplete) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val sessionId = homeSession.id
    val sessionState = if (sessionId == null) SessionState.SignedOut else SessionState.SignedIn
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var selectedBottomDestination by rememberSaveable {
        mutableStateOf(CustomerBottomDestination.HOME)
    }
    val initialPreview = remember(sessionId) { customerNavigationViewModel.activeChannel.value ?: OrderChannel.FOOD }
    val homePreview = homeSession.previewChannel ?: initialPreview
    // A pending Home entry is an intent, not a second owner of Search's saved filter.
    var pendingHomeSearchChannel by rememberSaveable { mutableStateOf<OrderChannel?>(null) }

    LaunchedEffect(backStackEntry) {
        if (currentRoute == CustomerRoute.NOTIFICATIONS) {
            selectedBottomDestination = backStackEntry?.savedStateHandle?.get<String>(UPDATES_SOURCE_TAB)
                ?.let { name -> CustomerBottomDestination.entries.firstOrNull { it.name == name } }
                ?.takeUnless { it == CustomerBottomDestination.NOTIFICATIONS }
                ?: CustomerBottomDestination.entries.firstOrNull { it.route == navController.previousBackStackEntry?.destination?.route }
                ?.takeUnless { it == CustomerBottomDestination.NOTIFICATIONS }
                ?: selectedBottomDestination.takeUnless { it == CustomerBottomDestination.NOTIFICATIONS }
                ?: CustomerBottomDestination.HOME
        } else {
            CustomerBottomDestination.entries.firstOrNull { it.route == currentRoute }?.let {
                selectedBottomDestination = it
            }
        }
    }

    var observedSession by rememberSaveable { mutableStateOf(sessionId) }
    LaunchedEffect(sessionId) {
        if (sessionId != null) {
            if (homeSession.previewChannel == null) sessionViewModel.saveHomePreview(sessionId, initialPreview, onlyIfMissing = true)
            cartBadgeViewModel.refresh()
        }
        if (customerSessionRequiresRootReset(observedSession, sessionId)) {
            if (observedSession != null) notificationRouter.clearForAccountSwitch()
            navController.navigate(customerRootGraph(sessionState)) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
            selectedBottomDestination = CustomerBottomDestination.HOME
            pendingHomeSearchChannel = null
            observedSession = sessionId
        }
    }

    LaunchedEffect(Unit) {
        customerNavigationViewModel.navigationCommands.collect { command ->
            when (command) {
                is ChannelNavigationCommand.ResetChannelSubtree -> navController.navigate(CustomerRoute.stores(command.channel)) {
                    popUpTo(CustomerRoute.HOME) { inclusive = false }
                    launchSingleTop = true
                }
                ChannelNavigationCommand.ShowHome -> navController.navigateBottom(CustomerBottomDestination.HOME)
            }
        }
    }

    LaunchedEffect(sessionState, notificationDestination) {
        val destination = notificationDestination ?: return@LaunchedEffect
        if (sessionState == SessionState.SignedIn) {
            if (notificationRouter.belongsToCurrentAccount(destination)) {
                navController.openCustomerTarget(destination.target, destination.origin)
            }
            notificationRouter.consume(destination)
        }
    }

    RestoreOwnedPayment(navController, sessionId, paymentRecoveryViewModel, CustomerRoute.PAYMENT) { payment, channel ->
        navController.navigateSingleTop(CustomerRoute.payment(channel, payment.ids.orderId, payment.ids.paymentId))
    }

    val selectedTab = selectedBottomDestination.takeUnless { it == CustomerBottomDestination.NOTIFICATIONS }
        ?: CustomerBottomDestination.HOME
    val openUpdates: () -> Unit = { navController.openContextualUpdates(selectedTab) }
    val showBottomBar = sessionState == SessionState.SignedIn && isCustomerBottomBarRoute(currentRoute)
    CustomerScaffold(
        showBottomBar = showBottomBar,
        selectedDestination = selectedTab,
        cartCount = cartItemCount,
        onCart = {
            val entry = navController.currentBackStackEntry
            val channel = resolveCustomerCartChannel(
                entry?.destination?.route, entry?.arguments?.getString(ORDER_CHANNEL_ROUTE_ARGUMENT),
                homePreview, activeChannel, preferredCartChannel,
            )
            if (sessionState == SessionState.SignedIn && channel != null) {
                customerNavigationViewModel.activateCommerceChannel(channel) {
                    navController.navigateSingleTop(CustomerRoute.cart(channel))
                }
            }
        },
        onDestination = { destination ->
            navController.selectCustomerBottomTab(destination, selectedTab)
            selectedBottomDestination = destination
        },
    ) { scaffoldPadding ->
        NavHost(
            navController = navController,
            startDestination = customerRootGraph(sessionState),
            modifier = Modifier.padding(scaffoldPadding),
        ) {
            navigation(startDestination = CustomerRoute.LOGIN, route = CustomerGraph.AUTH) {
                composable(CustomerRoute.LOGIN) {
                    LoginRoute(
                        onLoginSuccess = {
                            navController.navigate(CustomerGraph.MAIN) {
                                popUpTo(CustomerGraph.AUTH) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onRegisterClick = { navController.navigateSingleTop(CustomerRoute.REGISTER) },
                    )
                }
                composable(CustomerRoute.REGISTER) {
                    RegisterRoute(
                        onRegistrationSuccess = {
                            navController.navigate(CustomerRoute.LOGIN) {
                                popUpTo(CustomerRoute.REGISTER) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onLoginClick = navController::popBackStack,
                    )
                }
            }

            navigation(startDestination = CustomerRoute.HOME, route = CustomerGraph.MAIN) {
                composable(CustomerRoute.HOME) {
                    val addressViewModel: AddressListViewModel = hiltViewModel()
                    val marketHomeViewModel: MarketHomeDiscoveryViewModel = hiltViewModel()
                    val addressState by addressViewModel.uiState.collectAsStateWithLifecycle()
                    val deliveryAddress = addressState.addresses
                        .firstOrNull { it.isDefault }
                        ?.let { "${it.type.lowercase().replaceFirstChar(Char::uppercase)} · ${it.addressLine1}, ${it.city}" }
                        ?: addressState.addresses.firstOrNull()
                            ?.let { "${it.type.lowercase().replaceFirstChar(Char::uppercase)} · ${it.addressLine1}, ${it.city}" }
                        ?: if (addressState.isLoading) "Loading delivery address…" else "Choose delivery address"
                    CustomerHomeDiscoveryRoute(
                        marketViewModel = marketHomeViewModel,
                        homeOwnerId = sessionId,
                        imageBaseUrl = config.apiBaseUrl,
                        onRetryAddress = addressViewModel::retryFailedLoad,
                        onProduct = { product ->
                            customerNavigationViewModel.activateCommerceChannel(product.orderChannel) {
                                // Summary previews never preselect an incomplete variant list.
                                navController.navigateSingleTop(CustomerRoute.product(product.orderChannel, product.id))
                            }
                        },
                        onStore = { store ->
                            customerNavigationViewModel.activateCommerceChannel(store.orderChannel) {
                                navController.navigateSingleTop(CustomerRoute.storeCatalog(store.orderChannel, store.id))
                            }
                        },
                        modifier = Modifier.consumeWindowInsets(scaffoldPadding),
                        deliveryAddress = deliveryAddress,
                        onDeliveryAddress = { navController.navigateSingleTop(CustomerRoute.PROFILE_ADDRESSES) },
                        onBrowse = customerNavigationViewModel::select,
                        onSearch = { channel ->
                            pendingHomeSearchChannel = channel
                            navController.navigateBottom(CustomerBottomDestination.SEARCH)
                            // A scoped Home request opens Search, even if its saved tab had a child.
                            navController.popBackStack(CustomerRoute.SEARCH, inclusive = false)
                        },
                        cartItemCount = cartItemCount,
                        initialChannel = activeChannel ?: OrderChannel.FOOD,
                        onCart = { channel ->
                            customerNavigationViewModel.activateCommerceChannel(channel) {
                                navController.navigateSingleTop(CustomerRoute.cart(channel))
                            }
                        },
                        onFoodOrderHistory = { navController.navigateBottom(CustomerBottomDestination.ORDERS) },
                        previewChannel = homePreview,
                        onPreviewChannelChange = sessionId?.let { id ->
                            { channel -> sessionViewModel.saveHomePreview(id, channel) }
                        },
                        onUpdates = openUpdates,
                        homeMenu = if (sessionState == SessionState.SignedIn) HomeMenuActions(
                            onProfile = { navController.navigateBottom(CustomerBottomDestination.PROFILE) },
                            onWishlist = { navController.navigateSingleTop(CustomerRoute.ACCOUNT_WISHLIST) },
                        ) else null,
                    )
                }
                composable(CustomerRoute.SEARCH) {
                    CustomerSearchRoute(
                        imageBaseUrl = config.apiBaseUrl,
                        cartItemCount = cartItemCount,
                        requestedChannel = pendingHomeSearchChannel,
                        onSearchRequestConsumed = { pendingHomeSearchChannel = null },
                        onCart = {
                            val channel = activeChannel ?: preferredCartChannel ?: OrderChannel.FOOD
                            customerNavigationViewModel.activateCommerceChannel(channel) {
                                navController.navigateSingleTop(CustomerRoute.cart(channel))
                            }
                        },
                        onUpdates = openUpdates,
                        onStore = { store ->
                            customerNavigationViewModel.activateCommerceChannel(store.orderChannel) {
                                navController.navigateSingleTop(CustomerRoute.storeCatalog(store.orderChannel, store.id))
                            }
                        },
                        onProduct = { product ->
                            customerNavigationViewModel.activateCommerceChannel(product.orderChannel) {
                                navController.navigateSingleTop(CustomerRoute.product(product.orderChannel, product.id, product.defaultVariantId))
                            }
                        },
                    )
                }
                composable(CustomerRoute.STORES, channelArguments()) { entry ->
                    val channel = entry.requireChannel()
                    if (!entry.channelMatches(activeChannel, navController)) return@composable
                    StoreListRoute(
                        imageBaseUrl = config.apiBaseUrl,
                        onStoreClick = { navController.navigateSingleTop(CustomerRoute.storeCatalog(channel, it)) },
                        onLegacyProducts = { navController.navigateSingleTop(CustomerRoute.products(channel)) },
                        onCartClick = { navController.navigateSingleTop(CustomerRoute.cart(channel)) },
                        onProfileClick = { navController.navigateBottom(CustomerBottomDestination.PROFILE) },
                        onLogout = sessionViewModel::logout,
                        cartItemCount = cartItemCount,
                        showLegacyAccountActions = false,
                        bazaarilla = true,
                        modifier = Modifier.consumeWindowInsets(scaffoldPadding),
                        market = channel == OrderChannel.MARKET,
                        onUpdates = openUpdates,
                    )
                }
                composable(
                    CustomerRoute.STORE_CATALOG,
                    channelArguments() + navArgument(CustomerRoute.STORE_ID) { type = NavType.LongType },
                ) { entry ->
                    val channel = entry.requireChannel()
                    if (!entry.channelMatches(activeChannel, navController)) return@composable
                    StoreCatalogRoute(
                        config.apiBaseUrl,
                        navController::popBackStack,
                        { navController.navigateSingleTop(CustomerRoute.product(channel, it)) },
                        { navController.navigateSingleTop(CustomerRoute.cart(channel)) },
                        cartItemCount = cartItemCount,
                        backLabel = if (navController.previousBackStackEntry?.destination?.route == CustomerRoute.HOME)
                            stringResource(com.thinking.orderapplication.app.navigation.R.string.home_catalog_back) else "Stores",
                        bazaarilla = true,
                        modifier = Modifier.consumeWindowInsets(scaffoldPadding),
                        market = channel == OrderChannel.MARKET,
                        onUpdates = openUpdates,
                    )
                }
                composable(CustomerRoute.PRODUCTS, channelArguments()) { entry ->
                    val channel = entry.requireChannel()
                    if (!entry.channelMatches(activeChannel, navController)) return@composable
                    ProductListRoute(
                        imageBaseUrl = config.apiBaseUrl,
                        onProductClick = { navController.navigateSingleTop(CustomerRoute.product(channel, it)) },
                        onCartClick = { navController.navigateSingleTop(CustomerRoute.cart(channel)) },
                        onOrdersClick = { navController.navigateBottom(CustomerBottomDestination.ORDERS) },
                        onWishlistClick = { navController.navigateSingleTop(CustomerRoute.wishlist(channel)) },
                        onProfileClick = { navController.navigateBottom(CustomerBottomDestination.PROFILE) },
                        onLogout = sessionViewModel::logout,
                        cartItemCount = cartItemCount,
                        showLegacyAccountActions = false,
                        onUpdates = openUpdates,
                    )
                }
                composable(
                    CustomerRoute.PRODUCT,
                    channelArguments() + listOf(
                        navArgument(CustomerRoute.PRODUCT_ID) { type = NavType.LongType },
                        navArgument(CustomerRoute.VARIANT_ID) { type = NavType.LongType; defaultValue = -1L },
                    ),
                ) { entry ->
                    val channel = entry.requireChannel()
                    if (!entry.channelMatches(activeChannel, navController)) return@composable
                    ProductDetailsRoute(
                        config.apiBaseUrl,
                        navController::popBackStack,
                        { navController.navigateSingleTop(CustomerRoute.cart(channel)) },
                        { navController.navigateSingleTop(CustomerRoute.wishlist(channel)) },
                        cartItemCount = cartItemCount,
                        wishlistContent = { variant, open -> WishlistButtonRoute(variant, open, bazaarilla = true) },
                        reviewsContent = { ReviewsSectionRoute(bazaarilla = true) },
                        bazaarilla = true,
                        modifier = Modifier.consumeWindowInsets(scaffoldPadding),
                        market = channel == OrderChannel.MARKET,
                        onUpdates = openUpdates,
                    )
                }
                composable(CustomerRoute.WISHLIST, channelArguments()) { entry ->
                    val channel = entry.requireChannel()
                    if (!entry.channelMatches(activeChannel, navController)) return@composable
                    WishlistRoute(
                        navController::popBackStack,
                        { navController.navigateSingleTop(CustomerRoute.stores(channel)) },
                        { item -> navController.navigateSingleTop(CustomerRoute.product(channel, item.productId, item.selectedVariantId)) },
                        { navController.navigateSingleTop(CustomerRoute.cart(channel)) },
                        cartItemCount = cartItemCount,
                    )
                }
                composable(
                    CustomerRoute.ACCOUNT_ORDERS,
                    listOf(navArgument(OrderHistoryViewModel.UNIFIED_ARGUMENT) {
                        type = NavType.BoolType
                        defaultValue = true
                    }),
                ) {
                    OrderHistoryRoute(
                        onBack = { navController.navigateBottom(CustomerBottomDestination.HOME) },
                        onOrderClick = { order ->
                            navController.navigateSingleTop(CustomerRoute.orderDetails(
                                order.orderChannel,
                                order.id,
                                CustomerNavigationOrigin.ORDERS,
                            ))
                        },
                        onContinueShopping = { navController.navigateBottom(CustomerBottomDestination.HOME) },
                        topLevelTitle = "Orders",
                        showTopLevelBack = false,
                        customerRootStyle = true,
                        onUpdates = openUpdates,
                    )
                }
                composable(
                    CustomerRoute.ACCOUNT_WISHLIST,
                    listOf(navArgument(WishlistViewModel.UNIFIED_ARGUMENT) {
                        type = NavType.BoolType
                        defaultValue = true
                    }),
                ) {
                    WishlistRoute(
                        navController::popBackStack,
                        { navController.navigateBottom(CustomerBottomDestination.HOME) },
                        { item -> customerNavigationViewModel.activateCommerceChannel(item.orderChannel) {
                            navController.navigateSingleTop(CustomerRoute.product(item.orderChannel, item.productId, item.selectedVariantId))
                        } },
                        { filteredChannel ->
                            val channel = filteredChannel ?: activeChannel ?: preferredCartChannel ?: OrderChannel.FOOD
                            customerNavigationViewModel.activateCommerceChannel(channel) {
                                navController.navigateSingleTop(CustomerRoute.cart(channel))
                            }
                        },
                        cartItemCount = cartItemCount,
                    )
                }
                composable(CustomerRoute.NOTIFICATIONS) {
                    NotificationInboxRoute(
                        onBack = { if (!navController.popBackStack()) navController.navigateBottom(CustomerBottomDestination.HOME) },
                        onOrder = { notification ->
                            notification.customerTarget()?.let { target ->
                                navController.openCustomerTarget(
                                    target,
                                    CustomerNavigationOrigin.NOTIFICATIONS,
                                )
                            }
                        },
                    )
                }
                composable(CustomerRoute.PROFILE) {
                    ProfileRoute(
                        onBack = { navController.navigateBottom(CustomerBottomDestination.HOME) },
                        onAddresses = { navController.navigateSingleTop(CustomerRoute.PROFILE_ADDRESSES) },
                        onOrders = { navController.navigateBottom(CustomerBottomDestination.ORDERS) },
                        onWishlist = { navController.navigateSingleTop(CustomerRoute.ACCOUNT_WISHLIST) },
                        onLogout = sessionViewModel::logout,
                        onBecomeSeller = config.sellerOnboardingUrl.takeIf(String::isNotBlank)?.let { url ->
                            ({ uriHandler.openUri(url) })
                        },
                        showTopLevelBack = false,
                        showOrderHistory = false,
                        customerRootStyle = true,
                        onUpdates = openUpdates,
                    )
                }
                composable(CustomerRoute.PROFILE_ADDRESSES) {
                    AddressManagementRoute(
                        navController::popBackStack,
                        { navController.navigateSingleTop(CustomerRoute.profileAddressEditor()) },
                        { navController.navigateSingleTop(CustomerRoute.profileAddressEditor(it)) },
                    )
                }
                composable(
                    CustomerRoute.PROFILE_ADDRESS_EDITOR,
                    listOf(navArgument(CustomerRoute.ADDRESS_ID) {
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

            navigation(startDestination = CustomerRoute.CART, route = CustomerGraph.PURCHASE) {
                composable(CustomerRoute.CART, channelArguments()) { entry ->
                    val channel = entry.requireChannel()
                    if (!entry.channelMatches(activeChannel, navController)) return@composable
                    CartRoute(
                        onBack = {
                            if (!navController.popBackStack()) {
                                navController.navigateBottom(CustomerBottomDestination.HOME)
                            }
                        },
                        onBackToProducts = {
                            if (!navController.popBackStack(CustomerRoute.stores(channel), false)) {
                                navController.navigateSingleTop(CustomerRoute.stores(channel))
                            }
                        },
                        onCheckout = { navController.navigateSingleTop(CustomerRoute.checkout(channel)) },
                        onMarketCheckout = { scope ->
                            if (sessionId != null && channel == OrderChannel.MARKET) {
                                navController.navigateSingleTop(CustomerRoute.checkout(channel, scope, sessionId))
                            }
                        },
                    )
                }
                composable(
                    CustomerRoute.CHECKOUT,
                    channelArguments() + listOf(
                        navArgument(MarketCheckoutScope.STORE_ARGUMENT) { type = NavType.LongType; defaultValue = -1L },
                        navArgument(MarketCheckoutScope.CART_ARGUMENT) { type = NavType.LongType; defaultValue = -1L },
                        navArgument(MarketCheckoutScope.SESSION_ARGUMENT) { type = NavType.StringType; nullable = true; defaultValue = null },
                    ),
                ) { entry ->
                    val channel = entry.requireChannel()
                    if (!entry.channelMatches(activeChannel, navController)) return@composable
                    val returnMessage by entry.savedStateHandle
                        .getStateFlow<String?>(PAYMENT_RETURN_MESSAGE, null)
                        .collectAsStateWithLifecycle()
                    val returnedAddressId by entry.savedStateHandle
                        .getStateFlow<Long?>(CHECKOUT_RETURNED_ADDRESS_ID, null)
                        .collectAsStateWithLifecycle()
                    CheckoutRoute(
                        onBack = navController::popBackStack,
                        onOrderCreated = { event ->
                            if (event.paymentMethod == PaymentMethod.CASH_ON_DELIVERY) {
                                navController.trackCustomerOrderAfterPayment(channel, event.orderId)
                            } else if (event.newOrderCreatedInProcess) {
                                navController.navigateSingleTop(CustomerRoute.payment(channel, event.orderId))
                                navController.currentBackStackEntry?.let { paymentRecoveryViewModel.authorizeNewPayment(it.id) }
                            }
                        },
                        onManageAddresses = {
                            navController.navigateSingleTop(CustomerRoute.CHECKOUT_ADDRESSES)
                        },
                        onResumePayment = {
                            navController.navigateSingleTop(CustomerRoute.payment(channel, it))
                            navController.currentBackStackEntry?.let { entry -> paymentRecoveryViewModel.authorizeNewPayment(entry.id) }
                        },
                        paymentReturnMessage = returnMessage,
                        onPaymentReturnConsumed = {
                            entry.savedStateHandle[PAYMENT_RETURN_MESSAGE] = null
                        },
                        returnedAddressId = returnedAddressId,
                        onReturnedAddressConsumed = {
                            entry.savedStateHandle[CHECKOUT_RETURNED_ADDRESS_ID] = null
                        },
                    )
                }
                composable(CustomerRoute.CHECKOUT_ADDRESSES) {
                    AddressManagementRoute(
                        onBack = { navController.popBackStack(CustomerRoute.CHECKOUT, false) },
                        onAdd = { navController.navigateSingleTop(CustomerRoute.checkoutAddressEditor()) },
                        onEdit = { navController.navigateSingleTop(CustomerRoute.checkoutAddressEditor(it)) },
                    )
                }
                composable(
                    CustomerRoute.CHECKOUT_ADDRESS_EDITOR,
                    listOf(navArgument(CustomerRoute.ADDRESS_ID) {
                        type = NavType.LongType
                        defaultValue = AddressEditorViewModel.NEW_ADDRESS_ID
                    }),
                ) {
                    AddressEditorRoute(
                        onBack = { navController.popBackStack(CustomerRoute.CHECKOUT, false) },
                        onSaved = { addressId ->
                            runCatching { navController.getBackStackEntry(CustomerRoute.CHECKOUT) }
                                .getOrNull()
                                ?.savedStateHandle
                                ?.set(CHECKOUT_RETURNED_ADDRESS_ID, addressId)
                            navController.popBackStack(CustomerRoute.CHECKOUT, false)
                        },
                    )
                }
                composable(
                    CustomerRoute.PAYMENT,
                    channelArguments() + listOf(
                        navArgument(CustomerRoute.ORDER_ID) { type = NavType.LongType },
                        navArgument(CustomerRoute.RECOVERED) { type = NavType.BoolType; defaultValue = false },
                        navArgument(PaymentViewModel.RECOVERED_PAYMENT_ID_KEY) {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                    ),
                ) { entry ->
                    val channel = entry.requireChannel()
                    PaymentRoute(
                        onBack = {
                            navController.leaveCustomerPayment(entry, PENDING_PAYMENT_RETURN_MESSAGE)
                        },
                        onBackAfterSuccess = { navController.openCustomerOrdersAfterPayment() },
                        onOrderDetails = {
                            navController.popBackStack()
                            val origin = navController.currentBackStackEntry
                            if (origin?.destination?.route != CustomerRoute.ORDER_DETAILS ||
                                origin.requireChannel() != channel || origin.requireOrderId() != it
                            ) {
                                navController.navigateSingleTop(CustomerRoute.orderDetails(
                                    channel, it, CustomerNavigationOrigin.ORDERS,
                                ))
                            }
                        },
                        onOrderDetailsAfterSuccess = { navController.trackCustomerOrderAfterPayment(channel, it) },
                        onSuccess = { navController.trackCustomerOrderAfterPayment(channel, it) },
                        onCheckoutInterrupted = { navController.leaveCustomerPayment(entry, it) },
                        onLeavingPayment = { navController.currentBackStackEntry == entry },
                        isCurrentPayment = { navController.currentBackStackEntry == entry },
                        consumeNewPaymentAuthorization = { paymentRecoveryViewModel.consumeNewPaymentAuthorization(entry.id) },
                        sandboxPaymentAllowed = config.sandboxPaymentAllowed,
                        bazaarillaChannel = channel,
                    )
                }
            }

            navigation(startDestination = CustomerRoute.ORDER_DETAILS, route = CustomerGraph.ORDER) {
                composable(CustomerRoute.ORDER_DETAILS, orderArguments()) { entry ->
                    val channel = entry.requireChannel()
                    val orderId = entry.requireOrderId()
                    val origin = entry.requireOrigin()
                    OrderDetailsRoute(
                        onBack = { navController.navigateToOrigin(origin) },
                        showResumePayment = true,
                        bazaarilla = true,
                        onResumePayment = { navController.navigateSingleTop(CustomerRoute.payment(channel, it)) },
                        onTracking = {
                            navController.navigateSingleTop(CustomerRoute.tracking(channel, orderId, origin))
                        },
                        onReceipt = {
                            navController.navigateSingleTop(CustomerRoute.receipt(channel, orderId, origin))
                        },
                        onReportIssue = {
                            navController.navigateSingleTop(CustomerRoute.issueCreation(channel, orderId, origin))
                        },
                        onIssueDetails = {
                            navController.navigateSingleTop(CustomerRoute.issueDetails(it, origin, orderId = orderId))
                        },
                        onRefundDetails = {
                            navController.navigateSingleTop(CustomerRoute.refundDetails(it, origin, orderId = orderId))
                        },
                    )
                }
                composable(CustomerRoute.TRACKING, orderChildArguments()) { entry ->
                    OrderTrackingRoute(onBack = {
                        if (entry.isDirectTarget()) navController.navigateToOrigin(entry.requireOrigin())
                        else navController.popBackStack()
                    }, bazaarilla = true)
                }
                composable(CustomerRoute.RECEIPT, orderChildArguments()) {
                    OrderReceiptRoute(onBack = navController::popBackStack)
                }
                composable(CustomerRoute.ISSUE_CREATE, orderChildArguments()) { entry ->
                    val origin = entry.requireOrigin()
                    IssueCreationRoute(
                        onBack = navController::popBackStack,
                        onCreated = { issueId ->
                            navController.navigate(CustomerRoute.issueDetails(issueId, origin, orderId = entry.requireOrderId())) {
                                popUpTo(CustomerRoute.ISSUE_CREATE) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable(CustomerRoute.ISSUE_DETAILS, issueArguments()) { entry ->
                    val origin = entry.requireOrigin()
                    IssueDetailsRoute(
                        onBack = {
                            if (entry.isDirectTarget()) navController.navigateToOrigin(origin)
                            else navController.popBackStack()
                        },
                        onRefund = {
                            navController.navigateSingleTop(CustomerRoute.refundDetails(
                                it, origin, orderId = entry.arguments?.getLong(SUPPORT_ORDER_ID)?.takeIf { id -> id > 0 },
                                issueId = entry.arguments?.getLong(CustomerRoute.ISSUE_ID),
                            ))
                        },
                    )
                }
                composable(CustomerRoute.REFUND_DETAILS, refundArguments()) { entry ->
                    RefundDetailsRoute(onBack = {
                        if (entry.isDirectTarget()) navController.navigateToOrigin(entry.requireOrigin())
                        else navController.popBackStack()
                    })
                }
            }
        }
    }
}

data class CustomerNavigationConfig(
    val applicationName: String,
    val apiBaseUrl: String,
    val sandboxPaymentAllowed: Boolean,
    val sellerOnboardingUrl: String = "",
)

internal object CustomerGraph {
    const val AUTH = "auth_graph"
    const val MAIN = "main_graph"
    const val PURCHASE = "purchase_graph"
    const val ORDER = "order_graph"
}

internal object CustomerRoute {
    const val LOGIN = "customer/login"
    const val REGISTER = "customer/register"
    const val HOME = "customer/home"
    const val SEARCH = "customer/search"
    const val STORE_ID = "storeId"
    const val PRODUCT_ID = "productId"
    const val VARIANT_ID = "initialVariantId"
    const val ORDER_ID = "orderId"
    const val ADDRESS_ID = "addressId"
    const val ORIGIN = "origin"
    const val DIRECT = "direct"
    const val RECOVERED = PaymentViewModel.RECOVERED_KEY
    private const val RECOVERED_PAYMENT_ID = PaymentViewModel.RECOVERED_PAYMENT_ID_KEY
    const val ISSUE_ID = "issueId"
    const val REFUND_ID = "refundId"
    const val STORES = "customer/stores/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val STORE_CATALOG = "$STORES/{$STORE_ID}"
    const val PRODUCTS = "customer/products/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val PRODUCT = "$PRODUCTS/{$PRODUCT_ID}?$VARIANT_ID={$VARIANT_ID}"
    const val CART = "customer/cart/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val CHECKOUT = "customer/checkout/{$ORDER_CHANNEL_ROUTE_ARGUMENT}" +
        "?${MarketCheckoutScope.STORE_ARGUMENT}={${MarketCheckoutScope.STORE_ARGUMENT}}" +
        "&${MarketCheckoutScope.CART_ARGUMENT}={${MarketCheckoutScope.CART_ARGUMENT}}" +
        "&${MarketCheckoutScope.SESSION_ARGUMENT}={${MarketCheckoutScope.SESSION_ARGUMENT}}"
    const val WISHLIST = "customer/wishlist/{$ORDER_CHANNEL_ROUTE_ARGUMENT}"
    const val ORDER_DETAILS = "customer/order/{$ORDER_CHANNEL_ROUTE_ARGUMENT}/{$ORDER_ID}?$ORIGIN={$ORIGIN}"
    const val TRACKING = "customer/order/{$ORDER_CHANNEL_ROUTE_ARGUMENT}/{$ORDER_ID}/tracking?$ORIGIN={$ORIGIN}&$DIRECT={$DIRECT}"
    const val RECEIPT = "customer/order/{$ORDER_CHANNEL_ROUTE_ARGUMENT}/{$ORDER_ID}/receipt?$ORIGIN={$ORIGIN}&$DIRECT={$DIRECT}"
    const val ISSUE_CREATE = "customer/order/{$ORDER_CHANNEL_ROUTE_ARGUMENT}/{$ORDER_ID}/issue/new?$ORIGIN={$ORIGIN}&$DIRECT={$DIRECT}"
    const val ISSUE_DETAILS = "customer/issue/{$ISSUE_ID}?$ORIGIN={$ORIGIN}&$DIRECT={$DIRECT}&$SUPPORT_ORDER_ID={$SUPPORT_ORDER_ID}"
    const val REFUND_DETAILS = "customer/refund/{$REFUND_ID}?$ORIGIN={$ORIGIN}&$DIRECT={$DIRECT}" +
        "&$SUPPORT_ORDER_ID={$SUPPORT_ORDER_ID}&$REFUND_ISSUE_ID={$REFUND_ISSUE_ID}"
    const val PAYMENT = "customer/payment/{$ORDER_CHANNEL_ROUTE_ARGUMENT}/{$ORDER_ID}" +
        "?$RECOVERED={$RECOVERED}&$RECOVERED_PAYMENT_ID={$RECOVERED_PAYMENT_ID}"
    const val PROFILE = "customer/profile"
    const val PROFILE_ADDRESSES = "customer/profile/addresses"
    const val PROFILE_ADDRESS_EDITOR = "customer/profile/address-editor?$ADDRESS_ID={$ADDRESS_ID}"
    const val CHECKOUT_ADDRESSES = "customer/checkout/addresses"
    const val CHECKOUT_ADDRESS_EDITOR = "customer/checkout/address-editor?$ADDRESS_ID={$ADDRESS_ID}"
    const val ACCOUNT_ORDERS = "customer/account/orders?unifiedAccountExperience=true"
    const val ACCOUNT_WISHLIST = "customer/account/wishlist?unifiedAccountExperience=true"
    const val NOTIFICATIONS = "customer/account/notifications"

    fun stores(channel: OrderChannel) = "customer/stores/${channel.name}"
    fun storeCatalog(channel: OrderChannel, id: Long) = "${stores(channel)}/$id"
    fun products(channel: OrderChannel) = "customer/products/${channel.name}"
    fun product(channel: OrderChannel, id: Long, variant: Long? = null) =
        "${products(channel)}/$id" + (variant?.let { "?$VARIANT_ID=$it" } ?: "")
    fun cart(channel: OrderChannel) = "customer/cart/${channel.name}"
    fun checkout(channel: OrderChannel, scope: MarketCheckoutScope? = null, owner: String? = null) =
        "customer/checkout/${channel.name}" + if (scope != null && owner != null) {
            "?${MarketCheckoutScope.STORE_ARGUMENT}=${scope.storeId}&${MarketCheckoutScope.CART_ARGUMENT}=${scope.cartId}" +
                "&${MarketCheckoutScope.SESSION_ARGUMENT}=${android.net.Uri.encode(owner)}"
        } else ""
    fun wishlist(channel: OrderChannel) = "customer/wishlist/${channel.name}"
    fun orderDetails(
        channel: OrderChannel,
        id: Long,
        origin: CustomerNavigationOrigin = CustomerNavigationOrigin.ORDERS,
    ) = "customer/order/${channel.name}/$id?$ORIGIN=${origin.name}"
    fun tracking(channel: OrderChannel, id: Long, origin: CustomerNavigationOrigin, direct: Boolean = false) =
        "customer/order/${channel.name}/$id/tracking?$ORIGIN=${origin.name}&$DIRECT=$direct"
    fun receipt(channel: OrderChannel, id: Long, origin: CustomerNavigationOrigin) =
        "customer/order/${channel.name}/$id/receipt?$ORIGIN=${origin.name}&$DIRECT=false"
    fun issueCreation(channel: OrderChannel, id: Long, origin: CustomerNavigationOrigin) =
        "customer/order/${channel.name}/$id/issue/new?$ORIGIN=${origin.name}&$DIRECT=false"
    fun issueDetails(id: Long, origin: CustomerNavigationOrigin, direct: Boolean = false, orderId: Long? = null) =
        "customer/issue/$id?$ORIGIN=${origin.name}&$DIRECT=$direct" + (orderId?.let { "&$SUPPORT_ORDER_ID=$it" } ?: "")
    fun refundDetails(id: Long, origin: CustomerNavigationOrigin, direct: Boolean = false, orderId: Long? = null, issueId: Long? = null) =
        "customer/refund/$id?$ORIGIN=${origin.name}&$DIRECT=$direct" +
            (orderId?.let { "&$SUPPORT_ORDER_ID=$it" } ?: "") + (issueId?.let { "&$REFUND_ISSUE_ID=$it" } ?: "")
    fun payment(channel: OrderChannel, id: Long, recoveredPaymentId: Long? = null) =
        "customer/payment/${channel.name}/$id?$RECOVERED=${recoveredPaymentId != null}" +
            (recoveredPaymentId?.let { "&$RECOVERED_PAYMENT_ID=$it" } ?: "")
    fun profileAddressEditor(id: Long = AddressEditorViewModel.NEW_ADDRESS_ID) =
        "customer/profile/address-editor?$ADDRESS_ID=$id"
    fun checkoutAddressEditor(id: Long = AddressEditorViewModel.NEW_ADDRESS_ID) =
        "customer/checkout/address-editor?$ADDRESS_ID=$id"
}

internal const val PAYMENT_RETURN_MESSAGE = "paymentReturnMessage"
private const val PENDING_PAYMENT_RETURN_MESSAGE = "Payment is still pending. You can resume it from Checkout."
private const val CHECKOUT_RETURNED_ADDRESS_ID = "checkoutReturnedAddressId"

private fun channelArguments() = listOf(navArgument(ORDER_CHANNEL_ROUTE_ARGUMENT) { type = NavType.StringType })

private fun orderArguments() = channelArguments() + listOf(
    navArgument(CustomerRoute.ORDER_ID) { type = NavType.LongType },
    navArgument(CustomerRoute.ORIGIN) {
        type = NavType.StringType
        defaultValue = CustomerNavigationOrigin.ORDERS.name
    },
)

private fun orderChildArguments() = orderArguments() + navArgument(CustomerRoute.DIRECT) {
    type = NavType.BoolType
    defaultValue = false
}

private fun issueArguments() = listOf(
    navArgument(CustomerRoute.ISSUE_ID) { type = NavType.LongType },
    navArgument(CustomerRoute.ORIGIN) {
        type = NavType.StringType
        defaultValue = CustomerNavigationOrigin.ORDERS.name
    },
    navArgument(CustomerRoute.DIRECT) { type = NavType.BoolType; defaultValue = false },
    navArgument(SUPPORT_ORDER_ID) { type = NavType.LongType; defaultValue = -1L },
)

private fun refundArguments() = listOf(
    navArgument(CustomerRoute.REFUND_ID) { type = NavType.LongType },
    navArgument(CustomerRoute.ORIGIN) {
        type = NavType.StringType
        defaultValue = CustomerNavigationOrigin.ORDERS.name
    },
    navArgument(CustomerRoute.DIRECT) { type = NavType.BoolType; defaultValue = false },
    navArgument(SUPPORT_ORDER_ID) { type = NavType.LongType; defaultValue = -1L },
    navArgument(REFUND_ISSUE_ID) { type = NavType.LongType; defaultValue = -1L },
)

private const val UPDATES_SOURCE_TAB = "updates_source_tab"

internal fun resolveCustomerCartChannel(
    route: String?,
    routeChannel: String?,
    homePreview: OrderChannel,
    activeChannel: OrderChannel?,
    preferredChannel: OrderChannel?,
): OrderChannel? = when (route) {
    CustomerRoute.HOME -> resolveRestoredChannel(homePreview, null)
    CustomerRoute.STORES, CustomerRoute.STORE_CATALOG, CustomerRoute.PRODUCTS, CustomerRoute.PRODUCT -> {
        val channel = OrderChannel.entries.firstOrNull { it.name == routeChannel && it != OrderChannel.UNKNOWN }
        channel?.let { resolveRestoredChannel(activeChannel, it) }
    }
    CustomerRoute.SEARCH, CustomerRoute.ACCOUNT_ORDERS, CustomerRoute.PROFILE, CustomerRoute.NOTIFICATIONS ->
        resolveRestoredChannel(activeChannel, null) ?: resolveRestoredChannel(preferredChannel, null) ?: OrderChannel.FOOD
    else -> null
}

internal fun NavHostController.openContextualUpdates(sourceTab: CustomerBottomDestination) {
    if (currentDestination?.route == CustomerRoute.NOTIFICATIONS) return
    navigateSingleTop(CustomerRoute.NOTIFICATIONS)
    currentBackStackEntry?.savedStateHandle?.set(UPDATES_SOURCE_TAB, sourceTab.name)
}

internal fun NavHostController.selectCustomerBottomTab(
    destination: CustomerBottomDestination,
    sourceTab: CustomerBottomDestination? = null,
) {
    if (currentDestination?.route == CustomerRoute.NOTIFICATIONS) {
        if (popBackStack() && destination == sourceTab && destination != CustomerBottomDestination.HOME) return
    }
    if (destination == CustomerBottomDestination.HOME && currentDestination?.route == CustomerRoute.HOME) return
    navigateBottom(destination, restoreTabState = destination != CustomerBottomDestination.HOME)
}

private fun NavHostController.navigateBottom(destination: CustomerBottomDestination, restoreTabState: Boolean = true) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = restoreTabState
    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) { launchSingleTop = true }
}

private fun NavHostController.openCustomerOrdersAfterPayment() {
    navigate(CustomerRoute.ACCOUNT_ORDERS) {
        popUpTo(CustomerRoute.HOME) { inclusive = false }
        launchSingleTop = true
    }
}

private fun NavHostController.trackCustomerOrderAfterPayment(channel: OrderChannel, orderId: Long) {
    openCustomerOrdersAfterPayment()
    navigate(CustomerRoute.orderDetails(channel, orderId, CustomerNavigationOrigin.ORDERS)) {
        launchSingleTop = true
    }
}

internal fun NavHostController.leaveCustomerPayment(paymentEntry: NavBackStackEntry, message: String) {
    if (currentBackStackEntry != paymentEntry) return
    val recovered = paymentEntry.arguments?.getBoolean(CustomerRoute.RECOVERED) == true ||
        (paymentEntry.arguments?.getLong(PaymentViewModel.RECOVERED_PAYMENT_ID_KEY) ?: -1L) > 0
    val origin = previousBackStackEntry
    if (!recovered && origin != null &&
        origin.arguments?.getString(ORDER_CHANNEL_ROUTE_ARGUMENT) == paymentEntry.requireChannel().name
    ) {
        when (origin.destination.route) {
            CustomerRoute.ORDER_DETAILS -> {
                if (origin.requireOrderId() == paymentEntry.requireOrderId() && popBackStack()) return
            }
            CustomerRoute.CHECKOUT -> {
                origin.savedStateHandle[PAYMENT_RETURN_MESSAGE] = message
                if (popBackStack()) return
            }
        }
    }
    // A saved Orders tab may contain this very Payment destination. Open Orders without restoring it.
    openCustomerOrdersAfterPayment()
}

private fun NavHostController.openCustomerTarget(
    target: CustomerNavigationTarget,
    origin: CustomerNavigationOrigin,
) {
    if (origin == CustomerNavigationOrigin.DEEPLINK_EXTERNAL) {
        navigateBottom(CustomerBottomDestination.HOME)
    }
    val route = when (target.kind) {
        CustomerNavigationTargetKind.ORDER_DETAILS -> CustomerRoute.orderDetails(
            requireNotNull(target.channel), requireNotNull(target.orderId), origin,
        )
        CustomerNavigationTargetKind.TRACKING -> CustomerRoute.tracking(
            requireNotNull(target.channel), requireNotNull(target.orderId), origin, direct = true,
        )
        CustomerNavigationTargetKind.ISSUE_DETAILS -> CustomerRoute.issueDetails(
            requireNotNull(target.issueId), origin, direct = true,
        )
        CustomerNavigationTargetKind.REFUND_DETAILS -> CustomerRoute.refundDetails(
            requireNotNull(target.refundId), origin, direct = true,
        )
        CustomerNavigationTargetKind.PROFILE -> CustomerRoute.PROFILE
    }
    navigateSingleTop(route)
}

private fun NavHostController.navigateToOrigin(origin: CustomerNavigationOrigin) {
    val destination = when (origin) {
        CustomerNavigationOrigin.ORDERS -> CustomerBottomDestination.ORDERS
        CustomerNavigationOrigin.NOTIFICATIONS -> CustomerBottomDestination.NOTIFICATIONS
        CustomerNavigationOrigin.HOME,
        CustomerNavigationOrigin.DEEPLINK_EXTERNAL,
        -> CustomerBottomDestination.HOME
    }
    // Prefer the actual origin entry so its list/scroll state is preserved and the order
    // child is removed. Restoring a saved tab stack here can otherwise restore the same
    // Order Details entry that is trying to leave.
    if (popBackStack(destination.route, inclusive = false)) return
    if (destination == CustomerBottomDestination.NOTIFICATIONS) {
        navigateBottom(CustomerBottomDestination.HOME, restoreTabState = false)
        openContextualUpdates(CustomerBottomDestination.HOME)
        return
    }
    navigate(destination.route) {
        popUpTo(CustomerRoute.HOME) { inclusive = false }
        launchSingleTop = true
    }
}

private fun AppNotification.customerTarget(): CustomerNavigationTarget? = when (aggregateType) {
    "ORDER_ISSUE" -> aggregateId?.let {
        CustomerNavigationTarget(CustomerNavigationTargetKind.ISSUE_DETAILS, issueId = it)
    }
    "ORDER_REFUND" -> aggregateId?.let {
        CustomerNavigationTarget(CustomerNavigationTargetKind.REFUND_DETAILS, refundId = it)
    }
    "SELLER_APPLICATION" -> CustomerNavigationTarget(CustomerNavigationTargetKind.PROFILE)
    else -> if (orderChannel != null && orderId != null) {
        CustomerNavigationTarget(CustomerNavigationTargetKind.ORDER_DETAILS, orderChannel, orderId)
    } else null
}

private fun NavBackStackEntry.requireChannel(): OrderChannel =
    requireNotNull(arguments?.getString(ORDER_CHANNEL_ROUTE_ARGUMENT)?.let {
        runCatching { OrderChannel.valueOf(it) }.getOrNull()
    })

private fun NavBackStackEntry.requireOrderId(): Long = requireNotNull(arguments?.getLong(CustomerRoute.ORDER_ID))

private fun NavBackStackEntry.requireOrigin(): CustomerNavigationOrigin =
    arguments?.getString(CustomerRoute.ORIGIN)?.let {
        runCatching { CustomerNavigationOrigin.valueOf(it) }.getOrNull()
    } ?: CustomerNavigationOrigin.ORDERS

private fun NavBackStackEntry.isDirectTarget(): Boolean = arguments?.getBoolean(CustomerRoute.DIRECT) == true

@Composable
private fun NavBackStackEntry.channelMatches(
    activeChannel: OrderChannel?,
    navController: NavHostController,
): Boolean {
    val matches = resolveRestoredChannel(activeChannel, requireChannel()) != null
    if (!matches) {
        LaunchedEffect(destination.route, activeChannel) {
            navController.navigateBottom(CustomerBottomDestination.HOME)
        }
    }
    return matches
}

internal fun customerRootDestination(state: SessionState): String = when (state) {
    SessionState.SignedIn -> CustomerRoute.HOME
    SessionState.Loading, SessionState.SignedOut -> CustomerRoute.LOGIN
}

internal fun customerRootGraph(state: SessionState): String = when (state) {
    SessionState.SignedIn -> CustomerGraph.MAIN
    SessionState.Loading, SessionState.SignedOut -> CustomerGraph.AUTH
}

internal fun customerSessionRequiresRootReset(previous: String?, current: String?): Boolean =
    previous != current

internal fun customerCheckoutDestination(
    channel: OrderChannel,
    orderId: Long,
    paymentMethod: PaymentMethod,
): String = if (paymentMethod == PaymentMethod.CASH_ON_DELIVERY) {
    CustomerRoute.orderDetails(channel, orderId)
} else {
    CustomerRoute.payment(channel, orderId)
}
