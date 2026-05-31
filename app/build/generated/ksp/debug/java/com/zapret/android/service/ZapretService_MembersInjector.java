package com.zapret.android.service;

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
public final class ZapretService_MembersInjector implements MembersInjector<ZapretService> {
  private final Provider<ProcessManager> processManagerProvider;

  public ZapretService_MembersInjector(Provider<ProcessManager> processManagerProvider) {
    this.processManagerProvider = processManagerProvider;
  }

  public static MembersInjector<ZapretService> create(
      Provider<ProcessManager> processManagerProvider) {
    return new ZapretService_MembersInjector(processManagerProvider);
  }

  @Override
  public void injectMembers(ZapretService instance) {
    injectProcessManager(instance, processManagerProvider.get());
  }

  @InjectedFieldSignature("com.zapret.android.service.ZapretService.processManager")
  public static void injectProcessManager(ZapretService instance, ProcessManager processManager) {
    instance.processManager = processManager;
  }
}
