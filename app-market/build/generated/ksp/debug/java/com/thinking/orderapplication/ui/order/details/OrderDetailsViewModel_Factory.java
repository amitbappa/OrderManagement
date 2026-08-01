package com.thinking.orderapplication.ui.order.details;

import androidx.lifecycle.SavedStateHandle;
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
public final class OrderDetailsViewModel_Factory implements Factory<OrderDetailsViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<OrderRepository> orderRepositoryProvider;

  private OrderDetailsViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<OrderRepository> orderRepositoryProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.orderRepositoryProvider = orderRepositoryProvider;
  }

  @Override
  public OrderDetailsViewModel get() {
    return newInstance(savedStateHandleProvider.get(), orderRepositoryProvider.get());
  }

  public static OrderDetailsViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<OrderRepository> orderRepositoryProvider) {
    return new OrderDetailsViewModel_Factory(savedStateHandleProvider, orderRepositoryProvider);
  }

  public static OrderDetailsViewModel newInstance(SavedStateHandle savedStateHandle,
      OrderRepository orderRepository) {
    return new OrderDetailsViewModel(savedStateHandle, orderRepository);
  }
}
