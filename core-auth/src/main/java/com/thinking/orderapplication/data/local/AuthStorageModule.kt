package com.thinking.orderapplication.data.local

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.MarketCheckoutSession
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import dagger.Provides
import dagger.multibindings.Multibinds
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthStorageModule {
    @Binds
    @Singleton
    abstract fun bindTokenStorage(manager: TokenManager): TokenStorage

    @Binds
    abstract fun bindAccountSession(manager: TokenManager): AccountSession

    @Binds
    abstract fun bindMarketCheckoutSession(store: PaymentSessionStore): MarketCheckoutSession

    @Binds
    @Singleton
    abstract fun bindNotificationDeviceStorage(
        storage: DataStoreNotificationDeviceStorage,
    ): NotificationDeviceStorage

    @Binds
    @Singleton
    abstract fun bindAccountLocalStateReset(
        implementation: AccountLocalStateResetImpl,
    ): AccountLocalStateReset

    @Multibinds
    abstract fun accountStateCleaners(): Set<AccountScopedStateCleaner>

    companion object {
        @Provides
        @Singleton
        fun provideAccountScopedStateRegistry(
            cleaners: Set<@JvmSuppressWildcards AccountScopedStateCleaner>,
        ): AccountScopedStateRegistry = AccountScopedStateRegistry().also { registry ->
            cleaners.forEach(registry::register)
        }
    }
}
