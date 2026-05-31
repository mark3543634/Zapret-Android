package com.zapret.android.root;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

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
public final class RootShell_Factory implements Factory<RootShell> {
  @Override
  public RootShell get() {
    return newInstance();
  }

  public static RootShell_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static RootShell newInstance() {
    return new RootShell();
  }

  private static final class InstanceHolder {
    private static final RootShell_Factory INSTANCE = new RootShell_Factory();
  }
}
