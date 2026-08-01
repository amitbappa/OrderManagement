package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.data.remote.api.CartApi;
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
public final class CartRepositoryImpl_Factory implements Factory<CartRepositoryImpl> {
  private final Provider<CartApi> cartApiProvider;

  private final Provider<Gson> gsonProvider;

  private CartRepositoryImpl_Factory(Provider<CartApi> cartApiProvider,
      Provider<Gson> gsonProvider) {
    this.cartApiProvider = cartApiProvider;
    this.gsonProvider = gsonProvider;
  }

  @Override
  public CartRepositoryImpl get() {
    return newInstance(cartApiProvider.get(), gsonProvider.get());
  }

  public static CartRepositoryImpl_Factory create(Provider<CartApi> cartApiProvider,
      Provider<Gson> gsonProvider) {
    return new CartRepositoryImpl_Factory(cartApiProvider, gsonProvider);
  }

  public static CartRepositoryImpl newInstance(CartApi cartApi, Gson gson) {
    return new CartRepositoryImpl(cartApi, gson);
  }
}
