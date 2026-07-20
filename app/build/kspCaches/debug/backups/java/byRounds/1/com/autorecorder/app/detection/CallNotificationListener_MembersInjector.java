package com.autorecorder.app.detection;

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
public final class CallNotificationListener_MembersInjector implements MembersInjector<CallNotificationListener> {
  private final Provider<CallDetectionCoordinator> coordinatorProvider;

  public CallNotificationListener_MembersInjector(
      Provider<CallDetectionCoordinator> coordinatorProvider) {
    this.coordinatorProvider = coordinatorProvider;
  }

  public static MembersInjector<CallNotificationListener> create(
      Provider<CallDetectionCoordinator> coordinatorProvider) {
    return new CallNotificationListener_MembersInjector(coordinatorProvider);
  }

  @Override
  public void injectMembers(CallNotificationListener instance) {
    injectCoordinator(instance, coordinatorProvider.get());
  }

  @InjectedFieldSignature("com.autorecorder.app.detection.CallNotificationListener.coordinator")
  public static void injectCoordinator(CallNotificationListener instance,
      CallDetectionCoordinator coordinator) {
    instance.coordinator = coordinator;
  }
}
