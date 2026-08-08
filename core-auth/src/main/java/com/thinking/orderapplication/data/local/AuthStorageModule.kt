package com.thinking.orderapplication.data.local

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthStorageModule {
    @Binds
    @Singleton
    abstract fun bindTokenStorage(manager: TokenManager): TokenStorage
}
