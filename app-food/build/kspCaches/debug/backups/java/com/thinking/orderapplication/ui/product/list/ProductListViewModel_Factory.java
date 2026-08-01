package com.thinking.orderapplication.ui.product.list;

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
public final class ProductListViewModel_Factory implements Factory<ProductListViewModel> {
  private final Provider<ProductRepository> productRepositoryProvider;

  private ProductListViewModel_Factory(Provider<ProductRepository> productRepositoryProvider) {
    this.productRepositoryProvider = productRepositoryProvider;
  }

  @Override
  public ProductListViewModel get() {
    return newInstance(productRepositoryProvider.get());
  }

  public static ProductListViewModel_Factory create(
      Provider<ProductRepository> productRepositoryProvider) {
    return new ProductListViewModel_Factory(productRepositoryProvider);
  }

  public static ProductListViewModel newInstance(ProductRepository productRepository) {
    return new ProductListViewModel(productRepository);
  }
}
