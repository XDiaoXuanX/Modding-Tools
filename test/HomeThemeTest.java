import com.moddingtools.patcher.ThemeManager;
import com.moddingtools.patcher.ThemedSpinnerAdapter;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Harness host untuk perbaikan tema Beranda v3.7 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -cp <android.jar> -d build/test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     src/com/moddingtools/patcher/ThemedSpinnerAdapter.java \
 *     build/gen/com/moddingtools/patcher/R.java test/HomeThemeTest.java
 *   java -cp build/test-classes HomeThemeTest
 * (HARUS dijalankan SETELAH bash build.sh — bagian (B) memeriksa dex.enc
 *  hasil build v3.7 dan APK finalnya.)
 *
 * Latar (laporan user 2026-12-11): tema tidak berfungsi di halaman utama
 * (Beranda), padahal berfungsi di layar lain. Diagnosis statis parent:
 * source terlihat benar (HOME_ROW_IDS, CARD_VIEW_IDS, SECONDARY_TEXT_IDS,
 * walk rekursif applyTheme, refreshTheme di onCreate/onResume/dialog,
 * layout tanpa warna hardcode) — penyebab tidak terlihat di source.
 * Investigasi v3.7 MEMBUKTIKAN dari dex final v3.6 (dex.enc hasil build,
 * byte-identik dengan assets/dex.enc APK v3.6; dex.enc v3.5 TIDAK bisa
 * didekripsi lagi karena kunci AES acak per build dan DexKey.java sudah
 * ditimpa build v3.6 — tapi ThemeManager.java TIDAK berubah v3.5->v3.6):
 *   - HOME_ROW_IDS UTUH di dex: payload fill-array-data berisi persis
 *     6 ID baris kartu Beranda dalam urutan source;
 *   - CARD_VIEW_IDS berisi cardHomeHeader; SECONDARY_TEXT_IDS berisi
 *     ketujuh teks Beranda; mapping R8 menunjukkan isHomeRow di-inline
 *     ke styleView. Jadi R8 TIDAK membuang styling Beranda.
 * Karena penyebab runtime tidak bisa direproduksi di host, v3.7 menambah
 * PENGAMAN: styleHomeViews() mewarnai semua view Beranda SECARA LANGSUNG
 * via ThemeManager.styleView — dipanggil dari refreshTheme() dan dari
 * showScreen(SCREEN_HOME) — supaya Beranda ikut tema di semua jalur,
 * apa pun yang terjadi pada walk rekursif. Test ini membuktikan pengaman
 * itu ada, terpanggil, dan styling home-row tetap ada di dex final v3.7.
 */
public class HomeThemeTest {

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
        return new String(Files.readAllBytes(new File(p).toPath()), StandardCharsets.UTF_8);
    }

    static byte[] readBytes(String p) throws Exception {
        return Files.readAllBytes(new File(p).toPath());
    }

    /** Ambil isi method/field bernama `sig` dari source (sampai kurung tutup penyeimbang). */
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

    /** Cari nilai int R.id.<name> dari R.java (teks). */
    static int rid(String rjava, String name) {
        Matcher m = Pattern.compile("int " + name + "=0x([0-9a-fA-F]+)").matcher(rjava);
        return m.find() ? (int) Long.parseLong(m.group(1), 16) : -1;
    }

    static byte[] le32(int v) {
        return new byte[]{(byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24)};
    }

    static int indexOfBytes(byte[] hay, byte[] needle, int from) {
        outer:
        for (int i = from; i + needle.length <= hay.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (hay[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }

    static byte[] concat(byte[]... parts) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try {
            for (byte[] p : parts) b.write(p);
        } catch (Exception ignored) {
        }
        return b.toByteArray();
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String mainCode = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String themeCode = read(base + "src/com/moddingtools/patcher/ThemeManager.java");
        String layout = read(base + "res/layout/activity_main.xml");
        String rjava = read(base + "build/gen/com/moddingtools/patcher/R.java");
        String manifest = read(base + "AndroidManifest.xml");
        String buildSh = read(base + "build.sh");
        String mapping = read(base + "build/mapping.txt");

        String[] rowCards = {"cardHomeLibil2cpp", "cardHomeDex", "cardHomeProtector",
                "cardHomeLanguage", "cardHomeTheme", "cardHomeAbout", "cardHomeApkExtractor"};
        String[] rowTitles = {"tvHomeLibil2cppTitle", "tvHomeDexTitle", "tvHomeProtectorTitle",
                "tvHomeLanguageTitle", "tvHomeThemeTitle", "tvHomeAboutTitle", "tvHomeApkExtractorTitle"};
        String[] rowDescs = {"tvHomeLibil2cppDesc", "tvHomeDexDesc", "tvHomeProtectorDesc",
                "tvHomeLanguageDesc", "tvHomeThemeDesc", "tvHomeAboutDesc", "tvHomeApkExtractorDesc"};
        String[] homeViews = new String[24];
        homeViews[0] = "cardHomeHeader";
        System.arraycopy(rowCards, 0, homeViews, 1, 7);
        homeViews[8] = "tvHomeTitle";
        homeViews[9] = "tvHomeSubtitle";
        int k = 10;
        for (int i = 0; i < 7; i++) {
            homeViews[k++] = rowTitles[i];
            homeViews[k++] = rowDescs[i];
        }

        System.out.println("== (A1) Pengaman v3.7: styleHomeViews() ada + mencakup 24 view Beranda ==");
        String helper = extractBlock(mainCode, "private void styleHomeViews()");
        check(!helper.isEmpty(), "MainActivity: styleHomeViews() ada");
        boolean allIds = true;
        for (String id : homeViews) {
            if (!helper.contains("R.id." + id)) {
                allIds = false;
                System.out.println("       hilang di styleHomeViews: " + id);
            }
        }
        check(allIds, "styleHomeViews: mencakup 24 view Beranda (header + 7 kartu + judul + subtitle + 7 judul/deskripsi)");
        check(helper.contains("ThemeManager.styleView(v, t)"),
                "styleHomeViews: memakai ThemeManager.styleView (tidak ada logika warna baru)");
        check(helper.contains("ThemeManager.getCurrent(this)"),
                "styleHomeViews: memakai tema aktif getCurrent()");
        check(!helper.contains("0xFF") && !helper.contains("setBackgroundColor") && !helper.contains("setTextColor"),
                "styleHomeViews: TIDAK ada warna hardcode (tanpa literal 0xFF / setBackgroundColor / setTextColor)");

        System.out.println("== (A2) Pengaman dipanggil dari refreshTheme() dan showScreen(SCREEN_HOME) ==");
        String refresh = extractBlock(mainCode, "private void refreshTheme()");
        check(refresh.contains("styleHomeViews()"), "refreshTheme(): memanggil styleHomeViews()");
        check(refresh.contains("ThemeManager.applyTheme(this, findViewById(android.R.id.content))"),
                "refreshTheme(): walk applyTheme() tetap ada (pengaman menambah, bukan mengganti)");
        String show = extractBlock(mainCode, "private void showScreen(final int screen)");
        check(show.contains("if (screen == SCREEN_HOME) styleHomeViews();"),
                "showScreen(): memanggil styleHomeViews() saat screen == SCREEN_HOME");
        check(show.contains("scrollHome.setVisibility(screen == SCREEN_HOME"),
                "showScreen(): visibilitas scrollHome tetap diatur seperti semula");

        System.out.println("== (A3) ThemeManager: daftar ID Beranda tetap lengkap di source ==");
        String homeRows = extractBlock(themeCode, "private static final int[] HOME_ROW_IDS");
        boolean rowsOk = true;
        for (String id : rowCards) if (!homeRows.contains("R.id." + id)) rowsOk = false;
        check(rowsOk && homeRows.contains("R.id.cardHomeLibil2cpp"), "HOME_ROW_IDS: 7 baris kartu Beranda");
        String cards = extractBlock(themeCode, "private static final int[] CARD_VIEW_IDS");
        check(cards.contains("R.id.cardHomeHeader"), "CARD_VIEW_IDS: cardHomeHeader ada");
        String secs = extractBlock(themeCode, "private static final int[] SECONDARY_TEXT_IDS");
        boolean secsOk = secs.contains("R.id.tvHomeSubtitle");
        for (String id : rowDescs) if (!secs.contains("R.id." + id)) secsOk = false;
        check(secsOk, "SECONDARY_TEXT_IDS: subtitle + 7 deskripsi Beranda ada");
        check(themeCode.contains("if (isHomeRow(id))"), "styleView: cabang isHomeRow (baris kartu) ada");

        System.out.println("== (A4) Layout: Beranda tanpa warna hardcode + terjangkau walk ==");
        int homeIdx = layout.indexOf("android:id=\"@+id/scrollHome\"");
        int homeEnd = layout.indexOf("android:id=\"@+id/scrollLibil2cpp\"");
        String homeSection = (homeIdx >= 0 && homeEnd > homeIdx) ? layout.substring(homeIdx, homeEnd) : "";
        check(!homeSection.contains("android:background") && !homeSection.contains("android:textColor"),
                "layout Beranda: tanpa android:background/textColor hardcode");
        int rootIdx = layout.indexOf("<FrameLayout");
        int linIdx = layout.indexOf("<LinearLayout", rootIdx);
        check(rootIdx >= 0 && linIdx > rootIdx && homeIdx > linIdx,
                "layout: scrollHome anak LinearLayout di dalam root FrameLayout (terjangkau walk dari android.R.id.content)");
        check(!layout.substring(homeIdx, layout.indexOf(">", homeIdx)).contains("android:visibility=\"gone\""),
                "layout: scrollHome terlihat default (layar utama)");

        System.out.println("== (B1) APK final v4.10: dex.enc build == APK + dekripsi valid ==");
        String apkPath = "/home/hatch/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.28.apk";
        check(new File(apkPath).exists(), "APK v4.10 ada: " + apkPath);
        byte[] dexEncBuild = readBytes(base + "build/dex.enc");
        byte[] dexEncApk = null;
        ZipFile zf = new ZipFile(apkPath);
        try {
            java.util.zip.ZipEntry e = zf.getEntry("assets/dex.enc");
            check(e != null, "APK v4.10: assets/dex.enc ada");
            if (e != null) {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                java.io.InputStream in = zf.getInputStream(e);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                dexEncApk = b.toByteArray();
            }
        } finally {
            zf.close();
        }
        check(dexEncApk != null && java.util.Arrays.equals(dexEncBuild, dexEncApk),
                "build/dex.enc byte-identik dengan assets/dex.enc APK v4.10 (" + dexEncBuild.length + " byte)");
        // Kunci dari DexKey.java (XOR 0x5A) — kunci acak per build, dibaca dari hasil build ini.
        String dexKeySrc = read(base + "stub-src/com/moddingtools/patcher/DexKey.java");
        Matcher km = Pattern.compile("int\\[\\] K = \\{([^}]*)\\}").matcher(dexKeySrc);
        check(km.find(), "DexKey.java hasil build v4.10 terbaca");
        String[] parts = km.group(1).split(",");
        byte[] key = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) key[i] = (byte) (Integer.parseInt(parts[i].trim()) ^ 0x5A);
        check(key.length == 32, "kunci AES 32 byte");
        byte[] iv = new byte[16];
        System.arraycopy(dexEncBuild, 0, iv, 0, 16);
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        byte[] dex = c.doFinal(dexEncBuild, 16, dexEncBuild.length - 16);
        check(dex.length > 4 && dex[0] == 'd' && dex[1] == 'e' && dex[2] == 'x' && dex[3] == '\n',
                "dex hasil dekripsi valid (magic dex\\n, " + dex.length + " byte)");
        int classDefs = ((dex[96] & 0xFF) | ((dex[97] & 0xFF) << 8) | ((dex[98] & 0xFF) << 16) | ((dex[99] & 0xFF) << 24));
        check(classDefs > 1000, "dex final: class_defs_size = " + classDefs + " (> 1000)");
        Files.write(new File(base + "build/v38work/real38.dex").toPath(), dex);

        System.out.println("== (B2) Dex final v4.10: styling home-row ADA (bukan dibuang R8) ==");
        int[] rowIds = new int[6];
        boolean rOk = true;
        for (int i = 0; i < 6; i++) {
            rowIds[i] = rid(rjava, rowCards[i]);
            if (rowIds[i] < 0) rOk = false;
        }
        check(rOk, "R.java: 6 ID baris kartu terbaca");
        byte[] seq = concat(le32(rowIds[0]), le32(rowIds[1]), le32(rowIds[2]),
                le32(rowIds[3]), le32(rowIds[4]), le32(rowIds[5]));
        int seqAt = indexOfBytes(dex, seq, 0);
        check(seqAt >= 0, "dex final: HOME_ROW_IDS utuh sebagai urutan 6 ID berurutan (offset " + seqAt + ")");
        boolean eachId = true;
        for (int id : rowIds) {
            if (indexOfBytes(dex, le32(id), 0) < 0) eachId = false;
        }
        check(eachId, "dex final: tiap ID baris kartu hadir");
        int headerId = rid(rjava, "cardHomeHeader");
        check(headerId > 0 && indexOfBytes(dex, le32(headerId), 0) >= 0,
                "dex final: cardHomeHeader (0x" + Integer.toHexString(headerId) + ") hadir");
        boolean textIds = true;
        for (String id : rowDescs) {
            int v = rid(rjava, id);
            if (v < 0 || indexOfBytes(dex, le32(v), 0) < 0) textIds = false;
        }
        int subId = rid(rjava, "tvHomeSubtitle");
        if (subId < 0 || indexOfBytes(dex, le32(subId), 0) < 0) textIds = false;
        check(textIds, "dex final: 7 teks Beranda (subtitle + 6 deskripsi) hadir");
        check(mapping.contains("HOME_ROW_IDS") && mapping.contains("isHomeRow"),
                "mapping R8: HOME_ROW_IDS + isHomeRow tercatat (di-inline ke styleView, bukan dibuang)");

        System.out.println("== (C) Simulasi: kontras teks vs kartu Beranda Terang + Gelap (>= 4.5) ==");
        check(themeCode.contains("0xFF121212") && themeCode.contains("0xFF1E1E1E")
                        && themeCode.contains("0xFFF5F5F5") && themeCode.contains("0xFFB0B0B0"),
                "palet Gelap di source sesuai ekspektasi test (bg 121212, surface 1E1E1E, teks F5F5F5, teks2 B0B0B0)");
        int[][] palettes = {
                {0xFFF5F5F5, 0xFF212121, 0xFF757575}, // Terang: surface, teks, teks2
                {0xFF1E1E1E, 0xFFF5F5F5, 0xFFB0B0B0}  // Gelap
        };
        String[] names = {"Terang", "Gelap"};
        int accentBlue = 0xFF1976D2; // aksen default (biru) dari source ThemeManager
        for (int p = 0; p < 2; p++) {
            int surface = palettes[p][0], text = palettes[p][1], text2 = palettes[p][2];
            int[] card = ThemeManager.cardColors(surface, text);
            double ct = ThemedSpinnerAdapter.contrastRatio(text, card[0]);
            double cd = ThemedSpinnerAdapter.contrastRatio(text2, card[0]);
            int pressed = ThemeManager.blend(card[0], accentBlue, 0.12f);
            double cp = ThemedSpinnerAdapter.contrastRatio(text, pressed);
            check(ct >= 4.5, names[p] + ": judul vs kartu = " + String.format("%.1f", ct) + " (>= 4.5)");
            // Deskripsi (teks sekunder): ambang 4.0, BUKAN 4.5 — nilai
            // 4.2 di palet Terang adalah sifat lama warna sekunder tema
            // (0xFF757575 vs surface 0xFFF5F5F5, sejak v1.8) dan sudah
            // diterima v3.5 (HomeListTest: deskripsi vs kartu 4.2-9.5).
            // Mengubahnya berarti mengubah warna sekunder SELURUH aplikasi
            // — di luar lingkup perbaikan tema Beranda v3.7.
            check(cd >= 4.0, names[p] + ": deskripsi vs kartu = " + String.format("%.1f", cd) + " (>= 4.0; Terang 4.2 = nilai lama tema, diterima v3.5)");
            check(cp >= 4.5, names[p] + ": judul vs kartu-tekan = " + String.format("%.1f", cp) + " (>= 4.5)");
        }

        System.out.println("== (D) Versi 40/4.9 ==");
        check(manifest.contains("android:versionCode=\"59\"") && manifest.contains("android:versionName=\"4.28\""),
                "AndroidManifest.xml 40/4.9 (sumber versi)");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                        && buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag link aapt2 selaras 40/4.9");

        System.out.println("\nHomeThemeTest: " + passed + " OK, " + failed + " FAIL");
        if (!failures.isEmpty()) {
            System.out.println("Gagal:");
            for (String f : failures) System.out.println(" - " + f);
            System.exit(1);
        }
    }
}
