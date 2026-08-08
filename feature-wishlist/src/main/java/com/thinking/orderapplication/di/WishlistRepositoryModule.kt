package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.WishlistRepositoryImpl
import com.thinking.orderapplication.domain.repository.WishlistRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WishlistRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindWishlistRepository(
        implementation: WishlistRepositoryImpl,
    ): WishlistRepository
}
