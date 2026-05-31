package com.zapret.android.root;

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
public final class IptablesManager_Factory implements Factory<IptablesManager> {
  private final Provider<RootShell> rootShellProvider;

  public IptablesManager_Factory(Provider<RootShell> rootShellProvider) {
    this.rootShellProvider = rootShellProvider;
  }

  @Override
  public IptablesManager get() {
    return newInstance(rootShellProvider.get());
  }

  public static IptablesManager_Factory create(Provider<RootShell> rootShellProvider) {
    return new IptablesManager_Factory(rootShellProvider);
  }

  public static IptablesManager newInstance(RootShell rootShell) {
    return new IptablesManager(rootShell);
  }
}
