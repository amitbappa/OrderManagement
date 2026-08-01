package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.AuthRepositoryImpl
import com.thinking.orderapplication.data.repository.CartRepositoryImpl
import com.thinking.orderapplication.data.repository.OrderRepositoryImpl
import com.thinking.orderapplication.data.repository.ProductRepositoryImpl
import com.thinking.orderapplication.data.repository.ReviewRepositoryImpl
import com.thinking.orderapplication.data.repository.WishlistRepositoryImpl
import com.thinking.orderapplication.data.repository.ProfileRepositoryImpl
import com.thinking.orderapplication.data.repository.AddressRepositoryImpl
import com.thinking.orderapplication.data.repository.PaymentRepositoryImpl
import com.thinking.orderapplication.data.repository.StoreRepositoryImpl
import com.thinking.orderapplication.domain.repository.AuthRepository
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.ReviewRepository
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.repository.ProfileRepository
import com.thinking.orderapplication.domain.repository.AddressRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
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
    abstract fun bindAuthRepository(
        implementation: AuthRepositoryImpl,
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindProductRepository(
        implementation: ProductRepositoryImpl,
    ): ProductRepository

    @Binds
    @Singleton
    abstract fun bindStoreRepository(implementation: StoreRepositoryImpl): StoreRepository

    @Binds
    @Singleton
    abstract fun bindCartRepository(
        implementation: CartRepositoryImpl,
    ): CartRepository

    @Binds
    @Singleton
    abstract fun bindOrderRepository(
        implementation: OrderRepositoryImpl,
    ): OrderRepository

    @Binds
    @Singleton
    abstract fun bindReviewRepository(
        implementation: ReviewRepositoryImpl,
    ): ReviewRepository

    @Binds
    @Singleton
    abstract fun bindWishlistRepository(
        implementation: WishlistRepositoryImpl,
    ): WishlistRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(implementation: ProfileRepositoryImpl): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindAddressRepository(implementation: AddressRepositoryImpl): AddressRepository

    @Binds @Singleton abstract fun bindPaymentRepository(implementation: PaymentRepositoryImpl): PaymentRepository
}
