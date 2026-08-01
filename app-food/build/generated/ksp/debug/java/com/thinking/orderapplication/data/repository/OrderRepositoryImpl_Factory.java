package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.data.remote.api.OrderApi;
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
public final class OrderRepositoryImpl_Factory implements Factory<OrderRepositoryImpl> {
  private final Provider<OrderApi> orderApiProvider;

  private final Provider<Gson> gsonProvider;

  private OrderRepositoryImpl_Factory(Provider<OrderApi> orderApiProvider,
      Provider<Gson> gsonProvider) {
    this.orderApiProvider = orderApiProvider;
    this.gsonProvider = gsonProvider;
  }

  @Override
  public OrderRepositoryImpl get() {
    return newInstance(orderApiProvider.get(), gsonProvider.get());
  }

  public static OrderRepositoryImpl_Factory create(Provider<OrderApi> orderApiProvider,
      Provider<Gson> gsonProvider) {
    return new OrderRepositoryImpl_Factory(orderApiProvider, gsonProvider);
  }

  public static OrderRepositoryImpl newInstance(OrderApi orderApi, Gson gson) {
    return new OrderRepositoryImpl(orderApi, gson);
  }
}
