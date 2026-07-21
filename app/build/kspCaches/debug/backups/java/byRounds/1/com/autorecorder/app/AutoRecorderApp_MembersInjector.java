package com.autorecorder.app;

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

  public AutoRecorderApp_MembersInjector(Provider<SecurityRepository> securityRepositoryProvider) {
    this.securityRepositoryProvider = securityRepositoryProvider;
  }

  public static MembersInjector<AutoRecorderApp> create(
      Provider<SecurityRepository> securityRepositoryProvider) {
    return new AutoRecorderApp_MembersInjector(securityRepositoryProvider);
  }

  @Override
  public void injectMembers(AutoRecorderApp instance) {
    injectSecurityRepository(instance, securityRepositoryProvider.get());
  }

  @InjectedFieldSignature("com.autorecorder.app.AutoRecorderApp.securityRepository")
  public static void injectSecurityRepository(AutoRecorderApp instance,
      SecurityRepository securityRepository) {
    instance.securityRepository = securityRepository;
  }
}
