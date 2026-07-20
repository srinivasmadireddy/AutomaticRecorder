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
public final class PhoneStateReceiver_MembersInjector implements MembersInjector<PhoneStateReceiver> {
  private final Provider<CallDetectionCoordinator> coordinatorProvider;

  public PhoneStateReceiver_MembersInjector(
      Provider<CallDetectionCoordinator> coordinatorProvider) {
    this.coordinatorProvider = coordinatorProvider;
  }

  public static MembersInjector<PhoneStateReceiver> create(
      Provider<CallDetectionCoordinator> coordinatorProvider) {
    return new PhoneStateReceiver_MembersInjector(coordinatorProvider);
  }

  @Override
  public void injectMembers(PhoneStateReceiver instance) {
    injectCoordinator(instance, coordinatorProvider.get());
  }

  @InjectedFieldSignature("com.autorecorder.app.detection.PhoneStateReceiver.coordinator")
  public static void injectCoordinator(PhoneStateReceiver instance,
      CallDetectionCoordinator coordinator) {
    instance.coordinator = coordinator;
  }
}
