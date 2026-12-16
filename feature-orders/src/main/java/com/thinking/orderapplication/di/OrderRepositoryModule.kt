package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.OrderRepositoryImpl
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.data.repository.SupportRepositoryImpl
import com.thinking.orderapplication.domain.repository.SupportRepository
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.ui.order.details.OrderBillingFiles
import dagger.multibindings.IntoSet
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class OrderRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindOrderRepository(
        implementation: OrderRepositoryImpl,
    ): OrderRepository

    @Binds
    @IntoSet
    abstract fun bindBillingFileCleaner(files: OrderBillingFiles): AccountScopedStateCleaner

    @Binds @Singleton
    abstract fun bindSupportRepository(implementation: SupportRepositoryImpl): SupportRepository
}
