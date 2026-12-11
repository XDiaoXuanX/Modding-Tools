package com.moddingtools.patcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

/**
 * Mesin tema v1.8 — Java murni, tanpa library.
 *
 * Model: mode (TERANG / GELAP) x warna aksen (6 pilihan), DITAMBAH mode
 * CUSTOM (bagian 2): bila aktif, keenam warna (latar, permukaan, teks
 * utama, teks sekunder, aksen/tombol, teks tombol) dibaca dari nilai ARGB
 * bebas yang tersimpan (kunci theme_custom_*), bukan dari preset. Yang
 * dikelola: latar aplikasi, permukaan (top bar, panel drawer, area log),
 * teks utama, teks sekunder, warna tombol (aksen), teks tombol, dan warna
 * tombol nonaktif. Pilihan tersimpan di SharedPreferences "app_prefs"
 * (sama seperti bahasa v1.7) dan bertahan setelah restart.
 *
 * Penerapan: applyTheme() berjalan REKURSIF di hierarki view dan mewarnai
 * berdasarkan JENIS view — jadi semua layar ikut berubah tanpa mengubah
 * layout XML. Dialog/menu/popup: sejak v4.18 SEMUA wajib lewat helper
 * bertema di kelas ini (newThemedDialogBuilder / showThemedDialog /
 * showThemedListDialog / newThemedPopupWindow) supaya otomatis mengikuti
 * tema aktif (aturan tetap user: fitur/menu baru selalu ikut tema yang
 * sedang dipakai). Penjaga host ThemeAuditTest GAGAL bila ada konstruksi
 * dialog/popup tanpa tema di luar kelas ini. Toast sistem tidak disentuh.
 * Popup dropdown Spinner DIWARNAI sejak v2.0 lewat
 * ThemedSpinnerAdapter (bukan lagi tema sistem).
 *
 * Aturan tombol nonaktif: tombol yang disabled SELALU memakai warna redup
 * (disabledBg/disabledText), bukan warna aksen — supaya tetap terlihat
 * nonaktif. Setiap perubahan setEnabled() harus diikuti restyle: pakai
 * setEnabledOnUi() di MainActivity (sudah di-hook) atau styleView().
 */
public final class ThemeManager {

    public static final String PREFS_APP = "app_prefs";
    public static final String KEY_MODE = "theme_mode";
    public static final String KEY_ACCENT = "theme_accent";

    /** Mode custom (bagian 2): bila true, warna dibaca dari kunci custom di bawah. */
    public static final String KEY_CUSTOM = "theme_custom_enabled";
    public static final String KEY_C_BG = "theme_custom_bg";
    public static final String KEY_C_SURFACE = "theme_custom_surface";
    public static final String KEY_C_TEXT = "theme_custom_text_primary";
    public static final String KEY_C_TEXT2 = "theme_custom_text_secondary";
    public static final String KEY_C_ACCENT = "theme_custom_accent";
    public static final String KEY_C_ACCENT_TEXT = "theme_custom_accent_text";

    /** Urutan elemen warna custom: [latar, permukaan, teks utama, teks sekunder, aksen, teks tombol]. */
    public static final int CUSTOM_BG = 0;
    public static final int CUSTOM_SURFACE = 1;
    public static final int CUSTOM_TEXT = 2;
    public static final int CUSTOM_TEXT2 = 3;
    public static final int CUSTOM_ACCENT = 4;
    public static final int CUSTOM_ACCENT_TEXT = 5;
    public static final int CUSTOM_COUNT = 6;

    /** Warna custom default = tema Terang + Biru. */
    public static final int[] DEFAULT_CUSTOM = {
            0xFFFFFFFF, // latar
            0xFFF5F5F5, // permukaan
            0xFF212121, // teks utama
            0xFF757575, // teks sekunder
            0xFF1976D2, // aksen
            0xFFFFFFFF};// teks tombol

    public static final String MODE_LIGHT = "light";
    public static final String MODE_DARK = "dark";
    public static final String DEFAULT_MODE = MODE_LIGHT;
    public static final String DEFAULT_ACCENT = "blue";

    /** Nama aksen, urutan tampil di dialog tema. */
    public static final String[] ACCENT_NAMES = {
            "blue", "green", "red", "purple", "orange", "pink"};

    private ThemeManager() {}

    /** Satu tema jadi: mode + aksen + semua warna turunan. */
    public static final class Theme {
        public final String mode;
        public final String accentName;
        public final boolean custom;
        public final int accent;
        public final int background;
        public final int surface;
        public final int textPrimary;
        public final int textSecondary;
        public final int accentText;
        public final int disabledBg;
        public final int disabledText;

        Theme(String mode, String accentName, int accent, int background, int surface,
              int textPrimary, int textSecondary, int accentText,
              int disabledBg, int disabledText) {
            this(mode, accentName, false, accent, background, surface,
                    textPrimary, textSecondary, accentText, disabledBg, disabledText);
        }

        Theme(String mode, String accentName, boolean custom, int accent, int background, int surface,
              int textPrimary, int textSecondary, int accentText,
              int disabledBg, int disabledText) {
            this.mode = mode;
            this.accentName = accentName;
            this.custom = custom;
            this.accent = accent;
            this.background = background;
            this.surface = surface;
            this.textPrimary = textPrimary;
            this.textSecondary = textSecondary;
            this.accentText = accentText;
            this.disabledBg = disabledBg;
            this.disabledText = disabledText;
        }

        public boolean isDark() { return MODE_DARK.equals(mode); }
        public boolean isCustom() { return custom; }
    }

    /** Warna aksen: [terang, gelap]. Versi gelap lebih cerah supaya kontras di latar gelap. */
    private static int accentColor(String name, boolean dark) {
        if ("green".equals(name)) return dark ? 0xFF81C784 : 0xFF388E3C;
        if ("red".equals(name)) return dark ? 0xFFEF5350 : 0xFFD32F2F;
        if ("purple".equals(name)) return dark ? 0xFFBA68C8 : 0xFF7B1FA2;
        if ("orange".equals(name)) return dark ? 0xFFFFB74D : 0xFFF57C00;
        if ("pink".equals(name)) return dark ? 0xFFF06292 : 0xFFC2185B;
        return dark ? 0xFF64B5F6 : 0xFF1976D2; // blue (default)
    }

    private static boolean validAccent(String name) {
        for (String n : ACCENT_NAMES) if (n.equals(name)) return true;
        return false;
    }

    /** Efek animasi v4.2 (bagian Tema): pilihan tersimpan di "app_prefs". */
    public static final String KEY_EFFECT = "theme_effect";
    public static final String KEY_EFFECT_SOUND = "theme_effect_sound";
    public static final String EFFECT_OFF = "mati";
    public static final String EFFECT_SNOW = "salju";
    public static final String EFFECT_SAKURA = "sakura";
    public static final String EFFECT_BLOOD = "darah";
    public static final String EFFECT_WATER = "air";
    public static final String EFFECT_FIREWORK = "kembangapi";
    public static final String EFFECT_THUNDER = "petir";
    public static final String DEFAULT_EFFECT = EFFECT_OFF;
    /** Urutan tampil di dialog tema. */
    public static final String[] EFFECT_NAMES = {
            EFFECT_OFF, EFFECT_SNOW, EFFECT_SAKURA, EFFECT_BLOOD, EFFECT_WATER,
            EFFECT_FIREWORK, EFFECT_THUNDER};

    /** Apakah mode custom sedang aktif? */
    public static boolean isCustomEnabled(Context ctx) {
        try {
            return ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE)
                    .getBoolean(KEY_CUSTOM, false);
        } catch (Exception ignored) {
            return false;
        }
    }

    /** Keenam warna custom tersimpan (atau default bila belum pernah disimpan). */
    public static int[] getCustomColors(Context ctx) {
        int[] out = DEFAULT_CUSTOM.clone();
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE);
            out[CUSTOM_BG] = p.getInt(KEY_C_BG, DEFAULT_CUSTOM[CUSTOM_BG]);
            out[CUSTOM_SURFACE] = p.getInt(KEY_C_SURFACE, DEFAULT_CUSTOM[CUSTOM_SURFACE]);
            out[CUSTOM_TEXT] = p.getInt(KEY_C_TEXT, DEFAULT_CUSTOM[CUSTOM_TEXT]);
            out[CUSTOM_TEXT2] = p.getInt(KEY_C_TEXT2, DEFAULT_CUSTOM[CUSTOM_TEXT2]);
            out[CUSTOM_ACCENT] = p.getInt(KEY_C_ACCENT, DEFAULT_CUSTOM[CUSTOM_ACCENT]);
            out[CUSTOM_ACCENT_TEXT] = p.getInt(KEY_C_ACCENT_TEXT, DEFAULT_CUSTOM[CUSTOM_ACCENT_TEXT]);
        } catch (Exception ignored) {
        }
        return out;
    }

    /**
     * Simpan + aktifkan warna custom bebas. Warna tombol nonaktif diturunkan
     * dari permukaan/latar supaya tetap terlihat redup.
     */
    public static void saveCustom(Context ctx, int bg, int surface, int textPrimary,
                                  int textSecondary, int accent, int accentText) {
        try {
            ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE).edit()
                    .putBoolean(KEY_CUSTOM, true)
                    .putInt(KEY_C_BG, bg)
                    .putInt(KEY_C_SURFACE, surface)
                    .putInt(KEY_C_TEXT, textPrimary)
                    .putInt(KEY_C_TEXT2, textSecondary)
                    .putInt(KEY_C_ACCENT, accent)
                    .putInt(KEY_C_ACCENT_TEXT, accentText)
                    .apply();
        } catch (Exception ignored) {
        }
    }

    /** Matikan mode custom (kembali ke preset yang tersimpan). */
    public static void disableCustom(Context ctx) {
        try {
            ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE).edit()
                    .putBoolean(KEY_CUSTOM, false).apply();
        } catch (Exception ignored) {
        }
    }

    // ================= efek animasi + suara (v4.2) =================

    /** Nama efek tidak dikenal -> "mati" (aman). */
    public static boolean isValidEffect(String effect) {
        for (String e : EFFECT_NAMES) if (e.equals(effect)) return true;
        return false;
    }

    /** Efek animasi tersimpan (default: mati). */
    public static String getEffect(Context ctx) {
        try {
            String e = ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE)
                    .getString(KEY_EFFECT, DEFAULT_EFFECT);
            return isValidEffect(e) ? e : DEFAULT_EFFECT;
        } catch (Exception ignored) {
            return DEFAULT_EFFECT;
        }
    }

    /** Simpan pilihan efek animasi. */
    public static void saveEffect(Context ctx, String effect) {
        if (!isValidEffect(effect)) effect = DEFAULT_EFFECT;
        try {
            ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE).edit()
                    .putString(KEY_EFFECT, effect).apply();
        } catch (Exception ignored) {
        }
    }

    /** Apakah suara efek menyala? (default: MATI — supaya tidak mengejutkan.) */
    public static boolean isEffectSoundEnabled(Context ctx) {
        try {
            return ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE)
                    .getBoolean(KEY_EFFECT_SOUND, false);
        } catch (Exception ignored) {
            return false;
        }
    }

    /** Simpan toggle suara efek. */
    public static void saveEffectSound(Context ctx, boolean enabled) {
        try {
            ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE).edit()
                    .putBoolean(KEY_EFFECT_SOUND, enabled).apply();
        } catch (Exception ignored) {
        }
    }

    /** Reset efek animasi + suara ke default (dipakai tombol Reset tema). */
    public static void resetEffect(Context ctx) {
        try {
            ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE).edit()
                    .putString(KEY_EFFECT, DEFAULT_EFFECT)
                    .putBoolean(KEY_EFFECT_SOUND, false).apply();
        } catch (Exception ignored) {
        }
    }

    /** Tema saat ini dari SharedPreferences (default: Terang + Biru). */
    public static Theme getCurrent(Context ctx) {
        String mode = DEFAULT_MODE;
        String accentName = DEFAULT_ACCENT;
        boolean custom = false;
        int[] c = null;
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE);
            mode = p.getString(KEY_MODE, DEFAULT_MODE);
            accentName = p.getString(KEY_ACCENT, DEFAULT_ACCENT);
            custom = p.getBoolean(KEY_CUSTOM, false);
        } catch (Exception ignored) {
        }
        if (!MODE_DARK.equals(mode)) mode = MODE_LIGHT;
        if (!validAccent(accentName)) accentName = DEFAULT_ACCENT;
        if (custom) {
            c = getCustomColors(ctx);
            return new Theme(mode, "custom", true, c[CUSTOM_ACCENT],
                    c[CUSTOM_BG], c[CUSTOM_SURFACE],
                    c[CUSTOM_TEXT], c[CUSTOM_TEXT2], c[CUSTOM_ACCENT_TEXT],
                    blend(c[CUSTOM_SURFACE], c[CUSTOM_BG], 0.5f),
                    blend(c[CUSTOM_TEXT2], c[CUSTOM_BG], 0.5f));
        }
        boolean dark = MODE_DARK.equals(mode);
        int accent = accentColor(accentName, dark);
        if (dark) {
            return new Theme(mode, accentName, accent,
                    0xFF121212, // background
                    0xFF1E1E1E, // surface (top bar, drawer, area log)
                    0xFFF5F5F5, // teks utama
                    0xFFB0B0B0, // teks sekunder / hint
                    0xFF000000, // teks di atas tombol aksen (aksen gelap = cerah)
                    0xFF2C2C2C, // tombol nonaktif: latar
                    0xFF757575); // tombol nonaktif: teks
        }
        return new Theme(mode, accentName, accent,
                0xFFFFFFFF, // background
                0xFFF5F5F5, // surface
                0xFF212121, // teks utama
                0xFF757575, // teks sekunder / hint
                0xFFFFFFFF, // teks di atas tombol aksen
                0xFFE0E0E0, // tombol nonaktif: latar
                0xFF9E9E9E); // tombol nonaktif: teks
    }

    /** Simpan pilihan tema (mode + aksen). Memilih preset MEMATIKAN mode custom. */
    public static void save(Context ctx, String mode, String accentName) {
        if (!MODE_DARK.equals(mode)) mode = MODE_LIGHT;
        if (!validAccent(accentName)) accentName = DEFAULT_ACCENT;
        try {
            ctx.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE).edit()
                    .putString(KEY_MODE, mode)
                    .putString(KEY_ACCENT, accentName)
                    .putBoolean(KEY_CUSTOM, false)
                    .apply();
        } catch (Exception ignored) {
        }
    }

    /** Kembalikan ke default (Terang + Biru, mode custom mati). */
    public static void resetToDefault(Context ctx) {
        save(ctx, DEFAULT_MODE, DEFAULT_ACCENT);
    }

    // ================= helper warna (Java murni, bisa diuji di host) =================

    /**
     * Parse "#RRGGBB" atau "RRGGBB" (juga "#AARRGGBB") jadi ARGB int.
     * Return null bila format tidak valid.
     */
    public static Integer parseHex(String s) {
        if (s == null) return null;
        String h = s.trim();
        if (h.startsWith("#")) h = h.substring(1);
        if (h.length() != 6 && h.length() != 8) return null;
        for (int i = 0; i < h.length(); i++) {
            char ch = h.charAt(i);
            boolean ok = (ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f') || (ch >= 'A' && ch <= 'F');
            if (!ok) return null;
        }
        try {
            long v = Long.parseLong(h, 16);
            if (h.length() == 6) v |= 0xFF000000L;
            return (int) v;
        } catch (Exception e) {
            return null;
        }
    }

    /** ARGB int -> "#RRGGBB" (alpha dibuang, picker selalu opaque). */
    public static String toHex(int color) {
        return String.format("#%06X", color & 0x00FFFFFF);
    }

    /**
     * Campur dua warna: ratio 0 = warna `from` utuh, 1 = warna `to` utuh.
     * Alpha hasil selalu opaque.
     */
    public static int blend(int from, int to, float ratio) {
        float r = ratio < 0f ? 0f : (ratio > 1f ? 1f : ratio);
        int fr = (from >> 16) & 0xFF, fg = (from >> 8) & 0xFF, fb = from & 0xFF;
        int tr = (to >> 16) & 0xFF, tg = (to >> 8) & 0xFF, tb = to & 0xFF;
        int rr = (int) (fr + (tr - fr) * r + 0.5f);
        int gg = (int) (fg + (tg - fg) * r + 0.5f);
        int bb = (int) (fb + (tb - fb) * r + 0.5f);
        return 0xFF000000 | (rr << 16) | (gg << 8) | bb;
    }

    // ================= gaya visual v3.4 (kartu + tombol + log) =================
    // SEMUA warna di sini berasal dari Theme (permukaan/teks/aksen) — TIDAK
    // ADA warna hardcode. Helper static murni supaya bisa diuji di host.

    /** Kartu seksi di ketiga layar + kartu progres + wadah Spinner. */
    private static final int[] CARD_VIEW_IDS = {
            R.id.cardProgress,
            R.id.cardHomeHeader,
            R.id.cardLibHeader, R.id.cardStep1, R.id.cardF1, R.id.cardF1b,
            R.id.cardF2, R.id.cardF3, R.id.cardF45, R.id.cardLibLog,
            R.id.cardDexHeader, R.id.cardDexPerm, R.id.cardDexStep1, R.id.cardDexStep2,
            R.id.cardDexStep3, R.id.cardDexStepB, R.id.cardDexStepC, R.id.cardDexLog,
            R.id.cardProtHeader, R.id.cardProtPerm, R.id.cardProtStep1, R.id.cardProtStep2,
            R.id.cardProtStep3, R.id.cardProtStepB, R.id.cardProtStepC, R.id.cardProtLog,
            R.id.cardProtSmob, // v4.11: kartu pengaturan Mode Smob Protect
            R.id.cardBlankEmpty, R.id.cardBlankMultiplier, // v3.9: kartu Blank Message
            R.id.cardApkPerm, R.id.cardApkAction, R.id.cardApkLog, // v4.3/v4.26: APK Extractor
            R.id.cardToolHeader, R.id.cardToolPerm, R.id.cardToolStep1, R.id.cardToolStep2, // v4.12/v4.26: Tool Lain
            R.id.cardToolResult, R.id.cardToolLog,
            R.id.cardEditorHeader, R.id.cardEditorPerm, R.id.cardEditorStep1, // v4.15/v4.26: Editor APK
            R.id.cardEditorStep2, R.id.cardEditorResult, R.id.cardEditorLog,
            R.id.cardPowerHeader, R.id.cardPowerStep1, R.id.cardPowerStep2, // v4.16: Power
            R.id.cardStoragePerm, R.id.cardStorageHeader, R.id.cardStorageBrowser, R.id.cardStorageLimits, // v4.20/v4.26: Penyimpanan
            R.id.cardAsciiHeader, R.id.cardAsciiText, R.id.cardAsciiAscii, // v4.21: ASCII Converter
            R.id.cardAsciiBin, R.id.cardAsciiOct, R.id.cardAsciiHex,
            R.id.cardAsciiBase64, R.id.cardAsciiLimits,
            R.id.cardAntiHeader, R.id.cardAntiPerm, R.id.cardAntiPick, R.id.cardAntiResult, // v4.22/v4.26: Anti-Split
            R.id.cardAntiLimits, R.id.cardAntiLog,
            R.id.cardSplashHeader, R.id.cardSplashSetting, R.id.cardLogin, // v4.28: Splash
            R.id.wrapSpPatchType, R.id.wrapSpSignScheme, R.id.wrapSpDexSignScheme,
            R.id.wrapSpProtMode, R.id.wrapSpProtSignScheme, R.id.wrapSpSmobLevel};

    /** Baris kartu layar Beranda (v3.5): bisa diketuk — latar kartu
     * seperti kartu biasa, TAPI dengan varian tekan (sedikit ke aksen)
     * supaya ketukan terasa. BUKAN di CARD_VIEW_IDS (cabang kartu di
     * styleView memakai GradientDrawable tanpa varian tekan). */
    private static final int[] HOME_ROW_IDS = {
            R.id.cardHomeLibil2cpp, R.id.cardHomeDex, R.id.cardHomeProtector,
            R.id.cardHomeLanguage, R.id.cardHomeTheme, R.id.cardHomeAbout,
            R.id.cardHomeBlankMessage, // v3.9: baris Blank Message
            R.id.cardHomeApkExtractor, // v4.3: baris APK Extractor
            R.id.cardHomeToolLain, // v4.12: baris Tool Lain
            R.id.cardHomeEditor, // v4.15: baris Editor APK
            R.id.cardHomePower, // v4.16: baris Power
            R.id.cardHomeTransfer, // v4.19: baris Transfer Cepat
            R.id.cardHomeStorage, // v4.20: baris Penyimpanan
            R.id.cardHomeAscii, // v4.21: baris ASCII Converter
            R.id.cardHomeAntiSplit, // v4.22: baris Anti-Split
            R.id.cardHomeSplash}; // v4.28: baris Splash Setting

    /**
     * v4.0: item drawer yang membuka LAYAR (bisa jadi penanda aktif).
     * Urutan = urutan tampil di drawer (kelompok fitur). Item dialog
     * (Bahasa/Tema/About) dan Tutup Menu TIDAK di sini — mereka tidak
     * pernah jadi layar aktif, tapi tetap diwarnai pil yang sama lewat
     * styleDrawerItem(false) supaya umpan tekan + tipografi seragam.
     */
    public static final int[] DRAWER_SCREEN_ITEM_IDS = {
            R.id.drawerItemHome, R.id.drawerItemLibil2cpp, R.id.drawerItemDex,
            R.id.drawerItemProtector, R.id.drawerItemBlankMessage,
            R.id.drawerItemApkExtractor, // v4.3: APK Extractor
            R.id.drawerItemToolLain, // v4.12: Tool Lain
            R.id.drawerItemEditor, // v4.15: Editor APK
            R.id.drawerItemPower, // v4.16: Power
            R.id.drawerItemStorage, // v4.20: Penyimpanan
            R.id.drawerItemAscii, // v4.21: ASCII Converter
            R.id.drawerItemAntiSplit, // v4.22: Anti-Split
            R.id.drawerItemSplashSetting}; // v4.28: Splash Setting

    /** v4.0: SEMUA item drawer (layar + dialog + Tutup Menu). */
    public static final int[] DRAWER_ITEM_IDS = {
            R.id.drawerItemHome, R.id.drawerItemLibil2cpp, R.id.drawerItemDex,
            R.id.drawerItemProtector, R.id.drawerItemBlankMessage,
            R.id.drawerItemApkExtractor, // v4.3: APK Extractor
            R.id.drawerItemToolLain, // v4.12: Tool Lain
            R.id.drawerItemEditor, // v4.15: Editor APK
            R.id.drawerItemPower, // v4.16: Power
            R.id.drawerItemTransfer, // v4.19: Transfer Cepat (dialog)
            R.id.drawerItemStorage, // v4.20: Penyimpanan
            R.id.drawerItemAscii, // v4.21: ASCII Converter
            R.id.drawerItemAntiSplit, // v4.22: Anti-Split
            R.id.drawerItemLanguage, R.id.drawerItemTheme,
            R.id.drawerItemSplashSetting, // v4.28: Splash Setting
            R.id.drawerItemAbout,
            R.id.drawerItemClose};

    /** Tombol sekunder: aksi pendukung (bukan aksi utama langkahnya). */
    private static final int[] SECONDARY_BUTTON_IDS = {
            R.id.btnSkipFolderAccess, R.id.btnOpenFolder,
            R.id.btnOpenSystemInstaller, R.id.btnDexOpenSystemInstaller,
            R.id.btnExportOffsets, R.id.btnUseResult, R.id.btnPreviewPatch,
            R.id.btnBlankCopy, R.id.btnBlankMultCopy, // v3.9: tombol Salin Blank Message
            R.id.btnAsciiCopyText, R.id.btnAsciiCopyAscii, R.id.btnAsciiCopyBin, // v4.21
            R.id.btnAsciiCopyOct, R.id.btnAsciiCopyHex, R.id.btnAsciiCopyBase64,
            R.id.btnAntiSettings, R.id.btnAntiInstalled, R.id.btnAntiSave, // v4.22: Anti-Split
            R.id.btnSplashTest}; // v4.28: tes suara sambutan

    /** Teks sekunder: penjelasan/helper/info — lebih redup dari judul. */
    private static final int[] SECONDARY_TEXT_IDS = {
            R.id.tvAppSubtitle, R.id.tvPermNote, R.id.tvPermStatus,
            R.id.tvDexPermNote, R.id.tvDexPermStatus,
            R.id.tvProtPermNote, R.id.tvProtPermStatus,
            R.id.tvToolPermNote, R.id.tvToolPermStatus, // v4.26
            R.id.tvEditorPermNote, R.id.tvEditorPermStatus,
            R.id.tvApkPermNote, R.id.tvApkPermStatus,
            R.id.tvStoragePermNote, R.id.tvStoragePermStatus,
            R.id.tvAntiPermNote, R.id.tvAntiPermStatus,
            R.id.tvHomeSubtitle, R.id.tvHomeLibil2cppDesc, R.id.tvHomeDexDesc,
            R.id.tvHomeProtectorDesc, R.id.tvHomeLanguageDesc,
            R.id.tvHomeThemeDesc, R.id.tvHomeAboutDesc,
            R.id.tvHomeBlankMessageDesc, // v3.9: deskripsi baris Blank Message di Beranda
            R.id.tvHomeApkExtractorDesc, // v4.3: deskripsi baris APK Extractor di Beranda
            R.id.tvHomeToolLainDesc, // v4.12: deskripsi baris Tool Lain di Beranda
            R.id.tvHomeEditorDesc, // v4.15: deskripsi baris Editor APK
            R.id.tvHomePowerDesc, // v4.16: deskripsi baris Power
            R.id.tvHomeTransferDesc, // v4.19: deskripsi baris Transfer Cepat
            R.id.tvHomeStorageDesc, // v4.20: deskripsi baris Penyimpanan
            R.id.tvHomeAsciiDesc, // v4.21: deskripsi baris ASCII Converter
            R.id.tvHomeAntiSplitDesc, // v4.22: deskripsi baris Anti-Split
            R.id.tvHomeSplashDesc, R.id.tvSplashSettingDesc, // v4.28: Splash
            R.id.tvSplashPhraseHelp, R.id.tvLoginDesc, R.id.tvSplashLoading,
            R.id.tvAntiInstructions, R.id.tvAntiTarget, R.id.tvAntiStatus,
            R.id.tvAntiResult, R.id.tvAntiLimits,
            R.id.tvAsciiInstructions, R.id.tvAsciiLimits, R.id.tvAsciiStatus, // v4.21
            R.id.tvStorageInstructions, R.id.tvStorageLimits, // v4.20: Penyimpanan
            R.id.tvStorageBrowserCount, R.id.tvStorageBrowserEmpty,
            R.id.tvPowerInstructions, R.id.tvPowerStatus, // v4.16: Power
            R.id.tvPowerPermNote, R.id.tvPowerResult, R.id.tvPowerLimits,
            R.id.tvEditorInstructions, R.id.tvEditorTarget, // v4.15: Editor APK
            R.id.tvEditorResult, R.id.tvEditorLimits,
            R.id.tvToolInstructions, R.id.tvToolTarget, // v4.12: instruksi + target Tool Lain
            R.id.tvSmobDexList, // v4.13: daftar hasil scan folder Smob Protect
            R.id.tvToolResult, R.id.tvToolLimits, // v4.12: hasil + batas Tool Lain
            R.id.tvApkStatus, R.id.tvApkSelected, // v4.3: status + jumlah dipilih APK Extractor
            R.id.tvBlankEmptyInfo, R.id.tvBlankStatus, // v3.9: info + status Blank Message
            R.id.tvFeature1bDesc, R.id.tvSearchGate, R.id.tvFeature3Desc,
            R.id.tvFeature45Desc, R.id.tvHonestLimits,
            R.id.tvDexInstructions, R.id.tvDexStep2Desc, R.id.tvDexStep3Desc,
            R.id.tvDexLimits, R.id.tvProtInstructions, R.id.tvProtLimits,
            R.id.tvStepStatus, R.id.tvTopVersion, R.id.tvDrawerVersion,
            R.id.drawerItemClose,
            R.id.tvSignStatus, R.id.tvDexSignStatus, R.id.tvProtSignStatus,
            R.id.tvTarget, R.id.tvExtractInfo, R.id.tvExportInfo,
            R.id.tvFolderAccessInfo, R.id.tvResults, R.id.tvPatchPreview,
            R.id.tvDexTarget, R.id.tvDexExportInfo, R.id.tvDexZipInfo,
            R.id.tvDexRebuildInfo, R.id.tvDexResult,
            R.id.tvProtTarget, R.id.tvProtBuildInfo, R.id.tvProtResult, R.id.tvResult};

    /** Area log per layar (monospace, latar inset mengikuti tema). */
    private static final int[] LOG_VIEW_IDS = {
            R.id.tvLog, R.id.tvDexLog, R.id.tvProtLog, R.id.tvApkLog,
            R.id.tvToolLog, // v4.12: log Tool Lain
            R.id.tvEditorLog, // v4.15: log Editor APK
            R.id.tvAntiLog}; // v4.22: log Anti-Split

    private static boolean containsId(int[] ids, int id) {
        for (int i : ids) if (i == id) return true;
        return false;
    }

    public static boolean isCardView(int id) { return containsId(CARD_VIEW_IDS, id); }
    public static boolean isHomeRow(int id) { return containsId(HOME_ROW_IDS, id); }
    public static boolean isDrawerItem(int id) { return containsId(DRAWER_ITEM_IDS, id); }
    public static boolean isDrawerScreenItem(int id) { return containsId(DRAWER_SCREEN_ITEM_IDS, id); }
    public static boolean isSecondaryButton(int id) { return containsId(SECONDARY_BUTTON_IDS, id); }
    public static boolean isSecondaryText(int id) { return containsId(SECONDARY_TEXT_IDS, id); }
    public static boolean isLogView(int id) { return containsId(LOG_VIEW_IDS, id); }

    /** Warna kartu: {isi, garis tepi} — isi = surface tema, tepi = campuran halus. */
    public static int[] cardColors(int surface, int textPrimary) {
        return new int[]{surface, blend(surface, textPrimary, 0.15f)};
    }

    /** Warna tombol utama: {latar, teks}. */
    public static int[] primaryButtonColors(int accent, int accentText) {
        return new int[]{accent, accentText};
    }

    /** Warna tombol sekunder: {latar, garis tepi, teks}. */
    public static int[] secondaryButtonColors(int surface, int accent) {
        return new int[]{surface, accent, accent};
    }

    /** Warna area log: {teks, latar} — latar = background tema (efek inset di kartu). */
    public static int[] logColors(int textPrimary, int background) {
        return new int[]{textPrimary, background};
    }

    /** Warna pemisah drawer: campuran surface + teks (halus di Terang maupun Gelap). */
    public static int dividerColor(int surface, int textPrimary) {
        return blend(surface, textPrimary, 0.20f);
    }

    /** Sudut kartu/tombol/log (dp) — satu sumber supaya konsisten. */
    public static final float CARD_CORNER_DP = 12f;
    public static final float BUTTON_CORNER_DP = 10f;
    public static final float LOG_CORNER_DP = 8f;
    /** v4.0: sudut pil item drawer (lebih kecil dari kartu supaya terasa seperti baris menu). */
    public static final float DRAWER_CORNER_DP = 8f;

    /**
     * v4.0: warna pil item drawer — {isi pil, isi saat ditekan}.
     * Aktif: pil aksen lembut (surface dicampur aksen 12%) + varian
     * tekan 22%. Nonaktif: pil transparan + varian tekan 12% (supaya
     * ketukan tetap terasa). Semua warna berasal dari Theme — tanpa
     * literal warna.
     */
    public static int[] drawerItemColors(int surface, int accent, boolean active) {
        if (active) {
            return new int[]{blend(surface, accent, 0.12f), blend(surface, accent, 0.22f)};
        }
        return new int[]{0x00000000, blend(surface, accent, 0.12f)};
    }

    /**
     * v4.0: warna teks item drawer AKTIF. Di mode Gelap aksen dipakai
     * utuh (aksen gelap memang cerah); di mode Terang aksen digelapkan
     * 20% supaya terbaca di atas pil terang — aksen murni sebagai teks
     * di Terang terlalu rendah kontrasnya (oranye ~2.2, hijau ~3.5;
     * dihitung MenuTextPolishTest), sementara setelah digelapkan semua
     * 6 aksen >= 3.3. Ini trade-off yang sama seperti tombol sekunder
     * v3.4 (teks aksen) — bedanya di sini pil + tebal ikut menandai.
     */
    public static int drawerActiveTextColor(int accent, boolean dark) {
        return dark ? accent : blend(accent, 0xFF000000, 0.20f);
    }

    /**
     * v4.0: warnai SATU item drawer (pil membulat + umpan tekan +
     * warna/tebal teks). Dipanggil MainActivity.updateDrawerActiveItem()
     * — BUKAN dari styleView(), karena styleView() tidak tahu layar
     * aktif. Item Tutup Menu tetap memakai teks sekunder (redup).
     * Null-safe; tidak menyentuh fungsi/alur lain.
     */
    public static void styleDrawerItem(View v, Theme t, boolean active) {
        if (v == null || t == null) return;
        try {
            if (!(v instanceof TextView)) return;
            TextView tv = (TextView) v;
            int[] c = drawerItemColors(t.surface, t.accent, active);
            tv.setBackground(buttonBg(c[0], 0, 0, dpPx(v, DRAWER_CORNER_DP), c[1]));
            int textColor;
            if (v.getId() == R.id.drawerItemClose) {
                textColor = t.textSecondary;
            } else if (active) {
                textColor = drawerActiveTextColor(t.accent, t.isDark());
            } else {
                textColor = t.textPrimary;
            }
            tv.setTextColor(textColor);
            tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        } catch (Exception ignored) {
        }
    }

    private static int dpPx(View v, float dp) {
        float d = 1f;
        try {
            d = v.getContext().getResources().getDisplayMetrics().density;
        } catch (Exception ignored) {
        }
        return (int) (dp * d + 0.5f);
    }

    /** Persegi bersudut membulat; strokePx <= 0 berarti tanpa garis tepi. */
    private static GradientDrawable roundedBg(int fill, int stroke, int strokePx, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(radiusPx);
        g.setColor(fill);
        if (strokePx > 0) g.setStroke(strokePx, stroke);
        return g;
    }

    /** Latar jendela dialog (v4.8): permukaan tema bersudut membulat —
     *  dipakai dialog Bahasa + About supaya ikut mode Terang/Gelap
     *  (sebelumnya dialog sistem selalu putih di tema Gelap). */
    public static Drawable dialogBackground(Theme t) {
        float density = 1f;
        try {
            density = android.content.res.Resources.getSystem()
                    .getDisplayMetrics().density;
        } catch (Exception ignored) {
        }
        return roundedBg(t.surface, 0, 0, 16 * density);
    }

    // ================= dialog/menu/popup bertema (v4.18) =================
    // Aturan tetap: dialog/menu/popup BARU apa pun WAJIB dibuat lewat
    // helper di bawah ini — JANGAN new AlertDialog.Builder / PopupMenu /
    // PopupWindow langsung di tempat lain (ThemeAuditTest menjaga ini).
    // Warna dibaca dari tema aktif saat dialog dibuka, jadi Terang/Gelap/
    // aksen/custom selalu diikuti otomatis tanpa perbaikan per layar.

    /** Builder dialog bertema — satu-satunya tempat AlertDialog.Builder
     *  boleh dikonstruksi. Tampilkan lewat showThemedDialog() (atau
     *  create()+show()+styleDialog()) supaya jendelanya diwarnai. */
    public static AlertDialog.Builder newThemedDialogBuilder(Context ctx) {
        return new AlertDialog.Builder(ctx);
    }

    /** Buat + tampilkan + warnai dialog dari builder bertema. */
    public static AlertDialog showThemedDialog(Context ctx, AlertDialog.Builder b) {
        AlertDialog dlg = b.create();
        dlg.show();
        styleDialog(dlg, getCurrent(ctx));
        return dlg;
    }

    /**
     * Warnai dialog yang SUDAH tampil mengikuti tema: latar jendela
     * permukaan tema, tombol dialog warna aksen, dan isi dialog (judul,
     * pesan, label, radio/checkbox, EditText, tombol isi) yang masih
     * memakai warna sistem diganti warna tema. View yang SUDAH diwarnai
     * warna tema (mis. teks sekunder custom) TIDAK ditimpa.
     */
    public static void styleDialog(AlertDialog dlg, Theme t) {
        if (dlg == null || t == null) return;
        try {
            if (dlg.getWindow() != null) {
                dlg.getWindow().setBackgroundDrawable(dialogBackground(t));
                styleDialogContent(dlg.getWindow().getDecorView(), t, dlg);
            }
            Button p = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            if (p != null) p.setTextColor(t.accent);
            Button n = dlg.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (n != null) n.setTextColor(t.accent);
            Button nu = dlg.getButton(AlertDialog.BUTTON_NEUTRAL);
            if (nu != null) nu.setTextColor(t.accent);
        } catch (Exception ignored) {
        }
    }

    /** Apakah warna ini salah satu warna tema aktif (sudah diwarnai)? */
    private static boolean isThemeColor(int color, Theme t) {
        return color == t.textPrimary || color == t.textSecondary
                || color == t.accent || color == t.accentText
                || color == t.disabledText || color == t.background
                || color == t.surface;
    }

    /** Walk isi dialog: ganti warna teks sistem -> warna tema. */
    private static void styleDialogContent(View v, Theme t, AlertDialog dlg) {
        if (v == null) return;
        try {
            boolean isDialogButton = dlg != null
                    && (v == dlg.getButton(AlertDialog.BUTTON_POSITIVE)
                    || v == dlg.getButton(AlertDialog.BUTTON_NEGATIVE)
                    || v == dlg.getButton(AlertDialog.BUTTON_NEUTRAL));
            if (!isDialogButton) {
                if (v instanceof CompoundButton) {
                    // RadioButton/CheckBox (subclass Button — cek dulu).
                    CompoundButton cb = (CompoundButton) v;
                    if (!isThemeColor(cb.getCurrentTextColor(), t)) {
                        cb.setTextColor(t.textPrimary);
                    }
                    cb.setButtonTintList(ColorStateList.valueOf(t.accent));
                } else if (v instanceof EditText) {
                    EditText e = (EditText) v;
                    if (!isThemeColor(e.getCurrentTextColor(), t)) {
                        e.setTextColor(t.textPrimary);
                        e.setHintTextColor(t.textSecondary);
                    }
                } else if (v instanceof Button) {
                    Button b = (Button) v;
                    if (!isThemeColor(b.getCurrentTextColor(), t)) {
                        // Tombol isi dialog (mis. Pilih Folder/Ubah):
                        // gaya tombol utama tema.
                        b.setBackground(buttonBg(t.accent, 0, 0,
                                dpPx(b, BUTTON_CORNER_DP),
                                blend(t.accent, 0xFF000000, 0.15f)));
                        b.setTextColor(t.accentText);
                    }
                } else if (v instanceof SeekBar) {
                    SeekBar sb = (SeekBar) v;
                    sb.setProgressTintList(ColorStateList.valueOf(t.accent));
                    sb.setThumbTintList(ColorStateList.valueOf(t.accent));
                } else if (v instanceof TextView) {
                    TextView tv = (TextView) v;
                    if (!isThemeColor(tv.getCurrentTextColor(), t)) {
                        tv.setTextColor(t.textPrimary);
                    }
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    styleDialogContent(g.getChildAt(i), t, dlg);
                }
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Dialog daftar/menu bertema (pengganti setItems/setSingleChoiceItems
     * sistem yang selalu putih di tema Gelap — bug menu ⋮ APK Extractor
     * v4.8). checkedIndex >= 0 menandai pilihan aktif (✓ aksen + tebal);
     * -1 = menu biasa tanpa tanda. Klik baris menutup dialog lalu
     * memanggil listener (pola setItems sistem).
     */
    public static AlertDialog showThemedListDialog(Context ctx, String title,
            String[] items, int checkedIndex,
            final DialogInterface.OnClickListener listener) {
        final Theme t = getCurrent(ctx);
        float density = ctx.getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        if (title != null && title.length() > 0) {
            TextView tvTitle = new TextView(ctx);
            tvTitle.setText(title);
            tvTitle.setTextSize(18);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(t.textPrimary);
            tvTitle.setPadding(0, 0, 0, pad / 2);
            root.addView(tvTitle);
        }
        final AlertDialog[] dlgRef = new AlertDialog[1];
        if (items != null) {
            for (int i = 0; i < items.length; i++) {
                final int idx = i;
                boolean checked = idx == checkedIndex;
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, pad / 2, 0, pad / 2);
                row.setClickable(true);
                TextView tvCheck = new TextView(ctx);
                tvCheck.setText(checked ? "\u2713" : "");
                tvCheck.setTextSize(16);
                tvCheck.setTypeface(null, Typeface.BOLD);
                tvCheck.setTextColor(t.accent);
                tvCheck.setLayoutParams(new LinearLayout.LayoutParams(
                        (int) (28 * density + 0.5f),
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                row.addView(tvCheck);
                TextView tvItem = new TextView(ctx);
                tvItem.setText(items[i]);
                tvItem.setTextSize(16);
                tvItem.setTextColor(t.textPrimary);
                if (checked) tvItem.setTypeface(null, Typeface.BOLD);
                row.addView(tvItem);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                        if (listener != null) listener.onClick(dlgRef[0], idx);
                    }
                });
                root.addView(row);
            }
        }
        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(root);
        dlgRef[0] = showThemedDialog(ctx,
                newThemedDialogBuilder(ctx).setView(scroll));
        return dlgRef[0];
    }

    /** PopupWindow bertema — latar permukaan tema bersudut membulat.
     *  Isi popup tetap diwarnai pemanggil dari ThemeManager.getCurrent. */
    public static PopupWindow newThemedPopupWindow(Context ctx, View content,
            int width, int height, boolean focusable) {
        PopupWindow pw = new PopupWindow(content, width, height, focusable);
        pw.setBackgroundDrawable(dialogBackground(getCurrent(ctx)));
        pw.setElevation(8f);
        return pw;
    }

    /**
     * Latar tombol dengan umpan balik tekan: saat ditekan warnanya sedikit
     * lebih gelap (campuran ke hitam 15%). pressedFill == 0 berarti tanpa
     * varian tekan (dipakai tombol nonaktif).
     */
    private static Drawable buttonBg(int fill, int stroke, int strokePx, float radiusPx, int pressedFill) {
        if (pressedFill == 0) return roundedBg(fill, stroke, strokePx, radiusPx);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},
                roundedBg(pressedFill, stroke, strokePx, radiusPx));
        s.addState(new int[]{}, roundedBg(fill, stroke, strokePx, radiusPx));
        return s;
    }

    /** Terapkan tema saat ini ke SELURUH hierarki view activity.
     * Dipanggil di onCreate (setelah setContentView) dan onResume.
     */
    public static void applyTheme(Activity activity, View root) {
        if (activity == null || root == null) return;
        try {
            Theme t = getCurrent(activity);
            root.setBackgroundColor(t.background);
            walk(root, t);
        } catch (Exception ignored) {
        }
    }

    private static void walk(View v, Theme t) {
        if (v == null) return;
        styleView(v, t);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), t);
        }
    }

    /**
     * Warnai SATU view sesuai jenisnya (tanpa rekursi). Dipakai walk()
     * dan oleh MainActivity setelah setEnabled() berubah.
     *
     * v3.4: kartu seksi (sudut membulat, isi surface, garis tepi halus),
     * tombol utama vs sekunder (sekunder = isi surface + garis aksen),
     * teks sekunder (penjelasan/info lebih redup), area log ketiga layar
     * (latar = background tema — v3.3 tvDexLog/tvProtLog masih memakai
     * #EEEEEE hardcode dari XML sehingga di tema Gelap teks terang di
     * atas latar terang tidak terbaca; kini ikut tema), dan pemisah drawer.
     * Semua warna berasal dari Theme — tidak ada literal warna di sini
     * kecuali transparan (0x00000000) untuk tombol hamburger.
     */
    public static void styleView(View v, Theme t) {
        if (v == null || t == null) return;
        try {
            // Permukaan: top bar + panel drawer + area log.
            int id = v.getId();
            if (id == R.id.topBar || id == R.id.drawerPanel) {
                v.setBackgroundColor(t.surface);
            }
            // v3.5: baris kartu Beranda — latar kartu + varian tekan
            // (sedikit ke aksen) supaya ketukan terasa.
            if (isHomeRow(id)) {
                int[] c = cardColors(t.surface, t.textPrimary);
                v.setBackground(buttonBg(c[0], c[1], dpPx(v, 1), dpPx(v, CARD_CORNER_DP),
                        blend(c[0], t.accent, 0.12f)));
            } else if (isCardView(id)) {
                int[] c = cardColors(t.surface, t.textPrimary);
                v.setBackground(roundedBg(c[0], c[1], dpPx(v, 1), dpPx(v, CARD_CORNER_DP)));
            }
            // v3.4: pemisah drawer mengikuti tema (v4.0: + drawerDivider3).
            if (id == R.id.drawerDivider || id == R.id.drawerDivider2 || id == R.id.drawerDivider3) {
                v.setBackgroundColor(dividerColor(t.surface, t.textPrimary));
            }
            if (v instanceof CheckBox) {
                // v4.11: CheckBox adalah subclass Button — HARUS dicek
                // DULU, supaya tidak mendapat latar tombol. Teks utama,
                // latar transparan, kotak centang bawaan sistem.
                CheckBox cb = (CheckBox) v;
                cb.setTextColor(t.textPrimary);
                cb.setBackgroundColor(0x00000000);
            } else if (v instanceof Button) {
                Button b = (Button) v;
                if (id == R.id.btnMenu) {
                    // Tombol hamburger: tetap transparan, teks ikut tema.
                    b.setBackgroundColor(0x00000000);
                    b.setTextColor(t.textPrimary);
                } else if (!b.isEnabled()) {
                    b.setBackground(buttonBg(t.disabledBg, 0, 0, dpPx(v, BUTTON_CORNER_DP), 0));
                    b.setTextColor(t.disabledText);
                } else if (isSecondaryButton(id)) {
                    int[] c = secondaryButtonColors(t.surface, t.accent);
                    b.setBackground(buttonBg(c[0], c[1], dpPx(v, 1.5f), dpPx(v, BUTTON_CORNER_DP),
                            blend(c[0], t.accent, 0.12f)));
                    b.setTextColor(c[2]);
                } else {
                    b.setBackground(buttonBg(t.accent, 0, 0, dpPx(v, BUTTON_CORNER_DP),
                            blend(t.accent, 0xFF000000, 0.15f)));
                    b.setTextColor(t.accentText);
                }
            } else if (v instanceof EditText) {
                EditText e = (EditText) v;
                e.setTextColor(t.textPrimary);
                e.setHintTextColor(t.textSecondary);
            } else if (v instanceof Spinner) {
                // v2.0: baris Spinner diwarnai ThemedSpinnerAdapter
                // (getView/getDropDownView membaca tema aktif tiap gambar)
                // — bukan di sini, karena TextView-nya dibuat adapter.
            } else if (v instanceof TextView) {
                TextView tv = (TextView) v;
                if (isLogView(id)) {
                    // v3.4: ketiga log — teks utama di atas latar background
                    // tema (inset di dalam kartu), sudut membulat.
                    int[] c = logColors(t.textPrimary, t.background);
                    tv.setTextColor(c[0]);
                    tv.setBackground(roundedBg(c[1], 0, 0, dpPx(v, LOG_CORNER_DP)));
                } else if (isSecondaryText(id)) {
                    tv.setTextColor(t.textSecondary);
                } else {
                    tv.setTextColor(t.textPrimary);
                }
            } else if (v instanceof ProgressBar) {
                ProgressBar pb = (ProgressBar) v;
                Drawable d = pb.getProgressDrawable();
                if (d != null) d.setColorFilter(t.accent, PorterDuff.Mode.SRC_IN);
                Drawable ind = pb.getIndeterminateDrawable();
                if (ind != null) ind.setColorFilter(t.accent, PorterDuff.Mode.SRC_IN);
            }
            // View polos (divider, drawerOverlay, dll.) sengaja TIDAK
            // disentuh — overlay drawer harus tetap gelap transparan.
        } catch (Exception ignored) {
        }
    }
}
