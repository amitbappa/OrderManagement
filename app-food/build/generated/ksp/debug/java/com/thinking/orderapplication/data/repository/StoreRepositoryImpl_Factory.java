package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.config.AppConfiguration;
import com.thinking.orderapplication.data.remote.api.StoreApi;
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
public final class StoreRepositoryImpl_Factory implements Factory<StoreRepositoryImpl> {
  private final Provider<StoreApi> apiProvider;

  private final Provider<Gson> gsonProvider;

  private final Provider<AppConfiguration> appConfigurationProvider;

  private StoreRepositoryImpl_Factory(Provider<StoreApi> apiProvider, Provider<Gson> gsonProvider,
      Provider<AppConfiguration> appConfigurationProvider) {
    this.apiProvider = apiProvider;
    this.gsonProvider = gsonProvider;
    this.appConfigurationProvider = appConfigurationProvider;
  }

  @Override
  public StoreRepositoryImpl get() {
    return newInstance(apiProvider.get(), gsonProvider.get(), appConfigurationProvider.get());
  }

  public static StoreRepositoryImpl_Factory create(Provider<StoreApi> apiProvider,
      Provider<Gson> gsonProvider, Provider<AppConfiguration> appConfigurationProvider) {
    return new StoreRepositoryImpl_Factory(apiProvider, gsonProvider, appConfigurationProvider);
  }

  public static StoreRepositoryImpl newInstance(StoreApi api, Gson gson,
      AppConfiguration appConfiguration) {
    return new StoreRepositoryImpl(api, gson, appConfiguration);
  }
}
