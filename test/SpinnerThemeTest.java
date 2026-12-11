import com.moddingtools.patcher.*;

/**
 * Harness host untuk adapter Spinner bertema v2.0 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -cp <android.jar> -d /tmp/il2cpp-test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     src/com/moddingtools/patcher/ThemedSpinnerAdapter.java \
 *     build/gen/com/moddingtools/patcher/R.java test/SpinnerThemeTest.java
 *   java -cp /tmp/il2cpp-test-classes SpinnerThemeTest
 *
 * Yang diuji (tanpa HP, hanya logika warna murni):
 *  (a) Warna baris terpilih + popup MENGIKUTI tema yang diberikan
 *      (Gelap, Terang, Custom) — teks == textPrimary tema, latar popup
 *      == surface tema; bukan warna sistem yang tetap.
 *  (b) Kontras terbaca di semua tema: rasio kontras teks vs latar >= 3.0
 *      (terpilih: teks vs background aplikasi; popup: teks vs surface).
 *  (c) Bug yang dilaporkan: di tema Gelap, teks Spinner DULU gelap
 *      (0xFF212121, textColorPrimary sistem) di atas latar gelap — kini
 *      teks HARUS terang (luminansi > 0.5).
 *  (d) Ganti tema mengubah warna (Gelap -> Terang memberi warna beda).
 *  (e) Sanity contrastRatio: hitam vs putih = 21.0, warna sama = 1.0.
 */
public class SpinnerThemeTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + name);
        } else {
            System.out.println("  OK  " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        // Nilai tema = cabang getCurrent() di ThemeManager (preset).
        // Gelap: bg 0xFF121212, surface 0xFF1E1E1E, teks 0xFFF5F5F5.
        // Terang: bg 0xFFFFFFFF, surface 0xFFF5F5F5, teks 0xFF212121.
        // Custom: bg gelap 0xFF101010, surface 0xFF202020, teks kuning 0xFFFFFF00.
        int[][] themes = {
                // {bg, surface, textPrimary} — Gelap
                {0xFF121212, 0xFF1E1E1E, 0xFFF5F5F5},
                // Terang
                {0xFFFFFFFF, 0xFFF5F5F5, 0xFF212121},
                // Custom (latar gelap, teks kuning)
                {0xFF101010, 0xFF202020, 0xFFFFFF00},
                // Custom (latar terang, teks ungu tua)
                {0xFFFFF8E1, 0xFFFFECB3, 0xFF4A148C},
        };
        String[] names = {"Gelap", "Terang", "Custom-gelap", "Custom-terang"};

        for (int i = 0; i < themes.length; i++) {
            int bg = themes[i][0], surface = themes[i][1], text = themes[i][2];
            // (a) baris terpilih mengikuti tema
            int[] sel = ThemedSpinnerAdapter.selectedColors(text);
            check(sel[0] == text, names[i] + ": teks terpilih == textPrimary tema");
            check(sel[1] == 0x00000000, names[i] + ": latar terpilih transparan");
            // (a) baris popup mengikuti tema
            int[] dd = ThemedSpinnerAdapter.dropdownColors(text, surface);
            check(dd[0] == text, names[i] + ": teks popup == textPrimary tema");
            check(dd[1] == surface, names[i] + ": latar popup == surface tema");
            // (b) kontras terbaca
            check(ThemedSpinnerAdapter.readable(sel[0], bg),
                    names[i] + ": teks terpilih terbaca di atas background (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(sel[0], bg)) + ")");
            check(ThemedSpinnerAdapter.readable(dd[0], dd[1]),
                    names[i] + ": teks popup terbaca di atas surface (rasio "
                    + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(dd[0], dd[1])) + ")");
        }

        // (c) bug laporan: tema Gelap dulu teks gelap sistem (0xFF212121)
        // di atas latar gelap — sekarang teks harus terang.
        int[] darkSel = ThemedSpinnerAdapter.selectedColors(0xFFF5F5F5);
        check(ThemedSpinnerAdapter.luminance(darkSel[0]) > 0.5,
                "Gelap: teks Spinner terang (luminansi > 0.5), bukan gelap sistem");
        check(darkSel[0] != 0xFF212121, "Gelap: teks bukan 0xFF212121 (warna sistem lama)");
        check(!ThemedSpinnerAdapter.readable(0xFF212121, 0xFF121212),
                "Kontrol: teks sistem lama 0xFF212121 TIDAK terbaca di latar gelap (rasio "
                + String.format("%.1f", ThemedSpinnerAdapter.contrastRatio(0xFF212121, 0xFF121212)) + ")");

        // (d) ganti tema mengubah warna
        int[] darkDd = ThemedSpinnerAdapter.dropdownColors(0xFFF5F5F5, 0xFF1E1E1E);
        int[] lightDd = ThemedSpinnerAdapter.dropdownColors(0xFF212121, 0xFFF5F5F5);
        check(darkDd[0] != lightDd[0] && darkDd[1] != lightDd[1],
                "Ganti Gelap->Terang mengubah warna teks + latar popup");

        // (e) sanity contrastRatio
        check(Math.abs(ThemedSpinnerAdapter.contrastRatio(0xFF000000, 0xFFFFFFFF) - 21.0) < 0.01,
                "contrastRatio hitam vs putih = 21.0");
        check(Math.abs(ThemedSpinnerAdapter.contrastRatio(0xFF123456, 0xFF123456) - 1.0) < 0.01,
                "contrastRatio warna sama = 1.0");

        System.out.println("SpinnerThemeTest: " + (checks - fails) + "/" + checks + " OK");
        if (fails > 0) throw new RuntimeException(fails + " cek GAGAL");
    }
}
