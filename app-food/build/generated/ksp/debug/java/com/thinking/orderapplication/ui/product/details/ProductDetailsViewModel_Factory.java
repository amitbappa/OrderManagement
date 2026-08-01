package com.thinking.orderapplication.ui.product.details;

import androidx.lifecycle.SavedStateHandle;
import com.thinking.orderapplication.domain.repository.CartRepository;
import com.thinking.orderapplication.domain.repository.ProductRepository;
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
public final class ProductDetailsViewModel_Factory implements Factory<ProductDetailsViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<ProductRepository> productRepositoryProvider;

  private final Provider<CartRepository> cartRepositoryProvider;

  private ProductDetailsViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<ProductRepository> productRepositoryProvider,
      Provider<CartRepository> cartRepositoryProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.productRepositoryProvider = productRepositoryProvider;
    this.cartRepositoryProvider = cartRepositoryProvider;
  }

  @Override
  public ProductDetailsViewModel get() {
    return newInstance(savedStateHandleProvider.get(), productRepositoryProvider.get(), cartRepositoryProvider.get());
  }

  public static ProductDetailsViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<ProductRepository> productRepositoryProvider,
      Provider<CartRepository> cartRepositoryProvider) {
    return new ProductDetailsViewModel_Factory(savedStateHandleProvider, productRepositoryProvider, cartRepositoryProvider);
  }

  public static ProductDetailsViewModel newInstance(SavedStateHandle savedStateHandle,
      ProductRepository productRepository, CartRepository cartRepository) {
    return new ProductDetailsViewModel(savedStateHandle, productRepository, cartRepository);
  }
}
