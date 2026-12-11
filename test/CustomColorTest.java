import com.moddingtools.patcher.*;

/**
 * Harness host untuk helper warna ThemeManager (parseHex/toHex/blend —
 * Java murni, tanpa kelas Android). Dijalankan dengan JDK sistem:
 *   javac -cp <android.jar> -d /tmp/il2cpp-test-classes <logic sources> test/CustomColorTest.java
 *   java -cp /tmp/il2cpp-test-classes CustomColorTest
 */
public class CustomColorTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        // --- parseHex ---
        check(ThemeManager.parseHex("#FF0000") != null
                && ThemeManager.parseHex("#FF0000") == 0xFFFF0000, "parseHex #FF0000");
        check(ThemeManager.parseHex("00FF00") != null
                && ThemeManager.parseHex("00FF00") == 0xFF00FF00, "parseHex tanpa #");
        check(ThemeManager.parseHex("#ff0000") != null
                && ThemeManager.parseHex("#ff0000") == 0xFFFF0000, "parseHex huruf kecil");
        check(ThemeManager.parseHex("#80FF0000") != null
                && ThemeManager.parseHex("#80FF0000") == 0x80FF0000, "parseHex #AARRGGBB");
        check(ThemeManager.parseHex("#FFF") == null, "parseHex 3 digit ditolak");
        check(ThemeManager.parseHex("#GGGGGG") == null, "parseHex karakter invalid ditolak");
        check(ThemeManager.parseHex("") == null, "parseHex kosong ditolak");
        check(ThemeManager.parseHex(null) == null, "parseHex null ditolak");
        check(ThemeManager.parseHex("  #123456  ") != null
                && ThemeManager.parseHex("  #123456  ") == 0xFF123456, "parseHex spasi di-trim");

        // --- toHex (round-trip) ---
        check("#FF0000".equals(ThemeManager.toHex(0xFFFF0000)), "toHex merah");
        check("#123456".equals(ThemeManager.toHex(0xFF123456)), "toHex 123456");
        check("#00FF00".equals(ThemeManager.toHex(0xFF00FF00)), "toHex hijau");
        for (int c : new int[]{0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFF123456, 0xFFABCDEF}) {
            check(ThemeManager.parseHex(ThemeManager.toHex(c)) == c,
                    "round-trip " + ThemeManager.toHex(c));
        }

        // --- blend ---
        check(ThemeManager.blend(0xFF000000, 0xFFFFFFFF, 0f) == 0xFF000000, "blend ratio 0");
        check(ThemeManager.blend(0xFF000000, 0xFFFFFFFF, 1f) == 0xFFFFFFFF, "blend ratio 1");
        int mid = ThemeManager.blend(0xFF000000, 0xFFFFFFFF, 0.5f);
        check(mid == 0xFF808080, "blend 0.5 hitam-putih = #808080, dapat " + ThemeManager.toHex(mid));
        check(ThemeManager.blend(0xFFFF0000, 0xFF0000FF, 0.5f) == 0xFF800080,
                "blend 0.5 merah-biru = ungu #800080");
        check(ThemeManager.blend(0xFF000000, 0xFFFFFFFF, -1f) == 0xFF000000, "blend ratio <0 dijepit");
        check(ThemeManager.blend(0xFF000000, 0xFFFFFFFF, 2f) == 0xFFFFFFFF, "blend ratio >1 dijepit");

        // --- default custom = 6 warna, sama dengan tema Terang + Biru ---
        check(ThemeManager.DEFAULT_CUSTOM.length == ThemeManager.CUSTOM_COUNT,
                "DEFAULT_CUSTOM 6 warna");
        check(ThemeManager.DEFAULT_CUSTOM[ThemeManager.CUSTOM_BG] == 0xFFFFFFFF, "default latar putih");
        check(ThemeManager.DEFAULT_CUSTOM[ThemeManager.CUSTOM_ACCENT] == 0xFF1976D2, "default aksen biru");

        System.out.println("CustomColorTest: " + (checks - fails) + "/" + checks + " OK"
                + (fails == 0 ? " — ALL OK" : " — ADA " + fails + " GAGAL"));
        if (fails > 0) System.exit(1);
    }
}
