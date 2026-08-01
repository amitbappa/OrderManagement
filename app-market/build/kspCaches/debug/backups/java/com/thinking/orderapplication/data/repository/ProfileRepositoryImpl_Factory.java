package com.thinking.orderapplication.data.repository;

import com.google.gson.Gson;
import com.thinking.orderapplication.data.remote.api.ProfileApi;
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
public final class ProfileRepositoryImpl_Factory implements Factory<ProfileRepositoryImpl> {
  private final Provider<ProfileApi> apiProvider;

  private final Provider<Gson> gsonProvider;

  private ProfileRepositoryImpl_Factory(Provider<ProfileApi> apiProvider,
      Provider<Gson> gsonProvider) {
    this.apiProvider = apiProvider;
    this.gsonProvider = gsonProvider;
  }

  @Override
  public ProfileRepositoryImpl get() {
    return newInstance(apiProvider.get(), gsonProvider.get());
  }

  public static ProfileRepositoryImpl_Factory create(Provider<ProfileApi> apiProvider,
      Provider<Gson> gsonProvider) {
    return new ProfileRepositoryImpl_Factory(apiProvider, gsonProvider);
  }

  public static ProfileRepositoryImpl newInstance(ProfileApi api, Gson gson) {
    return new ProfileRepositoryImpl(api, gson);
  }
}
