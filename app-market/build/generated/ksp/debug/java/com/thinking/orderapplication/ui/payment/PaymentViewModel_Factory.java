package com.thinking.orderapplication.ui.payment;

import androidx.lifecycle.SavedStateHandle;
import com.thinking.orderapplication.data.local.PaymentSessionStore;
import com.thinking.orderapplication.domain.repository.OrderRepository;
import com.thinking.orderapplication.domain.repository.PaymentRepository;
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
public final class PaymentViewModel_Factory implements Factory<PaymentViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<PaymentRepository> paymentsProvider;

  private final Provider<OrderRepository> ordersProvider;

  private final Provider<PaymentSessionStore> storeProvider;

  private PaymentViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<PaymentRepository> paymentsProvider, Provider<OrderRepository> ordersProvider,
      Provider<PaymentSessionStore> storeProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.paymentsProvider = paymentsProvider;
    this.ordersProvider = ordersProvider;
    this.storeProvider = storeProvider;
  }

  @Override
  public PaymentViewModel get() {
    return newInstance(savedStateHandleProvider.get(), paymentsProvider.get(), ordersProvider.get(), storeProvider.get());
  }

  public static PaymentViewModel_Factory create(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<PaymentRepository> paymentsProvider, Provider<OrderRepository> ordersProvider,
      Provider<PaymentSessionStore> storeProvider) {
    return new PaymentViewModel_Factory(savedStateHandleProvider, paymentsProvider, ordersProvider, storeProvider);
  }

  public static PaymentViewModel newInstance(SavedStateHandle savedStateHandle,
      PaymentRepository payments, OrderRepository orders, PaymentSessionStore store) {
    return new PaymentViewModel(savedStateHandle, payments, orders, store);
  }
}
