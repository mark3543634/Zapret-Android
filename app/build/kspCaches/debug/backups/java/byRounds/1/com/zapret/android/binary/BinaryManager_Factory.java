package com.zapret.android.binary;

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
public final class BinaryManager_Factory implements Factory<BinaryManager> {
  private final Provider<Context> contextProvider;

  public BinaryManager_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public BinaryManager get() {
    return newInstance(contextProvider.get());
  }

  public static BinaryManager_Factory create(Provider<Context> contextProvider) {
    return new BinaryManager_Factory(contextProvider);
  }

  public static BinaryManager newInstance(Context context) {
    return new BinaryManager(context);
  }
}
