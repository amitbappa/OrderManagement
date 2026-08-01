package com.thinking.orderapplication.ui.store.list;

import com.thinking.orderapplication.domain.repository.StoreRepository;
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
public final class StoreListViewModel_Factory implements Factory<StoreListViewModel> {
  private final Provider<StoreRepository> repositoryProvider;

  private StoreListViewModel_Factory(Provider<StoreRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public StoreListViewModel get() {
    return newInstance(repositoryProvider.get());
  }

  public static StoreListViewModel_Factory create(Provider<StoreRepository> repositoryProvider) {
    return new StoreListViewModel_Factory(repositoryProvider);
  }

  public static StoreListViewModel newInstance(StoreRepository repository) {
    return new StoreListViewModel(repository);
  }
}
