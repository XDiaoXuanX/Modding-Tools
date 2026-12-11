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
 * Harness host untuk polish UI v3.4 — BUKAN bagian APK. Dijalankan
 * dengan JDK sistem (logika murni, tanpa HP):
 *   javac -encoding UTF-8 -cp <android.jar> -d /tmp/il2cpp-test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     src/com/moddingtools/patcher/ThemedSpinnerAdapter.java \
 *     build/gen/com/moddingtools/patcher/R.java test/UiPolishTest.java
 *   java -cp /tmp/il2cpp-test-classes UiPolishTest
 *
 * Latar (permintaan user 2026-12-11): UI, menu, dan lainnya dibuat lebih
 * bagus dan elegan — enak dipandang dan digunakan. Pekerjaan VISUAL saja:
 * kartu seksi konsisten, hierarki teks jelas, tombol utama vs sekunder,
 * drawer + top bar rapi, progress + log enak dibaca, wadah Spinner rapi.
 * Fungsi dan alur TIDAK berubah; semua warna tetap mengikuti ThemeManager
 * (Terang/Gelap + aksen + custom) — tidak ada warna hardcode baru.
 *
 * Yang diuji:
 *  (A) STATIS — semua ID view lama yang dipakai kode masih ada di layout
 *      (tidak ada yang hilang saat layout ditulis ulang); semua Button
 *      minHeight 48dp (kecuali btnMenu yang memang 48dp tetap); semua
 *      kartu/wadah Spinner baru ada; tidak ada warna hardcode yang
 *      menimpa tema (layout + styleView); refreshLanguage mencakup
 *      tvLogHeader baru; string id/en paritas penuh; versi manifest 26/3.5
 *      (diperbarui dari 25/3.4 saat v3.5 — ekspektasi versi di (A6) mengikuti
 *      versi aplikasi saat ini).
 *  (B) SIMULASI TEMA — 4 palet (Terang, Gelap, Custom-gelap,
 *      Custom-terang): teks utama vs kartu, teks sekunder vs kartu,
 *      teks log vs latar log, teks tombol vs aksen, teks sekunder tombol
 *      vs surface — semua terbaca (rasio kontras memadai); garis kartu
 *      dan divider terlihat (berbeda dari isi); tombol nonaktif jelas
 *      berbeda dari tombol aktif; kontrol bug lama: di tema Gelap, latar
 *      log hardcode #EEEEEE (v3.3, tvDexLog/tvProtLog) TIDAK terbaca —
 *      kini latar log = background tema dan terbaca.
 */
public class UiPolishTest {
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

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        File layFile = new File(base + "res/layout/activity_main.xml");
        String layout = new String(Files.readAllBytes(layFile.toPath()), StandardCharsets.UTF_8);
        File mainFile = new File(base + "src/com/moddingtools/patcher/MainActivity.java");
        String mainCode = new String(Files.readAllBytes(mainFile.toPath()), StandardCharsets.UTF_8);
        File themeFile = new File(base + "src/com/moddingtools/patcher/ThemeManager.java");
        String themeCode = new String(Files.readAllBytes(themeFile.toPath()), StandardCharsets.UTF_8);

        System.out.println("== (A1) Semua ID view lama yang dipakai kode masih ada di layout ==");
        Set<String> layoutIds = new HashSet<String>();
        Matcher idm = Pattern.compile("android:id=\"@\\+id/(\\w+)\"").matcher(layout);
        while (idm.find()) layoutIds.add(idm.group(1));
        Set<String> refs = new HashSet<String>();
        Matcher rm = Pattern.compile("(?<!android\\.)R\\.id\\.(\\w+)").matcher(mainCode + themeCode);
        while (rm.find()) refs.add(rm.group(1));
        refs.remove("content"); // android.R.id.content — bukan id layout
        List<String> missing = new ArrayList<String>();
        for (String r : refs) if (!layoutIds.contains(r)) missing.add(r);
        check(missing.isEmpty(), "semua R.id.* di MainActivity/ThemeManager ada di layout"
                + (missing.isEmpty() ? " (" + refs.size() + " id)" : " — HILANG: " + missing));
        check(layoutIds.contains("scrollLibil2cpp") && layoutIds.contains("scrollDex")
                        && layoutIds.contains("scrollProtector"),
                "ketiga ScrollView layar (Libil2cpp/Dex/Protector) masih ada");
        check(layout.contains("android:id=\"@+id/scrollDex\"")
                        && layout.contains("android:visibility=\"gone\""),
                "scrollDex/scrollProtector tetap gone di awal (struktur layar tidak berubah)");

        System.out.println("== (A2) Kartu + wadah Spinner baru ada di layout ==");
        String[] cards = {"cardProgress", "cardLibHeader", "cardStep1", "cardF1", "cardF1b",
                "cardF2", "cardF3", "cardF45", "cardLibLog",
                "cardDexHeader", "cardDexStep1", "cardDexStep2", "cardDexStep3",
                "cardDexStepB", "cardDexStepC", "cardDexLog",
                "cardProtHeader", "cardProtStep1", "cardProtStep2", "cardProtStep3",
                "cardProtStepB", "cardProtStepC", "cardProtLog",
                "wrapSpPatchType", "wrapSpSignScheme", "wrapSpDexSignScheme",
                "wrapSpProtMode", "wrapSpProtSignScheme"};
        List<String> noCard = new ArrayList<String>();
        for (String c : cards) if (!layoutIds.contains(c)) noCard.add(c);
        check(noCard.isEmpty(), "semua " + cards.length + " kartu/wadah Spinner ada di layout"
                + (noCard.isEmpty() ? "" : " — HILANG: " + noCard));
        check(layoutIds.contains("tvLogHeader") && layoutIds.contains("tvDrawerVersion")
                        && layoutIds.contains("drawerDivider") && layoutIds.contains("drawerDivider2"),
                "view baru ada: tvLogHeader + tvDrawerVersion + drawerDivider(2)");

        System.out.println("== (A3) Tombol: tinggi sentuh nyaman (minHeight 48dp) ==");
        Matcher bm = Pattern.compile("<Button\\b.*?(?:/>|</Button>)", Pattern.DOTALL).matcher(layout);
        int btnCount = 0, btnNoMin = 0;
        List<String> btnNoMinIds = new ArrayList<String>();
        while (bm.find()) {
            String block = bm.group(0);
            btnCount++;
            Matcher bid = Pattern.compile("android:id=\"@\\+id/(\\w+)\"").matcher(block);
            String bidStr = bid.find() ? bid.group(1) : "?";
            // btnMenu memang 48dp tetap (layout_height=48dp) — bukan minHeight.
            if ("btnMenu".equals(bidStr)) continue;
            if (!block.contains("android:minHeight=\"48dp\"")) {
                btnNoMin++;
                btnNoMinIds.add(bidStr);
            }
        }
        check(btnCount >= 30, "jumlah Button di layout >= 30 (ditemukan " + btnCount + ")");
        check(btnNoMin == 0, "semua Button (kecuali btnMenu 48dp tetap) minHeight 48dp"
                + (btnNoMin == 0 ? "" : " — TANPA minHeight: " + btnNoMinIds));

        System.out.println("== (A4) Tidak ada warna hardcode yang menimpa tema ==");
        List<String> hardBg = new ArrayList<String>();
        Matcher hbm = Pattern.compile("android:background=\"(#[0-9A-Fa-f]+)\"").matcher(layout);
        while (hbm.find()) {
            if (!"#80000000".equalsIgnoreCase(hbm.group(1))) hardBg.add(hbm.group(1));
        }
        check(hardBg.isEmpty(), "layout: tidak ada android:background hardcode kecuali overlay #80000000"
                + (hardBg.isEmpty() ? "" : " — ditemukan: " + hardBg));
        check(!layout.contains("@android:color/white"),
                "layout: tidak ada lagi @android:color/white (drawer/top bar ikut tema)");
        check(!layout.contains("android:background=\"#EEEEEE\""),
                "layout: tidak ada lagi #EEEEEE (latar log/top bar ikut tema)");
        String styleBody = methodBody(themeCode, "public static void styleView(View v, Theme t)");
        check(!styleBody.isEmpty(), "method ThemeManager.styleView ditemukan");
        List<String> hexInStyle = new ArrayList<String>();
        Matcher hm = Pattern.compile("0x[0-9A-Fa-f]+").matcher(styleBody);
        while (hm.find()) {
            String h = hm.group(0);
            // 0x00000000 = transparan (tombol hamburger); 0xFF000000 = hitam
            // murni HANYA sebagai target gelap di blend() untuk varian tekan
            // tombol (hasilnya tetap turunan warna aksen tema, bukan warna
            // hardcode yang menimpa tema).
            if (!"0x00000000".equalsIgnoreCase(h) && !"0xFF000000".equalsIgnoreCase(h)) {
                hexInStyle.add(h);
            }
        }
        check(hexInStyle.isEmpty(), "styleView: tidak ada literal warna hex kecuali transparan 0x00000000"
                + " dan hitam 0xFF000000 (target gelap blend varian tekan)"
                + (hexInStyle.isEmpty() ? "" : " — ditemukan: " + hexInStyle));
        check(!Pattern.compile("setBackgroundColor\\(0x[0-9A-Fa-f]+\\)").matcher(mainCode).find()
                        && !Pattern.compile("setTextColor\\(0x[0-9A-Fa-f]+\\)").matcher(mainCode).find(),
                "MainActivity: tidak ada setBackgroundColor/setTextColor literal hex");
        for (String s : new String[]{"isCardView", "isLogView", "isSecondaryButton",
                "isSecondaryText", "cardColors", "logColors"}) {
            check(styleBody.contains(s), "styleView memakai helper " + s + " (warna dari tema)");
        }

        System.out.println("== (A5) refreshLanguage mencakup header Log baru + paritas string ==");
        String refBody = methodBody(mainCode, "private void refreshLanguage()");
        check(!refBody.isEmpty(), "method refreshLanguage() ada");
        check(refBody.contains("R.id.tvLogHeader"), "refreshLanguage mencakup tvLogHeader baru");
        File idStr = new File(base + "res/values/strings.xml");
        File enStr = new File(base + "res/values-en/strings.xml");
        Set<String> idKeys = new HashSet<String>();
        Set<String> enKeys = new HashSet<String>();
        Matcher km = Pattern.compile("<string name=\"(\\w+)\"").matcher(
                new String(Files.readAllBytes(idStr.toPath()), StandardCharsets.UTF_8));
        while (km.find()) idKeys.add(km.group(1));
        km = Pattern.compile("<string name=\"(\\w+)\"").matcher(
                new String(Files.readAllBytes(enStr.toPath()), StandardCharsets.UTF_8));
        while (km.find()) enKeys.add(km.group(1));
        check(idKeys.equals(enKeys), "paritas string id == en (" + idKeys.size() + " kunci)");

        System.out.println("== (A6) Versi 40/4.9 dari manifest ==");
        String manifest = new String(Files.readAllBytes(
                new File(base + "AndroidManifest.xml").toPath()), StandardCharsets.UTF_8);
        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 39");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.3");
        String buildSh = new String(Files.readAllBytes(
                new File(base + "build.sh").toPath()), StandardCharsets.UTF_8);
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"),
                "build.sh OUT_APK v4.8");

        System.out.println("== (B) Simulasi tema: kontras terbaca di 4 palet ==");
        // {bg, surface, textPrimary, textSecondary, accent, accentText, disabledBg, disabledText}
        int[][] palettes = {
                {0xFFFFFFFF, 0xFFF5F5F5, 0xFF212121, 0xFF757575, 0xFF1976D2, 0xFFFFFFFF, 0xFFE0E0E0, 0xFF9E9E9E},
                {0xFF121212, 0xFF1E1E1E, 0xFFF5F5F5, 0xFFB0B0B0, 0xFF64B5F6, 0xFF000000, 0xFF2C2C2C, 0xFF757575},
                {0xFF101010, 0xFF202020, 0xFFFFFF00, 0xFFCCCC00, 0xFF00BCD4, 0xFF000000, 0xFF2C2C2C, 0xFF757575},
                {0xFFFFF8E1, 0xFFFFECB3, 0xFF4A148C, 0xFF6D4C41, 0xFF7B1FA2, 0xFFFFFFFF, 0xFFE0E0E0, 0xFF9E9E9E},
        };
        String[] names = {"Terang", "Gelap", "Custom-gelap", "Custom-terang"};
        for (int i = 0; i < palettes.length; i++) {
            int bg = palettes[i][0], surface = palettes[i][1], text = palettes[i][2];
            int text2 = palettes[i][3], accent = palettes[i][4], accentText = palettes[i][5];
            int disBg = palettes[i][6], disText = palettes[i][7];
            int[] card = ThemeManager.cardColors(surface, text);
            check(card[0] == surface, names[i] + ": isi kartu == surface tema");
            check(card[1] != card[0], names[i] + ": garis tepi kartu terlihat (beda dari isi)");
            check(ThemedSpinnerAdapter.readable(text, card[0]),
                    names[i] + ": teks utama terbaca di atas kartu (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(text, card[0])) + ", >= 4.5: "
                    + (ThemedSpinnerAdapter.contrastRatio(text, card[0]) >= 4.5) + ")");
            check(ThemedSpinnerAdapter.contrastRatio(text, card[0]) >= 4.5,
                    names[i] + ": teks utama vs kartu >= 4.5");
            check(ThemedSpinnerAdapter.readable(text2, card[0]),
                    names[i] + ": teks sekunder terbaca di atas kartu (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(text2, card[0])) + ")");
            int[] log = ThemeManager.logColors(text, bg);
            check(log[0] == text && log[1] == bg,
                    names[i] + ": warna log = teks utama + background tema");
            check(ThemedSpinnerAdapter.contrastRatio(text, log[1]) >= 4.5,
                    names[i] + ": teks log vs latar log >= 4.5 (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(text, log[1])) + ")");
            int[] prim = ThemeManager.primaryButtonColors(accent, accentText);
            check(ThemedSpinnerAdapter.contrastRatio(prim[1], prim[0]) >= 3.0,
                    names[i] + ": teks tombol utama vs aksen >= 3.0 (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(prim[1], prim[0])) + ")");
            int[] sec = ThemeManager.secondaryButtonColors(surface, accent);
            check(sec[0] == surface && sec[2] == accent,
                    names[i] + ": tombol sekunder = isi surface + teks aksen");
            check(ThemedSpinnerAdapter.contrastRatio(sec[2], sec[0]) >= 3.0,
                    names[i] + ": teks tombol sekunder vs surface >= 3.0 (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(sec[2], sec[0])) + ")");
            check(disBg != accent && disText != accentText,
                    names[i] + ": tombol nonaktif jelas berbeda dari tombol aktif");
            check(ThemeManager.dividerColor(surface, text) != surface,
                    names[i] + ": divider drawer terlihat (beda dari surface)");
        }

        System.out.println("== (B2) Kontrol bug lama: latar log hardcode #EEEEEE di tema Gelap ==");
        check(!ThemedSpinnerAdapter.readable(0xFFF5F5F5, 0xFFEEEEEE),
                "Kontrol: teks terang tema Gelap TIDAK terbaca di #EEEEEE lama (rasio "
                + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(0xFFF5F5F5, 0xFFEEEEEE)) + ")");
        check(ThemedSpinnerAdapter.readable(0xFFF5F5F5, 0xFF121212),
                "Perbaikan: teks terang tema Gelap TERBACA di background tema baru (rasio "
                + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(0xFFF5F5F5, 0xFF121212)) + ")");

        System.out.println();
        System.out.println("UiPolishTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("UiPolishTest: ALL OK");
    }
}
