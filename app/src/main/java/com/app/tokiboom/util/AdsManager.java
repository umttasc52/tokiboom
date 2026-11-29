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
import java.util.List;

/** AdMob-only ad loading and presentation. */
public class AdsManager {
    private static boolean mobileAdsInitialized;
    private static boolean mobileAdsInitializing;
    private static final List<Runnable> initializationCallbacks = new ArrayList<>();

    private final Activity activity;
    private InterstitialAd interstitialAd;
    private RewardedAd rewardedAd;

    public AdsManager(Activity activity) {
        this.activity = activity;
    }

    private boolean isActivityReady() {
        return !activity.isFinishing() && !activity.isDestroyed();
    }

    private void runAfterInitialization(Runnable action) {
        boolean runNow;
        boolean startInitialization = false;

        synchronized (AdsManager.class) {
            runNow = mobileAdsInitialized;
            if (!runNow) {
                initializationCallbacks.add(() -> {
                    if (isActivityReady()) action.run();
                });
                if (!mobileAdsInitializing) {
                    mobileAdsInitializing = true;
                    startInitialization = true;
                }
            }
        }

        if (runNow) {
            if (isActivityReady()) action.run();
        } else if (startInitialization) {
            MobileAds.initialize(activity, status -> {
                List<Runnable> callbacks;
                synchronized (AdsManager.class) {
                    mobileAdsInitialized = true;
                    mobileAdsInitializing = false;
                    callbacks = new ArrayList<>(initializationCallbacks);
                    initializationCallbacks.clear();
                }
                for (Runnable callback : callbacks) callback.run();
            });
        }
    }

    /** Load the AdMob banner placed in the current screen layout. */
    public void showBannerAdmobAds() {
        runAfterInitialization(() -> {
            AdView adView = activity.findViewById(R.id.adView);
            if (adView != null) {
                adView.loadAd(new AdRequest.Builder().build());
            }
        });
    }

    /** Preload an AdMob interstitial. */
    public void setInterAds() {
        runAfterInitialization(() -> InterstitialAd.load(
                activity,
                activity.getString(R.string.admob_interstitial_id),
                new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd ad) {
                        interstitialAd = ad;
                        Log.d("AdMob", "Interstitial loaded");
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        interstitialAd = null;
                        Log.w("AdMob", "Interstitial failed to load: " + error.getMessage());
                    }
                }));
    }

    /** Show an interstitial if ready; run the continuation when it closes or is unavailable. */
    public void showInterstitial() {
        showInterstitial(null);
    }

    public void showInterstitial(Runnable afterAd) {
        if (!isActivityReady()) {
            if (afterAd != null) afterAd.run();
            return;
        }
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

    /** Preload an AdMob rewarded video. */
    public void setRewardedAd() {
        runAfterInitialization(() -> RewardedAd.load(
                activity,
                activity.getString(R.string.admob_reward_id),
                new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull RewardedAd ad) {
                        rewardedAd = ad;
                        Log.d("AdMob", "Rewarded ad loaded");
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        rewardedAd = null;
                        Log.w("AdMob", "Rewarded ad failed to load: " + error.getMessage());
                    }
                }));
    }

    /** Backward-compatible rewarded overload without server-side custom data. */
    public void showRewardsAs(@NonNull Runnable onRewardEarned,
                              @NonNull Runnable onRewardUnavailable) {
        showRewardsAs(null, onRewardEarned, onRewardUnavailable);
    }

    /**
     * Show a rewarded video with a server-side verification custom-data token.
     * Client callbacks only control the UI; the verified AdMob SSV request credits
     * the bonus on the server.
     */
    public void showRewardsAs(String customData,
                              @NonNull Runnable onRewardEarned,
                              @NonNull Runnable onRewardUnavailable) {
        if (!isActivityReady()) return;

        if (rewardedAd == null) {
            // A retry tap actively loads and then shows the ad instead of merely
            // starting a background preload that requires another tap.
            runAfterInitialization(() -> RewardedAd.load(
                    activity,
                    activity.getString(R.string.admob_reward_id),
                    new AdRequest.Builder().build(),
                    new RewardedAdLoadCallback() {
                        @Override
                        public void onAdLoaded(@NonNull RewardedAd ad) {
                            rewardedAd = ad;
                            showLoadedRewarded(ad, customData, onRewardEarned, onRewardUnavailable);
                        }

                        @Override
                        public void onAdFailedToLoad(@NonNull LoadAdError error) {
                            rewardedAd = null;
                            Log.w("AdMob", "Rewarded retry load failed: " + error.getMessage());
                            if (isActivityReady()) onRewardUnavailable.run();
                        }
                    }));
            return;
        }

        RewardedAd ad = rewardedAd;
        rewardedAd = null;
        showLoadedRewarded(ad, customData, onRewardEarned, onRewardUnavailable);
    }

    private void showLoadedRewarded(RewardedAd ad, String customData,
                                   @NonNull Runnable onRewardEarned,
                                   @NonNull Runnable onRewardUnavailable) {
        if (!isActivityReady()) return;

        if (customData != null && !customData.isEmpty()) {
            ServerSideVerificationOptions options =
                    new ServerSideVerificationOptions.Builder()
                            .setCustomData(customData)
                            .build();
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
}
