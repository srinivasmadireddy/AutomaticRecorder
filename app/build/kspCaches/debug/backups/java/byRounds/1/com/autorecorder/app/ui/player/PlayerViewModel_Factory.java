package com.autorecorder.app.ui.player;

import androidx.lifecycle.SavedStateHandle;
import com.autorecorder.app.repository.RecordingRepository;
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
public final class PlayerViewModel_Factory implements Factory<PlayerViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<RecordingRepository> repositoryProvider;

  public PlayerViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<RecordingRepository> repositoryProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public PlayerViewModel get() {
    return newInstance(savedStateHandleProvider.get(), repositoryProvider.get());
  }

  public static PlayerViewModel_Factory create(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<RecordingRepository> repositoryProvider) {
    return new PlayerViewModel_Factory(savedStateHandleProvider, repositoryProvider);
  }

  public static PlayerViewModel newInstance(SavedStateHandle savedStateHandle,
      RecordingRepository repository) {
    return new PlayerViewModel(savedStateHandle, repository);
  }
}
