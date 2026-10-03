package com.autorecorder.app.repository;

import com.autorecorder.app.database.RecentActivityDao;
import com.autorecorder.app.database.RecordingDao;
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
public final class RecordingRepository_Factory implements Factory<RecordingRepository> {
  private final Provider<RecordingDao> recordingDaoProvider;

  private final Provider<RecentActivityDao> activityDaoProvider;

  public RecordingRepository_Factory(Provider<RecordingDao> recordingDaoProvider,
      Provider<RecentActivityDao> activityDaoProvider) {
    this.recordingDaoProvider = recordingDaoProvider;
    this.activityDaoProvider = activityDaoProvider;
  }

  @Override
  public RecordingRepository get() {
    return newInstance(recordingDaoProvider.get(), activityDaoProvider.get());
  }

  public static RecordingRepository_Factory create(Provider<RecordingDao> recordingDaoProvider,
      Provider<RecentActivityDao> activityDaoProvider) {
    return new RecordingRepository_Factory(recordingDaoProvider, activityDaoProvider);
  }

  public static RecordingRepository newInstance(RecordingDao recordingDao,
      RecentActivityDao activityDao) {
    return new RecordingRepository(recordingDao, activityDao);
  }
}
