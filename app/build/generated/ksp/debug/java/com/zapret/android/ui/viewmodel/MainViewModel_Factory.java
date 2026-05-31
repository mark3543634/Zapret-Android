package com.zapret.android.ui.viewmodel;

import android.content.Context;
import com.zapret.android.model.StrategyRepository;
import com.zapret.android.utils.PreferencesManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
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
public final class MainViewModel_Factory implements Factory<MainViewModel> {
  private final Provider<Context> contextProvider;

  private final Provider<StrategyRepository> strategyRepositoryProvider;

  private final Provider<PreferencesManager> prefsProvider;

  public MainViewModel_Factory(Provider<Context> contextProvider,
      Provider<StrategyRepository> strategyRepositoryProvider,
      Provider<PreferencesManager> prefsProvider) {
    this.contextProvider = contextProvider;
    this.strategyRepositoryProvider = strategyRepositoryProvider;
    this.prefsProvider = prefsProvider;
  }

  @Override
  public MainViewModel get() {
    return newInstance(contextProvider.get(), strategyRepositoryProvider.get(), prefsProvider.get());
  }

  public static MainViewModel_Factory create(Provider<Context> contextProvider,
      Provider<StrategyRepository> strategyRepositoryProvider,
      Provider<PreferencesManager> prefsProvider) {
    return new MainViewModel_Factory(contextProvider, strategyRepositoryProvider, prefsProvider);
  }

  public static MainViewModel newInstance(Context context, StrategyRepository strategyRepository,
      PreferencesManager prefs) {
    return new MainViewModel(context, strategyRepository, prefs);
  }
}
