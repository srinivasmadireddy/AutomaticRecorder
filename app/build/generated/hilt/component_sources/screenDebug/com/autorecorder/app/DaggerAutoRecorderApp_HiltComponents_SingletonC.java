package com.autorecorder.app;

import android.app.Activity;
import android.app.Service;
import android.view.View;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.autorecorder.app.database.AppDatabase;
import com.autorecorder.app.database.RecentActivityDao;
import com.autorecorder.app.database.RecordingDao;
import com.autorecorder.app.detection.BootReceiver;
import com.autorecorder.app.detection.BootReceiver_MembersInjector;
import com.autorecorder.app.detection.CallAccessibilityService;
import com.autorecorder.app.detection.CallAccessibilityService_MembersInjector;
import com.autorecorder.app.detection.CallDetectionCoordinator;
import com.autorecorder.app.detection.CallNotificationListener;
import com.autorecorder.app.detection.CallNotificationListener_MembersInjector;
import com.autorecorder.app.detection.ContactResolver;
import com.autorecorder.app.detection.PhoneStateReceiver;
import com.autorecorder.app.detection.PhoneStateReceiver_MembersInjector;
import com.autorecorder.app.di.DatabaseModule_ProvideDatabaseFactory;
import com.autorecorder.app.di.DatabaseModule_ProvideRecentActivityDaoFactory;
import com.autorecorder.app.di.DatabaseModule_ProvideRecordingDaoFactory;
import com.autorecorder.app.helper.HelperRecordingCompleteReceiver;
import com.autorecorder.app.helper.HelperRecordingCompleteReceiver_MembersInjector;
import com.autorecorder.app.helper.HelperRecordingImporter;
import com.autorecorder.app.repository.RecordingRepository;
import com.autorecorder.app.repository.SettingsRepository;
import com.autorecorder.app.security.SecurityRepository;
import com.autorecorder.app.service.RecordingService;
import com.autorecorder.app.service.RecordingService_MembersInjector;
import com.autorecorder.app.ui.MainActivity;
import com.autorecorder.app.ui.MainViewModel;
import com.autorecorder.app.ui.MainViewModel_HiltModules;
import com.autorecorder.app.ui.gallery.GalleryViewModel;
import com.autorecorder.app.ui.gallery.GalleryViewModel_HiltModules;
import com.autorecorder.app.ui.helper.HelperCompanionViewModel;
import com.autorecorder.app.ui.helper.HelperCompanionViewModel_HiltModules;
import com.autorecorder.app.ui.home.HomeViewModel;
import com.autorecorder.app.ui.home.HomeViewModel_HiltModules;
import com.autorecorder.app.ui.lock.LockViewModel;
import com.autorecorder.app.ui.lock.LockViewModel_HiltModules;
import com.autorecorder.app.ui.player.PlayerViewModel;
import com.autorecorder.app.ui.player.PlayerViewModel_HiltModules;
import com.autorecorder.app.ui.settings.SettingsViewModel;
import com.autorecorder.app.ui.settings.SettingsViewModel_HiltModules;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import dagger.hilt.android.ActivityRetainedLifecycle;
import dagger.hilt.android.ViewModelLifecycle;
import dagger.hilt.android.internal.builders.ActivityComponentBuilder;
import dagger.hilt.android.internal.builders.ActivityRetainedComponentBuilder;
import dagger.hilt.android.internal.builders.FragmentComponentBuilder;
import dagger.hilt.android.internal.builders.ServiceComponentBuilder;
import dagger.hilt.android.internal.builders.ViewComponentBuilder;
import dagger.hilt.android.internal.builders.ViewModelComponentBuilder;
import dagger.hilt.android.internal.builders.ViewWithFragmentComponentBuilder;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories_InternalFactoryFactory_Factory;
import dagger.hilt.android.internal.managers.ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory;
import dagger.hilt.android.internal.managers.SavedStateHandleHolder;
import dagger.hilt.android.internal.modules.ApplicationContextModule;
import dagger.hilt.android.internal.modules.ApplicationContextModule_ProvideApplicationFactory;
import dagger.hilt.android.internal.modules.ApplicationContextModule_ProvideContextFactory;
import dagger.internal.DaggerGenerated;
import dagger.internal.DoubleCheck;
import dagger.internal.IdentifierNameString;
import dagger.internal.KeepFieldType;
import dagger.internal.LazyClassKeyMap;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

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
public final class DaggerAutoRecorderApp_HiltComponents_SingletonC {
  private DaggerAutoRecorderApp_HiltComponents_SingletonC() {
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private ApplicationContextModule applicationContextModule;

    private Builder() {
    }

    public Builder applicationContextModule(ApplicationContextModule applicationContextModule) {
      this.applicationContextModule = Preconditions.checkNotNull(applicationContextModule);
      return this;
    }

    public AutoRecorderApp_HiltComponents.SingletonC build() {
      Preconditions.checkBuilderRequirement(applicationContextModule, ApplicationContextModule.class);
      return new SingletonCImpl(applicationContextModule);
    }
  }

  private static final class ActivityRetainedCBuilder implements AutoRecorderApp_HiltComponents.ActivityRetainedC.Builder {
    private final SingletonCImpl singletonCImpl;

    private SavedStateHandleHolder savedStateHandleHolder;

    private ActivityRetainedCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ActivityRetainedCBuilder savedStateHandleHolder(
        SavedStateHandleHolder savedStateHandleHolder) {
      this.savedStateHandleHolder = Preconditions.checkNotNull(savedStateHandleHolder);
      return this;
    }

    @Override
    public AutoRecorderApp_HiltComponents.ActivityRetainedC build() {
      Preconditions.checkBuilderRequirement(savedStateHandleHolder, SavedStateHandleHolder.class);
      return new ActivityRetainedCImpl(singletonCImpl, savedStateHandleHolder);
    }
  }

  private static final class ActivityCBuilder implements AutoRecorderApp_HiltComponents.ActivityC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private Activity activity;

    private ActivityCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ActivityCBuilder activity(Activity activity) {
      this.activity = Preconditions.checkNotNull(activity);
      return this;
    }

    @Override
    public AutoRecorderApp_HiltComponents.ActivityC build() {
      Preconditions.checkBuilderRequirement(activity, Activity.class);
      return new ActivityCImpl(singletonCImpl, activityRetainedCImpl, activity);
    }
  }

  private static final class FragmentCBuilder implements AutoRecorderApp_HiltComponents.FragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private Fragment fragment;

    private FragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public FragmentCBuilder fragment(Fragment fragment) {
      this.fragment = Preconditions.checkNotNull(fragment);
      return this;
    }

    @Override
    public AutoRecorderApp_HiltComponents.FragmentC build() {
      Preconditions.checkBuilderRequirement(fragment, Fragment.class);
      return new FragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragment);
    }
  }

  private static final class ViewWithFragmentCBuilder implements AutoRecorderApp_HiltComponents.ViewWithFragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private View view;

    private ViewWithFragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;
    }

    @Override
    public ViewWithFragmentCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public AutoRecorderApp_HiltComponents.ViewWithFragmentC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewWithFragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl, view);
    }
  }

  private static final class ViewCBuilder implements AutoRecorderApp_HiltComponents.ViewC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private View view;

    private ViewCBuilder(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public ViewCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public AutoRecorderApp_HiltComponents.ViewC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, view);
    }
  }

  private static final class ViewModelCBuilder implements AutoRecorderApp_HiltComponents.ViewModelC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private SavedStateHandle savedStateHandle;

    private ViewModelLifecycle viewModelLifecycle;

    private ViewModelCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ViewModelCBuilder savedStateHandle(SavedStateHandle handle) {
      this.savedStateHandle = Preconditions.checkNotNull(handle);
      return this;
    }

    @Override
    public ViewModelCBuilder viewModelLifecycle(ViewModelLifecycle viewModelLifecycle) {
      this.viewModelLifecycle = Preconditions.checkNotNull(viewModelLifecycle);
      return this;
    }

    @Override
    public AutoRecorderApp_HiltComponents.ViewModelC build() {
      Preconditions.checkBuilderRequirement(savedStateHandle, SavedStateHandle.class);
      Preconditions.checkBuilderRequirement(viewModelLifecycle, ViewModelLifecycle.class);
      return new ViewModelCImpl(singletonCImpl, activityRetainedCImpl, savedStateHandle, viewModelLifecycle);
    }
  }

  private static final class ServiceCBuilder implements AutoRecorderApp_HiltComponents.ServiceC.Builder {
    private final SingletonCImpl singletonCImpl;

    private Service service;

    private ServiceCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ServiceCBuilder service(Service service) {
      this.service = Preconditions.checkNotNull(service);
      return this;
    }

    @Override
    public AutoRecorderApp_HiltComponents.ServiceC build() {
      Preconditions.checkBuilderRequirement(service, Service.class);
      return new ServiceCImpl(singletonCImpl, service);
    }
  }

  private static final class ViewWithFragmentCImpl extends AutoRecorderApp_HiltComponents.ViewWithFragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private final ViewWithFragmentCImpl viewWithFragmentCImpl = this;

    private ViewWithFragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;


    }
  }

  private static final class FragmentCImpl extends AutoRecorderApp_HiltComponents.FragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl = this;

    private FragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        Fragment fragmentParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return activityCImpl.getHiltInternalFactoryFactory();
    }

    @Override
    public ViewWithFragmentComponentBuilder viewWithFragmentComponentBuilder() {
      return new ViewWithFragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl);
    }
  }

  private static final class ViewCImpl extends AutoRecorderApp_HiltComponents.ViewC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final ViewCImpl viewCImpl = this;

    private ViewCImpl(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }
  }

  private static final class ActivityCImpl extends AutoRecorderApp_HiltComponents.ActivityC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl = this;

    private ActivityCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, Activity activityParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;


    }

    @Override
    public void injectMainActivity(MainActivity mainActivity) {
    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return DefaultViewModelFactories_InternalFactoryFactory_Factory.newInstance(getViewModelKeys(), new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl));
    }

    @Override
    public Map<Class<?>, Boolean> getViewModelKeys() {
      return LazyClassKeyMap.<Boolean>of(ImmutableMap.<String, Boolean>builderWithExpectedSize(7).put(LazyClassKeyProvider.com_autorecorder_app_ui_gallery_GalleryViewModel, GalleryViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_autorecorder_app_ui_helper_HelperCompanionViewModel, HelperCompanionViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_autorecorder_app_ui_home_HomeViewModel, HomeViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_autorecorder_app_ui_lock_LockViewModel, LockViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_autorecorder_app_ui_MainViewModel, MainViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_autorecorder_app_ui_player_PlayerViewModel, PlayerViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_autorecorder_app_ui_settings_SettingsViewModel, SettingsViewModel_HiltModules.KeyModule.provide()).build());
    }

    @Override
    public ViewModelComponentBuilder getViewModelComponentBuilder() {
      return new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public FragmentComponentBuilder fragmentComponentBuilder() {
      return new FragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }

    @Override
    public ViewComponentBuilder viewComponentBuilder() {
      return new ViewCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }

    @IdentifierNameString
    private static final class LazyClassKeyProvider {
      static String com_autorecorder_app_ui_settings_SettingsViewModel = "com.autorecorder.app.ui.settings.SettingsViewModel";

      static String com_autorecorder_app_ui_lock_LockViewModel = "com.autorecorder.app.ui.lock.LockViewModel";

      static String com_autorecorder_app_ui_helper_HelperCompanionViewModel = "com.autorecorder.app.ui.helper.HelperCompanionViewModel";

      static String com_autorecorder_app_ui_home_HomeViewModel = "com.autorecorder.app.ui.home.HomeViewModel";

      static String com_autorecorder_app_ui_gallery_GalleryViewModel = "com.autorecorder.app.ui.gallery.GalleryViewModel";

      static String com_autorecorder_app_ui_player_PlayerViewModel = "com.autorecorder.app.ui.player.PlayerViewModel";

      static String com_autorecorder_app_ui_MainViewModel = "com.autorecorder.app.ui.MainViewModel";

      @KeepFieldType
      SettingsViewModel com_autorecorder_app_ui_settings_SettingsViewModel2;

      @KeepFieldType
      LockViewModel com_autorecorder_app_ui_lock_LockViewModel2;

      @KeepFieldType
      HelperCompanionViewModel com_autorecorder_app_ui_helper_HelperCompanionViewModel2;

      @KeepFieldType
      HomeViewModel com_autorecorder_app_ui_home_HomeViewModel2;

      @KeepFieldType
      GalleryViewModel com_autorecorder_app_ui_gallery_GalleryViewModel2;

      @KeepFieldType
      PlayerViewModel com_autorecorder_app_ui_player_PlayerViewModel2;

      @KeepFieldType
      MainViewModel com_autorecorder_app_ui_MainViewModel2;
    }
  }

  private static final class ViewModelCImpl extends AutoRecorderApp_HiltComponents.ViewModelC {
    private final SavedStateHandle savedStateHandle;

    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ViewModelCImpl viewModelCImpl = this;

    private Provider<GalleryViewModel> galleryViewModelProvider;

    private Provider<HelperCompanionViewModel> helperCompanionViewModelProvider;

    private Provider<HomeViewModel> homeViewModelProvider;

    private Provider<LockViewModel> lockViewModelProvider;

    private Provider<MainViewModel> mainViewModelProvider;

    private Provider<PlayerViewModel> playerViewModelProvider;

    private Provider<SettingsViewModel> settingsViewModelProvider;

    private ViewModelCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, SavedStateHandle savedStateHandleParam,
        ViewModelLifecycle viewModelLifecycleParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.savedStateHandle = savedStateHandleParam;
      initialize(savedStateHandleParam, viewModelLifecycleParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandle savedStateHandleParam,
        final ViewModelLifecycle viewModelLifecycleParam) {
      this.galleryViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 0);
      this.helperCompanionViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 1);
      this.homeViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 2);
      this.lockViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 3);
      this.mainViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 4);
      this.playerViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 5);
      this.settingsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 6);
    }

    @Override
    public Map<Class<?>, javax.inject.Provider<ViewModel>> getHiltViewModelMap() {
      return LazyClassKeyMap.<javax.inject.Provider<ViewModel>>of(ImmutableMap.<String, javax.inject.Provider<ViewModel>>builderWithExpectedSize(7).put(LazyClassKeyProvider.com_autorecorder_app_ui_gallery_GalleryViewModel, ((Provider) galleryViewModelProvider)).put(LazyClassKeyProvider.com_autorecorder_app_ui_helper_HelperCompanionViewModel, ((Provider) helperCompanionViewModelProvider)).put(LazyClassKeyProvider.com_autorecorder_app_ui_home_HomeViewModel, ((Provider) homeViewModelProvider)).put(LazyClassKeyProvider.com_autorecorder_app_ui_lock_LockViewModel, ((Provider) lockViewModelProvider)).put(LazyClassKeyProvider.com_autorecorder_app_ui_MainViewModel, ((Provider) mainViewModelProvider)).put(LazyClassKeyProvider.com_autorecorder_app_ui_player_PlayerViewModel, ((Provider) playerViewModelProvider)).put(LazyClassKeyProvider.com_autorecorder_app_ui_settings_SettingsViewModel, ((Provider) settingsViewModelProvider)).build());
    }

    @Override
    public Map<Class<?>, Object> getHiltViewModelAssistedMap() {
      return ImmutableMap.<Class<?>, Object>of();
    }

    @IdentifierNameString
    private static final class LazyClassKeyProvider {
      static String com_autorecorder_app_ui_helper_HelperCompanionViewModel = "com.autorecorder.app.ui.helper.HelperCompanionViewModel";

      static String com_autorecorder_app_ui_home_HomeViewModel = "com.autorecorder.app.ui.home.HomeViewModel";

      static String com_autorecorder_app_ui_player_PlayerViewModel = "com.autorecorder.app.ui.player.PlayerViewModel";

      static String com_autorecorder_app_ui_settings_SettingsViewModel = "com.autorecorder.app.ui.settings.SettingsViewModel";

      static String com_autorecorder_app_ui_gallery_GalleryViewModel = "com.autorecorder.app.ui.gallery.GalleryViewModel";

      static String com_autorecorder_app_ui_MainViewModel = "com.autorecorder.app.ui.MainViewModel";

      static String com_autorecorder_app_ui_lock_LockViewModel = "com.autorecorder.app.ui.lock.LockViewModel";

      @KeepFieldType
      HelperCompanionViewModel com_autorecorder_app_ui_helper_HelperCompanionViewModel2;

      @KeepFieldType
      HomeViewModel com_autorecorder_app_ui_home_HomeViewModel2;

      @KeepFieldType
      PlayerViewModel com_autorecorder_app_ui_player_PlayerViewModel2;

      @KeepFieldType
      SettingsViewModel com_autorecorder_app_ui_settings_SettingsViewModel2;

      @KeepFieldType
      GalleryViewModel com_autorecorder_app_ui_gallery_GalleryViewModel2;

      @KeepFieldType
      MainViewModel com_autorecorder_app_ui_MainViewModel2;

      @KeepFieldType
      LockViewModel com_autorecorder_app_ui_lock_LockViewModel2;
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final ViewModelCImpl viewModelCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          ViewModelCImpl viewModelCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.viewModelCImpl = viewModelCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // com.autorecorder.app.ui.gallery.GalleryViewModel 
          return (T) new GalleryViewModel(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule), singletonCImpl.recordingRepositoryProvider.get(), singletonCImpl.settingsRepositoryProvider.get());

          case 1: // com.autorecorder.app.ui.helper.HelperCompanionViewModel 
          return (T) new HelperCompanionViewModel(ApplicationContextModule_ProvideApplicationFactory.provideApplication(singletonCImpl.applicationContextModule), singletonCImpl.settingsRepositoryProvider.get());

          case 2: // com.autorecorder.app.ui.home.HomeViewModel 
          return (T) new HomeViewModel(ApplicationContextModule_ProvideApplicationFactory.provideApplication(singletonCImpl.applicationContextModule), singletonCImpl.recordingRepositoryProvider.get(), singletonCImpl.settingsRepositoryProvider.get());

          case 3: // com.autorecorder.app.ui.lock.LockViewModel 
          return (T) new LockViewModel(singletonCImpl.securityRepositoryProvider.get());

          case 4: // com.autorecorder.app.ui.MainViewModel 
          return (T) new MainViewModel(singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.securityRepositoryProvider.get());

          case 5: // com.autorecorder.app.ui.player.PlayerViewModel 
          return (T) new PlayerViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.recordingRepositoryProvider.get());

          case 6: // com.autorecorder.app.ui.settings.SettingsViewModel 
          return (T) new SettingsViewModel(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule), singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.securityRepositoryProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ActivityRetainedCImpl extends AutoRecorderApp_HiltComponents.ActivityRetainedC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl = this;

    private Provider<ActivityRetainedLifecycle> provideActivityRetainedLifecycleProvider;

    private ActivityRetainedCImpl(SingletonCImpl singletonCImpl,
        SavedStateHandleHolder savedStateHandleHolderParam) {
      this.singletonCImpl = singletonCImpl;

      initialize(savedStateHandleHolderParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandleHolder savedStateHandleHolderParam) {
      this.provideActivityRetainedLifecycleProvider = DoubleCheck.provider(new SwitchingProvider<ActivityRetainedLifecycle>(singletonCImpl, activityRetainedCImpl, 0));
    }

    @Override
    public ActivityComponentBuilder activityComponentBuilder() {
      return new ActivityCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public ActivityRetainedLifecycle getActivityRetainedLifecycle() {
      return provideActivityRetainedLifecycleProvider.get();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // dagger.hilt.android.ActivityRetainedLifecycle 
          return (T) ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory.provideActivityRetainedLifecycle();

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ServiceCImpl extends AutoRecorderApp_HiltComponents.ServiceC {
    private final SingletonCImpl singletonCImpl;

    private final ServiceCImpl serviceCImpl = this;

    private ServiceCImpl(SingletonCImpl singletonCImpl, Service serviceParam) {
      this.singletonCImpl = singletonCImpl;


    }

    @Override
    public void injectCallAccessibilityService(CallAccessibilityService callAccessibilityService) {
      injectCallAccessibilityService2(callAccessibilityService);
    }

    @Override
    public void injectCallNotificationListener(CallNotificationListener callNotificationListener) {
      injectCallNotificationListener2(callNotificationListener);
    }

    @Override
    public void injectRecordingService(RecordingService recordingService) {
      injectRecordingService2(recordingService);
    }

    private CallAccessibilityService injectCallAccessibilityService2(
        CallAccessibilityService instance) {
      CallAccessibilityService_MembersInjector.injectCoordinator(instance, singletonCImpl.callDetectionCoordinatorProvider.get());
      return instance;
    }

    private CallNotificationListener injectCallNotificationListener2(
        CallNotificationListener instance2) {
      CallNotificationListener_MembersInjector.injectCoordinator(instance2, singletonCImpl.callDetectionCoordinatorProvider.get());
      return instance2;
    }

    private RecordingService injectRecordingService2(RecordingService instance3) {
      RecordingService_MembersInjector.injectRepository(instance3, singletonCImpl.recordingRepositoryProvider.get());
      RecordingService_MembersInjector.injectSettingsRepository(instance3, singletonCImpl.settingsRepositoryProvider.get());
      return instance3;
    }
  }

  private static final class SingletonCImpl extends AutoRecorderApp_HiltComponents.SingletonC {
    private final ApplicationContextModule applicationContextModule;

    private final SingletonCImpl singletonCImpl = this;

    private Provider<SecurityRepository> securityRepositoryProvider;

    private Provider<SettingsRepository> settingsRepositoryProvider;

    private Provider<AppDatabase> provideDatabaseProvider;

    private Provider<RecordingRepository> recordingRepositoryProvider;

    private Provider<ContactResolver> contactResolverProvider;

    private Provider<CallDetectionCoordinator> callDetectionCoordinatorProvider;

    private Provider<HelperRecordingImporter> helperRecordingImporterProvider;

    private SingletonCImpl(ApplicationContextModule applicationContextModuleParam) {
      this.applicationContextModule = applicationContextModuleParam;
      initialize(applicationContextModuleParam);

    }

    private RecordingDao recordingDao() {
      return DatabaseModule_ProvideRecordingDaoFactory.provideRecordingDao(provideDatabaseProvider.get());
    }

    private RecentActivityDao recentActivityDao() {
      return DatabaseModule_ProvideRecentActivityDaoFactory.provideRecentActivityDao(provideDatabaseProvider.get());
    }

    @SuppressWarnings("unchecked")
    private void initialize(final ApplicationContextModule applicationContextModuleParam) {
      this.securityRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<SecurityRepository>(singletonCImpl, 0));
      this.settingsRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<SettingsRepository>(singletonCImpl, 1));
      this.provideDatabaseProvider = DoubleCheck.provider(new SwitchingProvider<AppDatabase>(singletonCImpl, 3));
      this.recordingRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<RecordingRepository>(singletonCImpl, 2));
      this.contactResolverProvider = DoubleCheck.provider(new SwitchingProvider<ContactResolver>(singletonCImpl, 5));
      this.callDetectionCoordinatorProvider = DoubleCheck.provider(new SwitchingProvider<CallDetectionCoordinator>(singletonCImpl, 4));
      this.helperRecordingImporterProvider = DoubleCheck.provider(new SwitchingProvider<HelperRecordingImporter>(singletonCImpl, 6));
    }

    @Override
    public void injectAutoRecorderApp(AutoRecorderApp autoRecorderApp) {
      injectAutoRecorderApp2(autoRecorderApp);
    }

    @Override
    public void injectBootReceiver(BootReceiver bootReceiver) {
      injectBootReceiver2(bootReceiver);
    }

    @Override
    public void injectPhoneStateReceiver(PhoneStateReceiver phoneStateReceiver) {
      injectPhoneStateReceiver2(phoneStateReceiver);
    }

    @Override
    public void injectHelperRecordingCompleteReceiver(
        HelperRecordingCompleteReceiver helperRecordingCompleteReceiver) {
      injectHelperRecordingCompleteReceiver2(helperRecordingCompleteReceiver);
    }

    @Override
    public Set<Boolean> getDisableFragmentGetContextFix() {
      return ImmutableSet.<Boolean>of();
    }

    @Override
    public ActivityRetainedComponentBuilder retainedComponentBuilder() {
      return new ActivityRetainedCBuilder(singletonCImpl);
    }

    @Override
    public ServiceComponentBuilder serviceComponentBuilder() {
      return new ServiceCBuilder(singletonCImpl);
    }

    private AutoRecorderApp injectAutoRecorderApp2(AutoRecorderApp instance) {
      AutoRecorderApp_MembersInjector.injectSecurityRepository(instance, securityRepositoryProvider.get());
      AutoRecorderApp_MembersInjector.injectSettingsRepository(instance, settingsRepositoryProvider.get());
      return instance;
    }

    private BootReceiver injectBootReceiver2(BootReceiver instance2) {
      BootReceiver_MembersInjector.injectRepository(instance2, recordingRepositoryProvider.get());
      return instance2;
    }

    private PhoneStateReceiver injectPhoneStateReceiver2(PhoneStateReceiver instance3) {
      PhoneStateReceiver_MembersInjector.injectCoordinator(instance3, callDetectionCoordinatorProvider.get());
      return instance3;
    }

    private HelperRecordingCompleteReceiver injectHelperRecordingCompleteReceiver2(
        HelperRecordingCompleteReceiver instance4) {
      HelperRecordingCompleteReceiver_MembersInjector.injectImporter(instance4, helperRecordingImporterProvider.get());
      HelperRecordingCompleteReceiver_MembersInjector.injectRecordingRepository(instance4, recordingRepositoryProvider.get());
      return instance4;
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // com.autorecorder.app.security.SecurityRepository 
          return (T) new SecurityRepository(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 1: // com.autorecorder.app.repository.SettingsRepository 
          return (T) new SettingsRepository(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 2: // com.autorecorder.app.repository.RecordingRepository 
          return (T) new RecordingRepository(singletonCImpl.recordingDao(), singletonCImpl.recentActivityDao());

          case 3: // com.autorecorder.app.database.AppDatabase 
          return (T) DatabaseModule_ProvideDatabaseFactory.provideDatabase(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 4: // com.autorecorder.app.detection.CallDetectionCoordinator 
          return (T) new CallDetectionCoordinator(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule), singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.recordingRepositoryProvider.get(), singletonCImpl.contactResolverProvider.get());

          case 5: // com.autorecorder.app.detection.ContactResolver 
          return (T) new ContactResolver(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 6: // com.autorecorder.app.helper.HelperRecordingImporter 
          return (T) new HelperRecordingImporter(singletonCImpl.recordingRepositoryProvider.get(), singletonCImpl.settingsRepositoryProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }
}
