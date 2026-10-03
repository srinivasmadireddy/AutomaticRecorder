package com.autorecorder.app.ui;

import com.autorecorder.app.repository.SettingsRepository;
import com.autorecorder.app.security.SecurityRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
    "deprecation"
})
public final class MainViewModel_Factory implements Factory<MainViewModel> {
  private final Provider<SettingsRepository> settingsRepositoryProvider;

  private final Provider<SecurityRepository> securityRepositoryProvider;

  public MainViewModel_Factory(Provider<SettingsRepository> settingsRepositoryProvider,
      Provider<SecurityRepository> securityRepositoryProvider) {
    this.settingsRepositoryProvider = settingsRepositoryProvider;
    this.securityRepositoryProvider = securityRepositoryProvider;
  }

  @Override
  public MainViewModel get() {
    return newInstance(settingsRepositoryProvider.get(), securityRepositoryProvider.get());
  }

  public static MainViewModel_Factory create(
      Provider<SettingsRepository> settingsRepositoryProvider,
      Provider<SecurityRepository> securityRepositoryProvider) {
    return new MainViewModel_Factory(settingsRepositoryProvider, securityRepositoryProvider);
  }

  public static MainViewModel newInstance(SettingsRepository settingsRepository,
      SecurityRepository securityRepository) {
    return new MainViewModel(settingsRepository, securityRepository);
  }
}
