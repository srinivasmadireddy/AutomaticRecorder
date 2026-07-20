package com.autorecorder.app.detection;

import android.content.Context;
import com.autorecorder.app.repository.RecordingRepository;
import com.autorecorder.app.repository.SettingsRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class CallDetectionCoordinator_Factory implements Factory<CallDetectionCoordinator> {
  private final Provider<Context> contextProvider;

  private final Provider<SettingsRepository> settingsRepositoryProvider;

  private final Provider<RecordingRepository> recordingRepositoryProvider;

  public CallDetectionCoordinator_Factory(Provider<Context> contextProvider,
      Provider<SettingsRepository> settingsRepositoryProvider,
      Provider<RecordingRepository> recordingRepositoryProvider) {
    this.contextProvider = contextProvider;
    this.settingsRepositoryProvider = settingsRepositoryProvider;
    this.recordingRepositoryProvider = recordingRepositoryProvider;
  }

  @Override
  public CallDetectionCoordinator get() {
    return newInstance(contextProvider.get(), settingsRepositoryProvider.get(), recordingRepositoryProvider.get());
  }

  public static CallDetectionCoordinator_Factory create(Provider<Context> contextProvider,
      Provider<SettingsRepository> settingsRepositoryProvider,
      Provider<RecordingRepository> recordingRepositoryProvider) {
    return new CallDetectionCoordinator_Factory(contextProvider, settingsRepositoryProvider, recordingRepositoryProvider);
  }

  public static CallDetectionCoordinator newInstance(Context context,
      SettingsRepository settingsRepository, RecordingRepository recordingRepository) {
    return new CallDetectionCoordinator(context, settingsRepository, recordingRepository);
  }
}
