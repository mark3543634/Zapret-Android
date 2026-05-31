package com.zapret.android.model;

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
public final class StrategyRepository_Factory implements Factory<StrategyRepository> {
  @Override
  public StrategyRepository get() {
    return newInstance();
  }

  public static StrategyRepository_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static StrategyRepository newInstance() {
    return new StrategyRepository();
  }

  private static final class InstanceHolder {
    private static final StrategyRepository_Factory INSTANCE = new StrategyRepository_Factory();
  }
}
