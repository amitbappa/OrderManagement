package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.config.AppConfiguration;
import com.thinking.orderapplication.data.remote.api.ProductApi;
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
public final class ProductRepositoryImpl_Factory implements Factory<ProductRepositoryImpl> {
  private final Provider<ProductApi> productApiProvider;

  private final Provider<Gson> gsonProvider;

  private final Provider<AppConfiguration> appConfigurationProvider;

  private ProductRepositoryImpl_Factory(Provider<ProductApi> productApiProvider,
      Provider<Gson> gsonProvider, Provider<AppConfiguration> appConfigurationProvider) {
    this.productApiProvider = productApiProvider;
    this.gsonProvider = gsonProvider;
    this.appConfigurationProvider = appConfigurationProvider;
  }

  @Override
  public ProductRepositoryImpl get() {
    return newInstance(productApiProvider.get(), gsonProvider.get(), appConfigurationProvider.get());
  }

  public static ProductRepositoryImpl_Factory create(Provider<ProductApi> productApiProvider,
      Provider<Gson> gsonProvider, Provider<AppConfiguration> appConfigurationProvider) {
    return new ProductRepositoryImpl_Factory(productApiProvider, gsonProvider, appConfigurationProvider);
  }

  public static ProductRepositoryImpl newInstance(ProductApi productApi, Gson gson,
      AppConfiguration appConfiguration) {
    return new ProductRepositoryImpl(productApi, gson, appConfiguration);
  }
}
