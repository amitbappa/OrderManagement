package com.thinking.orderapplication.di

import com.thinking.orderapplication.data.repository.ReviewRepositoryImpl
import com.thinking.orderapplication.domain.repository.ReviewRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ReviewRepositoryModule {
    @Binds
    @Singleton
    abstract fun bindReviewRepository(
        implementation: ReviewRepositoryImpl,
    ): ReviewRepository
}
