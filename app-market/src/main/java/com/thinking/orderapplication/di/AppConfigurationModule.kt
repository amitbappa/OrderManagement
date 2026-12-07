package com.thinking.orderapplication.di

import com.thinking.orderapplication.BuildConfig
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.FixedAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.config.OrderChannelProvider
import com.thinking.orderapplication.config.FixedOrderChannelProvider
import com.thinking.orderapplication.domain.channel.FixedScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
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
    fun provideAppConfiguration(): AppConfiguration = FixedAppConfiguration(
        applicationName = BuildConfig.APPLICATION_NAME,
    )

    @Provides
    @Singleton
    @ApiBaseUrl
    fun provideApiBaseUrl(): String = BuildConfig.API_BASE_URL

    @Provides
    @Singleton
    fun provideOrderChannelProvider(): OrderChannelProvider = FixedOrderChannelProvider(OrderChannel.MARKET)

    @Provides @Singleton
    fun provideScreenOrderChannelResolver(): ScreenOrderChannelResolver =
        FixedScreenOrderChannelResolver(OrderChannel.MARKET)
    @Provides @javax.inject.Named("syntheticSupplyCheckout")
    fun provideSyntheticSupplyCheckout(): Boolean = BuildConfig.SUPPLY_TAX_QA
}
