package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.AddressRepositoryImpl
import com.thinking.orderapplication.domain.repository.AddressRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AddressRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindAddressRepository(
        implementation: AddressRepositoryImpl,
    ): AddressRepository
}
