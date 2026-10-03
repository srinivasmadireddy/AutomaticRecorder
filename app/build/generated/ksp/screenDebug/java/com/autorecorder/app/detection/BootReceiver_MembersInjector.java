package com.autorecorder.app.detection;

import com.autorecorder.app.repository.RecordingRepository;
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
public final class BootReceiver_MembersInjector implements MembersInjector<BootReceiver> {
  private final Provider<RecordingRepository> repositoryProvider;

  public BootReceiver_MembersInjector(Provider<RecordingRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  public static MembersInjector<BootReceiver> create(
      Provider<RecordingRepository> repositoryProvider) {
    return new BootReceiver_MembersInjector(repositoryProvider);
  }

  @Override
  public void injectMembers(BootReceiver instance) {
    injectRepository(instance, repositoryProvider.get());
  }

  @InjectedFieldSignature("com.autorecorder.app.detection.BootReceiver.repository")
  public static void injectRepository(BootReceiver instance, RecordingRepository repository) {
    instance.repository = repository;
  }
}
