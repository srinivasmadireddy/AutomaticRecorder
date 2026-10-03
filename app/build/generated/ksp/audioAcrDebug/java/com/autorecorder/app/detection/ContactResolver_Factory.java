package com.autorecorder.app.detection;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class ContactResolver_Factory implements Factory<ContactResolver> {
  private final Provider<Context> contextProvider;

  public ContactResolver_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public ContactResolver get() {
    return newInstance(contextProvider.get());
  }

  public static ContactResolver_Factory create(Provider<Context> contextProvider) {
    return new ContactResolver_Factory(contextProvider);
  }

  public static ContactResolver newInstance(Context context) {
    return new ContactResolver(context);
  }
}
