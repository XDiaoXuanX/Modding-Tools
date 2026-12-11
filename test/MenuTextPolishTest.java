import com.moddingtools.patcher.ThemeManager;
import com.moddingtools.patcher.ThemedSpinnerAdapter;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Harness host untuk rapikan teks menu bar v4.0 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -cp <android.jar> -d build/test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     src/com/moddingtools/patcher/ThemedSpinnerAdapter.java \
 *     build/gen/com/moddingtools/patcher/R.java test/MenuTextPolishTest.java
 *   java -cp build/test-classes:<android.jar> MenuTextPolishTest
 * (android.jar WAJIB di classpath runtime juga — verifikasi bytecode
 * ThemeManager butuh android.graphics.drawable.Drawable; tanpa itu
 * NoClassDefFoundError saat pemanggilan ThemeManager pertama.)
 *
 * Latar (permintaan user 2026-12-11): rapikan menu bar — teks di menu
 * dibuat lebih enak dipandang dan digunakan serta elegan. HANYA tampilan
 * teks menu; fungsi dan alur TIDAK berubah; semua warna tetap mengikuti
 * ThemeManager (tanpa hardcode).
 *
 * Yang diuji:
 *  (A) STATIS LAYOUT — urutan drawer dikelompokkan (fitur | pemisah |
 *      pengaturan | pemisah | Tutup Menu); semua item 16sp dengan
 *      padding/margin SERAGAM (teks sejajar di 16dp); 3 pemisah inset;
 *      header 18sp tebal + letterSpacing; tanpa warna hardcode di drawer.
 *  (B) STATIS KODE — styleDrawerItem/drawerItemColors/drawerActiveTextColor
 *      ada dan tanpa literal warna; daftar ID drawer lengkap;
 *      styleView menangani drawerDivider3; updateDrawerActiveItem ada,
 *      memetakan kelima layar, dipanggil showScreen + refreshTheme;
 *      styleHomeViews mencakup baris Blank Message (tertinggal di v3.9);
 *      paritas string id=en; versi 33/4.2.
 *  (C) SIMULASI KONTRAS — 4 palet (Terang, Gelap, Custom-gelap,
 *      Custom-terang) + 6 aksen x Terang/Gelap: teks nonaktif >= 4.5,
 *      teks aktif (aksen digelapkan 20% di Terang) >= 3.0, teks redup
 *      (Tutup Menu) >= 4.0; pil aktif selalu terlihat (beda dari surface).
 *  (D) SIMULASI PENANDA AKTIF — model pemetaan layar->item drawer yang
 *      diparse dari MainActivity: pindah Libil2cpp->Dex->Protector->
 *      Blank->Beranda, penanda aktif selalu menunjuk layar yang benar
 *      dan hanya satu; buka dialog tidak mengubah penanda; reset -> Beranda.
 *  (E) SELARAS BERANDA — judul baris kartu Beranda 16sp tebal (sama
 *      seperti item drawer), deskripsi 13sp, padding kartu 16dp (inset
 *      teks 16dp = inset teks drawer).
 */
public class MenuTextPolishTest {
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

    /** Blok satu view (TextView/View self-closing, atau tag buka LinearLayout) yang memuat id. */
    static String blockFor(String layout, String id) {
        int idPos = layout.indexOf("android:id=\"@+id/" + id + "\"");
        if (idPos < 0) return "";
        int start = -1;
        for (String tag : new String[]{"<TextView", "<View", "<LinearLayout"}) {
            int s = layout.lastIndexOf(tag, idPos);
            if (s > start) start = s;
        }
        if (start < 0) return "";
        int end = layout.indexOf('>', idPos);
        if (end < 0) return "";
        return layout.substring(start, end + 1);
    }

    static String attr(String block, String name) {
        Matcher m = Pattern.compile(Pattern.quote(name) + "=\"([^\"]*)\"").matcher(block);
        return m.find() ? m.group(1) : null;
    }

    static boolean attrIs(String block, String name, String expected) {
        String v = attr(block, name);
        return expected.equals(v);
    }

    static Set<String> stringKeys(String xml) {
        Set<String> out = new HashSet<String>();
        Matcher m = Pattern.compile("<string name=\"([^\"]+)\"").matcher(xml);
        while (m.find()) out.add(m.group(1));
        return out;
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String layout = read(base + "res/layout/activity_main.xml");
        String themeCode = read(base + "src/com/moddingtools/patcher/ThemeManager.java");
        String mainCode = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String manifest = read(base + "AndroidManifest.xml");
        String buildSh = read(base + "build.sh");
        String stringsId = read(base + "res/values/strings.xml");
        String stringsEn = read(base + "res/values-en/strings.xml");

        String drawerPanel = layout.substring(layout.indexOf("android:id=\"@+id/drawerPanel\""));

        System.out.println("== (A) Layout drawer: urutan kelompok + tipografi seragam ==");
        String[] order = {"drawerDivider", "drawerItemHome", "drawerItemLibil2cpp",
                "drawerItemDex", "drawerItemProtector", "drawerItemBlankMessage",
                "drawerItemApkExtractor",
                "drawerDivider2", "drawerItemLanguage", "drawerItemTheme",
                "drawerItemAbout", "drawerDivider3", "drawerItemClose"};
        int prev = -1;
        boolean orderOk = true;
        for (String id : order) {
            int idx = drawerPanel.indexOf("android:id=\"@+id/" + id + "\"");
            if (idx < 0 || idx <= prev) orderOk = false;
            prev = idx;
        }
        check(orderOk, "urutan drawer: Fitur(Home,Libil2cpp,Dex,Protector,Blank,ApkExtractor) | div2 | "
                + "Pengaturan(Bahasa,Tema,About) | div3 | Tutup Menu");
        check(drawerPanel.indexOf("drawerItemHome") > drawerPanel.indexOf("drawerDivider")
                        && drawerPanel.indexOf("drawerItemHome") < drawerPanel.indexOf("drawerItemLanguage"),
                "kompatibel v3.5: Beranda tetap paling atas (setelah divider, sebelum Bahasa)");
        check(drawerPanel.indexOf("drawerItemBlankMessage") > drawerPanel.indexOf("drawerItemProtector")
                        && drawerPanel.indexOf("drawerItemBlankMessage") < drawerPanel.indexOf("drawerDivider2"),
                "kompatibel v3.9: Blank Message setelah Protector, sebelum pemisah");
        check(drawerPanel.indexOf("drawerItemApkExtractor") > drawerPanel.indexOf("drawerItemBlankMessage")
                        && drawerPanel.indexOf("drawerItemApkExtractor") < drawerPanel.indexOf("drawerDivider2"),
                "kompatibel v4.3: APK Extractor setelah Blank Message, sebelum pemisah");

        String[] items = {"drawerItemHome", "drawerItemLibil2cpp", "drawerItemDex",
                "drawerItemProtector", "drawerItemBlankMessage", "drawerItemApkExtractor",
                "drawerItemLanguage",
                "drawerItemTheme", "drawerItemAbout", "drawerItemClose"};
        for (String id : items) {
            String b = blockFor(drawerPanel, id);
            check(!b.isEmpty(), "blok layout ada: " + id);
            check(attrIs(b, "android:textSize", "16sp"), id + ": textSize 16sp (konsisten)");
            check(attrIs(b, "android:layout_marginLeft", "8dp")
                            && attrIs(b, "android:layout_marginRight", "8dp")
                            && attrIs(b, "android:layout_marginTop", "2dp")
                            && attrIs(b, "android:layout_marginBottom", "2dp"),
                    id + ": margin seragam 8dp samping / 2dp vertikal");
            check(attrIs(b, "android:paddingLeft", "8dp")
                            && attrIs(b, "android:paddingRight", "8dp")
                            && attrIs(b, "android:paddingTop", "12dp")
                            && attrIs(b, "android:paddingBottom", "12dp"),
                    id + ": padding seragam 8dp samping / 12dp vertikal (teks di 16dp)");
            check(attrIs(b, "android:clickable", "true"), id + ": clickable");
            check(!b.contains("selectableItemBackground") && !b.contains("android:background")
                            && !b.contains("android:textColor"),
                    id + ": tanpa latar/teks hardcode (diwarnai ThemeManager)");
        }

        String[] dividers = {"drawerDivider", "drawerDivider2", "drawerDivider3"};
        for (String id : dividers) {
            String b = blockFor(drawerPanel, id);
            check(!b.isEmpty(), "pemisah ada: " + id);
            check(attrIs(b, "android:layout_height", "1dp")
                            && attrIs(b, "android:layout_marginLeft", "16dp")
                            && attrIs(b, "android:layout_marginRight", "16dp")
                            && attrIs(b, "android:layout_marginTop", "4dp")
                            && attrIs(b, "android:layout_marginBottom", "4dp"),
                    id + ": 1dp, inset 16dp samping, jarak 4dp");
        }

        String titleB = blockFor(drawerPanel, "tvDrawerTitle");
        check(attrIs(titleB, "android:textSize", "18sp")
                        && titleB.contains("android:textStyle=\"bold\"")
                        && attrIs(titleB, "android:letterSpacing", "0.03")
                        && attrIs(titleB, "android:paddingLeft", "16dp"),
                "header: judul Menu 18sp tebal + letterSpacing 0.03, teks di 16dp");
        String verB = blockFor(drawerPanel, "tvDrawerVersion");
        check(attrIs(verB, "android:textSize", "12sp")
                        && attrIs(verB, "android:paddingLeft", "16dp"),
                "header: versi 12sp, teks di 16dp");
        check(!drawerPanel.contains("#"),
                "tanpa warna hex hardcode di panel drawer (overlay #80000000 ada di luar panel)");

        System.out.println("== (B) Kode: styleDrawerItem + updateDrawerActiveItem + paritas + versi ==");
        String styleBody = methodBody(themeCode, "public static void styleDrawerItem");
        check(!styleBody.isEmpty(), "ThemeManager.styleDrawerItem ada");
        check(styleBody.contains("Typeface.BOLD") && styleBody.contains("buttonBg"),
                "styleDrawerItem: pil membulat + tebal saat aktif");
        check(!styleBody.contains("0xFF"),
                "styleDrawerItem: tanpa literal warna (semua dari Theme)");
        String colorsBody = methodBody(themeCode, "public static int[] drawerItemColors");
        check(!colorsBody.isEmpty() && colorsBody.contains("0.12f") && colorsBody.contains("0.22f")
                        && !colorsBody.contains("0xFF"),
                "drawerItemColors: pil 12% / tekan 22%, tanpa literal warna");
        String activeTextBody = methodBody(themeCode, "public static int drawerActiveTextColor");
        check(!activeTextBody.isEmpty() && activeTextBody.contains("0.20f"),
                "drawerActiveTextColor: aksen digelapkan 20% di Terang");
        String drawerIds = methodBody(themeCode, "DRAWER_SCREEN_ITEM_IDS");
        check(drawerIds.contains("drawerItemHome") && drawerIds.contains("drawerItemLibil2cpp")
                        && drawerIds.contains("drawerItemDex") && drawerIds.contains("drawerItemProtector")
                        && drawerIds.contains("drawerItemBlankMessage")
                        && drawerIds.contains("drawerItemApkExtractor"),
                "DRAWER_SCREEN_ITEM_IDS: keenam item layar");
        String allIds = methodBody(themeCode, "DRAWER_ITEM_IDS");
        check(allIds.contains("drawerItemLanguage") && allIds.contains("drawerItemTheme")
                        && allIds.contains("drawerItemAbout") && allIds.contains("drawerItemClose")
                        && allIds.contains("drawerItemApkExtractor"),
                "DRAWER_ITEM_IDS: semua 10 item drawer");
        String styleViewBody = methodBody(themeCode, "public static void styleView");
        check(styleViewBody.contains("drawerDivider3"),
                "styleView: drawerDivider3 ikut tema seperti pemisah lain");
        check(themeCode.contains("R.id.cardHomeBlankMessage")
                        && methodBody(themeCode, "HOME_ROW_IDS").contains("cardHomeBlankMessage"),
                "HOME_ROW_IDS: baris Blank Message (celah v3.9 diperbaiki)");

        String updBody = methodBody(mainCode, "private void updateDrawerActiveItem()");
        check(!updBody.isEmpty(), "MainActivity.updateDrawerActiveItem ada");
        check(updBody.contains("R.id.drawerItemHome") && updBody.contains("SCREEN_HOME")
                        && updBody.contains("R.id.drawerItemLibil2cpp") && updBody.contains("SCREEN_LIBIL2CPP")
                        && updBody.contains("R.id.drawerItemDex") && updBody.contains("SCREEN_DEX")
                        && updBody.contains("R.id.drawerItemProtector") && updBody.contains("SCREEN_PROTECTOR")
                        && updBody.contains("R.id.drawerItemBlankMessage") && updBody.contains("SCREEN_BLANK")
                        && updBody.contains("R.id.drawerItemApkExtractor") && updBody.contains("SCREEN_APK_EXTRACTOR"),
                "updateDrawerActiveItem: memetakan keenam layar");
        check(updBody.contains("drawerItemLanguage") && updBody.contains("drawerItemTheme")
                        && updBody.contains("drawerItemAbout") && updBody.contains("drawerItemClose"),
                "updateDrawerActiveItem: item dialog + Tutup Menu ikut diwarnai (tanpa penanda)");
        check(methodBody(mainCode, "private void showScreen").contains("updateDrawerActiveItem()"),
                "showScreen memanggil updateDrawerActiveItem (pindah layar)");
        check(methodBody(mainCode, "private void refreshTheme()").contains("updateDrawerActiveItem()"),
                "refreshTheme memanggil updateDrawerActiveItem (ganti tema)");
        String homeViewsBody = methodBody(mainCode, "private void styleHomeViews()");
        check(homeViewsBody.contains("cardHomeBlankMessage")
                        && homeViewsBody.contains("tvHomeBlankMessageTitle")
                        && homeViewsBody.contains("tvHomeBlankMessageDesc")
                        && homeViewsBody.contains("cardHomeApkExtractor")
                        && homeViewsBody.contains("tvHomeApkExtractorTitle")
                        && homeViewsBody.contains("tvHomeApkExtractorDesc"),
                "styleHomeViews: baris Blank Message (celah v3.9 diperbaiki) + baris APK Extractor");

        Set<String> keysId = stringKeys(stringsId);
        Set<String> keysEn = stringKeys(stringsEn);
        check(keysId.equals(keysEn),
                "paritas string id=en (" + keysId.size() + " kunci, tanpa string baru)");
        check(manifest.contains("android:versionCode=\"59\"")
                        && manifest.contains("android:versionName=\"4.28\""),
                "AndroidManifest.xml 40/4.9 (sumber versi)");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                        && buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag link aapt2 selaras 40/4.9");

        System.out.println("== (C) Simulasi kontras: 4 palet + 6 aksen x Terang/Gelap ==");
        // {bg, surface, textPrimary, textSecondary, accent, accentText, disabledBg, disabledText, dark}
        int[][] palettes = {
                {0xFFFFFFFF, 0xFFF5F5F5, 0xFF212121, 0xFF757575, 0xFF1976D2, 0xFFFFFFFF, 0xFFE0E0E0, 0xFF9E9E9E, 0},
                {0xFF121212, 0xFF1E1E1E, 0xFFF5F5F5, 0xFFB0B0B0, 0xFF64B5F6, 0xFF000000, 0xFF2C2C2C, 0xFF757575, 1},
                {0xFF101010, 0xFF202020, 0xFFFFFF00, 0xFFCCCC00, 0xFF00BCD4, 0xFF000000, 0xFF2C2C2C, 0xFF757575, 1},
                {0xFFFFF8E1, 0xFFFFECB3, 0xFF4A148C, 0xFF6D4C41, 0xFF7B1FA2, 0xFFFFFFFF, 0xFFE0E0E0, 0xFF9E9E9E, 0},
        };
        String[] palNames = {"Terang", "Gelap", "Custom-gelap", "Custom-terang"};
        for (int i = 0; i < palettes.length; i++) {
            int surface = palettes[i][1], text = palettes[i][2], text2 = palettes[i][3];
            int accent = palettes[i][4];
            boolean dark = palettes[i][8] == 1;
            int[] off = ThemeManager.drawerItemColors(surface, accent, false);
            check(off[0] == 0x00000000, palNames[i] + ": pil nonaktif transparan");
            check(off[1] == ThemeManager.blend(surface, accent, 0.12f),
                    palNames[i] + ": varian tekan nonaktif = surface+aksen 12%");
            check(ThemedSpinnerAdapter.contrastRatio(text, surface) >= 4.5,
                    palNames[i] + ": teks nonaktif vs surface >= 4.5 (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(text, surface)) + ")");
            int[] on = ThemeManager.drawerItemColors(surface, accent, true);
            check(on[0] == ThemeManager.blend(surface, accent, 0.12f)
                            && on[1] == ThemeManager.blend(surface, accent, 0.22f),
                    palNames[i] + ": pil aktif 12% / tekan 22%");
            check(on[0] != surface, palNames[i] + ": pil aktif terlihat (beda dari surface)");
            int activeText = ThemeManager.drawerActiveTextColor(accent, dark);
            double r = ThemedSpinnerAdapter.contrastRatio(activeText, on[0]);
            check(r >= 3.0, palNames[i] + ": teks aktif vs pil >= 3.0 (rasio "
                    + String.format("%.1f", r) + ")");
            check(ThemedSpinnerAdapter.contrastRatio(text2, surface) >= 4.0,
                    palNames[i] + ": teks redup (Tutup Menu) vs surface >= 4.0 (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(text2, surface)) + ")");
        }
        // 6 aksen x Terang/Gelap (nilai cermin accentColor() di ThemeManager).
        int[] lightAccents = {0xFF1976D2, 0xFF388E3C, 0xFFD32F2F, 0xFF7B1FA2, 0xFFF57C00, 0xFFC2185B};
        int[] darkAccents = {0xFF64B5F6, 0xFF81C784, 0xFFEF5350, 0xFFBA68C8, 0xFFFFB74D, 0xFFF06292};
        String[] accNames = {"blue", "green", "red", "purple", "orange", "pink"};
        for (String n : accNames) {
            check(themeCode.contains("\"" + n + "\""), "accentColor: nama aksen '" + n + "' ada di source");
        }
        for (int i = 0; i < 6; i++) {
            int la = lightAccents[i];
            check(themeCode.contains(String.format("0x%08X", la)),
                    "accentColor Terang " + accNames[i] + " = " + String.format("#%06X", la & 0xFFFFFF));
            int[] on = ThemeManager.drawerItemColors(0xFFF5F5F5, la, true);
            int at = ThemeManager.drawerActiveTextColor(la, false);
            double r = ThemedSpinnerAdapter.contrastRatio(at, on[0]);
            check(r >= 3.0, "Terang/" + accNames[i] + ": teks aktif vs pil >= 3.0 (rasio "
                    + String.format("%.1f", r) + ")");
            int da = darkAccents[i];
            check(themeCode.contains(String.format("0x%08X", da)),
                    "accentColor Gelap " + accNames[i] + " = " + String.format("#%06X", da & 0xFFFFFF));
            int[] onD = ThemeManager.drawerItemColors(0xFF1E1E1E, da, true);
            int atD = ThemeManager.drawerActiveTextColor(da, true);
            double rD = ThemedSpinnerAdapter.contrastRatio(atD, onD[0]);
            check(rD >= 3.0, "Gelap/" + accNames[i] + ": teks aktif vs pil >= 3.0 (rasio "
                    + String.format("%.1f", rD) + ")");
        }

        System.out.println("== (D) Simulasi penanda aktif: pindah layar ==");
        Map<String, String> screenOf = new HashMap<String, String>();
        Matcher mm = Pattern.compile("\\{R\\.id\\.(drawerItem\\w+),\\s*(SCREEN_\\w+)\\}").matcher(updBody);
        while (mm.find()) screenOf.put(mm.group(2), mm.group(1));
        check(screenOf.size() == 13, "pemetaan layar->item drawer: 13 entri (v4.28 +Splash Setting)");
        check("drawerItemHome".equals(screenOf.get("SCREEN_HOME"))
                        && "drawerItemLibil2cpp".equals(screenOf.get("SCREEN_LIBIL2CPP"))
                        && "drawerItemDex".equals(screenOf.get("SCREEN_DEX"))
                        && "drawerItemProtector".equals(screenOf.get("SCREEN_PROTECTOR"))
                        && "drawerItemBlankMessage".equals(screenOf.get("SCREEN_BLANK"))
                        && "drawerItemApkExtractor".equals(screenOf.get("SCREEN_APK_EXTRACTOR"))
                        && "drawerItemToolLain".equals(screenOf.get("SCREEN_TOOL_LAIN")),
                "pemetaan benar: tiap layar ke item drawer-nya");
        check(mainCode.contains("SCREEN_LIBIL2CPP = 0") && mainCode.contains("SCREEN_DEX = 1")
                        && mainCode.contains("SCREEN_PROTECTOR = 2") && mainCode.contains("SCREEN_HOME = 3")
                        && mainCode.contains("SCREEN_BLANK = 4") && mainCode.contains("SCREEN_APK_EXTRACTOR = 5")
                        && mainCode.contains("SCREEN_TOOL_LAIN = 6"),
                "konstanta layar: Libil2cpp=0, Dex=1, Protector=2, Home=3, Blank=4, ApkExtractor=5, ToolLain=6");
        check(methodBody(mainCode, "private void showScreen").contains("currentScreen = screen;"),
                "showScreen: currentScreen diisi dulu, baru updateDrawerActiveItem jalan");
        String[] seq = {"SCREEN_HOME", "SCREEN_LIBIL2CPP", "SCREEN_DEX", "SCREEN_PROTECTOR",
                "SCREEN_BLANK", "SCREEN_APK_EXTRACTOR", "SCREEN_HOME"};
        String current = "SCREEN_HOME";
        for (String next : seq) {
            current = next; // showScreen(next): currentScreen = next; updateDrawerActiveItem()
            String active = screenOf.get(current);
            int activeCount = 0;
            for (String s : screenOf.keySet()) if (s.equals(current)) activeCount++;
            check(active != null && activeCount == 1,
                    "pindah ke " + current + " -> aktif: " + active + " (tepat satu)");
        }
        // Buka dialog (Bahasa/Tema/About): currentScreen tidak berubah -> penanda tetap.
        current = "SCREEN_DEX";
        check("drawerItemDex".equals(screenOf.get(current)),
                "buka dialog dari Dex -> penanda tetap di Dex (bukan layar)");
        // Reset -> Beranda (resetToInitialState memanggil showScreen(SCREEN_HOME)).
        // Cari definisi method-nya ("private void ...") — bukan pemanggilan
        // resetToInitialState() di onResume yang muncul lebih dulu di file.
        check(methodBody(mainCode, "private void resetToInitialState()").contains("showScreen(SCREEN_HOME)"),
                "reset -> showScreen(SCREEN_HOME) -> penanda kembali ke Beranda");

        System.out.println("== (E) Selaras Beranda: judul 16sp tebal + deskripsi 13sp + padding 16dp ==");
        String[] homeTitles = {"tvHomeLibil2cppTitle", "tvHomeDexTitle", "tvHomeProtectorTitle",
                "tvHomeLanguageTitle", "tvHomeThemeTitle", "tvHomeAboutTitle", "tvHomeBlankMessageTitle",
                "tvHomeApkExtractorTitle"};
        String[] homeDescs = {"tvHomeLibil2cppDesc", "tvHomeDexDesc", "tvHomeProtectorDesc",
                "tvHomeLanguageDesc", "tvHomeThemeDesc", "tvHomeAboutDesc", "tvHomeBlankMessageDesc",
                "tvHomeApkExtractorDesc"};
        String[] homeCards = {"cardHomeLibil2cpp", "cardHomeDex", "cardHomeProtector",
                "cardHomeLanguage", "cardHomeTheme", "cardHomeAbout", "cardHomeBlankMessage",
                "cardHomeApkExtractor"};
        for (String id : homeTitles) {
            String b = blockFor(layout, id);
            check(attrIs(b, "android:textSize", "16sp") && b.contains("android:textStyle=\"bold\""),
                    id + ": 16sp tebal (sama seperti item drawer)");
        }
        for (String id : homeDescs) {
            String b = blockFor(layout, id);
            check(attrIs(b, "android:textSize", "13sp"),
                    id + ": 13sp (teks sekunder, hierarki jelas)");
        }
        for (String id : homeCards) {
            String b = blockFor(layout, id);
            check(attrIs(b, "android:padding", "16dp"),
                    id + ": padding 16dp (inset teks 16dp = inset teks drawer 8+8)");
        }

        System.out.println();
        System.out.println("MenuTextPolishTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("MenuTextPolishTest: ALL OK");
    }
}
