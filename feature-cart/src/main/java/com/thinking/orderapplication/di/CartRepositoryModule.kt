package com.thinking.orderapplication.di

import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.data.repository.CartRepositoryImpl
import com.thinking.orderapplication.domain.repository.CartRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import javax.inject.Named

@Module
@InstallIn(SingletonComponent::class)
abstract class CartRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindCartRepository(
        implementation: CartRepositoryImpl,
    ): CartRepository

    companion object {
        @Provides
        @Named("marketBasketEndpoint")
        fun provideMarketBasketEndpoint(configuration: AppConfiguration): Boolean = configuration.marketBasketEnabled
    }
}
