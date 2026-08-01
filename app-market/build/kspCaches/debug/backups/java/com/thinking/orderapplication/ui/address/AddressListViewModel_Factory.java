package com.thinking.orderapplication.ui.address;

import com.thinking.orderapplication.domain.repository.AddressRepository;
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
public final class AddressListViewModel_Factory implements Factory<AddressListViewModel> {
  private final Provider<AddressRepository> repositoryProvider;

  private AddressListViewModel_Factory(Provider<AddressRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public AddressListViewModel get() {
    return newInstance(repositoryProvider.get());
  }

  public static AddressListViewModel_Factory create(
      Provider<AddressRepository> repositoryProvider) {
    return new AddressListViewModel_Factory(repositoryProvider);
  }

  public static AddressListViewModel newInstance(AddressRepository repository) {
    return new AddressListViewModel(repository);
  }
}
