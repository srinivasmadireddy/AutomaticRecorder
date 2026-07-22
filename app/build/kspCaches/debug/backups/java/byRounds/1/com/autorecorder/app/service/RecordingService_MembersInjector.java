package com.autorecorder.app.service;

import com.autorecorder.app.repository.RecordingRepository;
import com.autorecorder.app.repository.SettingsRepository;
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
public final class RecordingService_MembersInjector implements MembersInjector<RecordingService> {
  private final Provider<RecordingRepository> repositoryProvider;

  private final Provider<SettingsRepository> settingsRepositoryProvider;

  public RecordingService_MembersInjector(Provider<RecordingRepository> repositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    this.repositoryProvider = repositoryProvider;
    this.settingsRepositoryProvider = settingsRepositoryProvider;
  }

  public static MembersInjector<RecordingService> create(
      Provider<RecordingRepository> repositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    return new RecordingService_MembersInjector(repositoryProvider, settingsRepositoryProvider);
  }

  @Override
  public void injectMembers(RecordingService instance) {
    injectRepository(instance, repositoryProvider.get());
    injectSettingsRepository(instance, settingsRepositoryProvider.get());
  }

  @InjectedFieldSignature("com.autorecorder.app.service.RecordingService.repository")
  public static void injectRepository(RecordingService instance, RecordingRepository repository) {
    instance.repository = repository;
  }

  @InjectedFieldSignature("com.autorecorder.app.service.RecordingService.settingsRepository")
  public static void injectSettingsRepository(RecordingService instance,
      SettingsRepository settingsRepository) {
    instance.settingsRepository = settingsRepository;
  }
}
