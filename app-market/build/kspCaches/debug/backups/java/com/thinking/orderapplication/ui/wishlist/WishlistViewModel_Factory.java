package com.thinking.orderapplication.ui.wishlist;

import com.thinking.orderapplication.domain.repository.CartRepository;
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
public final class WishlistViewModel_Factory implements Factory<WishlistViewModel> {
  private final Provider<WishlistRepository> repositoryProvider;

  private final Provider<CartRepository> cartRepositoryProvider;

  private WishlistViewModel_Factory(Provider<WishlistRepository> repositoryProvider,
      Provider<CartRepository> cartRepositoryProvider) {
    this.repositoryProvider = repositoryProvider;
    this.cartRepositoryProvider = cartRepositoryProvider;
  }

  @Override
  public WishlistViewModel get() {
    return newInstance(repositoryProvider.get(), cartRepositoryProvider.get());
  }

  public static WishlistViewModel_Factory create(Provider<WishlistRepository> repositoryProvider,
      Provider<CartRepository> cartRepositoryProvider) {
    return new WishlistViewModel_Factory(repositoryProvider, cartRepositoryProvider);
  }

  public static WishlistViewModel newInstance(WishlistRepository repository,
      CartRepository cartRepository) {
    return new WishlistViewModel(repository, cartRepository);
  }
}
