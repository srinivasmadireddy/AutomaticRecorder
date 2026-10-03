package com.autorecorder.app.ui.helper;

import android.app.Application;
import com.autorecorder.app.repository.SettingsRepository;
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
public final class HelperCompanionViewModel_Factory implements Factory<HelperCompanionViewModel> {
  private final Provider<Application> applicationProvider;

  private final Provider<SettingsRepository> settingsRepositoryProvider;

  public HelperCompanionViewModel_Factory(Provider<Application> applicationProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    this.applicationProvider = applicationProvider;
    this.settingsRepositoryProvider = settingsRepositoryProvider;
  }

  @Override
  public HelperCompanionViewModel get() {
    return newInstance(applicationProvider.get(), settingsRepositoryProvider.get());
  }

  public static HelperCompanionViewModel_Factory create(Provider<Application> applicationProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    return new HelperCompanionViewModel_Factory(applicationProvider, settingsRepositoryProvider);
  }

  public static HelperCompanionViewModel newInstance(Application application,
      SettingsRepository settingsRepository) {
    return new HelperCompanionViewModel(application, settingsRepository);
  }
}
