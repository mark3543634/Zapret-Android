package com.zapret.android.vpn;

import com.zapret.android.binary.BinaryManager;
import com.zapret.android.model.StrategyRepository;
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
public final class ZapretVpnService_MembersInjector implements MembersInjector<ZapretVpnService> {
  private final Provider<BinaryManager> binaryManagerProvider;

  private final Provider<StrategyRepository> strategyRepositoryProvider;

  public ZapretVpnService_MembersInjector(Provider<BinaryManager> binaryManagerProvider,
      Provider<StrategyRepository> strategyRepositoryProvider) {
    this.binaryManagerProvider = binaryManagerProvider;
    this.strategyRepositoryProvider = strategyRepositoryProvider;
  }

  public static MembersInjector<ZapretVpnService> create(
      Provider<BinaryManager> binaryManagerProvider,
      Provider<StrategyRepository> strategyRepositoryProvider) {
    return new ZapretVpnService_MembersInjector(binaryManagerProvider, strategyRepositoryProvider);
  }

  @Override
  public void injectMembers(ZapretVpnService instance) {
    injectBinaryManager(instance, binaryManagerProvider.get());
    injectStrategyRepository(instance, strategyRepositoryProvider.get());
  }

  @InjectedFieldSignature("com.zapret.android.vpn.ZapretVpnService.binaryManager")
  public static void injectBinaryManager(ZapretVpnService instance, BinaryManager binaryManager) {
    instance.binaryManager = binaryManager;
  }

  @InjectedFieldSignature("com.zapret.android.vpn.ZapretVpnService.strategyRepository")
  public static void injectStrategyRepository(ZapretVpnService instance,
      StrategyRepository strategyRepository) {
    instance.strategyRepository = strategyRepository;
  }
}
