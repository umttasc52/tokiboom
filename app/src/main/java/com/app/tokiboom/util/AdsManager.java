package com.app.tokiboom.util;

import android.app.Activity;
import android.util.Log;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.app.tokiboom.R;
import com.app.tokiboom.BuildConfig;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.lang.ref.WeakReference;

/** AdMob loading and presentation without static Activity-retaining callbacks. */
public class AdsManager {
    private enum PendingAction { BANNER, INTERSTITIAL, REWARDED }

    private static final Object INIT_LOCK = new Object();
    private static final java.util.concurrent.ExecutorService INIT_EXECUTOR =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static volatile boolean mobileAdsInitialized;
    private static volatile boolean mobileAdsInitializing;
    // Weak keys prevent a pending SDK initialization from keeping a finished Activity alive.
    private static final WeakHashMap<AdsManager, EnumSet<PendingAction>> pendingActions =
            new WeakHashMap<>();

    private static final class PendingCall {
        final WeakReference<AdsManager> manager;
        final EnumSet<PendingAction> actions;
        PendingCall(AdsManager manager, EnumSet<PendingAction> actions) {
            this.manager = new WeakReference<>(manager);
            this.actions = EnumSet.copyOf(actions);
        }
    }

    private final WeakReference<Activity> activityRef;
    private InterstitialAd interstitialAd;
    private RewardedAd rewardedAd;
    private boolean interstitialLoading;
    private Runnable pendingInterstitialContinuation;
    private Runnable interstitialTimeout;
    private String pendingRewardCustomData;
    private Runnable pendingRewardEarned;
    private Runnable pendingRewardUnavailable;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final long INTERSTITIAL_LOAD_WAIT_MS = 12000L;
    private static final long INITIAL_BANNER_LOAD_DELAY_MS = 900L;

    public AdsManager(Activity activity) {
        this.activityRef = new WeakReference<>(activity);
        AdsRemoteConfig.refresh(activity);
    }

    private Activity getActivity() { return activityRef.get(); }

    private boolean isActivityReady() {
        Activity owner = getActivity();
        return owner != null && !owner.isFinishing() && !owner.isDestroyed();
    }

    private void runAfterInitialization(PendingAction action) {
        boolean runNow;
        boolean startInitialization = false;
        synchronized (INIT_LOCK) {
            runNow = mobileAdsInitialized;
            if (!runNow) {
                EnumSet<PendingAction> actions = pendingActions.get(this);
                if (actions == null) {
                    actions = EnumSet.noneOf(PendingAction.class);
                    pendingActions.put(this, actions);
                }
                actions.add(action);
                if (!mobileAdsInitializing) {
                    mobileAdsInitializing = true;
                    startInitialization = true;
                }
            }
        }
        if (runNow) {
            perform(action);
        } else if (startInitialization) {
            // SDK initialization can perform disk and provider work. Keep it off the UI thread.
            Activity owner = getActivity();
            if (owner == null) {
                synchronized (INIT_LOCK) {
                    pendingActions.remove(this);
                    mobileAdsInitializing = false;
                }
                return;
            }
            android.content.Context appContext = owner.getApplicationContext();
            INIT_EXECUTOR.execute(() -> {
                try {
                    // Use test ads on this developer device only; never affect release builds.
                    if (BuildConfig.DEBUG) {
                        List<String> testDeviceIds = Arrays.asList(
                                "E41131CFB10CA7FABB59E48019DE5502");
                        MobileAds.setRequestConfiguration(
                                new RequestConfiguration.Builder()
                                        .setTestDeviceIds(testDeviceIds)
                                        .build());
                    }
                    MobileAds.initialize(appContext, status ->
                            MAIN_HANDLER.post(AdsManager::dispatchPendingActions));
                } catch (RuntimeException exception) {
                    Log.e("AdMob", "Mobile Ads SDK initialization failed.", exception);
                    MAIN_HANDLER.post(() -> {
                        synchronized (INIT_LOCK) {
                            mobileAdsInitializing = false;
                        }
                    });
                }
            });
        }
    }

    private static void dispatchPendingActions() {
        List<PendingCall> calls = new ArrayList<>();
        synchronized (INIT_LOCK) {
            mobileAdsInitialized = true;
            mobileAdsInitializing = false;
            for (Map.Entry<AdsManager, EnumSet<PendingAction>> entry : pendingActions.entrySet()) {
                AdsManager manager = entry.getKey();
                if (manager != null) calls.add(new PendingCall(manager, entry.getValue()));
            }
            pendingActions.clear();
        }
        for (PendingCall call : calls) {
            AdsManager manager = call.manager.get();
            if (manager == null || !manager.isActivityReady()) continue;
            for (PendingAction pending : call.actions) manager.perform(pending);
        }
    }

    private void perform(PendingAction action) {
        if (!isActivityReady()) return;
        switch (action) {
            case BANNER:
                // Let the first screen frame render before the banner initializes WebView.
                mainHandler.postDelayed(() -> {
                    if (!isActivityReady()) return;
                    Activity bannerOwner = getActivity();
                    if (bannerOwner == null) return;
                    AdView view = bannerOwner.findViewById(R.id.adView);
                    if (view != null) {
                        if (!AdsRemoteConfig.bannerEnabled()) {
                            view.setVisibility(android.view.View.GONE);
                            return;
                        }
                        // The XML AdView already receives its unit ID during inflation.
                        // AdMob permits setAdUnitId() only once, so do not overwrite it here.
                        view.loadAd(new AdRequest.Builder().build());
                    }
                }, INITIAL_BANNER_LOAD_DELAY_MS);
                break;
            case INTERSTITIAL:
                loadInterstitial();
                break;
            case REWARDED:
                loadRewarded();
                break;
        }
    }

    /** Load the banner placed in the current screen layout. */
    public void showBannerAdmobAds() {
        runAfterInitialization(PendingAction.BANNER);
    }

    /** Preload an interstitial. */
    public void setInterAds() {
        runAfterInitialization(PendingAction.INTERSTITIAL);
    }

    private void loadInterstitial() {
        if (!isActivityReady() || interstitialLoading || interstitialAd != null) return;
        Activity configOwner = getActivity();
        if (configOwner == null || !AdsRemoteConfig.interstitialEnabled(configOwner)) return;
        interstitialLoading = true;
        Activity owner = getActivity();
        if (owner == null) return;
        InterstitialAd.load(
                owner,
                AdsRemoteConfig.interstitialId(owner),
                new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd ad) {
                        interstitialLoading = false;
                        if (!isActivityReady()) return;
                        Log.d("AdMob", "Interstitial ad loaded successfully.");
                        interstitialAd = ad;
                        if (pendingInterstitialContinuation != null) {
                            cancelInterstitialTimeout();
                            Runnable continuation = pendingInterstitialContinuation;
                            pendingInterstitialContinuation = null;
                            interstitialAd = null;
                            showLoadedInterstitial(ad, continuation);
                        }
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        interstitialLoading = false;
                        interstitialAd = null;
                        Log.w("AdMob", "Interstitial failed to load (code=" + error.getCode() + ", domain=" + error.getDomain() + "): " + error.getMessage());
                        continueAfterInterstitialFailure();
                    }
                });
    }

    /** Show an interstitial if ready; continue immediately when unavailable. */
    public void showInterstitial() {
        showInterstitial(null);
    }

    public void showInterstitial(Runnable afterAd) {
        if (!isActivityReady()) return;
        Activity configOwner = getActivity();
        if (configOwner == null || !AdsRemoteConfig.shouldShowInterstitial(configOwner)) {
            if (afterAd != null) afterAd.run();
            return;
        }
        if (interstitialAd != null) {
            InterstitialAd ad = interstitialAd;
            interstitialAd = null;
            showLoadedInterstitial(ad, afterAd);
            return;
        }
        if (afterAd == null) { setInterAds(); return; }
        pendingInterstitialContinuation = afterAd;
        cancelInterstitialTimeout();
        interstitialTimeout = () -> {
            if (pendingInterstitialContinuation != null) {
                Log.w("AdMob", "Interstitial was not ready before the transition timeout.");
                continueAfterInterstitialFailure();
            }
        };
        mainHandler.postDelayed(interstitialTimeout, INTERSTITIAL_LOAD_WAIT_MS);
        if (mobileAdsInitialized) loadInterstitial();
        else runAfterInitialization(PendingAction.INTERSTITIAL);
    }

    private void showLoadedInterstitial(@NonNull InterstitialAd ad, Runnable afterAd) {
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override public void onAdDismissedFullScreenContent() {
                setInterAds();
                if (afterAd != null && isActivityReady()) afterAd.run();
            }
            @Override public void onAdFailedToShowFullScreenContent(@NonNull AdError error) {
                Log.w("AdMob", "Interstitial failed to show: " + error);
                setInterAds();
                if (afterAd != null && isActivityReady()) afterAd.run();
            }
        });
        Activity owner = getActivity();
        if (owner != null && isActivityReady()) ad.show(owner);
    }

    private void cancelInterstitialTimeout() {
        if (interstitialTimeout != null) { mainHandler.removeCallbacks(interstitialTimeout); interstitialTimeout = null; }
    }

    private void continueAfterInterstitialFailure() {
        cancelInterstitialTimeout();
        Runnable continuation = pendingInterstitialContinuation;
        pendingInterstitialContinuation = null;
        if (continuation != null && isActivityReady()) continuation.run();
    }
    /** Preload a rewarded video. */
    public void setRewardedAd() {
        Activity owner = getActivity();
        if (owner == null || !AdsRemoteConfig.rewardedEnabled(owner)) return;
        runAfterInitialization(PendingAction.REWARDED);
    }

    private void loadRewarded() {
        if (!isActivityReady()) return;
        if (pendingRewardEarned != null && pendingRewardUnavailable != null) {
            String customData = pendingRewardCustomData;
            Runnable earned = pendingRewardEarned;
            Runnable unavailable = pendingRewardUnavailable;
            pendingRewardCustomData = null;
            pendingRewardEarned = null;
            pendingRewardUnavailable = null;
            loadAndShowRewarded(customData, earned, unavailable);
            return;
        }
        Activity owner = getActivity();
        if (owner == null) return;
        RewardedAd.load(
                owner,
                AdsRemoteConfig.rewardedId(owner),
                new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull RewardedAd ad) {
                        if (isActivityReady()) {
                            Log.d("AdMob", "Rewarded ad loaded successfully.");
                            rewardedAd = ad;
                        }
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        rewardedAd = null;
                        Log.w("AdMob", "Rewarded ad failed to load (code=" + error.getCode() + ", domain=" + error.getDomain() + "): " + error.getMessage());
                    }
                });
    }

    /** Backward-compatible rewarded overload without server-side custom data. */
    public void showRewardsAs(@NonNull Runnable onRewardEarned,
                              @NonNull Runnable onRewardUnavailable) {
        showRewardsAs(null, onRewardEarned, onRewardUnavailable);
    }

    /** Client callbacks affect UI only; the signed AdMob SSV callback credits the bonus. */
    public void showRewardsAs(String customData,
                              @NonNull Runnable onRewardEarned,
                              @NonNull Runnable onRewardUnavailable) {
        if (!isActivityReady()) return;
        Activity configOwner = getActivity();
        if (configOwner == null || !AdsRemoteConfig.rewardedEnabled(configOwner)) {
            onRewardUnavailable.run();
            return;
        }
        if (rewardedAd == null) {
            if (mobileAdsInitialized) {
                loadAndShowRewarded(customData, onRewardEarned, onRewardUnavailable);
            } else {
                pendingRewardCustomData = customData;
                pendingRewardEarned = onRewardEarned;
                pendingRewardUnavailable = onRewardUnavailable;
                runAfterInitialization(PendingAction.REWARDED);
            }
            return;
        }

        RewardedAd ad = rewardedAd;
        rewardedAd = null;
        showLoadedRewarded(ad, customData, onRewardEarned, onRewardUnavailable);
    }

    private void loadAndShowRewarded(String customData,
                                     @NonNull Runnable onRewardEarned,
                                     @NonNull Runnable onRewardUnavailable) {
        Activity owner = getActivity();
        if (owner == null) return;
        RewardedAd.load(
                owner,
                AdsRemoteConfig.rewardedId(owner),
                new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull RewardedAd ad) {
                        if (isActivityReady()) {
                            rewardedAd = ad;
                            showLoadedRewarded(ad, customData, onRewardEarned, onRewardUnavailable);
                        }
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        rewardedAd = null;
                        Log.w("AdMob", "Rewarded retry load failed: " + error);
                        if (isActivityReady()) onRewardUnavailable.run();
                    }
                });
    }

    private void showLoadedRewarded(RewardedAd ad, String customData,
                                    @NonNull Runnable onRewardEarned,
                                    @NonNull Runnable onRewardUnavailable) {
        if (!isActivityReady()) return;
        if (customData != null && !customData.isEmpty()) {
            ServerSideVerificationOptions options = new ServerSideVerificationOptions.Builder()
                    .setCustomData(customData).build();
            ad.setServerSideVerificationOptions(options);
        }
        final boolean[] earned = {false};
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                if (!earned[0] && isActivityReady()) onRewardUnavailable.run();
                setRewardedAd();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError error) {
                Log.w("AdMob", "Rewarded ad failed to show: " + error.getMessage());
                if (isActivityReady()) onRewardUnavailable.run();
                setRewardedAd();
            }
        });
        Activity owner = getActivity();
        if (owner == null) return;
        ad.show(owner, rewardItem -> {
            earned[0] = true;
            if (isActivityReady()) onRewardEarned.run();
        });
    }

    /** Release view-bound ad resources when the owning Activity is destroyed. */
    public void destroy() {
        Activity owner = getActivity();
        if (owner != null) {
            AdView banner = owner.findViewById(R.id.adView);
            if (banner != null) banner.destroy();
        }
        synchronized (INIT_LOCK) {
            pendingActions.remove(this);
        }
        cancelInterstitialTimeout();
        pendingInterstitialContinuation = null;
        pendingRewardCustomData = null;
        pendingRewardEarned = null;
        pendingRewardUnavailable = null;
        interstitialAd = null;
        rewardedAd = null;
    }
}
