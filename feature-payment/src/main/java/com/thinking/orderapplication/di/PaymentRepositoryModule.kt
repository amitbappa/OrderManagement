package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.PaymentRepositoryImpl
import com.thinking.orderapplication.domain.repository.PaymentRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PaymentRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindPaymentRepository(
        implementation: PaymentRepositoryImpl,
    ): PaymentRepository
}
