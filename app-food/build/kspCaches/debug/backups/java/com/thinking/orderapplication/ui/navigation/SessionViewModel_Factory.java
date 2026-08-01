package com.thinking.orderapplication.ui.navigation;

import com.thinking.orderapplication.data.local.TokenManager;
import com.thinking.orderapplication.domain.repository.AuthRepository;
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
public final class SessionViewModel_Factory implements Factory<SessionViewModel> {
  private final Provider<TokenManager> tokenManagerProvider;

  private final Provider<AuthRepository> authRepositoryProvider;

  private SessionViewModel_Factory(Provider<TokenManager> tokenManagerProvider,
      Provider<AuthRepository> authRepositoryProvider) {
    this.tokenManagerProvider = tokenManagerProvider;
    this.authRepositoryProvider = authRepositoryProvider;
  }

  @Override
  public SessionViewModel get() {
    return newInstance(tokenManagerProvider.get(), authRepositoryProvider.get());
  }

  public static SessionViewModel_Factory create(Provider<TokenManager> tokenManagerProvider,
      Provider<AuthRepository> authRepositoryProvider) {
    return new SessionViewModel_Factory(tokenManagerProvider, authRepositoryProvider);
  }

  public static SessionViewModel newInstance(TokenManager tokenManager,
      AuthRepository authRepository) {
    return new SessionViewModel(tokenManager, authRepository);
  }
}
