package com.zapret.android.service;

import com.zapret.android.binary.BinaryManager;
import com.zapret.android.root.IptablesManager;
import com.zapret.android.root.RootShell;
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
public final class ProcessManager_Factory implements Factory<ProcessManager> {
  private final Provider<BinaryManager> binaryManagerProvider;

  private final Provider<IptablesManager> iptablesManagerProvider;

  private final Provider<RootShell> rootShellProvider;

  public ProcessManager_Factory(Provider<BinaryManager> binaryManagerProvider,
      Provider<IptablesManager> iptablesManagerProvider, Provider<RootShell> rootShellProvider) {
    this.binaryManagerProvider = binaryManagerProvider;
    this.iptablesManagerProvider = iptablesManagerProvider;
    this.rootShellProvider = rootShellProvider;
  }

  @Override
  public ProcessManager get() {
    return newInstance(binaryManagerProvider.get(), iptablesManagerProvider.get(), rootShellProvider.get());
  }

  public static ProcessManager_Factory create(Provider<BinaryManager> binaryManagerProvider,
      Provider<IptablesManager> iptablesManagerProvider, Provider<RootShell> rootShellProvider) {
    return new ProcessManager_Factory(binaryManagerProvider, iptablesManagerProvider, rootShellProvider);
  }

  public static ProcessManager newInstance(BinaryManager binaryManager,
      IptablesManager iptablesManager, RootShell rootShell) {
    return new ProcessManager(binaryManager, iptablesManager, rootShell);
  }
}
