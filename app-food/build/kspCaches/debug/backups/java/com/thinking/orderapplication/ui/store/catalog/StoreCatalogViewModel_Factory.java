package com.thinking.orderapplication.ui.store.catalog;

import androidx.lifecycle.SavedStateHandle;
import com.thinking.orderapplication.domain.repository.ProductRepository;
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
public final class StoreCatalogViewModel_Factory implements Factory<StoreCatalogViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<StoreRepository> storeRepositoryProvider;

  private final Provider<ProductRepository> productRepositoryProvider;

  private StoreCatalogViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<StoreRepository> storeRepositoryProvider,
      Provider<ProductRepository> productRepositoryProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.storeRepositoryProvider = storeRepositoryProvider;
    this.productRepositoryProvider = productRepositoryProvider;
  }

  @Override
  public StoreCatalogViewModel get() {
    return newInstance(savedStateHandleProvider.get(), storeRepositoryProvider.get(), productRepositoryProvider.get());
  }

  public static StoreCatalogViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<StoreRepository> storeRepositoryProvider,
      Provider<ProductRepository> productRepositoryProvider) {
    return new StoreCatalogViewModel_Factory(savedStateHandleProvider, storeRepositoryProvider, productRepositoryProvider);
  }

  public static StoreCatalogViewModel newInstance(SavedStateHandle savedStateHandle,
      StoreRepository storeRepository, ProductRepository productRepository) {
    return new StoreCatalogViewModel(savedStateHandle, storeRepository, productRepository);
  }
}
