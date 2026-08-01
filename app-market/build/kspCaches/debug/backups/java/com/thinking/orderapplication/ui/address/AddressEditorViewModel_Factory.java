package com.thinking.orderapplication.ui.address;

import androidx.lifecycle.SavedStateHandle;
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
public final class AddressEditorViewModel_Factory implements Factory<AddressEditorViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<AddressRepository> repositoryProvider;

  private AddressEditorViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<AddressRepository> repositoryProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public AddressEditorViewModel get() {
    return newInstance(savedStateHandleProvider.get(), repositoryProvider.get());
  }

  public static AddressEditorViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<AddressRepository> repositoryProvider) {
    return new AddressEditorViewModel_Factory(savedStateHandleProvider, repositoryProvider);
  }

  public static AddressEditorViewModel newInstance(SavedStateHandle savedStateHandle,
      AddressRepository repository) {
    return new AddressEditorViewModel(savedStateHandle, repository);
  }
}
