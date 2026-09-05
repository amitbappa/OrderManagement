package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.NotificationRepositoryImpl
import com.thinking.orderapplication.domain.notification.NotificationRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationRepositoryModule {
    @Binds @Singleton
    abstract fun bindNotificationRepository(implementation: NotificationRepositoryImpl): NotificationRepository
}
