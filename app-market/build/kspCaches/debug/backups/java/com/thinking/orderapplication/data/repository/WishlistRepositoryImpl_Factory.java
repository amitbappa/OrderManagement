package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.data.remote.api.WishlistApi;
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
public final class WishlistRepositoryImpl_Factory implements Factory<WishlistRepositoryImpl> {
  private final Provider<WishlistApi> apiProvider;

  private final Provider<Gson> gsonProvider;

  private WishlistRepositoryImpl_Factory(Provider<WishlistApi> apiProvider,
      Provider<Gson> gsonProvider) {
    this.apiProvider = apiProvider;
    this.gsonProvider = gsonProvider;
  }

  @Override
  public WishlistRepositoryImpl get() {
    return newInstance(apiProvider.get(), gsonProvider.get());
  }

  public static WishlistRepositoryImpl_Factory create(Provider<WishlistApi> apiProvider,
      Provider<Gson> gsonProvider) {
    return new WishlistRepositoryImpl_Factory(apiProvider, gsonProvider);
  }

  public static WishlistRepositoryImpl newInstance(WishlistApi api, Gson gson) {
    return new WishlistRepositoryImpl(api, gson);
  }
}
