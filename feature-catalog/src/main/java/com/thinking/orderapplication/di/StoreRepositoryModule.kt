package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.StoreRepositoryImpl
import com.thinking.orderapplication.domain.repository.StoreRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class StoreRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindStoreRepository(
        implementation: StoreRepositoryImpl,
    ): StoreRepository
}
