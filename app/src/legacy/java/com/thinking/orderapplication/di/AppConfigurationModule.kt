package com.thinking.orderapplication.di

import com.thinking.orderapplication.BuildConfig
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.FixedAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppConfigurationModule {
    @Provides
    @Singleton
    fun provideAppConfiguration(): AppConfiguration {
        val channel = OrderChannel.fromBackendValue(BuildConfig.ORDER_CHANNEL)
        require(channel != OrderChannel.UNKNOWN) { "Unsupported application order channel" }
        return FixedAppConfiguration(
            orderChannel = channel,
            rawOrderChannel = BuildConfig.ORDER_CHANNEL,
            applicationName = BuildConfig.APPLICATION_NAME,
        )
    }

    @Provides
    @Singleton
    @ApiBaseUrl
    fun provideApiBaseUrl(): String = BuildConfig.API_BASE_URL
}
