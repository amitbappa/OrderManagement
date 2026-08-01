package com.thinking.orderapplication.di;

import com.thinking.orderapplication.data.remote.api.AddressApi;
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
public final class NetworkModule_ProvideAddressApiFactory implements Factory<AddressApi> {
  private final Provider<Retrofit> retrofitProvider;

  private NetworkModule_ProvideAddressApiFactory(Provider<Retrofit> retrofitProvider) {
    this.retrofitProvider = retrofitProvider;
  }

  @Override
  public AddressApi get() {
    return provideAddressApi(retrofitProvider.get());
  }

  public static NetworkModule_ProvideAddressApiFactory create(Provider<Retrofit> retrofitProvider) {
    return new NetworkModule_ProvideAddressApiFactory(retrofitProvider);
  }

  public static AddressApi provideAddressApi(Retrofit retrofit) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideAddressApi(retrofit));
  }
}
