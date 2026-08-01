package com.thinking.orderapplication.ui.payment;

import com.thinking.orderapplication.data.local.PaymentSessionStore;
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
public final class PaymentRecoveryViewModel_Factory implements Factory<PaymentRecoveryViewModel> {
  private final Provider<PaymentSessionStore> storeProvider;

  private PaymentRecoveryViewModel_Factory(Provider<PaymentSessionStore> storeProvider) {
    this.storeProvider = storeProvider;
  }

  @Override
  public PaymentRecoveryViewModel get() {
    return newInstance(storeProvider.get());
  }

  public static PaymentRecoveryViewModel_Factory create(
      Provider<PaymentSessionStore> storeProvider) {
    return new PaymentRecoveryViewModel_Factory(storeProvider);
  }

  public static PaymentRecoveryViewModel newInstance(PaymentSessionStore store) {
    return new PaymentRecoveryViewModel(store);
  }
}
