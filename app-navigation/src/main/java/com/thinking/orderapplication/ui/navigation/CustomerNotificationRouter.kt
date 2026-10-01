package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.TokenStorage
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import java.security.MessageDigest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class CustomerNavigationOrigin { ORDERS, NOTIFICATIONS, HOME, DEEPLINK_EXTERNAL }

enum class CustomerNavigationTargetKind {
    ORDER_DETAILS,
    TRACKING,
    ISSUE_DETAILS,
    REFUND_DETAILS,
    PROFILE,
}

data class CustomerNavigationTarget(
    val kind: CustomerNavigationTargetKind,
    val channel: OrderChannel? = null,
    val orderId: Long? = null,
    val issueId: Long? = null,
    val refundId: Long? = null,
)

data class CustomerNotificationDestination(
    val target: CustomerNavigationTarget,
    val origin: CustomerNavigationOrigin,
    internal val accountKey: String,
)

@Singleton
class CustomerNotificationRouter @Inject constructor(
    private val tokenStorage: TokenStorage,
    accountStateRegistry: AccountScopedStateRegistry = AccountScopedStateRegistry(),
) : AccountScopedStateCleaner {
    private val mutableDestination = MutableStateFlow<CustomerNotificationDestination?>(null)
    val destination: StateFlow<CustomerNotificationDestination?> = mutableDestination.asStateFlow()

    init {
        accountStateRegistry.register(this)
    }

    suspend fun open(
        target: CustomerNavigationTarget,
        origin: CustomerNavigationOrigin = CustomerNavigationOrigin.DEEPLINK_EXTERNAL,
    ): Boolean {
        if (!target.isValid()) return false
        val token = tokenStorage.currentToken()?.takeIf(String::isNotBlank) ?: run {
            clearForAccountSwitch()
            return false
        }
        mutableDestination.value = CustomerNotificationDestination(target, origin, token.accountKey())
        return true
    }

    suspend fun belongsToCurrentAccount(destination: CustomerNotificationDestination): Boolean {
        val token = tokenStorage.currentToken()?.takeIf(String::isNotBlank) ?: return false
        return MessageDigest.isEqual(
            destination.accountKey.toByteArray(),
            token.accountKey().toByteArray(),
        )
    }

    fun consume(destination: CustomerNotificationDestination) {
        mutableDestination.compareAndSet(destination, null)
    }

    override fun clearForAccountSwitch() {
        mutableDestination.value = null
    }
}

private fun CustomerNavigationTarget.isValid(): Boolean = when (kind) {
    CustomerNavigationTargetKind.ORDER_DETAILS,
    CustomerNavigationTargetKind.TRACKING,
    -> channel != null && channel != OrderChannel.UNKNOWN && orderId != null && orderId > 0
    CustomerNavigationTargetKind.ISSUE_DETAILS -> issueId != null && issueId > 0
    CustomerNavigationTargetKind.REFUND_DETAILS -> refundId != null && refundId > 0
    CustomerNavigationTargetKind.PROFILE -> true
}

private fun String.accountKey(): String = MessageDigest.getInstance("SHA-256")
    .digest(toByteArray())
    .joinToString("") { "%02x".format(it) }
