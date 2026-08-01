package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.data.remote.api.ReviewApi;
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
public final class ReviewRepositoryImpl_Factory implements Factory<ReviewRepositoryImpl> {
  private final Provider<ReviewApi> reviewApiProvider;

  private final Provider<Gson> gsonProvider;

  private ReviewRepositoryImpl_Factory(Provider<ReviewApi> reviewApiProvider,
      Provider<Gson> gsonProvider) {
    this.reviewApiProvider = reviewApiProvider;
    this.gsonProvider = gsonProvider;
  }

  @Override
  public ReviewRepositoryImpl get() {
    return newInstance(reviewApiProvider.get(), gsonProvider.get());
  }

  public static ReviewRepositoryImpl_Factory create(Provider<ReviewApi> reviewApiProvider,
      Provider<Gson> gsonProvider) {
    return new ReviewRepositoryImpl_Factory(reviewApiProvider, gsonProvider);
  }

  public static ReviewRepositoryImpl newInstance(ReviewApi reviewApi, Gson gson) {
    return new ReviewRepositoryImpl(reviewApi, gson);
  }
}
