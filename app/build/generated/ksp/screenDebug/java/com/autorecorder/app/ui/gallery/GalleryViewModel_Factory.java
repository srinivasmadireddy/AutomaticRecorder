package com.autorecorder.app.ui.gallery;

import android.content.Context;
import com.autorecorder.app.repository.RecordingRepository;
import com.autorecorder.app.repository.SettingsRepository;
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
public final class GalleryViewModel_Factory implements Factory<GalleryViewModel> {
  private final Provider<Context> contextProvider;

  private final Provider<RecordingRepository> repositoryProvider;

  private final Provider<SettingsRepository> settingsRepositoryProvider;

  public GalleryViewModel_Factory(Provider<Context> contextProvider,
      Provider<RecordingRepository> repositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    this.contextProvider = contextProvider;
    this.repositoryProvider = repositoryProvider;
    this.settingsRepositoryProvider = settingsRepositoryProvider;
  }

  @Override
  public GalleryViewModel get() {
    return newInstance(contextProvider.get(), repositoryProvider.get(), settingsRepositoryProvider.get());
  }

  public static GalleryViewModel_Factory create(Provider<Context> contextProvider,
      Provider<RecordingRepository> repositoryProvider,
      Provider<SettingsRepository> settingsRepositoryProvider) {
    return new GalleryViewModel_Factory(contextProvider, repositoryProvider, settingsRepositoryProvider);
  }

  public static GalleryViewModel newInstance(Context context, RecordingRepository repository,
      SettingsRepository settingsRepository) {
    return new GalleryViewModel(context, repository, settingsRepository);
  }
}
