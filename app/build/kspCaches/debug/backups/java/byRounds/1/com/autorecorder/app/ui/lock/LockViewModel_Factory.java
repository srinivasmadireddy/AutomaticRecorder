package com.autorecorder.app.ui.lock;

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
public final class LockViewModel_Factory implements Factory<LockViewModel> {
  private final Provider<SecurityRepository> securityRepositoryProvider;

  public LockViewModel_Factory(Provider<SecurityRepository> securityRepositoryProvider) {
    this.securityRepositoryProvider = securityRepositoryProvider;
  }

  @Override
  public LockViewModel get() {
    return newInstance(securityRepositoryProvider.get());
  }

  public static LockViewModel_Factory create(
      Provider<SecurityRepository> securityRepositoryProvider) {
    return new LockViewModel_Factory(securityRepositoryProvider);
  }

  public static LockViewModel newInstance(SecurityRepository securityRepository) {
    return new LockViewModel(securityRepository);
  }
}
