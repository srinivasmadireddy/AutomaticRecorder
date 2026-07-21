package com.autorecorder.app;

import com.autorecorder.app.repository.SettingsRepository;
import com.autorecorder.app.security.SecurityRepository;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
public final class AutoRecorderApp_MembersInjector implements MembersInjector<AutoRecorderApp> {
  private final Provider<SecurityRepository> securityRepositoryProvider;

  private final Provider<SettingsRepository> settingsRepositoryProvider;

  public AutoRecorderApp_MembersInjector(Provider<SecurityRepository> securityRepositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    this.securityRepositoryProvider = securityRepositoryProvider;
    this.settingsRepositoryProvider = settingsRepositoryProvider;
  }

  public static MembersInjector<AutoRecorderApp> create(
      Provider<SecurityRepository> securityRepositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    return new AutoRecorderApp_MembersInjector(securityRepositoryProvider, settingsRepositoryProvider);
  }

  @Override
  public void injectMembers(AutoRecorderApp instance) {
    injectSecurityRepository(instance, securityRepositoryProvider.get());
    injectSettingsRepository(instance, settingsRepositoryProvider.get());
  }

  @InjectedFieldSignature("com.autorecorder.app.AutoRecorderApp.securityRepository")
  public static void injectSecurityRepository(AutoRecorderApp instance,
      SecurityRepository securityRepository) {
    instance.securityRepository = securityRepository;
  }

  @InjectedFieldSignature("com.autorecorder.app.AutoRecorderApp.settingsRepository")
  public static void injectSettingsRepository(AutoRecorderApp instance,
      SettingsRepository settingsRepository) {
    instance.settingsRepository = settingsRepository;
  }
}
