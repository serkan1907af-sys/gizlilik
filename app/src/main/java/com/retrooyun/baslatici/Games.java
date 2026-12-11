package com.retrooyun.baslatici;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Dosya yollari, oyun turleri ve ilk calistirma hazirligi. */
final class Games {
    private Games() {}

    static final String KIND_DOOM = "doom";
    static final String KIND_QUAKE = "quake";
    static final String KIND_HERETIC = "heretic";
    static final String KIND_HEXEN = "hexen";
    static final String KIND_QUAKE2 = "quake2";
    static final String KIND_WOLF = "wolf";

    /** WAD dosya adindan oyun turunu bulur (Heretic / Hexen / Doom). */
    static String kindForWad(String fileName) {
        String n = fileName.toLowerCase(java.util.Locale.ROOT);
        if (n.contains("heretic")) return KIND_HERETIC;
        if (n.contains("hexen") || n.contains("hexdd")) return KIND_HEXEN;
        return KIND_DOOM;
    }

    /** RETRO_DEVICE_SUBCLASS(RETRO_DEVICE_ANALOG, 2): iki analog cubuklu "modern" kumanda duzeni. */
    static final int DEVICE_MODERN = (3 << 8) | 5;

    /** Uygulamaya gomulu, ucretsiz ve serbestce dagitilabilen oyunlar (Freedoom, BSD lisansli). */
    static final String[] BUNDLED_WADS = {"freedoom1.wad", "freedoom2.wad"};

    static boolean bundled(String fileName) {
        for (String b : BUNDLED_WADS) if (b.equals(fileName)) return true;
        return false;
    }

    /** Listede gorunen ad (dosya adindan taninan bilinen oyunlar). Bilinmiyorsa null. */
    static String wadTitle(String fileName) {
        String n = fileName.toLowerCase(java.util.Locale.ROOT);
        if (n.equals("freedoom1.wad")) return "Freedoom: Phase 1";
        if (n.equals("freedoom2.wad")) return "Freedoom: Phase 2";
        if (n.startsWith("chex")) return "Chex Quest";
        return null;
    }

    /** Quake 1 ve Quake 2 resmi ek gorev paketleri: {klasor adi, oyun adi}. */
    static final String[][] QUAKE_PACKS = {
            {"hipnotic", "Scourge of Armagon"},
            {"rogue", "Dissolution of Eternity"}};
    static final String[][] QUAKE2_PACKS = {
            {"xatrix", "The Reckoning"},
            {"rogue", "Ground Zero"}};

    static File quakePackPak0(Context c, String dir) {
        return new File(c.getFilesDir(), "games/quake/" + dir + "/pak0.pak");
    }

    static File quake2PackPak0(Context c, String dir) {
        return new File(c.getFilesDir(), "games/quake2/" + dir + "/pak0.pak");
    }

    static File doomDir(Context c) {
        return new File(c.getFilesDir(), "games/doom");
    }

    static File quakeId1(Context c) {
        return new File(c.getFilesDir(), "games/quake/id1");
    }

    static File quakePak0(Context c) {
        return new File(quakeId1(c), "pak0.pak");
    }

    static File quake2Dir(Context c) {
        return new File(c.getFilesDir(), "games/quake2/baseq2");
    }

    static File quake2Pak0(Context c) {
        return new File(quake2Dir(c), "pak0.pak");
    }

    static boolean quake2Installed(Context c) {
        return quake2Pak0(c).isFile();
    }

    static File wolfDir(Context c) {
        return new File(c.getFilesDir(), "games/wolf");
    }

    /** Wolfenstein 3D veri dosyalarinin uzantilari (tam surum, Spear of Destiny, shareware). */
    static final String[] WOLF_EXT = {"wl6", "sod", "sdm", "wl1", "n3d"};

    /** Oyunu acan dosya: VSWAP.* (motor, ayni klasordeki diger dosyalari uzantisindan bulur). Yoksa null. */
    static File wolfMain(Context c) {
        java.util.List<File> all = wolfMains(c);
        return all.isEmpty() ? null : all.get(0);
    }

    /** Klasordeki tum oynanabilir oyunlar (ornegin hem Wolfenstein 3D hem Spear of Destiny). */
    static java.util.List<File> wolfMains(Context c) {
        java.util.List<File> out = new java.util.ArrayList<>();
        File[] fs = wolfDir(c).listFiles();
        if (fs == null) return out;
        for (String ext : WOLF_EXT)
            for (File f : fs)
                if (f.getName().equalsIgnoreCase("vswap." + ext)) out.add(f);
        return out;
    }

    /** VSWAP dosyasinin uzantisindan oyun adi. */
    static String wolfTitle(File vswap) {
        String n = vswap.getName().toLowerCase(java.util.Locale.ROOT);
        if (n.endsWith(".sod")) return "Spear of Destiny";
        if (n.endsWith(".sdm")) return "Spear of Destiny (demo)";
        if (n.endsWith(".wl1")) return "Wolfenstein 3D (shareware)";
        if (n.endsWith(".n3d")) return "Super 3-D Noah's Ark";
        return "Wolfenstein 3D";
    }

    static File systemDir(Context c) {
        return new File(c.getFilesDir(), "system");
    }

    /** Motorun son oyunda yazdigi hata kaydi (native host yazar, normal cikista silinir). */
    static File crashLog(Context c) {
        return new File(systemDir(c), "son_hata.txt");
    }

    static File saveDir(Context c) {
        return new File(c.getFilesDir(), "saves");
    }

    /** Motora verilen kayit klasoru. Quake 2 ayri tutulur: Quake 1 ve Quake 2'nin "rogue"
     *  paketleri ayni alt klasor adini kullanir, kayitlari ve ayarlari karismasin. */
    static File saveDir(Context c, String kind) {
        if (!KIND_QUAKE2.equals(kind)) return saveDir(c);
        File q2 = new File(saveDir(c), "q2");
        if (!q2.isDirectory()) {
            q2.mkdirs();
            File old = new File(saveDir(c), "baseq2"); // 0.10'da kayitlar burada duruyordu
            if (old.isDirectory()) old.renameTo(new File(q2, "baseq2"));
        }
        return q2;
    }

    static String corePath(Context c, String kind, String path) {
        String name;
        String p = path == null ? "" : path.toLowerCase(java.util.Locale.ROOT);
        switch (kind) {
            case KIND_QUAKE: name = "libtyrquake_libretro.so"; break;
            case KIND_QUAKE2:
                // Quake 2 ek paketlerinin oyun kodu ayri derlenmis motorlarda
                if (p.contains("/xatrix/")) name = "libvitaquake2_xatrix_libretro.so";
                else if (p.contains("/rogue/")) name = "libvitaquake2_rogue_libretro.so";
                else name = "libvitaquake2_libretro.so";
                break;
            case KIND_WOLF: name = "libecwolf_libretro.so"; break;
            default: name = "libprboom_libretro.so";
        }
        return c.getApplicationInfo().nativeLibraryDir + "/" + name;
    }

    static boolean quakeInstalled(Context c) {
        return quakePak0(c).isFile();
    }

    /** Ilk acilista: motorun kendi veri dosyasini ve gomulu Freedoom'u hazirlar. */
    static void ensureAssets(Context c) throws IOException {
        systemDir(c).mkdirs();
        new File(systemDir(c), "prboom").mkdirs();
        saveDir(c).mkdirs();
        doomDir(c).mkdirs();
        wolfDir(c).mkdirs();

        AssetManager am = c.getAssets();
        copyAssetIfMissing(am, "prboom.wad", new File(systemDir(c), "prboom.wad"));
        copyAssetIfMissing(am, "prboom.wad", new File(systemDir(c), "prboom/prboom.wad"));
        for (String w : BUNDLED_WADS) copyAssetIfMissing(am, w, new File(doomDir(c), w));
    }

    private static void copyAssetIfMissing(AssetManager am, String asset, File out) throws IOException {
        if (out.isFile() && out.length() > 0) return;
        File tmp = new File(out.getPath() + ".tmp");
        try (InputStream in = am.open(asset); OutputStream os = new FileOutputStream(tmp)) {
            copy(in, os);
        }
        if (!tmp.renameTo(out)) throw new IOException("rename failed: " + out);
    }

    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[256 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
    }
}
