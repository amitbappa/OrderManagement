package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.data.remote.api.AddressApi;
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
public final class AddressRepositoryImpl_Factory implements Factory<AddressRepositoryImpl> {
  private final Provider<AddressApi> apiProvider;

  private final Provider<Gson> gsonProvider;

  private AddressRepositoryImpl_Factory(Provider<AddressApi> apiProvider,
      Provider<Gson> gsonProvider) {
    this.apiProvider = apiProvider;
    this.gsonProvider = gsonProvider;
  }

  @Override
  public AddressRepositoryImpl get() {
    return newInstance(apiProvider.get(), gsonProvider.get());
  }

  public static AddressRepositoryImpl_Factory create(Provider<AddressApi> apiProvider,
      Provider<Gson> gsonProvider) {
    return new AddressRepositoryImpl_Factory(apiProvider, gsonProvider);
  }

  public static AddressRepositoryImpl newInstance(AddressApi api, Gson gson) {
    return new AddressRepositoryImpl(api, gson);
  }
}
