package com.thinking.orderapplication.di;

import com.thinking.orderapplication.config.AppConfiguration;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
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
public final class AppConfigurationModule_ProvideAppConfigurationFactory implements Factory<AppConfiguration> {
  @Override
  public AppConfiguration get() {
    return provideAppConfiguration();
  }

  public static AppConfigurationModule_ProvideAppConfigurationFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static AppConfiguration provideAppConfiguration() {
    return Preconditions.checkNotNullFromProvides(AppConfigurationModule.INSTANCE.provideAppConfiguration());
  }

  private static final class InstanceHolder {
    static final AppConfigurationModule_ProvideAppConfigurationFactory INSTANCE = new AppConfigurationModule_ProvideAppConfigurationFactory();
  }
}
