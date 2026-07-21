package com.autorecorder.app.ui.settings;

import android.content.Context;
import com.autorecorder.app.repository.SettingsRepository;
import com.autorecorder.app.security.SecurityRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class SettingsViewModel_Factory implements Factory<SettingsViewModel> {
  private final Provider<Context> contextProvider;

  private final Provider<SettingsRepository> settingsRepositoryProvider;

  private final Provider<SecurityRepository> securityRepositoryProvider;

  public SettingsViewModel_Factory(Provider<Context> contextProvider,
      Provider<SettingsRepository> settingsRepositoryProvider,
      Provider<SecurityRepository> securityRepositoryProvider) {
    this.contextProvider = contextProvider;
    this.settingsRepositoryProvider = settingsRepositoryProvider;
    this.securityRepositoryProvider = securityRepositoryProvider;
  }

  @Override
  public SettingsViewModel get() {
    return newInstance(contextProvider.get(), settingsRepositoryProvider.get(), securityRepositoryProvider.get());
  }

  public static SettingsViewModel_Factory create(Provider<Context> contextProvider,
      Provider<SettingsRepository> settingsRepositoryProvider,
      Provider<SecurityRepository> securityRepositoryProvider) {
    return new SettingsViewModel_Factory(contextProvider, settingsRepositoryProvider, securityRepositoryProvider);
  }

  public static SettingsViewModel newInstance(Context context,
      SettingsRepository settingsRepository, SecurityRepository securityRepository) {
    return new SettingsViewModel(context, settingsRepository, securityRepository);
  }
}
