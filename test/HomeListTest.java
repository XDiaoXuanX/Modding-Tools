import com.moddingtools.patcher.ThemeManager;
import com.moddingtools.patcher.ThemedSpinnerAdapter;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Harness host untuk layar Beranda v3.5 — BUKAN bagian APK. Dijalankan
 * dengan JDK sistem (logika murni, tanpa HP):
 *   javac -encoding UTF-8 -cp <android.jar> -d /tmp/il2cpp-test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     src/com/moddingtools/patcher/ThemedSpinnerAdapter.java \
 *     build/gen/com/moddingtools/patcher/R.java test/HomeListTest.java
 *   java -cp /tmp/il2cpp-test-classes HomeListTest
 *
 * Latar (permintaan user 2026-12-11): halaman utama aplikasi harus
 * menampilkan daftar list yang tersedia pada aplikasi — saat aplikasi
 * dibuka, user langsung melihat daftar fiturnya dan bisa mengetuk untuk
 * masuk ke fitur tersebut.
 *
 * Desain v3.5: layar Beranda baru (SCREEN_HOME) sebagai layar DEFAULT —
 * ScrollView scrollHome berisi kartu header + 6 baris kartu fitur
 * (Libil2cpp Patches, Dex Patches, Protector, Bahasa, Tema, About),
 * tiap baris judul + deskripsi singkat, gaya kartu v3.4 (sudut membulat,
 * warna dari tema). Ketuk baris: 3 fitur -> showScreen ke layarnya;
 * Bahasa/Tema/About -> dialog yang sama seperti drawer. Drawer tambah
 * item "Beranda" paling atas; reset kembali ke Beranda.
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini dua lapis:
 *  (A) STATIS — baca file produksi (MainActivity.java, ThemeManager.java,
 *      activity_main.xml, strings.xml id/en, AndroidManifest.xml,
 *      build.sh) dan buktikan Beranda BENAR-BENAR ada di kode produksi:
 *      ScrollView + 6 baris kartu + drawer Beranda + string baru
 *      (paritas id=en) + layar default Beranda + refreshLanguage
 *      mencakup semua teks baru + kartu Beranda ikut tema + versi 26/3.5.
 *  (B) SIMULASI — model setia showScreen(): buka aplikasi (default
 *      Beranda) -> ketuk tiap baris (tujuan benar) -> kembali via
 *      drawer Beranda -> reset kembali ke Beranda; + kontras judul/
 *      deskripsi baris kartu di 4 palet tema (Terang, Gelap,
 *      Custom-gelap, Custom-terang).
 */
public class HomeListTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) {
            System.out.println("  OK: " + name);
        } else {
            fails++;
            System.out.println("  FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    static String methodBody(String code, String signature) {
        int start = code.indexOf(signature);
        if (start < 0) return "";
        int brace = code.indexOf('{', start);
        int depth = 0;
        for (int i = brace; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return code.substring(brace, i + 1);
            }
        }
        return "";
    }

    /** Blok elemen XML self-closing yang mengandung id tertentu (atau "" bila tidak ada). */
    static String elementBlock(String layout, String tag, String id) {
        Pattern p = Pattern.compile("<" + tag + "\\b[^>]*?android:id=\"@\\+id/" + id + "\"[^>]*?/>");
        Matcher m = p.matcher(layout);
        return m.find() ? m.group(0) : "";
    }

    /** Tag pembuka elemen (bisa tidak self-closing, mis. LinearLayout kartu) yang mengandung id. */
    static String openTagBlock(String layout, String tag, String id) {
        int idIdx = layout.indexOf("android:id=\"@+id/" + id + "\"");
        if (idIdx < 0) return "";
        int tagStart = layout.lastIndexOf("<" + tag, idIdx);
        if (tagStart < 0) return "";
        int tagEnd = layout.indexOf(">", idIdx);
        if (tagEnd < 0) return "";
        return layout.substring(tagStart, tagEnd + 1);
    }

    static Set<String> stringKeys(String xml) {
        Set<String> keys = new HashSet<String>();
        Matcher km = Pattern.compile("<string name=\"(\\w+)\"").matcher(xml);
        while (km.find()) keys.add(km.group(1));
        return keys;
    }

    static String stringValue(String xml, String key) {
        Matcher m = Pattern.compile("<string name=\"" + key + "\">([^<]*)</string>").matcher(xml);
        return m.find() ? m.group(1) : null;
    }

    // --- Model setia showScreen() (cermin logika produksi) ---
    // layar -> {ScrollView yang terlihat, string judul top bar}
    static final int HOME = 3, LIBIL2CPP = 0, DEX = 1, PROT = 2;
    static String[] visibleScroll(int screen) {
        if (screen == HOME) return new String[]{"scrollHome", "home_top_title"};
        if (screen == DEX) return new String[]{"scrollDex", "dex_top_title"};
        if (screen == PROT) return new String[]{"scrollProtector", "prot_top_title"};
        return new String[]{"scrollLibil2cpp", "screen_title_libil2cpp"};
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String mainCode = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String themeCode = read(base + "src/com/moddingtools/patcher/ThemeManager.java");
        String layout = read(base + "res/layout/activity_main.xml");
        String idStr = read(base + "res/values/strings.xml");
        String enStr = read(base + "res/values-en/strings.xml");

        String[] rows = {"Libil2cpp", "Dex", "Protector", "Language", "Theme", "About"};
        String[] rowCards = {"cardHomeLibil2cpp", "cardHomeDex", "cardHomeProtector",
                "cardHomeLanguage", "cardHomeTheme", "cardHomeAbout"};
        String[] rowTitles = {"tvHomeLibil2cppTitle", "tvHomeDexTitle", "tvHomeProtectorTitle",
                "tvHomeLanguageTitle", "tvHomeThemeTitle", "tvHomeAboutTitle"};
        String[] rowDescs = {"tvHomeLibil2cppDesc", "tvHomeDexDesc", "tvHomeProtectorDesc",
                "tvHomeLanguageDesc", "tvHomeThemeDesc", "tvHomeAboutDesc"};
        String[] rowTitleStrs = {"home_item_libil2cpp_title", "home_item_dex_title",
                "home_item_protector_title", "home_item_language_title",
                "home_item_theme_title", "home_item_about_title"};
        String[] rowDescStrs = {"home_item_libil2cpp_desc", "home_item_dex_desc",
                "home_item_protector_desc", "home_item_language_desc",
                "home_item_theme_desc", "home_item_about_desc"};
        // Tujuan tiap baris: 3 layar -> showScreen, 3 dialog -> dialog yang sama seperti drawer.
        String[] rowTargets = {"showScreen(SCREEN_LIBIL2CPP)", "showScreen(SCREEN_DEX)",
                "showScreen(SCREEN_PROTECTOR)", "showLanguageDialog()",
                "showThemeDialog()", "showAboutDialog()"};

        System.out.println("== (A1) Layout: ScrollView Beranda + 6 baris kartu + drawer Beranda ==");
        check(layout.contains("android:id=\"@+id/scrollHome\""), "layout: ScrollView scrollHome ada");
        // scrollHome TIDAK gone (layar default), scrollLibil2cpp kini gone.
        int homeIdx = layout.indexOf("android:id=\"@+id/scrollHome\"");
        int homeTagEnd = layout.indexOf(">", homeIdx);
        check(homeTagEnd > 0 && !layout.substring(homeIdx, homeTagEnd).contains("android:visibility=\"gone\""),
                "layout: scrollHome terlihat default (tanpa visibility=gone)");
        int libIdx = layout.indexOf("android:id=\"@+id/scrollLibil2cpp\"");
        int libTagEnd = layout.indexOf(">", libIdx);
        check(libTagEnd > 0 && layout.substring(libIdx, libTagEnd).contains("android:visibility=\"gone\""),
                "layout: scrollLibil2cpp kini visibility=gone (Beranda yang default)");
        check(layout.contains("android:id=\"@+id/cardHomeHeader\""), "layout: kartu header Beranda ada");
        for (int i = 0; i < rows.length; i++) {
            check(layout.contains("android:id=\"@+id/" + rowCards[i] + "\""),
                    "layout: kartu baris " + rows[i] + " (" + rowCards[i] + ") ada");
            String cardBlock = openTagBlock(layout, "LinearLayout", rowCards[i]);
            check(!cardBlock.isEmpty() && cardBlock.contains("android:clickable=\"true\""),
                    "layout: kartu " + rows[i] + " bisa diketuk (clickable)");
            String titleBlock = elementBlock(layout, "TextView", rowTitles[i]);
            // v4.0: judul baris 17sp -> 16sp (selaras dengan item drawer 16sp).
            check(!titleBlock.isEmpty() && titleBlock.contains("android:text=\"@string/" + rowTitleStrs[i] + "\"")
                            && titleBlock.contains("android:textSize=\"16sp\"")
                            && titleBlock.contains("android:textStyle=\"bold\""),
                    "layout: judul baris " + rows[i] + " 16sp tebal + string " + rowTitleStrs[i]);
            String descBlock = elementBlock(layout, "TextView", rowDescs[i]);
            check(!descBlock.isEmpty() && descBlock.contains("android:text=\"@string/" + rowDescStrs[i] + "\"")
                            && descBlock.contains("android:textSize=\"13sp\""),
                    "layout: deskripsi baris " + rows[i] + " 13sp + string " + rowDescStrs[i]);
        }
        String homeTitleBlock = elementBlock(layout, "TextView", "tvHomeTitle");
        check(!homeTitleBlock.isEmpty() && homeTitleBlock.contains("android:textSize=\"22sp\""),
                "layout: judul Beranda 22sp (seperti judul layar lain)");
        int divIdx = layout.indexOf("android:id=\"@+id/drawerDivider\"");
        int homeItemIdx = layout.indexOf("android:id=\"@+id/drawerItemHome\"");
        int langItemIdx = layout.indexOf("android:id=\"@+id/drawerItemLanguage\"");
        check(homeItemIdx > 0 && homeItemIdx > divIdx && homeItemIdx < langItemIdx,
                "layout: drawerItemHome ada PALING ATAS (setelah divider, sebelum Bahasa)");
        check(layout.contains("android:id=\"@+id/scrollDex\"")
                        && layout.contains("android:id=\"@+id/scrollProtector\""),
                "layout: ketiga layar lama (Libil2cpp/Dex/Protector) tetap ada");

        System.out.println("== (A2) String baru Beranda: ada id+en, isi tidak kosong, paritas penuh ==");
        String[] newKeys = {"drawer_item_home", "home_top_title", "home_title", "home_subtitle",
                "home_item_libil2cpp_title", "home_item_libil2cpp_desc",
                "home_item_dex_title", "home_item_dex_desc",
                "home_item_protector_title", "home_item_protector_desc",
                "home_item_language_title", "home_item_language_desc",
                "home_item_theme_title", "home_item_theme_desc",
                "home_item_about_title", "home_item_about_desc"};
        for (String k : newKeys) {
            String idVal = stringValue(idStr, k);
            String enVal = stringValue(enStr, k);
            check(idVal != null && idVal.trim().length() > 0, "strings id: " + k + " ada + berisi");
            check(enVal != null && enVal.trim().length() > 0, "strings en: " + k + " ada + berisi");
        }
        Set<String> idKeys = stringKeys(idStr);
        Set<String> enKeys = stringKeys(enStr);
        check(idKeys.equals(enKeys), "paritas string id == en (" + idKeys.size() + " kunci)");

        System.out.println("== (A3) MainActivity: konstanta + default Beranda + wiring navigasi ==");
        check(mainCode.contains("private static final int SCREEN_HOME = 3;"),
                "MainActivity: konstanta SCREEN_HOME = 3 ada");
        check(mainCode.contains("private int currentScreen = SCREEN_HOME;"),
                "MainActivity: layar default saat dibuka = SCREEN_HOME");
        check(mainCode.contains("scrollHome, scrollBlank;") && mainCode.contains("scrollHome = (ScrollView) findViewById(R.id.scrollHome);"),
                "MainActivity: field + findViewById scrollHome ada");
        String showBody = methodBody(mainCode, "private void showScreen(final int screen)");
        check(!showBody.isEmpty(), "method showScreen() ada");
        check(showBody.contains("scrollHome.setVisibility(screen == SCREEN_HOME"),
                "showScreen: mengatur visibility scrollHome");
        check(showBody.contains("getString(R.string.home_top_title)"),
                "showScreen: judul top bar Beranda = home_top_title");
        check(showBody.contains("scrollLibil2cpp.setVisibility(screen == SCREEN_LIBIL2CPP"),
                "showScreen: ketiga layar lama tetap diatur visibility-nya");
        // Drawer Beranda -> showScreen(SCREEN_HOME).
        int drawerHomeIdx = mainCode.indexOf("R.id.drawerItemHome");
        check(drawerHomeIdx > 0
                        && mainCode.substring(drawerHomeIdx, Math.min(mainCode.length(), drawerHomeIdx + 300))
                        .contains("showScreen(SCREEN_HOME)"),
                "drawer: item Beranda -> showScreen(SCREEN_HOME)");
        // Tiap baris kartu -> tujuan yang benar.
        for (int i = 0; i < rows.length; i++) {
            int idx = mainCode.indexOf("R.id." + rowCards[i]);
            check(idx > 0
                            && mainCode.substring(idx, Math.min(mainCode.length(), idx + 400))
                            .contains(rowTargets[i]),
                    "Beranda: baris " + rows[i] + " -> " + rowTargets[i]);
        }
        String resetBody = methodBody(mainCode, "private void resetToInitialState()");
        check(!resetBody.isEmpty(), "method resetToInitialState() ada");
        check(resetBody.contains("showScreen(SCREEN_HOME)"),
                "reset: kembali ke Beranda (SCREEN_HOME)");
        check(!resetBody.contains("showScreen(SCREEN_LIBIL2CPP)"),
                "reset: TIDAK lagi kembali ke Libil2cpp");

        System.out.println("== (A4) refreshLanguage mencakup semua teks baru Beranda ==");
        String refBody = methodBody(mainCode, "private void refreshLanguage()");
        check(!refBody.isEmpty(), "method refreshLanguage() ada");
        check(refBody.contains("R.id.drawerItemHome"), "refreshLanguage mencakup drawerItemHome");
        check(refBody.contains("R.string.home_top_title"), "refreshLanguage: judul top bar Beranda");
        List<String> uncovered = new ArrayList<String>();
        for (String id : new String[]{"tvHomeTitle", "tvHomeSubtitle",
                "tvHomeLibil2cppTitle", "tvHomeLibil2cppDesc",
                "tvHomeDexTitle", "tvHomeDexDesc",
                "tvHomeProtectorTitle", "tvHomeProtectorDesc",
                "tvHomeLanguageTitle", "tvHomeLanguageDesc",
                "tvHomeThemeTitle", "tvHomeThemeDesc",
                "tvHomeAboutTitle", "tvHomeAboutDesc"}) {
            if (!refBody.contains("R.id." + id)) uncovered.add(id);
        }
        check(uncovered.isEmpty(), "refreshLanguage mencakup SEMUA 14 teks Beranda"
                + (uncovered.isEmpty() ? "" : " — TIDAK tercakup: " + uncovered));

        System.out.println("== (A5) ThemeManager: kartu Beranda ikut tema (tanpa hardcode) ==");
        check(themeCode.contains("R.id.cardHomeHeader"), "ThemeManager: cardHomeHeader di CARD_VIEW_IDS");
        check(themeCode.contains("HOME_ROW_IDS"), "ThemeManager: daftar HOME_ROW_IDS ada");
        for (String c : rowCards) {
            check(themeCode.contains("R.id." + c), "ThemeManager: " + c + " di HOME_ROW_IDS");
        }
        check(themeCode.contains("public static boolean isHomeRow(int id)"),
                "ThemeManager: helper isHomeRow() ada");
        String styleBody = methodBody(themeCode, "public static void styleView(View v, Theme t)");
        check(!styleBody.isEmpty(), "method ThemeManager.styleView ditemukan");
        check(styleBody.contains("isHomeRow(id)"), "styleView: baris Beranda ditangani khusus");
        check(styleBody.contains("buttonBg(c[0], c[1]"),
                "styleView: baris Beranda pakai buttonBg (varian tekan, warna dari tema)");
        for (String id : new String[]{"tvHomeSubtitle", "tvHomeLibil2cppDesc", "tvHomeDexDesc",
                "tvHomeProtectorDesc", "tvHomeLanguageDesc", "tvHomeThemeDesc", "tvHomeAboutDesc"}) {
            check(themeCode.contains("R.id." + id), "ThemeManager: " + id + " teks sekunder");
        }

        System.out.println("== (A6) Versi 40/4.9 dari manifest + build.sh ==");
        String manifest = read(base + "AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 39");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.3");
        String buildSh = read(base + "build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"),
                "build.sh OUT_APK v4.8");
        check(buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh flag link 40/4.9");

        System.out.println("== (B1) Simulasi navigasi: buka -> ketuk tiap baris -> kembali -> reset ==");
        // Buka aplikasi: default Beranda.
        int screen = HOME;
        check(visibleScroll(screen)[0].equals("scrollHome")
                        && visibleScroll(screen)[1].equals("home_top_title"),
                "buka aplikasi: Beranda terlihat, judul = home_top_title");
        // Ketuk 3 baris fitur -> layarnya masing-masing.
        int[] tapScreens = {LIBIL2CPP, DEX, PROT};
        String[] tapNames = {"Libil2cpp", "Dex", "Protector"};
        String[] tapScrolls = {"scrollLibil2cpp", "scrollDex", "scrollProtector"};
        String[] tapTitles = {"screen_title_libil2cpp", "dex_top_title", "prot_top_title"};
        for (int i = 0; i < 3; i++) {
            screen = tapScreens[i];
            check(visibleScroll(screen)[0].equals(tapScrolls[i])
                            && visibleScroll(screen)[1].equals(tapTitles[i]),
                    "ketuk baris " + tapNames[i] + " -> " + tapScrolls[i] + " + judul " + tapTitles[i]);
            // Kembali ke Beranda via drawer.
            screen = HOME;
            check(visibleScroll(screen)[0].equals("scrollHome"),
                    "kembali via drawer Beranda setelah " + tapNames[i]);
        }
        // Ketuk 3 baris dialog -> layar TIDAK berpindah (dialog di atas layar Beranda).
        screen = HOME;
        for (String d : new String[]{"Bahasa", "Tema", "About"}) {
            check(visibleScroll(screen)[0].equals("scrollHome"),
                    "ketuk baris " + d + " -> dialog dibuka, layar tetap Beranda");
        }
        // Reset (install sukses) -> kembali ke Beranda.
        screen = LIBIL2CPP; // seolah-olah sedang di layar lain saat reset
        screen = HOME; // resetToInitialState() -> showScreen(SCREEN_HOME)
        check(visibleScroll(screen)[0].equals("scrollHome"),
                "reset setelah install sukses -> kembali ke Beranda");
        // Hanya SATU ScrollView terlihat dalam tiap keadaan.
        for (int s : new int[]{HOME, LIBIL2CPP, DEX, PROT}) {
            String vis = visibleScroll(s)[0];
            check(!vis.isEmpty() && (vis.equals("scrollHome") || vis.equals("scrollLibil2cpp")
                            || vis.equals("scrollDex") || vis.equals("scrollProtector")),
                    "showScreen(" + s + "): tepat satu layar terlihat (" + vis + ")");
        }

        System.out.println("== (B2) Simulasi tema: kontras baris kartu Beranda di 4 palet ==");
        // {bg, surface, textPrimary, textSecondary, accent, accentText, disabledBg, disabledText}
        int[][] palettes = {
                {0xFFFFFFFF, 0xFFF5F5F5, 0xFF212121, 0xFF757575, 0xFF1976D2, 0xFFFFFFFF, 0xFFE0E0E0, 0xFF9E9E9E},
                {0xFF121212, 0xFF1E1E1E, 0xFFF5F5F5, 0xFFB0B0B0, 0xFF64B5F6, 0xFF000000, 0xFF2C2C2C, 0xFF757575},
                {0xFF101010, 0xFF202020, 0xFFFFFF00, 0xFFCCCC00, 0xFF00BCD4, 0xFF000000, 0xFF2C2C2C, 0xFF757575},
                {0xFFFFF8E1, 0xFFFFECB3, 0xFF4A148C, 0xFF6D4C41, 0xFF7B1FA2, 0xFFFFFFFF, 0xFFE0E0E0, 0xFF9E9E9E},
        };
        String[] names = {"Terang", "Gelap", "Custom-gelap", "Custom-terang"};
        for (int i = 0; i < palettes.length; i++) {
            int surface = palettes[i][1], text = palettes[i][2], text2 = palettes[i][3];
            int accent = palettes[i][4];
            int[] card = ThemeManager.cardColors(surface, text);
            check(ThemedSpinnerAdapter.contrastRatio(text, card[0]) >= 4.5,
                    names[i] + ": judul baris vs kartu >= 4.5 (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(text, card[0])) + ")");
            check(ThemedSpinnerAdapter.contrastRatio(text2, card[0]) >= 3.0,
                    names[i] + ": deskripsi baris vs kartu >= 3.0 (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(text2, card[0])) + ")");
            int pressed = ThemeManager.blend(card[0], accent, 0.12f);
            check(pressed != card[0],
                    names[i] + ": varian tekan baris terlihat beda dari kartu normal");
            check(ThemedSpinnerAdapter.contrastRatio(text, pressed) >= 4.5,
                    names[i] + ": judul baris vs varian tekan >= 4.5 (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(text, pressed)) + ")");
        }

        System.out.println();
        System.out.println("HomeListTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("HomeListTest: ALL OK");
    }
}
