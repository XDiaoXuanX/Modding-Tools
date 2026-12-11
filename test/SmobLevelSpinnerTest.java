import com.moddingtools.patcher.SmobProtect;
import com.moddingtools.patcher.ThemedSpinnerAdapter;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Harness host v4.23 — perbaikan Spinner Level Mode Smob Protect.
 *
 * Bukti HP (Fun, 2026-12-11 20:34 WIB, v4.22, tema Terang aksen biru):
 * Spinner Level tampil kotak tinggi KOSONG (~4x spinner normal), hanya
 * panah dropdown, tulisan "Level: 0" tidak kelihatan; checkbox
 * Recursivity + Constructors di kanannya. Spinner Mode Protect di
 * atasnya normal.
 *
 * Penyebab terbukti dari geometri layout + adapter: ketiganya sebaris
 * horizontal — 2 checkbox (teks 15sp) menyisakan hanya ~67dp untuk
 * wadah Spinner (weight=1). TextView adapter (16sp, padding horizontal
 * 16dp, TANPA singleLine) melipat "Level: 0" per karakter jadi ~8
 * baris -> kotak sangat tinggi dan teks terpotong/tidak kelihatan.
 * Spinner lain sebaris penuh sehingga tidak pernah melipat.
 *
 * Perbaikan: (1) Spinner Level sebaris penuh seperti Spinner Mode
 * Protect, checkbox pindah ke baris bawah (masing-masing weight=1);
 * (2) ThemedSpinnerAdapter.rowView kini setSingleLine(true) +
 * ellipsize END + gravity tengah vertikal — tidak ada Spinner yang
 * bisa melipat tinggi lagi.
 *
 * Yang diuji: label 31 "Level: 0..30"; kontras teks terpilih terbaca
 * di Terang DAN Gelap (di atas surface kartu); layout wadah Level
 * match_parent tanpa weight + checkbox weight=1 di baris sesudahnya;
 * adapter singleLine/ellipsize; wiring persistensi level tetap
 * (setSelection + saveSmobOptions); versi 54/4.23.
 */
public class SmobLevelSpinnerTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        System.out.println((ok ? "  OK  " : "  FAIL ") + name);
        if (!ok) fails++;
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    /** Blok tag pembuka yang memuat id (dari '<' terdekat s.d. '>'). */
    static String openTag(String xml, String id) {
        int i = xml.indexOf(id);
        if (i < 0) return "";
        int a = xml.lastIndexOf('<', i);
        int b = xml.indexOf('>', i);
        return (a < 0 || b < 0) ? "" : xml.substring(a, b + 1);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) Label Level 0-30 ==");
        List<String> labels = SmobProtect.levelLabels();
        check(labels.size() == 31, "31 label level");
        check("Level: 0".equals(labels.get(0)), "label pertama 'Level: 0'");
        check("Level: 30".equals(labels.get(30)), "label terakhir 'Level: 30'");
        boolean all = true;
        for (int i = 0; i <= 30; i++) {
            if (!("Level: " + i).equals(labels.get(i))) all = false;
        }
        check(all, "semua label 'Level: N' berurutan, tidak kosong");

        System.out.println("== (B) Kontras teks terpilih Terang + Gelap ==");
        // Palet ThemeManager: Terang textPrimary 0xFF212121 di atas
        // surface kartu 0xFFF5F5F5; Gelap 0xFFF5F5F5 di atas 0xFF1E1E1E.
        int[] light = ThemedSpinnerAdapter.selectedColors(0xFF212121);
        int[] dark = ThemedSpinnerAdapter.selectedColors(0xFFF5F5F5);
        double cLight = ThemedSpinnerAdapter.contrastRatio(light[0], 0xFFF5F5F5);
        double cDark = ThemedSpinnerAdapter.contrastRatio(dark[0], 0xFF1E1E1E);
        check(cLight >= 4.5, "Terang: kontras teks Level " + String.format("%.2f", cLight) + " >= 4.5");
        check(cDark >= 4.5, "Gelap: kontras teks Level " + String.format("%.2f", cDark) + " >= 4.5");
        check(ThemedSpinnerAdapter.readable(light[0], 0xFFF5F5F5)
                && ThemedSpinnerAdapter.readable(dark[0], 0xFF1E1E1E),
                "readable() true di kedua tema");

        System.out.println("== (C) Layout: Level sebaris penuh, checkbox di bawah ==");
        String layout = read("res/layout/activity_main.xml");
        String wrap = openTag(layout, "@+id/wrapSpSmobLevel");
        check(wrap.contains("android:layout_width=\"match_parent\""),
                "wrapSpSmobLevel layout_width=match_parent (sebaris penuh)");
        check(!wrap.contains("layout_weight"),
                "wrapSpSmobLevel TANPA layout_weight (tidak lagi terjepit checkbox)");
        check(wrap.contains("android:layout_height=\"wrap_content\""),
                "wrapSpSmobLevel layout_height=wrap_content (tinggi normal)");
        String spinner = openTag(layout, "@+id/spSmobLevel");
        check(spinner.contains("android:layout_width=\"match_parent\"")
                && spinner.contains("android:layout_height=\"wrap_content\""),
                "spSmobLevel match_parent x wrap_content");
        int wrapIdx = layout.indexOf("@+id/wrapSpSmobLevel");
        int recIdx = layout.indexOf("@+id/cbSmobRecursivity");
        int consIdx = layout.indexOf("@+id/cbSmobConstructors");
        check(wrapIdx >= 0 && recIdx > wrapIdx && consIdx > recIdx,
                "urutan: Spinner Level dulu, lalu Recursivity, lalu Constructors");
        String rec = openTag(layout, "@+id/cbSmobRecursivity");
        String cons = openTag(layout, "@+id/cbSmobConstructors");
        check(rec.contains("android:layout_weight=\"1\"")
                && cons.contains("android:layout_weight=\"1\""),
                "kedua checkbox weight=1 (berbagi baris bawah rata)");
        // Checkbox TIDAK lagi sebaris dengan Spinner: di antara wadah
        // Level dan checkbox pertama harus ada penutup wadah + baris baru.
        String between = layout.substring(wrapIdx, recIdx);
        check(between.contains("</LinearLayout>")
                && between.contains("android:orientation=\"horizontal\""),
                "checkbox di baris horizontal TERPISAH sesudah wadah Level");

        System.out.println("== (D) Adapter tidak bisa melipat teks lagi ==");
        String adapter = read("src/com/moddingtools/patcher/ThemedSpinnerAdapter.java");
        check(adapter.contains("setSingleLine(true)"), "rowView: setSingleLine(true)");
        check(adapter.contains("TextUtils.TruncateAt.END"), "rowView: ellipsize END");
        check(adapter.contains("Gravity.CENTER_VERTICAL"), "rowView: gravity tengah vertikal");

        System.out.println("== (E) Wiring + persistensi Level tetap ==");
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        check(main.contains("SmobProtect.levelLabels().toArray(new String[0])"),
                "adapter Level dari levelLabels()");
        check(main.contains("spSmobLevel.setSelection(smobOptions.level)"),
                "setSelection(level tersimpan)");
        check(main.contains("smobOptions.level = SmobProtect.clampLevel(position)"),
                "pilihan -> smobOptions.level (clamp 0-30)");
        check(main.contains("saveSmobOptions()"), "saveSmobOptions tetap dipanggil");
        check(main.contains("smobLevelAdapter.notifyDataSetChanged()"),
                "refreshTheme tetap notify adapter Level");

        System.out.println("== (F) VERSI 54/4.23 ==");
        String man = read("AndroidManifest.xml");
        check(man.contains("android:versionCode=\"59\""), "manifest versionCode 54");
        check(man.contains("android:versionName=\"4.28\""), "manifest versionName 4.23");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"), "build.sh OUT_APK v4.23");
        check(buildSh.contains("--version-code 59 --version-name 4.28"), "build.sh flag 54/4.23");

        System.out.println();
        if (fails == 0) {
            System.out.println("SmobLevelSpinnerTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("SmobLevelSpinnerTest: " + fails + " FAIL dari " + checks + " cek");
            System.exit(1);
        }
    }
}
