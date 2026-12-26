package com.retrooyun.baslatici;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Ana ekran: oyun listesi, dosya ekleme. */
public class MainActivity extends Activity {
    private static final int REQ_WAD = 1, REQ_QUAKE = 2, REQ_QUAKE2 = 3, REQ_WOLF = 4, REQ_QPACK = 5, REQ_Q2PACK = 6;
    private static final int BG = 0xFF121214, CARD = 0xFF1E1E22, ACCENT = 0xFFE53935, TEXT = 0xFFEDEDED, DIM = 0xFF9A9AA2;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout content;
    private TextView status;
    private LinearLayout bannerBox;
    private boolean busy = false;
    private boolean ready = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(40), dp(18), dp(28));
        sv.addView(content, new ScrollView.LayoutParams(-1, -2));
        // Altta reklam seridi icin: kaydirilan menu + sabit banner kutusu.
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true); // Android 16 (API 36): ekran kenardan kenara; durum cubugunun altina girmesin
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        bannerBox = new LinearLayout(this);
        bannerBox.setGravity(android.view.Gravity.CENTER);
        bannerBox.setVisibility(View.GONE);
        root.addView(bannerBox, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);

        status = new TextView(this);
        status.setTextColor(DIM);
        status.setTextSize(14);
        render();
        Pro.init(this, () -> {
            render();
            updateBanner();
        });
        Ads.start(this, this::updateBanner);
        AppOpenAds.begin(this);

        // Ilk acilista motor verisi ve gomulu Freedoom hazirlanir.
        busy = true;
        setStatus("İlk kurulum yapılıyor, birkaç saniye sürebilir…");
        new Thread(() -> {
            try {
                Games.ensureAssets(this);
                ready = true;
                ui.post(() -> {
                    busy = false;
                    setStatus("");
                    render();
                });
            } catch (Exception e) {
                ui.post(() -> {
                    busy = false;
                    setStatus("Hazırlık başarısız: " + e.getMessage());
                });
            }
        }, "prepare").start();
    }

    @Override
    protected void onStart() {
        super.onStart();
        AppOpenAds.started(this);
    }

    @Override
    protected void onStop() {
        super.onStop();
        AppOpenAds.stopped();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateBanner();
        showCrashLog();
    }

    /** Pro (satin alinmis ya da deneme) degilse alttaki banner gorunur. */
    private void updateBanner() {
        if (bannerBox == null) return;
        if (Pro.has(this)) Ads.hideBanner(bannerBox);
        else Ads.showBanner(this, bannerBox);
    }

    /** Oyun bir onceki sefer coktuyse motorun son hata mesajlarini goster. */
    private void showCrashLog() {
        File f = Games.crashLog(this);
        if (!f.isFile()) return;
        String txt = "";
        try {
            byte[] b = new byte[(int) Math.min(f.length(), 8192)];
            try (InputStream in = new java.io.FileInputStream(f)) {
                int n = in.read(b);
                if (n > 0) txt = new String(b, 0, n, java.nio.charset.StandardCharsets.UTF_8).trim();
            }
        } catch (Exception ignored) {
        }
        f.delete();
        if (txt.isEmpty()) return;
        new android.app.AlertDialog.Builder(this)
                .setTitle("Oyun beklenmedik şekilde kapandı")
                .setMessage("Motorun son hata kayıtları:\n\n" + txt
                        + "\n\nBu yazının ekran görüntüsünü alıp gönderirsen sorunu bulmak kolaylaşır.")
                .setPositiveButton("Tamam", null)
                .show();
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void setStatus(String s) {
        status.setText(s);
    }

    // ---------------- arayuz ----------------
    private TextView text(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private Button button(String label, boolean primary, View.OnClickListener l) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(15);
        btn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        btn.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12));
        g.setColor(primary ? ACCENT : 0xFF2C2C32);
        btn.setBackground(g);
        btn.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        btn.setLayoutParams(lp);
        return btn;
    }

    private LinearLayout section(String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(16));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(16));
        g.setColor(CARD);
        card.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(18);
        card.setLayoutParams(lp);
        card.addView(text(title, 20, Color.WHITE, true));
        content.addView(card);
        return card;
    }

    private void render() {
        content.removeAllViews();
        content.addView(text("RETRO OYUN", 28, ACCENT, true));
        content.addView(text("Doom, Quake ve klasik FPS oyunları, tek uygulamada", 15, DIM, false));
        content.addView(button("⚙  Ayarlar: tuşlar, dokunmatik, düzen", false,
                v -> startActivity(new Intent(this, SettingsActivity.class))));

        final Settings snd = Settings.load(this);
        final boolean soundOn = snd.getb("sound", true);
        content.addView(button(soundOn ? "🔊  Ses: Açık (kapatmak için dokun)" : "🔇  Ses: Kapalı (açmak için dokun)", false,
                v -> {
                    snd.setb("sound", !soundOn);
                    snd.save();
                    render();
                }));

        content.addView(button("?  Oyun dosyalarını nereden alırım?", false, v -> showFilesHelp()));
        if (Pro.has(this)) {
            long left = Pro.trialMillisLeft(this);
            content.addView(text(Pro.owned(this) ? "★  Retro Oyun Pro etkin"
                    : "⏱  Pro denemesi: " + Math.max(1, left / 60000) + " dk kaldı", 14, ACCENT, true));
        } else {
            content.addView(button("★  Pro'ya geç: Quake, Heretic/Hexen, kumanda ve daha fazlası", true,
                    v -> Pro.check(this, "Bu özellikler")));
        }

        // ---- DOOM ----
        LinearLayout doom = section("DOOM");
        File[] wads = Games.doomDir(this).listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".wad"));
        if (wads != null) {
            Arrays.sort(wads);
            for (File f : wads) {
                boolean bundled = Games.bundled(f.getName());
                final String wadKind = Games.kindForWad(f.getName());
                String title = Games.wadTitle(f.getName());
                String label = "▶  " + (title != null ? title : f.getName())
                        + "   (" + (f.length() / (1024 * 1024)) + " MB)"
                        + (bundled ? "\nÜcretsiz, uygulamayla birlikte – hemen oyna"
                        : wadKind.equals(Games.KIND_DOOM) ? "" : "\n" + Actions.kindName(wadKind));
                boolean locked = !wadKind.equals(Games.KIND_DOOM) && !Pro.has(this);
                if (locked) label += "   🔒 Pro";
                Button bt = button(label, bundled, v -> play(wadKind, f.getPath()));
                if (locked) bt.setAlpha(0.45f);
                if (!bundled) {
                    bt.setOnLongClickListener(v -> {
                        new AlertDialog.Builder(this)
                                .setMessage(f.getName() + " silinsin mi?")
                                .setPositiveButton("Sil", (d, w) -> {
                                    f.delete();
                                    render();
                                })
                                .setNegativeButton("Vazgeç", null)
                                .show();
                        return true;
                    });
                }
                doom.addView(bt);
            }
        }
        doom.addView(button("＋  Kendi WAD dosyanı ekle", false, v -> pickWad()));
        TextView h1 = text("DOOM.WAD, DOOM2.WAD, HERETIC.WAD, HEXEN.WAD, Chex Quest (CHEX.WAD) ve modlar (WAD) eklenebilir. "
                + "Oyun dosyaları uygulamaya dahil değildir; kendi kopyanı sen eklersin. "
                + "Eklenen dosyayı silmek için uzun bas.", 12.5f, DIM, false);
        h1.setPadding(0, dp(10), 0, 0);
        doom.addView(h1);

        // ---- QUAKE ----
        LinearLayout quake = section(Pro.has(this) ? "QUAKE" : "QUAKE   🔒 Pro");
        if (!Pro.has(this)) {
            Button qb = button("▶  Quake 1 (Pro)", false, v -> Pro.check(this, "Quake 1"));
            qb.setAlpha(0.45f);
            quake.addView(qb);
        } else if (Games.quakeInstalled(this)) {
            quake.addView(button("▶  Quake 1'i oyna", true,
                    v -> play(Games.KIND_QUAKE, Games.quakePak0(this).getPath())));
            for (String[] pk : Games.QUAKE_PACKS) {
                final File pak = Games.quakePackPak0(this, pk[0]);
                if (pak.isFile())
                    quake.addView(button("▶  " + pk[1] + "\nQuake görev paketi", false,
                            v -> play(Games.KIND_QUAKE, pak.getPath())));
            }
            quake.addView(button("Dosyaları yeniden seç", false, v -> pickQuake()));
            quake.addView(button("＋  Görev paketi ekle (hipnotic / rogue klasörü)", false,
                    v -> pickPack(REQ_QPACK)));
        } else {
            quake.addView(button("＋  Quake klasörünü seç (id1)", true, v -> pickQuake()));
        }
        TextView h2 = text("Quake'in kendi dosyaları (içinde pak0.pak olan 'id1' klasörü) gerekir. "
                + "Steam/GOG'daki kopyanı telefona atıp klasörü seçmen yeterli. "
                + "Görev paketleri (Scourge of Armagon: 'hipnotic', Dissolution of Eternity: 'rogue') "
                + "Quake'in tam sürümüyle çalışır.", 12.5f, DIM, false);
        h2.setPadding(0, dp(10), 0, 0);
        quake.addView(h2);

        // ---- QUAKE 2 ----
        LinearLayout quake2 = section(Pro.has(this) ? "QUAKE 2" : "QUAKE 2   🔒 Pro");
        if (!Pro.has(this)) {
            Button q2 = button("▶  Quake 2 (Pro)", false, v -> Pro.check(this, "Quake 2"));
            q2.setAlpha(0.45f);
            quake2.addView(q2);
        } else if (Games.quake2Installed(this)) {
            quake2.addView(button("▶  Quake 2'yi oyna", true,
                    v -> play(Games.KIND_QUAKE2, Games.quake2Pak0(this).getPath())));
            for (String[] pk : Games.QUAKE2_PACKS) {
                final File pak = Games.quake2PackPak0(this, pk[0]);
                if (pak.isFile())
                    quake2.addView(button("▶  " + pk[1] + "\nQuake 2 görev paketi", false,
                            v -> play(Games.KIND_QUAKE2, pak.getPath())));
            }
            quake2.addView(button("Dosyaları yeniden seç", false, v -> pickQuake2()));
            quake2.addView(button("＋  Görev paketi ekle (xatrix / rogue klasörü)", false,
                    v -> pickPack(REQ_Q2PACK)));
        } else {
            quake2.addView(button("＋  Quake 2 klasörünü seç (baseq2)", true, v -> pickQuake2()));
        }
        TextView h3 = text("Quake 2'nin kendi dosyaları (içinde pak0.pak olan 'baseq2' klasörü) gerekir. "
                + "Steam/GOG'daki kopyanı telefona atıp klasörü seçmen yeterli. "
                + "Görev paketleri: The Reckoning ('xatrix'), Ground Zero ('rogue').", 12.5f, DIM, false);
        h3.setPadding(0, dp(10), 0, 0);
        quake2.addView(h3);

        // ---- WOLFENSTEIN 3D ----
        LinearLayout wolf = section(Pro.has(this) ? "WOLFENSTEIN 3D" : "WOLFENSTEIN 3D   🔒 Pro");
        if (!Pro.has(this)) {
            Button wb = button("▶  Wolfenstein 3D (Pro)", false, v -> Pro.check(this, "Wolfenstein 3D"));
            wb.setAlpha(0.45f);
            wolf.addView(wb);
        } else if (Games.wolfMain(this) != null) {
            boolean first = true;
            for (File vs : Games.wolfMains(this)) {
                wolf.addView(button("▶  " + Games.wolfTitle(vs), first,
                        v -> play(Games.KIND_WOLF, vs.getPath())));
                first = false;
            }
            wolf.addView(button("Dosyaları yeniden seç", false, v -> pickWolf()));
        } else {
            wolf.addView(button("＋  Wolfenstein 3D klasörünü seç", true, v -> pickWolf()));
        }
        TextView h4 = text("Oyunun kendi dosyaları gerekir (VSWAP.WL6, MAPHEAD.WL6 gibi; shareware sürüm WL1 de olur). "
                + "Spear of Destiny (SOD) dosyaları da aynı klasöre eklenebilir. "
                + "Steam/GOG'daki klasörü seçmen yeterli.", 12.5f, DIM, false);
        h4.setPadding(0, dp(10), 0, 0);
        wolf.addView(h4);

        // ---- durum / bilgi ----
        status.setPadding(0, dp(16), 0, 0);
        if (status.getParent() != null) ((LinearLayout) status.getParent()).removeView(status);
        content.addView(status);

        TextView foot = text("Doom: sol yarıda parmağını bas ve it: yukarı/aşağı = ileri/geri, sağa/sola = dön. "
                + "Sağ elin ateş ve diğer tuşlara serbest kalır.\n"
                + "Quake: sol çubuk = yürü, sağ yarıda çubuk = etrafa bak.\n"
                + "Ses tuşları varsayılan olarak ateş / kullan'dır; Ayarlar'dan değiştirebilirsin. "
                + "Bluetooth kumanda bağlanınca ekran tuşları otomatik gizlenir.\n\n"
                + "Freedoom: Phase 1 ve Phase 2 (BSD lisanslı ücretsiz oyunlar) dahildir. "
                + "Motorlar: PrBoom, TyrQuake, vitaQuake II ve ECWolf (GPL), libretro API.",
                12, DIM, false);
        foot.setPadding(0, dp(22), 0, 0);
        content.addView(foot);
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            setStatus("Tarayıcı açılamadı.");
        }
    }

    private void showFilesHelp() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(8), dp(18), dp(4));
        TextView t = new TextView(this);
        t.setTextSize(14);
        t.setText("Uygulama hiçbir ticari oyun dosyası içermez. Freedoom ücretsiz ve içinde hazır gelir.\n\n"
                + "DOOM / HERETIC / HEXEN\nOyunun .wad dosyasını (doom.wad, doom2.wad, heretic.wad, hexen.wad) telefona at, "
                + "\"Kendi WAD dosyanı ekle\" ile seç.\n\n"
                + "QUAKE\nTelefonda \"id1\" adlı bir klasör aç, içine oyunun pak0.pak (ve varsa pak1.pak) dosyasını koy. "
                + "Sonra \"Quake klasörünü seç\" ile o klasörü göster. Görev paketleri için 'hipnotic' veya 'rogue' klasörünü seç.\n\n"
                + "QUAKE 2\nOyunun 'baseq2' klasörünü seç. Görev paketleri: 'xatrix' (The Reckoning), 'rogue' (Ground Zero).\n\n"
                + "WOLFENSTEIN 3D / SPEAR OF DESTINY\nVSWAP.WL6 (veya .SOD) dosyalarının olduğu klasörü seç.\n\n"
                + "CHEX QUEST\nchex.wad dosyasını \"Kendi WAD dosyanı ekle\" ile seç.\n\n"
                + "Oyunları satın alıp dosyalarını kendi bilgisayarından telefona aktarabilirsin. "
                + "Aşağıdaki bağlantılar tarayıcında açılır; uygulama internete bağlanmaz.");
        box.addView(t);
        box.addView(button("Freedoom (ücretsiz oyun)", false, v -> openLink("https://freedoom.github.io/")));
        box.addView(button("Steam'de ara: Doom / Quake / Heretic / Hexen", false,
                v -> openLink("https://store.steampowered.com/search/?term=quake%20doom%20heretic%20hexen")));
        box.addView(button("GOG'da ara", false, v -> openLink("https://www.gog.com/en/games?query=doom")));
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this).setTitle("Oyun dosyaları").setView(sv)
                .setPositiveButton("Kapat", null).show();
    }

    private void play(String kind, String path) {
        if (!Games.KIND_DOOM.equals(kind)
                && !Pro.check(this, Games.KIND_QUAKE.equals(kind) ? "Quake 1"
                : Games.KIND_QUAKE2.equals(kind) ? "Quake 2"
                : Games.KIND_WOLF.equals(kind) ? "Wolfenstein 3D" : "Heretic ve Hexen")) return;
        if (!ready || busy) {
            setStatus("Bir saniye, hazırlık sürüyor…");
            return;
        }
        Intent i = new Intent(this, GameActivity.class);
        i.putExtra(GameActivity.EXTRA_KIND, kind);
        i.putExtra(GameActivity.EXTRA_PATH, path);
        startActivity(i);
    }

    // ---------------- dosya secme ----------------
    private void pickWad() {
        if (busy) return;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_WAD);
    }

    private void pickQuake() {
        if (busy) return;
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), REQ_QUAKE);
    }

    private void pickQuake2() {
        if (busy) return;
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), REQ_QUAKE2);
    }

    private void pickPack(int req) {
        setStatus(req == REQ_QPACK
                ? "Görev paketinin klasörünü seç: 'hipnotic' veya 'rogue' (ya da bunları içeren Quake klasörü)."
                : "Görev paketinin klasörünü seç: 'xatrix' veya 'rogue' (ya da bunları içeren Quake 2 klasörü).");
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), req);
    }

    private void pickWolf() {
        if (busy) return;
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), REQ_WOLF);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (req == REQ_WAD) importWad(uri);
        else if (req == REQ_QUAKE) importQuake(uri);
        else if (req == REQ_QUAKE2) importQuake2(uri);
        else if (req == REQ_WOLF) importWolf(uri);
        else if (req == REQ_QPACK) importPacks(uri, new File(getFilesDir(), "games/quake"), Games.QUAKE_PACKS);
        else if (req == REQ_Q2PACK) importPacks(uri, new File(getFilesDir(), "games/quake2"), Games.QUAKE2_PACKS);
    }

    private String displayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {
        }
        String p = uri.getLastPathSegment();
        return p == null ? "oyun.wad" : p.substring(p.lastIndexOf('/') + 1);
    }

    private static String safeName(String n) {
        return n.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private void progressCopy(InputStream in, File out, String label) throws Exception {
        File tmp = new File(out.getPath() + ".tmp");
        long total = 0, lastShown = 0;
        try (OutputStream os = new FileOutputStream(tmp)) {
            byte[] buf = new byte[256 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
                total += n;
                if (total - lastShown > 8L * 1024 * 1024) {
                    lastShown = total;
                    final String s = label + " kopyalanıyor… " + (total / (1024 * 1024)) + " MB";
                    ui.post(() -> setStatus(s));
                }
            }
        }
        out.delete();
        if (!tmp.renameTo(out)) throw new Exception("dosya yazılamadı");
    }

    private void importWad(Uri uri) {
        final String name = displayName(uri);
        if (!name.toLowerCase(Locale.ROOT).endsWith(".wad")) {
            setStatus("Bu bir .wad dosyası değil: " + name);
            return;
        }
        busy = true;
        setStatus(name + " kopyalanıyor…");
        new Thread(() -> {
            String result;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                Games.doomDir(this).mkdirs();
                progressCopy(in, new File(Games.doomDir(this), safeName(name)), name);
                result = name + " eklendi.";
            } catch (Exception e) {
                result = "Kopyalama başarısız: " + e.getMessage();
            }
            final String r = result;
            ui.post(() -> {
                busy = false;
                render();
                setStatus(r);
            });
        }, "import-wad").start();
    }

    private static final class Child {
        String id, name;
        boolean dir;
    }

    private List<Child> listChildren(Uri tree, String parentId) {
        List<Child> out = new ArrayList<>();
        Uri kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId);
        try (Cursor c = getContentResolver().query(kids, new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
            while (c != null && c.moveToNext()) {
                Child k = new Child();
                k.id = c.getString(0);
                k.name = c.getString(1);
                k.dir = DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2));
                out.add(k);
            }
        }
        return out;
    }

    private void importQuake(Uri tree) {
        busy = true;
        setStatus("Quake klasörü okunuyor…");
        new Thread(() -> {
            String result;
            try {
                String parent = DocumentsContract.getTreeDocumentId(tree);
                List<Child> kids = listChildren(tree, parent);
                for (Child k : kids) {
                    if (k.dir && k.name.equalsIgnoreCase("id1")) {
                        kids = listChildren(tree, k.id);
                        break;
                    }
                }
                File outDir = Games.quakeId1(this);
                outDir.mkdirs();
                boolean pak0 = false;
                int count = 0;
                for (Child k : kids) {
                    String low = k.name.toLowerCase(Locale.ROOT);
                    if (k.dir || !low.endsWith(".pak")) continue;
                    Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, k.id);
                    try (InputStream in = getContentResolver().openInputStream(doc)) {
                        progressCopy(in, new File(outDir, safeName(low)), k.name);
                    }
                    count++;
                    if (low.equals("pak0.pak")) pak0 = true;
                }
                if (pak0) result = "Quake hazır (" + count + " dosya kopyalandı).";
                else result = "pak0.pak bulunamadı. İçinde pak0.pak olan 'id1' klasörünü seçmelisin.";
            } catch (Exception e) {
                result = "Kopyalama başarısız: " + e.getMessage();
            }
            final String r = result;
            ui.post(() -> {
                busy = false;
                render();
                setStatus(r);
            });
        }, "import-quake").start();
    }

    private void importQuake2(Uri tree) {
        busy = true;
        setStatus("Quake 2 klasörü okunuyor…");
        new Thread(() -> {
            String result;
            try {
                String parent = DocumentsContract.getTreeDocumentId(tree);
                List<Child> kids = listChildren(tree, parent);
                for (Child k : kids) {
                    if (k.dir && k.name.equalsIgnoreCase("baseq2")) {
                        kids = listChildren(tree, k.id);
                        break;
                    }
                }
                File outDir = Games.quake2Dir(this);
                outDir.mkdirs();
                boolean pak0 = false;
                int count = 0;
                for (Child k : kids) {
                    String low = k.name.toLowerCase(Locale.ROOT);
                    if (k.dir || !low.endsWith(".pak")) continue;
                    Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, k.id);
                    try (InputStream in = getContentResolver().openInputStream(doc)) {
                        progressCopy(in, new File(outDir, safeName(low)), k.name);
                    }
                    count++;
                    if (low.equals("pak0.pak")) pak0 = true;
                }
                if (pak0) result = "Quake 2 hazır (" + count + " dosya kopyalandı).";
                else result = "pak0.pak bulunamadı. İçinde pak0.pak olan 'baseq2' klasörünü seçmelisin.";
            } catch (Exception e) {
                result = "Kopyalama başarısız: " + e.getMessage();
            }
            final String r = result;
            ui.post(() -> {
                busy = false;
                render();
                setStatus(r);
            });
        }, "import-quake2").start();
    }

    private void importWolf(Uri tree) {
        busy = true;
        setStatus("Wolfenstein 3D klasörü okunuyor…");
        new Thread(() -> {
            String result;
            try {
                String parent = DocumentsContract.getTreeDocumentId(tree);
                List<Child> kids = listChildren(tree, parent);
                File outDir = Games.wolfDir(this);
                outDir.mkdirs();
                int count = 0;
                for (Child k : kids) {
                    String low = k.name.toLowerCase(Locale.ROOT);
                    if (k.dir) continue;
                    boolean ok = false;
                    for (String ext : Games.WOLF_EXT) if (low.endsWith("." + ext)) ok = true;
                    if (!ok) continue;
                    Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, k.id);
                    try (InputStream in = getContentResolver().openInputStream(doc)) {
                        progressCopy(in, new File(outDir, safeName(low)), k.name);
                    }
                    count++;
                }
                if (Games.wolfMain(this) != null) result = "Wolfenstein 3D hazır (" + count + " dosya kopyalandı).";
                else result = "VSWAP.WL6 (veya .WL1 / .SOD) bulunamadı. Oyunun dosyalarının olduğu klasörü seçmelisin.";
            } catch (Exception e) {
                result = "Kopyalama başarısız: " + e.getMessage();
            }
            final String r = result;
            ui.post(() -> {
                busy = false;
                render();
                setStatus(r);
            });
        }, "import-wolf").start();
    }

    /** Secilen klasorde (ya da onun alt klasorlerinde) bilinen gorev paketlerini arar ve
     *  .pak dosyalarini base/<paket>/ altina kopyalar. */
    private void importPacks(Uri tree, File base, String[][] packs) {
        busy = true;
        setStatus("Görev paketi klasörü okunuyor…");
        new Thread(() -> {
            String result;
            try {
                String rootId = DocumentsContract.getTreeDocumentId(tree);
                String rootName = rootId.substring(Math.max(rootId.lastIndexOf('/'), rootId.lastIndexOf(':')) + 1);
                List<Child> top = listChildren(tree, rootId);
                StringBuilder done = new StringBuilder();
                for (String[] pk : packs) {
                    String dirId = null;
                    if (rootName.equalsIgnoreCase(pk[0])) dirId = rootId;
                    else for (Child k : top) if (k.dir && k.name.equalsIgnoreCase(pk[0])) dirId = k.id;
                    if (dirId == null) continue;
                    File outDir = new File(base, pk[0]);
                    outDir.mkdirs();
                    boolean pak0 = false;
                    for (Child k : listChildren(tree, dirId)) {
                        String low = k.name.toLowerCase(Locale.ROOT);
                        if (k.dir || !low.endsWith(".pak")) continue;
                        Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, k.id);
                        try (InputStream in = getContentResolver().openInputStream(doc)) {
                            progressCopy(in, new File(outDir, safeName(low)), k.name);
                        }
                        if (low.equals("pak0.pak")) pak0 = true;
                    }
                    if (pak0) done.append(done.length() > 0 ? ", " : "").append(pk[1]);
                }
                if (done.length() > 0) result = done + " hazır.";
                else result = "Görev paketi bulunamadı. İçinde pak0.pak olan '" + packs[0][0] + "' veya '"
                        + packs[1][0] + "' klasörünü seçmelisin.";
            } catch (Exception e) {
                result = "Kopyalama başarısız: " + e.getMessage();
            }
            final String r = result;
            ui.post(() -> {
                busy = false;
                render();
                setStatus(r);
            });
        }, "import-packs").start();
    }
}
