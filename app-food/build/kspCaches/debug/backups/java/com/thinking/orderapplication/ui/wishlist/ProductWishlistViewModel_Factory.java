package com.thinking.orderapplication.ui.wishlist;

import androidx.lifecycle.SavedStateHandle;
import com.thinking.orderapplication.domain.repository.WishlistRepository;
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
public final class ProductWishlistViewModel_Factory implements Factory<ProductWishlistViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<WishlistRepository> repositoryProvider;

  private ProductWishlistViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<WishlistRepository> repositoryProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public ProductWishlistViewModel get() {
    return newInstance(savedStateHandleProvider.get(), repositoryProvider.get());
  }

  public static ProductWishlistViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<WishlistRepository> repositoryProvider) {
    return new ProductWishlistViewModel_Factory(savedStateHandleProvider, repositoryProvider);
  }

  public static ProductWishlistViewModel newInstance(SavedStateHandle savedStateHandle,
      WishlistRepository repository) {
    return new ProductWishlistViewModel(savedStateHandle, repository);
  }
}
