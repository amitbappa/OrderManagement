package com.thinking.orderapplication.di;

import com.thinking.orderapplication.data.remote.api.WishlistApi;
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
public final class NetworkModule_ProvideWishlistApiFactory implements Factory<WishlistApi> {
  private final Provider<Retrofit> retrofitProvider;

  private NetworkModule_ProvideWishlistApiFactory(Provider<Retrofit> retrofitProvider) {
    this.retrofitProvider = retrofitProvider;
  }

  @Override
  public WishlistApi get() {
    return provideWishlistApi(retrofitProvider.get());
  }

  public static NetworkModule_ProvideWishlistApiFactory create(
      Provider<Retrofit> retrofitProvider) {
    return new NetworkModule_ProvideWishlistApiFactory(retrofitProvider);
  }

  public static WishlistApi provideWishlistApi(Retrofit retrofit) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideWishlistApi(retrofit));
  }
}
