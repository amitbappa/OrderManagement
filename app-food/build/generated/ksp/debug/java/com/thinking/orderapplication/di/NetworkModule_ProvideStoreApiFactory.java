package com.thinking.orderapplication.di;

import com.thinking.orderapplication.data.remote.api.StoreApi;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import retrofit2.Retrofit;

@ScopeMetadata("javax.inject.Singleton")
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
public final class NetworkModule_ProvideStoreApiFactory implements Factory<StoreApi> {
  private final Provider<Retrofit> retrofitProvider;

  private NetworkModule_ProvideStoreApiFactory(Provider<Retrofit> retrofitProvider) {
    this.retrofitProvider = retrofitProvider;
  }

  @Override
  public StoreApi get() {
    return provideStoreApi(retrofitProvider.get());
  }

  public static NetworkModule_ProvideStoreApiFactory create(Provider<Retrofit> retrofitProvider) {
    return new NetworkModule_ProvideStoreApiFactory(retrofitProvider);
  }

  public static StoreApi provideStoreApi(Retrofit retrofit) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideStoreApi(retrofit));
  }
}
