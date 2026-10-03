package com.autorecorder.app.helper;

import com.autorecorder.app.repository.RecordingRepository;
import com.autorecorder.app.repository.SettingsRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
    "deprecation"
})
public final class HelperRecordingImporter_Factory implements Factory<HelperRecordingImporter> {
  private final Provider<RecordingRepository> recordingRepositoryProvider;

  private final Provider<SettingsRepository> settingsRepositoryProvider;

  public HelperRecordingImporter_Factory(Provider<RecordingRepository> recordingRepositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    this.recordingRepositoryProvider = recordingRepositoryProvider;
    this.settingsRepositoryProvider = settingsRepositoryProvider;
  }

  @Override
  public HelperRecordingImporter get() {
    return newInstance(recordingRepositoryProvider.get(), settingsRepositoryProvider.get());
  }

  public static HelperRecordingImporter_Factory create(
      Provider<RecordingRepository> recordingRepositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    return new HelperRecordingImporter_Factory(recordingRepositoryProvider, settingsRepositoryProvider);
  }

  public static HelperRecordingImporter newInstance(RecordingRepository recordingRepository,
      SettingsRepository settingsRepository) {
    return new HelperRecordingImporter(recordingRepository, settingsRepository);
  }
}
