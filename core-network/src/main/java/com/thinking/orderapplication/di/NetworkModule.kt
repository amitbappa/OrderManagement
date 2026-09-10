package com.thinking.orderapplication.di

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.thinking.orderapplication.data.remote.api.AuthApi
import com.thinking.orderapplication.data.remote.api.CartApi
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.data.remote.api.ProductApi
import com.thinking.orderapplication.data.remote.api.ReviewApi
import com.thinking.orderapplication.data.remote.api.WishlistApi
import com.thinking.orderapplication.data.remote.api.ProfileApi
import com.thinking.orderapplication.data.remote.api.AddressApi
import com.thinking.orderapplication.data.remote.api.PaymentApi
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.data.remote.api.NotificationApi
import com.thinking.orderapplication.data.remote.api.SupportApi
import com.thinking.orderapplication.data.remote.interceptor.AuthInterceptor
import com.thinking.orderapplication.data.remote.NetworkClientFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder().create()

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
    ): OkHttpClient = NetworkClientFactory.okHttp(authInterceptor)

    @Provides
    @Singleton
    fun provideRetrofit(
        @ApiBaseUrl apiBaseUrl: String,
        okHttpClient: OkHttpClient,
        gson: Gson,
    ): Retrofit = NetworkClientFactory.retrofit(apiBaseUrl, okHttpClient, gson)

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideProductApi(retrofit: Retrofit): ProductApi =
        retrofit.create(ProductApi::class.java)

    @Provides
    @Singleton
    fun provideStoreApi(retrofit: Retrofit): StoreApi = retrofit.create(StoreApi::class.java)

    @Provides
    @Singleton
    fun provideCartApi(retrofit: Retrofit): CartApi =
        retrofit.create(CartApi::class.java)

    @Provides
    @Singleton
    fun provideOrderApi(retrofit: Retrofit): OrderApi =
        retrofit.create(OrderApi::class.java)

    @Provides
    @Singleton
    fun provideReviewApi(retrofit: Retrofit): ReviewApi =
        retrofit.create(ReviewApi::class.java)

    @Provides
    @Singleton
    fun provideWishlistApi(retrofit: Retrofit): WishlistApi =
        retrofit.create(WishlistApi::class.java)

    @Provides
    @Singleton
    fun provideProfileApi(retrofit: Retrofit): ProfileApi = retrofit.create(ProfileApi::class.java)

    @Provides
    @Singleton
    fun provideAddressApi(retrofit: Retrofit): AddressApi = retrofit.create(AddressApi::class.java)

    @Provides @Singleton fun providePaymentApi(retrofit: Retrofit): PaymentApi = retrofit.create(PaymentApi::class.java)

    @Provides @Singleton fun provideNotificationApi(retrofit: Retrofit): NotificationApi =
        retrofit.create(NotificationApi::class.java)

    @Provides @Singleton fun provideSupportApi(retrofit: Retrofit): SupportApi =
        retrofit.create(SupportApi::class.java)
}
