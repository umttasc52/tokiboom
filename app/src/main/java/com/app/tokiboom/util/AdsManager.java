package com.app.tokiboom.util;

import android.app.Activity;
import android.util.Log;

import androidx.annotation.NonNull;

import com.app.tokiboom.R;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.lang.ref.WeakReference;

/** AdMob loading and presentation without static Activity-retaining callbacks. */
public class AdsManager {
    private enum PendingAction { BANNER, INTERSTITIAL, REWARDED }

    private static final Object INIT_LOCK = new Object();
    private static boolean mobileAdsInitialized;
    private static boolean mobileAdsInitializing;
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

    private final Activity activity;
    private AdView bannerAd;
    private InterstitialAd interstitialAd;
    private RewardedAd rewardedAd;

    public AdsManager(Activity activity) {
        this.activity = activity;
    }

    private boolean isActivityReady() {
        return !activity.isFinishing() && !activity.isDestroyed();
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
            // Use the process Application context; this callback does not capture an Activity.
            MobileAds.initialize(activity.getApplicationContext(), status -> {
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
            });
        }
    }

    private void perform(PendingAction action) {
        if (!isActivityReady()) return;
        switch (action) {
            case BANNER:
                AdView view = activity.findViewById(R.id.adView);
                if (view != null) {
                    bannerAd = view;
                    view.loadAd(new AdRequest.Builder().build());
                }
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
        if (!isActivityReady()) return;
        InterstitialAd.load(
                activity,
                activity.getString(R.string.admob_interstitial_id),
                new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd ad) {
                        if (isActivityReady()) interstitialAd = ad;
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        interstitialAd = null;
                        Log.w("AdMob", "Interstitial failed to load: " + error.getMessage());
                    }
                });
    }

    /** Show an interstitial if ready; continue immediately when unavailable. */
    public void showInterstitial() {
        showInterstitial(null);
    }

    public void showInterstitial(Runnable afterAd) {
        if (!isActivityReady()) return;
        if (interstitialAd == null) {
            setInterAds();
            if (afterAd != null) afterAd.run();
            return;
        }

        InterstitialAd ad = interstitialAd;
        interstitialAd = null;
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                setInterAds();
                if (afterAd != null && isActivityReady()) afterAd.run();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError error) {
                Log.w("AdMob", "Interstitial failed to show: " + error.getMessage());
                setInterAds();
                if (afterAd != null && isActivityReady()) afterAd.run();
            }
        });
        ad.show(activity);
    }

    /** Preload a rewarded video. */
    public void setRewardedAd() {
        runAfterInitialization(PendingAction.REWARDED);
    }

    private void loadRewarded() {
        if (!isActivityReady()) return;
        RewardedAd.load(
                activity,
                activity.getString(R.string.admob_reward_id),
                new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull RewardedAd ad) {
                        if (isActivityReady()) rewardedAd = ad;
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        rewardedAd = null;
                        Log.w("AdMob", "Rewarded ad failed to load: " + error.getMessage());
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
        if (rewardedAd == null) {
            runAfterInitialization(PendingAction.REWARDED);
            // If SDK initialization has completed, load immediately and show on success.
            if (mobileAdsInitialized) {
                loadAndShowRewarded(customData, onRewardEarned, onRewardUnavailable);
            } else {
                // The user can retry after initialization; do not retain UI callbacks globally.
                onRewardUnavailable.run();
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
        RewardedAd.load(
                activity,
                activity.getString(R.string.admob_reward_id),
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
                        Log.w("AdMob", "Rewarded retry load failed: " + error.getMessage());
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
        ad.show(activity, rewardItem -> {
            earned[0] = true;
            if (isActivityReady()) onRewardEarned.run();
        });
    }

    /** Release view-bound ad resources when the owning Activity is destroyed. */
    public void destroy() {
        if (bannerAd != null) {
            bannerAd.destroy();
            bannerAd = null;
        }
        interstitialAd = null;
        rewardedAd = null;
    }
}
