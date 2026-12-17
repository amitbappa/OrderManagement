package com.thinking.orderapplication.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.SessionPendingPayment
import com.thinking.orderapplication.ui.payment.PaymentRecoveryViewModel

@Composable
internal fun RestoreOwnedPayment(
    navController: NavHostController,
    sessionId: String?,
    viewModel: PaymentRecoveryViewModel,
    paymentRoute: String,
    fixedChannel: OrderChannel? = null,
    open: (SessionPendingPayment, OrderChannel) -> Unit,
) {
    val startup = remember(navController, sessionId) { PaymentStartupDestination() }
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    DisposableEffect(navController, startup, viewModel) {
        val listener = NavController.OnDestinationChangedListener { controller, _, _ ->
            controller.currentBackStackEntry?.let {
                startup.observe(it)
                viewModel.observeStartupNavigation(sessionId, it.id)
            }
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
    LaunchedEffect(viewModel, fixedChannel) { viewModel.observeLegacyRecovery(fixedChannel) }
    LaunchedEffect(startup.destination, pending) {
        val payment = pending ?: return@LaunchedEffect
        val channel = payment.ids.channel ?: return@LaunchedEffect
        val entry = startup.destination ?: return@LaunchedEffect
        if (payment.generation.id != sessionId || (fixedChannel != null && channel != fixedChannel)) {
            return@LaunchedEffect
        }
        fun eligible() = startup.isCurrent(entry, navController.currentBackStackEntry) &&
            viewModel.isStartupNavigation(sessionId, entry.id) &&
            runCatching { navController.getBackStackEntry(paymentRoute) }.isFailure
        if (eligible()) viewModel.restoreIfCurrent(payment, ::eligible) { open(payment, channel) }
    }
}

internal class PaymentStartupDestination {
    var destination by mutableStateOf<NavBackStackEntry?>(null)
        private set
    private var leftStartup = false

    fun observe(entry: NavBackStackEntry) {
        if (destination == null) destination = entry
        else if (destination !== entry) leftStartup = true
    }

    fun isCurrent(initial: NavBackStackEntry, current: NavBackStackEntry?): Boolean =
        !leftStartup && initial === current
}
