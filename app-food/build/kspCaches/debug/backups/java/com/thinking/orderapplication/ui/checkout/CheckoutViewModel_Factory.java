package com.thinking.orderapplication.ui.checkout;

import com.thinking.orderapplication.domain.repository.AddressRepository;
import com.thinking.orderapplication.domain.repository.CartRepository;
import com.thinking.orderapplication.domain.repository.OrderRepository;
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
public final class CheckoutViewModel_Factory implements Factory<CheckoutViewModel> {
  private final Provider<CartRepository> cartRepositoryProvider;

  private final Provider<OrderRepository> orderRepositoryProvider;

  private final Provider<AddressRepository> addressRepositoryProvider;

  private CheckoutViewModel_Factory(Provider<CartRepository> cartRepositoryProvider,
      Provider<OrderRepository> orderRepositoryProvider,
      Provider<AddressRepository> addressRepositoryProvider) {
    this.cartRepositoryProvider = cartRepositoryProvider;
    this.orderRepositoryProvider = orderRepositoryProvider;
    this.addressRepositoryProvider = addressRepositoryProvider;
  }

  @Override
  public CheckoutViewModel get() {
    return newInstance(cartRepositoryProvider.get(), orderRepositoryProvider.get(), addressRepositoryProvider.get());
  }

  public static CheckoutViewModel_Factory create(Provider<CartRepository> cartRepositoryProvider,
      Provider<OrderRepository> orderRepositoryProvider,
      Provider<AddressRepository> addressRepositoryProvider) {
    return new CheckoutViewModel_Factory(cartRepositoryProvider, orderRepositoryProvider, addressRepositoryProvider);
  }

  public static CheckoutViewModel newInstance(CartRepository cartRepository,
      OrderRepository orderRepository, AddressRepository addressRepository) {
    return new CheckoutViewModel(cartRepository, orderRepository, addressRepository);
  }
}
