package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.local.DataStoreActiveOrderChannel
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ActiveOrderChannelModule {
    @Binds
    @Singleton
    abstract fun bindActiveOrderChannel(
        implementation: DataStoreActiveOrderChannel,
    ): ActiveOrderChannel
}
