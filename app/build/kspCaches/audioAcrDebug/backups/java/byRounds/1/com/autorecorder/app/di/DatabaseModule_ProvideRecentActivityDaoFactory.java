package com.autorecorder.app.di;

import com.autorecorder.app.database.AppDatabase;
import com.autorecorder.app.database.RecentActivityDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class DatabaseModule_ProvideRecentActivityDaoFactory implements Factory<RecentActivityDao> {
  private final Provider<AppDatabase> dbProvider;

  public DatabaseModule_ProvideRecentActivityDaoFactory(Provider<AppDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public RecentActivityDao get() {
    return provideRecentActivityDao(dbProvider.get());
  }

  public static DatabaseModule_ProvideRecentActivityDaoFactory create(
      Provider<AppDatabase> dbProvider) {
    return new DatabaseModule_ProvideRecentActivityDaoFactory(dbProvider);
  }

  public static RecentActivityDao provideRecentActivityDao(AppDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideRecentActivityDao(db));
  }
}
