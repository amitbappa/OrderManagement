package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.OrderRepositoryImpl
import com.thinking.orderapplication.domain.repository.OrderRepository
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
}
