package com.thinking.customerorder.dev

import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.FixedAppConfiguration
import com.thinking.orderapplication.di.ApiBaseUrl
import com.thinking.orderapplication.domain.channel.RouteScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CustomerConfigurationModule {
    @Provides @Singleton
    fun provideAppConfiguration(): AppConfiguration = FixedAppConfiguration(
        applicationName = BuildConfig.APPLICATION_NAME,
        marketBasketEnabled = BuildConfig.MARKET_BASKET_ENABLED,
        marketBasketSandbox = BuildConfig.MARKET_BASKET_SANDBOX,
    )

    @Provides @Singleton @ApiBaseUrl
    fun provideApiBaseUrl(): String = BuildConfig.API_BASE_URL

    @Provides @Singleton
    fun provideScreenOrderChannelResolver(): ScreenOrderChannelResolver = RouteScreenOrderChannelResolver
    @Provides @javax.inject.Named("syntheticSupplyCheckout")
    fun provideSyntheticSupplyCheckout(): Boolean = BuildConfig.SUPPLY_TAX_QA
}
