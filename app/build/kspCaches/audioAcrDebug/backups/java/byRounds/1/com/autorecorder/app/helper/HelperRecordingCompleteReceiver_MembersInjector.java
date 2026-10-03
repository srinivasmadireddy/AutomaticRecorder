package com.autorecorder.app.helper;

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
public final class HelperRecordingCompleteReceiver_MembersInjector implements MembersInjector<HelperRecordingCompleteReceiver> {
  private final Provider<HelperRecordingImporter> importerProvider;

  private final Provider<RecordingRepository> recordingRepositoryProvider;

  public HelperRecordingCompleteReceiver_MembersInjector(
      Provider<HelperRecordingImporter> importerProvider,
      Provider<RecordingRepository> recordingRepositoryProvider) {
    this.importerProvider = importerProvider;
    this.recordingRepositoryProvider = recordingRepositoryProvider;
  }

  public static MembersInjector<HelperRecordingCompleteReceiver> create(
      Provider<HelperRecordingImporter> importerProvider,
      Provider<RecordingRepository> recordingRepositoryProvider) {
    return new HelperRecordingCompleteReceiver_MembersInjector(importerProvider, recordingRepositoryProvider);
  }

  @Override
  public void injectMembers(HelperRecordingCompleteReceiver instance) {
    injectImporter(instance, importerProvider.get());
    injectRecordingRepository(instance, recordingRepositoryProvider.get());
  }

  @InjectedFieldSignature("com.autorecorder.app.helper.HelperRecordingCompleteReceiver.importer")
  public static void injectImporter(HelperRecordingCompleteReceiver instance,
      HelperRecordingImporter importer) {
    instance.importer = importer;
  }

  @InjectedFieldSignature("com.autorecorder.app.helper.HelperRecordingCompleteReceiver.recordingRepository")
  public static void injectRecordingRepository(HelperRecordingCompleteReceiver instance,
      RecordingRepository recordingRepository) {
    instance.recordingRepository = recordingRepository;
  }
}
