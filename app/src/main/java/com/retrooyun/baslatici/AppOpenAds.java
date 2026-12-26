package com.retrooyun.baslatici;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.appopen.AppOpenAd;

/**
 * Acilis reklami: uygulamaya geri donunce (30 sn+ arkadaysa) gosterilir. En fazla 4 dakikada bir;
 * ilk 2 acilista ve baska tam ekran reklamdan hemen sonra cikmaz. Oyunun icinde asla.
 */
final class AppOpenAds {
    private AppOpenAds() {}

    private static final long GAP_MS = 4 * 60_000L, AWAY_MS = 30_000L, LIFE_MS = 4 * 3600_000L;
    private static AppOpenAd ad;
    private static long loadedAt, lastShown, lastFull, begun, stoppedAt;
    private static boolean loading, showing;
    private static int launches;

    /** Ana ekranin onCreate'inde bir kez cagrilir. */
    static void begin(final Activity a) {
        SharedPreferences p = a.getSharedPreferences("acilis_reklam", Context.MODE_PRIVATE);
        launches = p.getInt("n", 0) + 1;
        p.edit().putInt("n", launches).apply();
        begun = System.currentTimeMillis();
        Handler h = new Handler(Looper.getMainLooper());
        Runnable r = new Runnable() { @Override public void run() { if (allowed(a)) load(a); } };
        h.postDelayed(r, 3000L);
        h.postDelayed(r, 8000L);
    }

    private static boolean allowed(Activity a) {
        return Ads.ready() && !Pro.owned(a);
    }

    private static void load(final Activity a) {
        if (loading || ad != null) return;
        loading = true;
        AppOpenAd.load(a.getApplicationContext(), BuildConfig.REKLAM_ACILIS, new AdRequest.Builder().build(), new AppOpenAd.AppOpenAdLoadCallback() {
            @Override public void onAdLoaded(AppOpenAd x) {
                ad = x; loadedAt = System.currentTimeMillis(); loading = false;
                if (System.currentTimeMillis() - begun < 15_000L) show(a, true);
            }
            @Override public void onAdFailedToLoad(LoadAdError e) { ad = null; loading = false; }
        });
    }

    /** Baska bir tam ekran reklam gosterilince cagrilir. */
    static void fullScreenShown() { lastFull = System.currentTimeMillis(); }

    static void stopped() { stoppedAt = System.currentTimeMillis(); }

    static void started(Activity a) { show(a, false); }

    private static void show(final Activity a, boolean cold) {
        if (!allowed(a) || showing || launches < 2) return;
        long now = System.currentTimeMillis();
        AppOpenAd x = ad;
        if (x == null) { if (!cold) load(a); return; }
        if (now - loadedAt > LIFE_MS) { ad = null; load(a); return; }
        if (!cold && now - stoppedAt < AWAY_MS) return;
        if (now - lastShown < GAP_MS || now - lastFull < 60_000L) return;
        if (a.isFinishing() || a.isDestroyed() || !a.hasWindowFocus()) return;
        x.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override public void onAdDismissedFullScreenContent() { showing = false; lastFull = System.currentTimeMillis(); ad = null; load(a); }
            @Override public void onAdFailedToShowFullScreenContent(AdError e) { showing = false; ad = null; load(a); }
        });
        showing = true;
        lastShown = now;
        lastFull = now;
        x.show(a);
    }
}
