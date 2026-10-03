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
public final class CallAccessibilityService_MembersInjector implements MembersInjector<CallAccessibilityService> {
  private final Provider<CallDetectionCoordinator> coordinatorProvider;

  public CallAccessibilityService_MembersInjector(
      Provider<CallDetectionCoordinator> coordinatorProvider) {
    this.coordinatorProvider = coordinatorProvider;
  }

  public static MembersInjector<CallAccessibilityService> create(
      Provider<CallDetectionCoordinator> coordinatorProvider) {
    return new CallAccessibilityService_MembersInjector(coordinatorProvider);
  }

  @Override
  public void injectMembers(CallAccessibilityService instance) {
    injectCoordinator(instance, coordinatorProvider.get());
  }

  @InjectedFieldSignature("com.autorecorder.app.detection.CallAccessibilityService.coordinator")
  public static void injectCoordinator(CallAccessibilityService instance,
      CallDetectionCoordinator coordinator) {
    instance.coordinator = coordinator;
  }
}
