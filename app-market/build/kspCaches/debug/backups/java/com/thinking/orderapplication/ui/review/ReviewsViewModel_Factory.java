package com.thinking.orderapplication.ui.review;

import androidx.lifecycle.SavedStateHandle;
import com.thinking.orderapplication.domain.repository.AuthRepository;
import com.thinking.orderapplication.domain.repository.ReviewRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class ReviewsViewModel_Factory implements Factory<ReviewsViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<ReviewRepository> reviewRepositoryProvider;

  private final Provider<AuthRepository> authRepositoryProvider;

  private ReviewsViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<ReviewRepository> reviewRepositoryProvider,
      Provider<AuthRepository> authRepositoryProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.reviewRepositoryProvider = reviewRepositoryProvider;
    this.authRepositoryProvider = authRepositoryProvider;
  }

  @Override
  public ReviewsViewModel get() {
    return newInstance(savedStateHandleProvider.get(), reviewRepositoryProvider.get(), authRepositoryProvider.get());
  }

  public static ReviewsViewModel_Factory create(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<ReviewRepository> reviewRepositoryProvider,
      Provider<AuthRepository> authRepositoryProvider) {
    return new ReviewsViewModel_Factory(savedStateHandleProvider, reviewRepositoryProvider, authRepositoryProvider);
  }

  public static ReviewsViewModel newInstance(SavedStateHandle savedStateHandle,
      ReviewRepository reviewRepository, AuthRepository authRepository) {
    return new ReviewsViewModel(savedStateHandle, reviewRepository, authRepository);
  }
}
