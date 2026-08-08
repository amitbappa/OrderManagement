package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.ProductRepositoryImpl
import com.thinking.orderapplication.data.repository.PaymentRepositoryImpl
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindProductRepository(
        implementation: ProductRepositoryImpl,
    ): ProductRepository

    @Binds @Singleton abstract fun bindPaymentRepository(implementation: PaymentRepositoryImpl): PaymentRepository
}
