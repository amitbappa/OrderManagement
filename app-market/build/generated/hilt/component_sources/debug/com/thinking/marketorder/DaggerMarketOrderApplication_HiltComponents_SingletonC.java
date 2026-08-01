package com.thinking.marketorder;

import android.app.Activity;
import android.app.Service;
import android.view.View;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.google.gson.Gson;
import com.thinking.orderapplication.config.AppConfiguration;
import com.thinking.orderapplication.data.local.PaymentSessionStore;
import com.thinking.orderapplication.data.local.TokenManager;
import com.thinking.orderapplication.data.remote.api.AddressApi;
import com.thinking.orderapplication.data.remote.api.AuthApi;
import com.thinking.orderapplication.data.remote.api.CartApi;
import com.thinking.orderapplication.data.remote.api.OrderApi;
import com.thinking.orderapplication.data.remote.api.PaymentApi;
import com.thinking.orderapplication.data.remote.api.ProductApi;
import com.thinking.orderapplication.data.remote.api.ProfileApi;
import com.thinking.orderapplication.data.remote.api.ReviewApi;
import com.thinking.orderapplication.data.remote.api.StoreApi;
import com.thinking.orderapplication.data.remote.api.WishlistApi;
import com.thinking.orderapplication.data.remote.interceptor.AuthInterceptor;
import com.thinking.orderapplication.data.repository.AddressRepositoryImpl;
import com.thinking.orderapplication.data.repository.AuthRepositoryImpl;
import com.thinking.orderapplication.data.repository.CartRepositoryImpl;
import com.thinking.orderapplication.data.repository.OrderRepositoryImpl;
import com.thinking.orderapplication.data.repository.PaymentRepositoryImpl;
import com.thinking.orderapplication.data.repository.ProductRepositoryImpl;
import com.thinking.orderapplication.data.repository.ProfileRepositoryImpl;
import com.thinking.orderapplication.data.repository.ReviewRepositoryImpl;
import com.thinking.orderapplication.data.repository.StoreRepositoryImpl;
import com.thinking.orderapplication.data.repository.WishlistRepositoryImpl;
import com.thinking.orderapplication.di.AppConfigurationModule_ProvideAppConfigurationFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideAddressApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideAuthApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideCartApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideGsonFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideOkHttpClientFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideOrderApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvidePaymentApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideProductApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideProfileApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideRetrofitFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideReviewApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideStoreApiFactory;
import com.thinking.orderapplication.di.NetworkModule_ProvideWishlistApiFactory;
import com.thinking.orderapplication.domain.repository.AddressRepository;
import com.thinking.orderapplication.domain.repository.AuthRepository;
import com.thinking.orderapplication.domain.repository.CartRepository;
import com.thinking.orderapplication.domain.repository.OrderRepository;
import com.thinking.orderapplication.domain.repository.PaymentRepository;
import com.thinking.orderapplication.domain.repository.ProductRepository;
import com.thinking.orderapplication.domain.repository.ProfileRepository;
import com.thinking.orderapplication.domain.repository.ReviewRepository;
import com.thinking.orderapplication.domain.repository.StoreRepository;
import com.thinking.orderapplication.domain.repository.WishlistRepository;
import com.thinking.orderapplication.ui.address.AddressEditorViewModel;
import com.thinking.orderapplication.ui.address.AddressEditorViewModel_HiltModules;
import com.thinking.orderapplication.ui.address.AddressEditorViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.address.AddressEditorViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.address.AddressListViewModel;
import com.thinking.orderapplication.ui.address.AddressListViewModel_HiltModules;
import com.thinking.orderapplication.ui.address.AddressListViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.address.AddressListViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.auth.login.LoginViewModel;
import com.thinking.orderapplication.ui.auth.login.LoginViewModel_HiltModules;
import com.thinking.orderapplication.ui.auth.login.LoginViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.auth.login.LoginViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.auth.register.RegisterViewModel;
import com.thinking.orderapplication.ui.auth.register.RegisterViewModel_HiltModules;
import com.thinking.orderapplication.ui.auth.register.RegisterViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.auth.register.RegisterViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.cart.CartViewModel;
import com.thinking.orderapplication.ui.cart.CartViewModel_HiltModules;
import com.thinking.orderapplication.ui.cart.CartViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.cart.CartViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.checkout.CheckoutViewModel;
import com.thinking.orderapplication.ui.checkout.CheckoutViewModel_HiltModules;
import com.thinking.orderapplication.ui.checkout.CheckoutViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.checkout.CheckoutViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.navigation.SessionViewModel;
import com.thinking.orderapplication.ui.navigation.SessionViewModel_HiltModules;
import com.thinking.orderapplication.ui.navigation.SessionViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.navigation.SessionViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.order.details.OrderDetailsViewModel;
import com.thinking.orderapplication.ui.order.details.OrderDetailsViewModel_HiltModules;
import com.thinking.orderapplication.ui.order.details.OrderDetailsViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.order.details.OrderDetailsViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.order.history.OrderHistoryViewModel;
import com.thinking.orderapplication.ui.order.history.OrderHistoryViewModel_HiltModules;
import com.thinking.orderapplication.ui.order.history.OrderHistoryViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.order.history.OrderHistoryViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.payment.PaymentRecoveryViewModel;
import com.thinking.orderapplication.ui.payment.PaymentRecoveryViewModel_HiltModules;
import com.thinking.orderapplication.ui.payment.PaymentRecoveryViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.payment.PaymentRecoveryViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.payment.PaymentViewModel;
import com.thinking.orderapplication.ui.payment.PaymentViewModel_HiltModules;
import com.thinking.orderapplication.ui.payment.PaymentViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.payment.PaymentViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.product.details.ProductDetailsViewModel;
import com.thinking.orderapplication.ui.product.details.ProductDetailsViewModel_HiltModules;
import com.thinking.orderapplication.ui.product.details.ProductDetailsViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.product.details.ProductDetailsViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.product.list.ProductListViewModel;
import com.thinking.orderapplication.ui.product.list.ProductListViewModel_HiltModules;
import com.thinking.orderapplication.ui.product.list.ProductListViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.product.list.ProductListViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.profile.ProfileViewModel;
import com.thinking.orderapplication.ui.profile.ProfileViewModel_HiltModules;
import com.thinking.orderapplication.ui.profile.ProfileViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.profile.ProfileViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.review.ReviewsViewModel;
import com.thinking.orderapplication.ui.review.ReviewsViewModel_HiltModules;
import com.thinking.orderapplication.ui.review.ReviewsViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.review.ReviewsViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogViewModel;
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogViewModel_HiltModules;
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.store.list.StoreListViewModel;
import com.thinking.orderapplication.ui.store.list.StoreListViewModel_HiltModules;
import com.thinking.orderapplication.ui.store.list.StoreListViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.store.list.StoreListViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.wishlist.ProductWishlistViewModel;
import com.thinking.orderapplication.ui.wishlist.ProductWishlistViewModel_HiltModules;
import com.thinking.orderapplication.ui.wishlist.ProductWishlistViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.wishlist.ProductWishlistViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.thinking.orderapplication.ui.wishlist.WishlistViewModel;
import com.thinking.orderapplication.ui.wishlist.WishlistViewModel_HiltModules;
import com.thinking.orderapplication.ui.wishlist.WishlistViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.thinking.orderapplication.ui.wishlist.WishlistViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import dagger.hilt.android.ActivityRetainedLifecycle;
import dagger.hilt.android.ViewModelLifecycle;
import dagger.hilt.android.internal.builders.ActivityComponentBuilder;
import dagger.hilt.android.internal.builders.ActivityRetainedComponentBuilder;
import dagger.hilt.android.internal.builders.FragmentComponentBuilder;
import dagger.hilt.android.internal.builders.ServiceComponentBuilder;
import dagger.hilt.android.internal.builders.ViewComponentBuilder;
import dagger.hilt.android.internal.builders.ViewModelComponentBuilder;
import dagger.hilt.android.internal.builders.ViewWithFragmentComponentBuilder;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories_InternalFactoryFactory_Factory;
import dagger.hilt.android.internal.managers.ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory;
import dagger.hilt.android.internal.managers.SavedStateHandleHolder;
import dagger.hilt.android.internal.modules.ApplicationContextModule;
import dagger.hilt.android.internal.modules.ApplicationContextModule_ProvideContextFactory;
import dagger.internal.DaggerGenerated;
import dagger.internal.DoubleCheck;
import dagger.internal.LazyClassKeyMap;
import dagger.internal.MapBuilder;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;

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
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class DaggerMarketOrderApplication_HiltComponents_SingletonC {
  private DaggerMarketOrderApplication_HiltComponents_SingletonC() {
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private ApplicationContextModule applicationContextModule;

    private Builder() {
    }

    public Builder applicationContextModule(ApplicationContextModule applicationContextModule) {
      this.applicationContextModule = Preconditions.checkNotNull(applicationContextModule);
      return this;
    }

    public MarketOrderApplication_HiltComponents.SingletonC build() {
      Preconditions.checkBuilderRequirement(applicationContextModule, ApplicationContextModule.class);
      return new SingletonCImpl(applicationContextModule);
    }
  }

  private static final class ActivityRetainedCBuilder implements MarketOrderApplication_HiltComponents.ActivityRetainedC.Builder {
    private final SingletonCImpl singletonCImpl;

    private SavedStateHandleHolder savedStateHandleHolder;

    private ActivityRetainedCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ActivityRetainedCBuilder savedStateHandleHolder(
        SavedStateHandleHolder savedStateHandleHolder) {
      this.savedStateHandleHolder = Preconditions.checkNotNull(savedStateHandleHolder);
      return this;
    }

    @Override
    public MarketOrderApplication_HiltComponents.ActivityRetainedC build() {
      Preconditions.checkBuilderRequirement(savedStateHandleHolder, SavedStateHandleHolder.class);
      return new ActivityRetainedCImpl(singletonCImpl, savedStateHandleHolder);
    }
  }

  private static final class ActivityCBuilder implements MarketOrderApplication_HiltComponents.ActivityC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private Activity activity;

    private ActivityCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ActivityCBuilder activity(Activity activity) {
      this.activity = Preconditions.checkNotNull(activity);
      return this;
    }

    @Override
    public MarketOrderApplication_HiltComponents.ActivityC build() {
      Preconditions.checkBuilderRequirement(activity, Activity.class);
      return new ActivityCImpl(singletonCImpl, activityRetainedCImpl, activity);
    }
  }

  private static final class FragmentCBuilder implements MarketOrderApplication_HiltComponents.FragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private Fragment fragment;

    private FragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public FragmentCBuilder fragment(Fragment fragment) {
      this.fragment = Preconditions.checkNotNull(fragment);
      return this;
    }

    @Override
    public MarketOrderApplication_HiltComponents.FragmentC build() {
      Preconditions.checkBuilderRequirement(fragment, Fragment.class);
      return new FragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragment);
    }
  }

  private static final class ViewWithFragmentCBuilder implements MarketOrderApplication_HiltComponents.ViewWithFragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private View view;

    private ViewWithFragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;
    }

    @Override
    public ViewWithFragmentCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public MarketOrderApplication_HiltComponents.ViewWithFragmentC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewWithFragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl, view);
    }
  }

  private static final class ViewCBuilder implements MarketOrderApplication_HiltComponents.ViewC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private View view;

    private ViewCBuilder(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public ViewCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public MarketOrderApplication_HiltComponents.ViewC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, view);
    }
  }

  private static final class ViewModelCBuilder implements MarketOrderApplication_HiltComponents.ViewModelC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private SavedStateHandle savedStateHandle;

    private ViewModelLifecycle viewModelLifecycle;

    private ViewModelCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ViewModelCBuilder savedStateHandle(SavedStateHandle handle) {
      this.savedStateHandle = Preconditions.checkNotNull(handle);
      return this;
    }

    @Override
    public ViewModelCBuilder viewModelLifecycle(ViewModelLifecycle viewModelLifecycle) {
      this.viewModelLifecycle = Preconditions.checkNotNull(viewModelLifecycle);
      return this;
    }

    @Override
    public MarketOrderApplication_HiltComponents.ViewModelC build() {
      Preconditions.checkBuilderRequirement(savedStateHandle, SavedStateHandle.class);
      Preconditions.checkBuilderRequirement(viewModelLifecycle, ViewModelLifecycle.class);
      return new ViewModelCImpl(singletonCImpl, activityRetainedCImpl, savedStateHandle, viewModelLifecycle);
    }
  }

  private static final class ServiceCBuilder implements MarketOrderApplication_HiltComponents.ServiceC.Builder {
    private final SingletonCImpl singletonCImpl;

    private Service service;

    private ServiceCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ServiceCBuilder service(Service service) {
      this.service = Preconditions.checkNotNull(service);
      return this;
    }

    @Override
    public MarketOrderApplication_HiltComponents.ServiceC build() {
      Preconditions.checkBuilderRequirement(service, Service.class);
      return new ServiceCImpl(singletonCImpl, service);
    }
  }

  private static final class ViewWithFragmentCImpl extends MarketOrderApplication_HiltComponents.ViewWithFragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private final ViewWithFragmentCImpl viewWithFragmentCImpl = this;

    ViewWithFragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;


    }
  }

  private static final class FragmentCImpl extends MarketOrderApplication_HiltComponents.FragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl = this;

    FragmentCImpl(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, Fragment fragmentParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return activityCImpl.getHiltInternalFactoryFactory();
    }

    @Override
    public ViewWithFragmentComponentBuilder viewWithFragmentComponentBuilder() {
      return new ViewWithFragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl);
    }
  }

  private static final class ViewCImpl extends MarketOrderApplication_HiltComponents.ViewC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final ViewCImpl viewCImpl = this;

    ViewCImpl(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }
  }

  private static final class ActivityCImpl extends MarketOrderApplication_HiltComponents.ActivityC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl = this;

    ActivityCImpl(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        Activity activityParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;


    }

    Map keySetMapOfClassOfAndBooleanBuilder() {
      MapBuilder mapBuilder = MapBuilder.<String, Boolean>newMapBuilder(19);
      mapBuilder.put(AddressEditorViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, AddressEditorViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(AddressListViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, AddressListViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(CartViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, CartViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(CheckoutViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, CheckoutViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(LoginViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, LoginViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(OrderDetailsViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, OrderDetailsViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(OrderHistoryViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, OrderHistoryViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(PaymentRecoveryViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, PaymentRecoveryViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(PaymentViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, PaymentViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(ProductDetailsViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, ProductDetailsViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(ProductListViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, ProductListViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(ProductWishlistViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, ProductWishlistViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(ProfileViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, ProfileViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(RegisterViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, RegisterViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(ReviewsViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, ReviewsViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(SessionViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, SessionViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(StoreCatalogViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, StoreCatalogViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(StoreListViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, StoreListViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(WishlistViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, WishlistViewModel_HiltModules.KeyModule.provide());
      return mapBuilder.build();
    }

    @Override
    public void injectMarketMainActivity(MarketMainActivity arg0) {
    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return DefaultViewModelFactories_InternalFactoryFactory_Factory.newInstance(getViewModelKeys(), new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl));
    }

    @Override
    public Map<Class<?>, Boolean> getViewModelKeys() {
      return LazyClassKeyMap.<Boolean>of(keySetMapOfClassOfAndBooleanBuilder());
    }

    @Override
    public ViewModelComponentBuilder getViewModelComponentBuilder() {
      return new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public FragmentComponentBuilder fragmentComponentBuilder() {
      return new FragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }

    @Override
    public ViewComponentBuilder viewComponentBuilder() {
      return new ViewCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }
  }

  private static final class ViewModelCImpl extends MarketOrderApplication_HiltComponents.ViewModelC {
    private final SavedStateHandle savedStateHandle;

    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ViewModelCImpl viewModelCImpl = this;

    Provider<AddressEditorViewModel> addressEditorViewModelProvider;

    Provider<AddressListViewModel> addressListViewModelProvider;

    Provider<CartViewModel> cartViewModelProvider;

    Provider<CheckoutViewModel> checkoutViewModelProvider;

    Provider<LoginViewModel> loginViewModelProvider;

    Provider<OrderDetailsViewModel> orderDetailsViewModelProvider;

    Provider<OrderHistoryViewModel> orderHistoryViewModelProvider;

    Provider<PaymentRecoveryViewModel> paymentRecoveryViewModelProvider;

    Provider<PaymentViewModel> paymentViewModelProvider;

    Provider<ProductDetailsViewModel> productDetailsViewModelProvider;

    Provider<ProductListViewModel> productListViewModelProvider;

    Provider<ProductWishlistViewModel> productWishlistViewModelProvider;

    Provider<ProfileViewModel> profileViewModelProvider;

    Provider<RegisterViewModel> registerViewModelProvider;

    Provider<ReviewsViewModel> reviewsViewModelProvider;

    Provider<SessionViewModel> sessionViewModelProvider;

    Provider<StoreCatalogViewModel> storeCatalogViewModelProvider;

    Provider<StoreListViewModel> storeListViewModelProvider;

    Provider<WishlistViewModel> wishlistViewModelProvider;

    ViewModelCImpl(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        SavedStateHandle savedStateHandleParam, ViewModelLifecycle viewModelLifecycleParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.savedStateHandle = savedStateHandleParam;
      initialize(savedStateHandleParam, viewModelLifecycleParam);

    }

    Map hiltViewModelMapMapOfClassOfAndProviderOfViewModelBuilder() {
      MapBuilder mapBuilder = MapBuilder.<String, javax.inject.Provider<ViewModel>>newMapBuilder(19);
      mapBuilder.put(AddressEditorViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (addressEditorViewModelProvider)));
      mapBuilder.put(AddressListViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (addressListViewModelProvider)));
      mapBuilder.put(CartViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (cartViewModelProvider)));
      mapBuilder.put(CheckoutViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (checkoutViewModelProvider)));
      mapBuilder.put(LoginViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (loginViewModelProvider)));
      mapBuilder.put(OrderDetailsViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (orderDetailsViewModelProvider)));
      mapBuilder.put(OrderHistoryViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (orderHistoryViewModelProvider)));
      mapBuilder.put(PaymentRecoveryViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (paymentRecoveryViewModelProvider)));
      mapBuilder.put(PaymentViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (paymentViewModelProvider)));
      mapBuilder.put(ProductDetailsViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (productDetailsViewModelProvider)));
      mapBuilder.put(ProductListViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (productListViewModelProvider)));
      mapBuilder.put(ProductWishlistViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (productWishlistViewModelProvider)));
      mapBuilder.put(ProfileViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (profileViewModelProvider)));
      mapBuilder.put(RegisterViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (registerViewModelProvider)));
      mapBuilder.put(ReviewsViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (reviewsViewModelProvider)));
      mapBuilder.put(SessionViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (sessionViewModelProvider)));
      mapBuilder.put(StoreCatalogViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (storeCatalogViewModelProvider)));
      mapBuilder.put(StoreListViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (storeListViewModelProvider)));
      mapBuilder.put(WishlistViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (wishlistViewModelProvider)));
      return mapBuilder.build();
    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandle savedStateHandleParam,
        final ViewModelLifecycle viewModelLifecycleParam) {
      this.addressEditorViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 0);
      this.addressListViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 1);
      this.cartViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 2);
      this.checkoutViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 3);
      this.loginViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 4);
      this.orderDetailsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 5);
      this.orderHistoryViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 6);
      this.paymentRecoveryViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 7);
      this.paymentViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 8);
      this.productDetailsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 9);
      this.productListViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 10);
      this.productWishlistViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 11);
      this.profileViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 12);
      this.registerViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 13);
      this.reviewsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 14);
      this.sessionViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 15);
      this.storeCatalogViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 16);
      this.storeListViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 17);
      this.wishlistViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 18);
    }

    @Override
    public Map<Class<?>, javax.inject.Provider<ViewModel>> getHiltViewModelMap() {
      return LazyClassKeyMap.<javax.inject.Provider<ViewModel>>of(hiltViewModelMapMapOfClassOfAndProviderOfViewModelBuilder());
    }

    @Override
    public Map<Class<?>, Object> getHiltViewModelAssistedMap() {
      return Collections.<Class<?>, Object>emptyMap();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final ViewModelCImpl viewModelCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          ViewModelCImpl viewModelCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.viewModelCImpl = viewModelCImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // com.thinking.orderapplication.ui.address.AddressEditorViewModel
          return (T) new AddressEditorViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.bindAddressRepositoryProvider.get());

          case 1: // com.thinking.orderapplication.ui.address.AddressListViewModel
          return (T) new AddressListViewModel(singletonCImpl.bindAddressRepositoryProvider.get());

          case 2: // com.thinking.orderapplication.ui.cart.CartViewModel
          return (T) new CartViewModel(singletonCImpl.bindCartRepositoryProvider.get());

          case 3: // com.thinking.orderapplication.ui.checkout.CheckoutViewModel
          return (T) new CheckoutViewModel(singletonCImpl.bindCartRepositoryProvider.get(), singletonCImpl.bindOrderRepositoryProvider.get(), singletonCImpl.bindAddressRepositoryProvider.get());

          case 4: // com.thinking.orderapplication.ui.auth.login.LoginViewModel
          return (T) new LoginViewModel(singletonCImpl.bindAuthRepositoryProvider.get());

          case 5: // com.thinking.orderapplication.ui.order.details.OrderDetailsViewModel
          return (T) new OrderDetailsViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.bindOrderRepositoryProvider.get());

          case 6: // com.thinking.orderapplication.ui.order.history.OrderHistoryViewModel
          return (T) new OrderHistoryViewModel(singletonCImpl.bindOrderRepositoryProvider.get());

          case 7: // com.thinking.orderapplication.ui.payment.PaymentRecoveryViewModel
          return (T) new PaymentRecoveryViewModel(singletonCImpl.paymentSessionStoreProvider.get());

          case 8: // com.thinking.orderapplication.ui.payment.PaymentViewModel
          return (T) new PaymentViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.bindPaymentRepositoryProvider.get(), singletonCImpl.bindOrderRepositoryProvider.get(), singletonCImpl.paymentSessionStoreProvider.get());

          case 9: // com.thinking.orderapplication.ui.product.details.ProductDetailsViewModel
          return (T) new ProductDetailsViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.bindProductRepositoryProvider.get(), singletonCImpl.bindCartRepositoryProvider.get());

          case 10: // com.thinking.orderapplication.ui.product.list.ProductListViewModel
          return (T) new ProductListViewModel(singletonCImpl.bindProductRepositoryProvider.get());

          case 11: // com.thinking.orderapplication.ui.wishlist.ProductWishlistViewModel
          return (T) new ProductWishlistViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.bindWishlistRepositoryProvider.get());

          case 12: // com.thinking.orderapplication.ui.profile.ProfileViewModel
          return (T) new ProfileViewModel(singletonCImpl.bindProfileRepositoryProvider.get());

          case 13: // com.thinking.orderapplication.ui.auth.register.RegisterViewModel
          return (T) new RegisterViewModel(singletonCImpl.bindAuthRepositoryProvider.get());

          case 14: // com.thinking.orderapplication.ui.review.ReviewsViewModel
          return (T) new ReviewsViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.bindReviewRepositoryProvider.get(), singletonCImpl.bindAuthRepositoryProvider.get());

          case 15: // com.thinking.orderapplication.ui.navigation.SessionViewModel
          return (T) new SessionViewModel(singletonCImpl.tokenManagerProvider.get(), singletonCImpl.bindAuthRepositoryProvider.get());

          case 16: // com.thinking.orderapplication.ui.store.catalog.StoreCatalogViewModel
          return (T) new StoreCatalogViewModel(viewModelCImpl.savedStateHandle, singletonCImpl.bindStoreRepositoryProvider.get(), singletonCImpl.bindProductRepositoryProvider.get());

          case 17: // com.thinking.orderapplication.ui.store.list.StoreListViewModel
          return (T) new StoreListViewModel(singletonCImpl.bindStoreRepositoryProvider.get());

          case 18: // com.thinking.orderapplication.ui.wishlist.WishlistViewModel
          return (T) new WishlistViewModel(singletonCImpl.bindWishlistRepositoryProvider.get(), singletonCImpl.bindCartRepositoryProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ActivityRetainedCImpl extends MarketOrderApplication_HiltComponents.ActivityRetainedC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl = this;

    Provider<ActivityRetainedLifecycle> provideActivityRetainedLifecycleProvider;

    ActivityRetainedCImpl(SingletonCImpl singletonCImpl,
        SavedStateHandleHolder savedStateHandleHolderParam) {
      this.singletonCImpl = singletonCImpl;

      initialize(savedStateHandleHolderParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandleHolder savedStateHandleHolderParam) {
      this.provideActivityRetainedLifecycleProvider = DoubleCheck.provider(new SwitchingProvider<ActivityRetainedLifecycle>(singletonCImpl, activityRetainedCImpl, 0));
    }

    @Override
    public ActivityComponentBuilder activityComponentBuilder() {
      return new ActivityCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public ActivityRetainedLifecycle getActivityRetainedLifecycle() {
      return provideActivityRetainedLifecycleProvider.get();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // dagger.hilt.android.ActivityRetainedLifecycle
          return (T) ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory.provideActivityRetainedLifecycle();

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ServiceCImpl extends MarketOrderApplication_HiltComponents.ServiceC {
    private final SingletonCImpl singletonCImpl;

    private final ServiceCImpl serviceCImpl = this;

    ServiceCImpl(SingletonCImpl singletonCImpl, Service serviceParam) {
      this.singletonCImpl = singletonCImpl;


    }
  }

  private static final class SingletonCImpl extends MarketOrderApplication_HiltComponents.SingletonC {
    private final ApplicationContextModule applicationContextModule;

    private final SingletonCImpl singletonCImpl = this;

    Provider<TokenManager> tokenManagerProvider;

    Provider<OkHttpClient> provideOkHttpClientProvider;

    Provider<Gson> provideGsonProvider;

    Provider<Retrofit> provideRetrofitProvider;

    Provider<AddressApi> provideAddressApiProvider;

    Provider<AddressRepositoryImpl> addressRepositoryImplProvider;

    Provider<AddressRepository> bindAddressRepositoryProvider;

    Provider<CartApi> provideCartApiProvider;

    Provider<CartRepositoryImpl> cartRepositoryImplProvider;

    Provider<CartRepository> bindCartRepositoryProvider;

    Provider<OrderApi> provideOrderApiProvider;

    Provider<OrderRepositoryImpl> orderRepositoryImplProvider;

    Provider<OrderRepository> bindOrderRepositoryProvider;

    Provider<AuthApi> provideAuthApiProvider;

    Provider<AuthRepositoryImpl> authRepositoryImplProvider;

    Provider<AuthRepository> bindAuthRepositoryProvider;

    Provider<PaymentSessionStore> paymentSessionStoreProvider;

    Provider<PaymentApi> providePaymentApiProvider;

    Provider<PaymentRepositoryImpl> paymentRepositoryImplProvider;

    Provider<PaymentRepository> bindPaymentRepositoryProvider;

    Provider<ProductApi> provideProductApiProvider;

    Provider<AppConfiguration> provideAppConfigurationProvider;

    Provider<ProductRepositoryImpl> productRepositoryImplProvider;

    Provider<ProductRepository> bindProductRepositoryProvider;

    Provider<WishlistApi> provideWishlistApiProvider;

    Provider<WishlistRepositoryImpl> wishlistRepositoryImplProvider;

    Provider<WishlistRepository> bindWishlistRepositoryProvider;

    Provider<ProfileApi> provideProfileApiProvider;

    Provider<ProfileRepositoryImpl> profileRepositoryImplProvider;

    Provider<ProfileRepository> bindProfileRepositoryProvider;

    Provider<ReviewApi> provideReviewApiProvider;

    Provider<ReviewRepositoryImpl> reviewRepositoryImplProvider;

    Provider<ReviewRepository> bindReviewRepositoryProvider;

    Provider<StoreApi> provideStoreApiProvider;

    Provider<StoreRepositoryImpl> storeRepositoryImplProvider;

    Provider<StoreRepository> bindStoreRepositoryProvider;

    SingletonCImpl(ApplicationContextModule applicationContextModuleParam) {
      this.applicationContextModule = applicationContextModuleParam;
      initialize(applicationContextModuleParam);
      initialize2(applicationContextModuleParam);

    }

    AuthInterceptor authInterceptor() {
      return new AuthInterceptor(tokenManagerProvider.get());
    }

    @SuppressWarnings("unchecked")
    private void initialize(final ApplicationContextModule applicationContextModuleParam) {
      this.tokenManagerProvider = DoubleCheck.provider(new SwitchingProvider<TokenManager>(singletonCImpl, 4));
      this.provideOkHttpClientProvider = DoubleCheck.provider(new SwitchingProvider<OkHttpClient>(singletonCImpl, 3));
      this.provideGsonProvider = DoubleCheck.provider(new SwitchingProvider<Gson>(singletonCImpl, 5));
      this.provideRetrofitProvider = DoubleCheck.provider(new SwitchingProvider<Retrofit>(singletonCImpl, 2));
      this.provideAddressApiProvider = DoubleCheck.provider(new SwitchingProvider<AddressApi>(singletonCImpl, 1));
      this.addressRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 0);
      this.bindAddressRepositoryProvider = DoubleCheck.provider((Provider) (addressRepositoryImplProvider));
      this.provideCartApiProvider = DoubleCheck.provider(new SwitchingProvider<CartApi>(singletonCImpl, 7));
      this.cartRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 6);
      this.bindCartRepositoryProvider = DoubleCheck.provider((Provider) (cartRepositoryImplProvider));
      this.provideOrderApiProvider = DoubleCheck.provider(new SwitchingProvider<OrderApi>(singletonCImpl, 9));
      this.orderRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 8);
      this.bindOrderRepositoryProvider = DoubleCheck.provider((Provider) (orderRepositoryImplProvider));
      this.provideAuthApiProvider = DoubleCheck.provider(new SwitchingProvider<AuthApi>(singletonCImpl, 11));
      this.authRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 10);
      this.bindAuthRepositoryProvider = DoubleCheck.provider((Provider) (authRepositoryImplProvider));
      this.paymentSessionStoreProvider = DoubleCheck.provider(new SwitchingProvider<PaymentSessionStore>(singletonCImpl, 12));
      this.providePaymentApiProvider = DoubleCheck.provider(new SwitchingProvider<PaymentApi>(singletonCImpl, 14));
      this.paymentRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 13);
      this.bindPaymentRepositoryProvider = DoubleCheck.provider((Provider) (paymentRepositoryImplProvider));
      this.provideProductApiProvider = DoubleCheck.provider(new SwitchingProvider<ProductApi>(singletonCImpl, 16));
      this.provideAppConfigurationProvider = DoubleCheck.provider(new SwitchingProvider<AppConfiguration>(singletonCImpl, 17));
      this.productRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 15);
      this.bindProductRepositoryProvider = DoubleCheck.provider((Provider) (productRepositoryImplProvider));
      this.provideWishlistApiProvider = DoubleCheck.provider(new SwitchingProvider<WishlistApi>(singletonCImpl, 19));
    }

    @SuppressWarnings("unchecked")
    private void initialize2(final ApplicationContextModule applicationContextModuleParam) {
      this.wishlistRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 18);
      this.bindWishlistRepositoryProvider = DoubleCheck.provider((Provider) (wishlistRepositoryImplProvider));
      this.provideProfileApiProvider = DoubleCheck.provider(new SwitchingProvider<ProfileApi>(singletonCImpl, 21));
      this.profileRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 20);
      this.bindProfileRepositoryProvider = DoubleCheck.provider((Provider) (profileRepositoryImplProvider));
      this.provideReviewApiProvider = DoubleCheck.provider(new SwitchingProvider<ReviewApi>(singletonCImpl, 23));
      this.reviewRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 22);
      this.bindReviewRepositoryProvider = DoubleCheck.provider((Provider) (reviewRepositoryImplProvider));
      this.provideStoreApiProvider = DoubleCheck.provider(new SwitchingProvider<StoreApi>(singletonCImpl, 25));
      this.storeRepositoryImplProvider = new SwitchingProvider<>(singletonCImpl, 24);
      this.bindStoreRepositoryProvider = DoubleCheck.provider((Provider) (storeRepositoryImplProvider));
    }

    @Override
    public void injectMarketOrderApplication(MarketOrderApplication arg0) {
    }

    @Override
    public Set<Boolean> getDisableFragmentGetContextFix() {
      return Collections.<Boolean>emptySet();
    }

    @Override
    public ActivityRetainedComponentBuilder retainedComponentBuilder() {
      return new ActivityRetainedCBuilder(singletonCImpl);
    }

    @Override
    public ServiceComponentBuilder serviceComponentBuilder() {
      return new ServiceCBuilder(singletonCImpl);
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // com.thinking.orderapplication.data.repository.AddressRepositoryImpl
          return (T) new AddressRepositoryImpl(singletonCImpl.provideAddressApiProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 1: // com.thinking.orderapplication.data.remote.api.AddressApi
          return (T) NetworkModule_ProvideAddressApiFactory.provideAddressApi(singletonCImpl.provideRetrofitProvider.get());

          case 2: // retrofit2.Retrofit
          return (T) NetworkModule_ProvideRetrofitFactory.provideRetrofit(singletonCImpl.provideOkHttpClientProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 3: // okhttp3.OkHttpClient
          return (T) NetworkModule_ProvideOkHttpClientFactory.provideOkHttpClient(singletonCImpl.authInterceptor());

          case 4: // com.thinking.orderapplication.data.local.TokenManager
          return (T) new TokenManager(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 5: // com.google.gson.Gson
          return (T) NetworkModule_ProvideGsonFactory.provideGson();

          case 6: // com.thinking.orderapplication.data.repository.CartRepositoryImpl
          return (T) new CartRepositoryImpl(singletonCImpl.provideCartApiProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 7: // com.thinking.orderapplication.data.remote.api.CartApi
          return (T) NetworkModule_ProvideCartApiFactory.provideCartApi(singletonCImpl.provideRetrofitProvider.get());

          case 8: // com.thinking.orderapplication.data.repository.OrderRepositoryImpl
          return (T) new OrderRepositoryImpl(singletonCImpl.provideOrderApiProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 9: // com.thinking.orderapplication.data.remote.api.OrderApi
          return (T) NetworkModule_ProvideOrderApiFactory.provideOrderApi(singletonCImpl.provideRetrofitProvider.get());

          case 10: // com.thinking.orderapplication.data.repository.AuthRepositoryImpl
          return (T) new AuthRepositoryImpl(singletonCImpl.provideAuthApiProvider.get(), singletonCImpl.tokenManagerProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 11: // com.thinking.orderapplication.data.remote.api.AuthApi
          return (T) NetworkModule_ProvideAuthApiFactory.provideAuthApi(singletonCImpl.provideRetrofitProvider.get());

          case 12: // com.thinking.orderapplication.data.local.PaymentSessionStore
          return (T) new PaymentSessionStore(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 13: // com.thinking.orderapplication.data.repository.PaymentRepositoryImpl
          return (T) new PaymentRepositoryImpl(singletonCImpl.providePaymentApiProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 14: // com.thinking.orderapplication.data.remote.api.PaymentApi
          return (T) NetworkModule_ProvidePaymentApiFactory.providePaymentApi(singletonCImpl.provideRetrofitProvider.get());

          case 15: // com.thinking.orderapplication.data.repository.ProductRepositoryImpl
          return (T) new ProductRepositoryImpl(singletonCImpl.provideProductApiProvider.get(), singletonCImpl.provideGsonProvider.get(), singletonCImpl.provideAppConfigurationProvider.get());

          case 16: // com.thinking.orderapplication.data.remote.api.ProductApi
          return (T) NetworkModule_ProvideProductApiFactory.provideProductApi(singletonCImpl.provideRetrofitProvider.get());

          case 17: // com.thinking.orderapplication.config.AppConfiguration
          return (T) AppConfigurationModule_ProvideAppConfigurationFactory.provideAppConfiguration();

          case 18: // com.thinking.orderapplication.data.repository.WishlistRepositoryImpl
          return (T) new WishlistRepositoryImpl(singletonCImpl.provideWishlistApiProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 19: // com.thinking.orderapplication.data.remote.api.WishlistApi
          return (T) NetworkModule_ProvideWishlistApiFactory.provideWishlistApi(singletonCImpl.provideRetrofitProvider.get());

          case 20: // com.thinking.orderapplication.data.repository.ProfileRepositoryImpl
          return (T) new ProfileRepositoryImpl(singletonCImpl.provideProfileApiProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 21: // com.thinking.orderapplication.data.remote.api.ProfileApi
          return (T) NetworkModule_ProvideProfileApiFactory.provideProfileApi(singletonCImpl.provideRetrofitProvider.get());

          case 22: // com.thinking.orderapplication.data.repository.ReviewRepositoryImpl
          return (T) new ReviewRepositoryImpl(singletonCImpl.provideReviewApiProvider.get(), singletonCImpl.provideGsonProvider.get());

          case 23: // com.thinking.orderapplication.data.remote.api.ReviewApi
          return (T) NetworkModule_ProvideReviewApiFactory.provideReviewApi(singletonCImpl.provideRetrofitProvider.get());

          case 24: // com.thinking.orderapplication.data.repository.StoreRepositoryImpl
          return (T) new StoreRepositoryImpl(singletonCImpl.provideStoreApiProvider.get(), singletonCImpl.provideGsonProvider.get(), singletonCImpl.provideAppConfigurationProvider.get());

          case 25: // com.thinking.orderapplication.data.remote.api.StoreApi
          return (T) NetworkModule_ProvideStoreApiFactory.provideStoreApi(singletonCImpl.provideRetrofitProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }
}
