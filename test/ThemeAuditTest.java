import com.moddingtools.patcher.ThemeManager;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Penjaga host v4.18 — TEMA AUTO-DETECT (aturan tetap user: fitur/menu/
 * dialog/popup BARU apa pun selalu berubah sesuai tema yang sedang
 * dipakai). Cermin TranslationAuditTest untuk bahasa.
 *
 * Yang dijaga:
 *  (A) TIDAK ADA konstruksi dialog/popup tanpa tema di luar
 *      ThemeManager.java: "new AlertDialog.Builder(", "new PopupMenu(",
 *      "new PopupWindow(", ".setItems(", ".setSingleChoiceItems(",
 *      ".setMultiChoiceItems(" (daftar sistem selalu putih di Gelap).
 *      Semua dialog wajib lewat helper ThemeManager
 *      (newThemedDialogBuilder / showThemedDialog /
 *      showThemedListDialog / newThemedPopupWindow).
 *  (B) Helper bertema ada + mewarnai jendela/tombol/isi dari tema aktif.
 *  (C) Perbaikan bug baris terpilih APK Extractor: refreshTheme()
 *      memanggil apkAdapter.notifyDataSetChanged() SETELAH
 *      styleApkTabs() — baris digambar ulang dengan tema aktif.
 *  (D) Kontras baris terpilih terbaca di Terang DAN Gelap (blend
 *      permukaan+aksen oranye 12% vs teks utama >= 4.5), sedangkan
 *      kombinasi BASI antar-tema (bug lama) kontrasnya < 2.
 *  (E) Menu ⋮ + Menyortir + Preferensi APK Extractor bertema; urutan
 *      menu tidak berubah; tab tetap ikut tema (styleApkTabs).
 *  (F) Versi 49/4.18.
 *
 * Dijalankan dengan JDK host (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -cp <android.jar> -d build/test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     build/gen/com/moddingtools/patcher/R.java test/ThemeAuditTest.java
 *   java -cp build/test-classes:<android.jar> ThemeAuditTest
 */
public class ThemeAuditTest {

    static int passed = 0;
    static int failed = 0;
    static List<String> failures = new ArrayList<String>();

    static void check(boolean ok, String name) {
        if (ok) {
            passed++;
            System.out.println("  OK   " + name);
        } else {
            failed++;
            failures.add(name);
            System.out.println("  FAIL " + name);
        }
    }

    static String read(String p) throws Exception {
        return new String(Files.readAllBytes(new File(p).toPath()),
                StandardCharsets.UTF_8);
    }

    /** Isi blok method bernama sig (sampai kurung tutup penyeimbang). */
    static String extractBlock(String code, String sig) {
        int start = code.indexOf(sig);
        if (start < 0) return "";
        int brace = code.indexOf('{', start);
        if (brace < 0) return "";
        int depth = 0;
        for (int i = brace; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return code.substring(start, i + 1);
            }
        }
        return "";
    }

    static void collectJava(File dir, List<File> out) {
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) collectJava(f, out);
            else if (f.getName().endsWith(".java")) out.add(f);
        }
    }

    /** Kontras WCAG dua warna ARGB. */
    static double contrast(int c1, int c2) {
        double l1 = luminance(c1), l2 = luminance(c2);
        double hi = Math.max(l1, l2), lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    static double luminance(int c) {
        double r = channel((c >> 16) & 0xFF);
        double g = channel((c >> 8) & 0xFF);
        double b = channel(c & 0xFF);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    static double channel(int v) {
        double s = v / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    public static void main(String[] args) throws Exception {
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        String tm = read("src/com/moddingtools/patcher/ThemeManager.java");
        String man = read("AndroidManifest.xml");
        String buildSh = read("build.sh");

        System.out.println("== (A) Tidak ada dialog/popup tanpa tema di luar ThemeManager ==");
        String[] forbidden = {
                "new AlertDialog.Builder(", "new PopupMenu(",
                "new PopupWindow(", ".setItems(", ".setSingleChoiceItems(",
                ".setMultiChoiceItems("};
        List<File> javaFiles = new ArrayList<File>();
        collectJava(new File("src"), javaFiles);
        check(javaFiles.size() > 30, "A: memindai " + javaFiles.size() + " file src");
        for (String pat : forbidden) {
            List<String> hits = new ArrayList<String>();
            for (File f : javaFiles) {
                if (f.getName().equals("ThemeManager.java")) continue;
                String code = read(f.getPath());
                if (code.contains(pat)) hits.add(f.getName());
            }
            check(hits.isEmpty(), "A: '" + pat + "' hanya di ThemeManager"
                    + (hits.isEmpty() ? "" : " — DITEMUKAN di " + hits));
        }
        check(tm.contains("return new AlertDialog.Builder(ctx);"),
                "A: konstruksi AlertDialog.Builder satu-satunya di helper");
        check(tm.contains("new PopupWindow(content, width, height, focusable)"),
                "A: konstruksi PopupWindow satu-satunya di helper");

        System.out.println("== (B) Helper dialog/menu/popup bertema ==");
        check(tm.contains("public static AlertDialog.Builder newThemedDialogBuilder(Context ctx)"),
                "B: ThemeManager.newThemedDialogBuilder ada");
        check(tm.contains("public static AlertDialog showThemedDialog(Context ctx, AlertDialog.Builder b)"),
                "B: ThemeManager.showThemedDialog ada");
        check(tm.contains("public static AlertDialog showThemedListDialog(Context ctx, String title,"),
                "B: ThemeManager.showThemedListDialog ada (pengganti setItems)");
        check(tm.contains("public static PopupWindow newThemedPopupWindow(Context ctx, View content,"),
                "B: ThemeManager.newThemedPopupWindow ada");
        String styleDlg = extractBlock(tm, "public static void styleDialog(AlertDialog dlg, Theme t)");
        check(styleDlg.contains("dialogBackground(t)"),
                "B: styleDialog latar jendela = permukaan tema");
        check(styleDlg.contains("BUTTON_POSITIVE") && styleDlg.contains("BUTTON_NEGATIVE")
                        && styleDlg.contains("BUTTON_NEUTRAL"),
                "B: styleDialog mewarnai ketiga tombol dialog");
        check(tm.contains("getCurrent(ctx)"),
                "B: helper membaca tema AKTIF (auto-detect Terang/Gelap/aksen/custom)");
        check(tm.contains("isThemeColor"),
                "B: isi yang sudah warna tema tidak ditimpa (teks sekunder aman)");
        check(main.contains("private void showThemedList(String title, String[] items, int checked,"),
                "B: MainActivity.showThemedList (wrapper + tombol scroll)");

        System.out.println("== (C) refreshTheme menggambar ulang baris APK Extractor ==");
        String refresh = extractBlock(main, "private void refreshTheme()");
        int iTabs = refresh.indexOf("styleApkTabs();");
        int iNotify = refresh.indexOf("if (apkAdapter != null) apkAdapter.notifyDataSetChanged();");
        check(iTabs >= 0, "C: refreshTheme memanggil styleApkTabs()");
        check(iNotify > iTabs,
                "C: refreshTheme notifyDataSetChanged adapter APK SETELAH styleApkTabs (perbaikan v4.18)");
        String getView = extractBlock(main, "public View getView(int position, View convertView, ViewGroup parent)");
        check(getView.contains("ThemeManager.getCurrent(MainActivity.this)"),
                "C: getView membaca tema aktif tiap baris dibangun");
        check(getView.contains("ThemeManager.blend(t.surface, t.accent, 0.12f)"),
                "C: latar baris terpilih = blend permukaan+aksen tema aktif");

        System.out.println("== (D) Kontras baris terpilih Terang vs Gelap ==");
        // Palet getCurrent: Terang permukaan F5F5F5 teks 212121 aksen
        // oranye F57C00; Gelap permukaan 1E1E1E teks F5F5F5 aksen FFB74D.
        int lightBg = ThemeManager.blend(0xFFF5F5F5, 0xFFF57C00, 0.12f);
        int darkBg = ThemeManager.blend(0xFF1E1E1E, 0xFFFFB74D, 0.12f);
        check(darkBg == 0xFF393024,
                "D: latar terpilih Gelap = 0xFF393024 (persis bukti foto bug)");
        double cLight = contrast(0xFF212121, lightBg);
        double cDark = contrast(0xFFF5F5F5, darkBg);
        check(cLight >= 4.5, "D: Terang teks gelap di latar peach terbaca (kontras "
                + String.format("%.2f", cLight) + " >= 4.5)");
        check(cDark >= 4.5, "D: Gelap teks terang di latar cokelat terbaca (kontras "
                + String.format("%.2f", cDark) + " >= 4.5)");
        double cStale1 = contrast(0xFF212121, darkBg);
        double cStale2 = contrast(0xFFF5F5F5, lightBg);
        check(cStale1 < 2.0, "D: basi Gelap->Terang tidak terbaca (kontras "
                + String.format("%.2f", cStale1) + " < 2, bug lama)");
        check(cStale2 < 2.0, "D: basi Terang->Gelap tidak terbaca (kontras "
                + String.format("%.2f", cStale2) + " < 2, bug lama simetris)");

        System.out.println("== (E) Menu titik-tiga + Menyortir + Preferensi bertema ==");
        String menu = extractBlock(main, "private void showApkMenu()");
        check(menu.contains("showThemedList(null, items, -1,"),
                "E: menu titik-tiga memakai daftar bertema");
        int iSort = menu.indexOf("R.string.apk_menu_sort");
        int iSelect = menu.indexOf("pilihLabel,", iSort);
        int iAll = menu.indexOf("R.string.apk_menu_select_all");
        int iNone = menu.indexOf("R.string.apk_menu_deselect_all");
        int iPrefs = menu.indexOf("R.string.apk_menu_prefs");
        check(iSort >= 0 && iSort < iSelect && iSelect < iAll && iAll < iNone && iNone < iPrefs,
                "E: urutan menu tetap Menyortir/Pilih/Pilih Semua/Hapus Semua/Preferensi");
        String sort = extractBlock(main, "private void showApkSortDialog()");
        check(sort.contains("showThemedList(getString(R.string.apk_menu_sort), items, apkSort,"),
                "E: Menyortir bertema + tanda pilihan aktif apkSort");
        String prefs = extractBlock(main, "private void showApkPrefsDialog()");
        check(prefs.contains("styleThemedDialog(dlg);"),
                "E: Preferensi diwarnai tema sesudah show");
        String tabs = extractBlock(main, "private void styleApkTabs()");
        check(tabs.contains("t.accent") && tabs.contains("t.textSecondary"),
                "E: TAB Pengguna/Sistem tetap ikut tema (aksen vs sekunder)");
        String themeDlg = extractBlock(main, "public void showThemeDialog()");
        check(themeDlg.contains("styleThemedDialog(dlgRef[0]);"),
                "E: dialog Tema ikut tema aktif");
        String customDlg = extractBlock(main, "public void showCustomColorDialog(");
        check(customDlg.contains("styleThemedDialog(dlg);"),
                "E: editor warna custom ikut tema aktif");
        String colorDlg = extractBlock(main, "public void showColorEditDialog(");
        check(colorDlg.contains("styleThemedDialog(dlgRef[0]);"),
                "E: editor satu warna ikut tema aktif");

        System.out.println("== (F) Versi ==");
        check(man.contains("android:versionCode=\"59\""), "F: manifest versionCode 49");
        check(man.contains("android:versionName=\"4.28\""), "F: manifest versionName 4.18");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"),
                "F: build.sh OUT_APK v4.18");
        check(buildSh.contains("--version-code 59 --version-name 4.28"),
                "F: build.sh flag link 49/4.18");

        System.out.println();
        if (failed > 0) {
            System.out.println("ThemeAuditTest: FAIL (" + failed + " gagal, "
                    + passed + " lolos) " + failures);
            System.exit(1);
        }
        System.out.println("ThemeAuditTest: ALL OK (" + passed + " cek)");
    }
}
