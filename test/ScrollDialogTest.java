import com.moddingtools.patcher.ScrollTopModel;
import com.moddingtools.patcher.ThemeManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Harness host untuk perbaikan scroll + tema dialog v4.8 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -cp $AJ -d build/test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     src/com/moddingtools/patcher/ScrollTopModel.java \
 *     build/gen/com/moddingtools/patcher/R.java test/ScrollDialogTest.java
 *   java -cp build/test-classes:$AJ ScrollDialogTest
 *
 * Latar (laporan user 2026-12-11 + foto):
 *  (A) Dialog Tema terlalu tinggi (mode + 6 aksen + custom + 7 efek +
 *      suara + Tes Efek + Simpan) tanpa ScrollView — fitur bawah terpotong
 *      di layar realme XT.
 *  (B) Menu bar (drawerPanel) LinearLayout polos tanpa ScrollView — item
 *      bawah (About, Tutup Menu) bisa terpotong di layar pendek.
 *  (C) Tombol scroll-ke-atas (↑) melayang di tiap fitur, seperti tombol
 *      scroll di aplikasi chat (foto 1000719933_16_xp0e.jpg) tapi panah
 *      ke ATAS — ketuk -> langsung instant ke atas.
 *  (D) Dialog Bahasa + About memakai AlertDialog sistem yang SELALU putih
 *      di tema Gelap (foto 1000719934_17_crbo.jpg: aplikasi Gelap, dialog
 *      "Pilih Bahasa" putih).
 *
 * Yang diuji:
 *  (A) STATIS — showThemeDialog membungkus root dalam ScrollView sebelum
 *      setView; tidak ada lagi setView(root) di method itu.
 *  (B) STATIS XML — drawerPanel berisi ScrollView; header (judul + versi)
 *      tetap di luar/di atas ScrollView; kesepuluh ID item + 3 divider
 *      tetap ada di dalam ScrollView.
 *  (C) MODEL (ScrollTopModel) — ambang 120dp; ScrollView tampil hanya bila
 *      scrollY > ambang dan drawer tertutup; ListView tampil bila bukan
 *      baris pertama / baris pertama terpotong, dan drawer tertutup.
 *      STATIS — btnScrollTop ada di XML (tombol, teks ↑, kanan-bawah,
 *      GONE); MainActivity: init/update/scroll-to-top + scrollTo(0,0) +
 *      setSelection(0) instant + disembunyikan di showScreen/openDrawer +
 *      bentuk oval aksen + panah putih di styleScrollTopButton.
 *  (D) STATIS — showLanguageDialog membangun RadioButton custom
 *      (tint aksen, teks tema) + tetap memanggil setAppLanguage;
 *      setSingleChoiceItems sistem TIDAK dipakai lagi; showAboutDialog
 *      membangun TextView custom + tetap memuat Pembuat/versi/tanggal;
 *      kedua dialog memanggil styleThemedDialog sesudah show;
 *      ThemeManager.dialogBackground memakai permukaan tema.
 *  (E) VERSI — AndroidManifest.xml 41/4.10 + flag build.sh 41/4.10.
 */
public class ScrollDialogTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    /** Potongan source di antara dua penanda (awal method s.d. penanda akhir). */
    static String between(String src, String start, String end) {
        int a = src.indexOf(start);
        if (a < 0) return "";
        int b = src.indexOf(end, a + start.length());
        if (b < 0) return src.substring(a);
        return src.substring(a, b);
    }

    public static void main(String[] args) throws Exception {
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        String xml = read("res/layout/activity_main.xml");
        String tm = read("src/com/moddingtools/patcher/ThemeManager.java");
        String model = read("src/com/moddingtools/patcher/ScrollTopModel.java");
        String man = read("AndroidManifest.xml");
        String buildSh = read("build.sh");

        // ---------- (A) dialog Tema bisa di-scroll ----------
        String themeDlg = between(main, "public void showThemeDialog()",
                "Callback sekali pakai");
        check(themeDlg.contains("new ScrollView(this)"),
                "A: showThemeDialog membuat ScrollView");
        check(themeDlg.contains("scTheme.addView(root)"),
                "A: ScrollView membungkus root dialog Tema");
        check(themeDlg.contains(".setView(scTheme)"),
                "A: dialog Tema memakai setView(scTheme)");
        check(!themeDlg.contains(".setView(root)"),
                "A: tidak ada lagi setView(root) di dialog Tema");
        check(themeDlg.contains("setOnDismissListener"),
                "A: dialog Tema memasang OnDismissListener (kembalikan tombol ↑)");

        // ---------- (B) menu bar (drawer) bisa di-scroll ----------
        int panel = xml.indexOf("android:id=\"@+id/drawerPanel\"");
        int scrollStart = xml.indexOf("<ScrollView", panel);
        int scrollEnd = xml.indexOf("</ScrollView>", scrollStart);
        check(panel >= 0 && scrollStart > panel,
                "B: drawerPanel berisi ScrollView");
        int titleIdx = xml.indexOf("android:id=\"@+id/tvDrawerTitle\"");
        int versionIdx = xml.indexOf("android:id=\"@+id/tvDrawerVersion\"");
        check(titleIdx > panel && titleIdx < scrollStart
                        && versionIdx > panel && versionIdx < scrollStart,
                "B: header drawer (judul + versi) tetap di atas ScrollView");
        String[] drawerIds = {"drawerItemHome", "drawerItemLibil2cpp", "drawerItemDex",
                "drawerItemProtector", "drawerItemBlankMessage", "drawerItemApkExtractor",
                "drawerItemLanguage", "drawerItemTheme", "drawerItemAbout",
                "drawerItemClose", "drawerDivider", "drawerDivider2", "drawerDivider3"};
        for (String id : drawerIds) {
            int i = xml.indexOf("android:id=\"@+id/" + id + "\"");
            check(i > scrollStart && i < scrollEnd,
                    "B: " + id + " tetap ada di dalam ScrollView drawer");
        }
        int panelEnd = xml.indexOf("</LinearLayout>", scrollEnd);
        check(scrollEnd > 0 && panelEnd > scrollEnd,
                "B: ScrollView ditutup sebelum drawerPanel ditutup");

        // ---------- (C) model tombol scroll-ke-atas ----------
        check(ScrollTopModel.THRESHOLD_DP == 120,
                "C: ambang tampil tombol = 120dp");
        check(ScrollTopModel.thresholdPx(2.0f) == 240,
                "C: thresholdPx(2.0) = 240");
        check(ScrollTopModel.thresholdPx(2.75f) == 330,
                "C: thresholdPx(2.75) = 330");
        check(!ScrollTopModel.shouldShowScrollView(0, 240, false),
                "C: ScrollView di atas -> tombol sembunyi");
        check(!ScrollTopModel.shouldShowScrollView(240, 240, false),
                "C: ScrollView tepat di ambang -> tombol sembunyi");
        check(ScrollTopModel.shouldShowScrollView(241, 240, false),
                "C: ScrollView lewat ambang -> tombol tampil");
        check(!ScrollTopModel.shouldShowScrollView(9999, 240, true),
                "C: ScrollView jauh + drawer terbuka -> tombol sembunyi");
        check(!ScrollTopModel.shouldShowListView(0, 0, false),
                "C: ListView baris pertama utuh -> tombol sembunyi");
        check(ScrollTopModel.shouldShowListView(0, -5, false),
                "C: ListView baris pertama terpotong -> tombol tampil");
        check(ScrollTopModel.shouldShowListView(1, 0, false),
                "C: ListView baris kedua -> tombol tampil");
        check(!ScrollTopModel.shouldShowListView(3, 0, true),
                "C: ListView digeser + drawer terbuka -> tombol sembunyi");

        // ---------- (C) wiring tombol di XML + MainActivity ----------
        int btn = xml.indexOf("android:id=\"@+id/btnScrollTop\"");
        check(btn >= 0, "C: btnScrollTop ada di layout");
        String btnXml = btn >= 0 ? xml.substring(btn, Math.min(xml.length(), btn + 600)) : "";
        check(btnXml.contains("android:text=\"↑\""),
                "C: tombol memakai panah ke atas (↑)");
        check(btnXml.contains("bottom|right") || btnXml.contains("right|bottom"),
                "C: tombol di kanan-bawah");
        check(btnXml.contains("android:visibility=\"gone\""),
                "C: tombol awalnya GONE");
        int overlay = xml.indexOf("android:id=\"@+id/drawerOverlay\"");
        check(btn >= 0 && overlay > btn,
                "C: tombol di bawah overlay drawer (drawer menutupinya)");
        check(main.contains("initScrollTopButton()"),
                "C: initScrollTopButton dipanggil di onCreate");
        check(main.contains("addOnScrollChangedListener"),
                "C: listener scroll dipasang ke ScrollView layar");
        check(main.contains("setOnScrollListener"),
                "C: listener scroll dipasang ke ListView extractor");
        check(main.contains("updateScrollTopButton()"),
                "C: updateScrollTopButton dipakai");
        check(main.contains("scrollActiveScreenToTop()"),
                "C: klik tombol memanggil scrollActiveScreenToTop");
        String scrollTop = between(main, "private void scrollActiveScreenToTop()",
                "Bentuk tombol");
        check(scrollTop.contains("sc.scrollTo(0, 0)"),
                "C: ScrollView kembali ke atas INSTANT (scrollTo, bukan smooth)");
        check(scrollTop.contains("lvApkApps.setSelection(0)"),
                "C: ListView extractor kembali ke atas (setSelection(0))");
        check(!scrollTop.contains("smoothScroll"),
                "C: tidak ada smoothScroll di jalur tombol ↑");
        check(main.contains("hideScrollTopButton()"),
                "C: tombol disembunyikan saat pindah layar / drawer / dialog");
        String styleBtn = between(main, "private void styleScrollTopButton()",
                "Ganti layar yang tampil");
        check(styleBtn.contains("GradientDrawable.OVAL"),
                "C: tombol berbentuk lingkaran (OVAL)");
        check(styleBtn.contains("d.setColor(t.accent)"),
                "C: lingkaran memakai warna aksen tema");
        check(styleBtn.contains("setTextColor(t.accentText)"),
                "C: panah memakai warna teks-atas-aksen tema");
        check(main.contains("styleScrollTopButton()"),
                "C: styleScrollTopButton dipanggil dari refreshTheme");
        check(model.contains("public final class ScrollTopModel"),
                "C: model murni ScrollTopModel ada");

        // ---------- (D) dialog Bahasa + About ikut tema ----------
        String langDlg = between(main, "public void showLanguageDialog()",
                "Tanggal/waktu fallback");
        check(langDlg.contains("new RadioButton(this)"),
                "D: dialog Bahasa membangun RadioButton custom");
        check(langDlg.contains("setButtonTintList"),
                "D: radio Bahasa di-tint warna aksen tema");
        check(langDlg.contains("setTextColor(t.textPrimary)"),
                "D: teks dialog Bahasa memakai warna tema");
        check(langDlg.contains("setAppLanguage(codes[idx])"),
                "D: pilih bahasa tetap memanggil setAppLanguage");
        check(!langDlg.contains("setSingleChoiceItems"),
                "D: setSingleChoiceItems sistem tidak dipakai lagi");
        check(langDlg.contains("styleThemedDialog(dlgRef[0])"),
                "D: dialog Bahasa diwarnai styleThemedDialog sesudah show");
        String aboutDlg = between(main, "public void showAboutDialog()",
                "samakan dialog dengan tema aktif");
        check(aboutDlg.contains("setTextColor(t.textPrimary)"),
                "D: teks dialog About memakai warna tema");
        check(aboutDlg.contains("R.string.about_maker"),
                "D: About tetap memuat Pembuat");
        check(aboutDlg.contains("R.string.about_version"),
                "D: About tetap memuat versi");
        check(aboutDlg.contains("R.string.about_build_date"),
                "D: About tetap memuat tanggal build");
        check(aboutDlg.contains("R.string.about_build_time"),
                "D: About tetap memuat waktu build");
        check(aboutDlg.contains("styleThemedDialog(dlg)"),
                "D: dialog About diwarnai styleThemedDialog sesudah show");
        check(!aboutDlg.contains(".setMessage(msg)"),
                "D: About tidak lagi memakai setMessage sistem");
        String styleDlg = between(main, "private void styleThemedDialog(",
                "tema (v1.8 bagian 1)");
        check(styleDlg.contains("dialogBackground(t)"),
                "D: styleThemedDialog memakai dialogBackground tema");
        check(styleDlg.contains("BUTTON_POSITIVE"),
                "D: styleThemedDialog mewarnai tombol positif");
        check(styleDlg.contains("BUTTON_NEGATIVE"),
                "D: styleThemedDialog mewarnai tombol negatif");
        check(styleDlg.contains("setTextColor(t.accent)"),
                "D: tombol dialog memakai warna aksen tema");
        check(tm.contains("public static Drawable dialogBackground(Theme t)"),
                "D: ThemeManager.dialogBackground ada");
        check(tm.contains("roundedBg(t.surface, 0, 0,"),
                "D: latar dialog = permukaan tema");

        // ---------- (E) versi ----------
        check(man.contains("android:versionCode=\"59\""),
                "E: manifest versionCode 41");
        check(man.contains("android:versionName=\"4.28\""),
                "E: manifest versionName 4.10");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"),
                "E: build.sh OUT_APK v4.10");
        check(buildSh.contains("--version-code 59 --version-name 4.28"),
                "E: build.sh flag link aapt2 41/4.10");

        System.out.println("ScrollDialogTest: " + checks + " cek, "
                + fails + " FAIL");
        if (fails == 0) System.out.println("ALL OK");
        if (fails > 0) System.exit(1);
    }
}
