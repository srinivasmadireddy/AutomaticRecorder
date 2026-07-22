package com.autorecorder.app.ui.gallery;

import com.autorecorder.app.repository.RecordingRepository;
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
public final class GalleryViewModel_Factory implements Factory<GalleryViewModel> {
  private final Provider<RecordingRepository> repositoryProvider;

  private final Provider<SettingsRepository> settingsRepositoryProvider;

  public GalleryViewModel_Factory(Provider<RecordingRepository> repositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    this.repositoryProvider = repositoryProvider;
    this.settingsRepositoryProvider = settingsRepositoryProvider;
  }

  @Override
  public GalleryViewModel get() {
    return newInstance(repositoryProvider.get(), settingsRepositoryProvider.get());
  }

  public static GalleryViewModel_Factory create(Provider<RecordingRepository> repositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    return new GalleryViewModel_Factory(repositoryProvider, settingsRepositoryProvider);
  }

  public static GalleryViewModel newInstance(RecordingRepository repository,
      SettingsRepository settingsRepository) {
    return new GalleryViewModel(repository, settingsRepository);
  }
}
