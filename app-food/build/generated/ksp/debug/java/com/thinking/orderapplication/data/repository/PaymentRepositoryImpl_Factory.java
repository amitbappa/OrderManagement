package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.data.remote.api.PaymentApi;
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
public final class PaymentRepositoryImpl_Factory implements Factory<PaymentRepositoryImpl> {
  private final Provider<PaymentApi> apiProvider;

  private final Provider<Gson> gsonProvider;

  private PaymentRepositoryImpl_Factory(Provider<PaymentApi> apiProvider,
      Provider<Gson> gsonProvider) {
    this.apiProvider = apiProvider;
    this.gsonProvider = gsonProvider;
  }

  @Override
  public PaymentRepositoryImpl get() {
    return newInstance(apiProvider.get(), gsonProvider.get());
  }

  public static PaymentRepositoryImpl_Factory create(Provider<PaymentApi> apiProvider,
      Provider<Gson> gsonProvider) {
    return new PaymentRepositoryImpl_Factory(apiProvider, gsonProvider);
  }

  public static PaymentRepositoryImpl newInstance(PaymentApi api, Gson gson) {
    return new PaymentRepositoryImpl(api, gson);
  }
}
