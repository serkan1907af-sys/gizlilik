package com.retrooyun.baslatici;

import android.app.Activity;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

/**
 * Reklamlar (AdMob). SADECE ana surecte calisir; oyun (:game) surecine hic girmez.
 * Reklam yalniz ana menude gosterilir, oyunun icinde asla. Pro sahibine reklam yok.
 */
final class Ads {
    private Ads() {}

    private static boolean initDone;
    private static RewardedAd rewarded;
    private static boolean loadingRewarded;

    /** Avrupa icin onay penceresi (gerekirse), sonra reklam motorunu baslatir. */
    static void start(Activity a, Runnable ready) {
        if (Pro.owned(a)) return;
        final ConsentInformation ci = UserMessagingPlatform.getConsentInformation(a);
        ci.requestConsentInfoUpdate(a, new ConsentRequestParameters.Builder().build(),
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(a, err -> {
                    if (ci.canRequestAds()) init(a, ready);
                }),
                err -> {
                    if (ci.canRequestAds()) init(a, ready);
                });
        if (ci.canRequestAds()) init(a, ready);
    }

    private static synchronized void init(Activity a, Runnable ready) {
        if (initDone) return;
        initDone = true;
        MobileAds.initialize(a.getApplicationContext(), status -> {
            loadRewarded(a);
            if (ready != null) a.runOnUiThread(ready);
        });
    }

    static boolean ready() {
        return initDone;
    }

    /** Alt bannerı kutuya koyar (zaten varsa dokunmaz). */
    static void showBanner(Activity a, ViewGroup box) {
        if (!initDone) return;
        box.setVisibility(View.VISIBLE);
        if (box.getChildCount() > 0) return;
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int wdp = (int) (dm.widthPixels / dm.density);
        AdView v = new AdView(a);
        v.setAdUnitId(BuildConfig.REKLAM_BANNER);
        v.setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(a, wdp));
        box.addView(v);
        v.loadAd(new AdRequest.Builder().build());
    }

    static void hideBanner(ViewGroup box) {
        for (int i = 0; i < box.getChildCount(); i++) {
            View c = box.getChildAt(i);
            if (c instanceof AdView) ((AdView) c).destroy();
        }
        box.removeAllViews();
        box.setVisibility(View.GONE);
    }

    private static void loadRewarded(Activity a) {
        if (!initDone || loadingRewarded || rewarded != null) return;
        loadingRewarded = true;
        RewardedAd.load(a.getApplicationContext(), BuildConfig.REKLAM_ODULLU, new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(RewardedAd ad) {
                        rewarded = ad;
                        loadingRewarded = false;
                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError e) {
                        rewarded = null;
                        loadingRewarded = false;
                    }
                });
    }

    /** Odullu reklami gosterir; izlenirse onReward calisir. Hazir degilse kullaniciya soyler. */
    static void watchForTrial(Activity a, Runnable onReward) {
        if (!initDone) {
            start(a, null);
            Toast.makeText(a, "Reklam hazırlanıyor, birkaç saniye sonra tekrar dene.", Toast.LENGTH_LONG).show();
            return;
        }
        final RewardedAd ad = rewarded;
        if (ad == null) {
            loadRewarded(a);
            Toast.makeText(a, "Şu an gösterilecek reklam yok. Biraz sonra tekrar dene.", Toast.LENGTH_LONG).show();
            return;
        }
        rewarded = null;
        final boolean[] earned = {false};
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                loadRewarded(a);
                if (earned[0]) onReward.run();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(AdError e) {
                loadRewarded(a);
            }
        });
        AppOpenAds.fullScreenShown();
        ad.show(a, item -> earned[0] = true);
    }
}
