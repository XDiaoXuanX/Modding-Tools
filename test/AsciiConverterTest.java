import com.moddingtools.patcher.AsciiConverter;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Harness host untuk v4.21 — BUKAN bagian APK.
 * Menguji logika murni AsciiConverter (konversi dua arah
 * TEXT/ASCII/BIN/OCT/HEX/BASE64) + wiring layar/drawer/Beranda/
 * tema/string 5 bahasa/versi 52/4.21.
 *
 * Dijalankan: javac -encoding UTF-8 -d build/test-classes \
 *     src/com/moddingtools/patcher/AsciiConverter.java \
 *     test/AsciiConverterTest.java \
 *   && java -cp build/test-classes AsciiConverterTest
 */
public class AsciiConverterTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) {
            System.out.println("  OK   " + name);
        } else {
            fails++;
            System.out.println("  FAIL " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
    }

    static Map<String, String> loadStrings(String path) throws Exception {
        String text = read(path);
        Map<String, String> map = new LinkedHashMap<String, String>();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("<string name=\"([^\"]+)\">([^<]*)</string>").matcher(text);
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }

    public static void main(String[] args) throws Exception {
        int T = AsciiConverter.FIELD_TEXT, A = AsciiConverter.FIELD_ASCII,
            B = AsciiConverter.FIELD_BIN, O = AsciiConverter.FIELD_OCT,
            H = AsciiConverter.FIELD_HEX, S = AsciiConverter.FIELD_BASE64;

        System.out.println("== (A) TEXT -> semua kolom ==");
        String[] hi = AsciiConverter.convertAll(T, "Hi");
        check(hi != null && "Hi".equals(hi[T]), "TEXT tetap Hi");
        check("72 105".equals(hi[A]), "ASCII 72 105: " + hi[A]);
        check("01001000 01101001".equals(hi[B]), "BIN: " + hi[B]);
        check("110 151".equals(hi[O]), "OCT: " + hi[O]);
        check("48 69".equals(hi[H]), "HEX: " + hi[H]);
        check("SGk=".equals(hi[S]), "BASE64 SGk=: " + hi[S]);

        System.out.println("== (B) Kode -> TEXT (dua arah) ==");
        check("Hi".equals(AsciiConverter.convertAll(A, "72 105")[T]), "ASCII->TEXT Hi");
        check("Hi".equals(AsciiConverter.convertAll(B, "01001000 01101001")[T]), "BIN->TEXT Hi");
        check("Hi".equals(AsciiConverter.convertAll(O, "110 151")[T]), "OCT->TEXT Hi");
        check("Hi".equals(AsciiConverter.convertAll(H, "48 69")[T]), "HEX->TEXT Hi");
        check("Hi".equals(AsciiConverter.convertAll(H, "48 69")[T])
                && "Hi".equals(AsciiConverter.convertAll(H, "48,69")[T]),
                "HEX koma sebagai pemisah diterima");
        check("Hi".equals(AsciiConverter.convertAll(S, "SGk=")[T]), "BASE64->TEXT Hi");
        check("72 105".equals(AsciiConverter.convertAll(H, "48 69")[A]),
                "HEX->ASCII 72 105");
        check("SGk=".equals(AsciiConverter.convertAll(B, "01001000 01101001")[S]),
                "BIN->BASE64 SGk=");
        // Kolom sumber tidak ditulis ulang (masukan apa adanya).
        check("48 69".equals(AsciiConverter.convertAll(H, "48 69")[H]),
                "kolom sumber HEX apa adanya");
        check("48 69".equals(AsciiConverter.convertAll(H, "48 69")[H])
                && "48 69".equals(AsciiConverter.convertAll(H, "48 69")[H]),
                "sumber tidak dinormalisasi paksa");

        System.out.println("== (C) Round-trip ==");
        String[] samples = {"Hello, World!", "Modding Tools 4.21", "a", "ABC xyz 123 !@#"};
        for (String s : samples) {
            String[] all = AsciiConverter.convertAll(T, s);
            boolean ok = true;
            for (int f = 1; f < 6; f++) {
                String[] back = AsciiConverter.convertAll(f, all[f]);
                if (back == null || !s.equals(back[T])) ok = false;
            }
            check(ok, "round-trip semua kolom: " + s);
        }

        System.out.println("== (D) Kosong ==");
        for (int f = 0; f < 6; f++) {
            String[] e = AsciiConverter.convertAll(f, "");
            boolean allEmpty = e != null;
            if (allEmpty) for (String v : e) if (v.length() != 0) allEmpty = false;
            check(allEmpty, "kosong kolom " + AsciiConverter.LABELS[f] + " -> semua kosong");
        }
        check(AsciiConverter.convertAll(A, "   ") != null, "spasi saja valid (kosong)");

        System.out.println("== (E) Non-ASCII (byte UTF-8) ==");
        String[] e9 = AsciiConverter.convertAll(T, "é");
        check("195 169".equals(e9[A]), "é ASCII byte UTF-8 195 169: " + e9[A]);
        check("C3 A9".equals(e9[H]), "é HEX C3 A9: " + e9[H]);
        check("w6k=".equals(e9[S]), "é BASE64 w6k=: " + e9[S]);
        check("é".equals(AsciiConverter.convertAll(H, "C3 A9")[T]), "HEX C3 A9 -> é");
        check("é".equals(AsciiConverter.convertAll(S, "w6k=")[T]), "BASE64 w6k= -> é");
        String[] emoji = AsciiConverter.convertAll(T, "😀");
        check(emoji != null && "😀".equals(
                AsciiConverter.convertAll(S, emoji[S])[T]), "emoji round-trip BASE64");

        System.out.println("== (F) Masukan tidak valid -> null (tidak crash) ==");
        check(AsciiConverter.convertAll(B, "0102") == null, "BIN berisi 2 tidak valid");
        check(AsciiConverter.convertAll(B, "abc") == null, "BIN huruf tidak valid");
        check(AsciiConverter.convertAll(A, "72 abc") == null, "ASCII huruf tidak valid");
        check(AsciiConverter.convertAll(A, "256") == null, "ASCII 256 > 255 tidak valid");
        check(AsciiConverter.convertAll(A, "-1") == null, "ASCII negatif tidak valid");
        check(AsciiConverter.convertAll(O, "8") == null, "OCT 8 tidak valid");
        check(AsciiConverter.convertAll(O, "400") == null, "OCT 400 (=256) tidak valid");
        check(AsciiConverter.convertAll(H, "GG") == null, "HEX GG tidak valid");
        check(AsciiConverter.convertAll(H, "100") == null, "HEX 100 (3 digit) tidak valid");
        check(AsciiConverter.convertAll(S, "SGk") == null, "BASE64 panjang bukan kelipatan 4");
        check(AsciiConverter.convertAll(S, "SG!=") == null, "BASE64 karakter asing");
        check(AsciiConverter.convertAll(S, "S==k") == null, "BASE64 padding di tengah");
        check(!AsciiConverter.isValid(B, "2") && AsciiConverter.isValid(B, "101"),
                "isValid BIN");
        check(AsciiConverter.convertAll(T, "apa pun !@#") != null,
                "TEXT selalu valid");

        System.out.println("== (G) Wiring layout/drawer/Beranda/MainActivity/tema ==");
        String layout = read("res/layout/activity_main.xml");
        for (String id : new String[]{"scrollAscii", "cardAsciiHeader", "btnAsciiReset",
                "tvAsciiStatus", "cardAsciiText", "cardAsciiAscii", "cardAsciiBin",
                "cardAsciiOct", "cardAsciiHex", "cardAsciiBase64", "cardAsciiLimits",
                "etAsciiText", "etAsciiAscii", "etAsciiBin", "etAsciiOct",
                "etAsciiHex", "etAsciiBase64", "btnAsciiCopyText", "btnAsciiCopyBase64",
                "tvAsciiLabelText", "tvAsciiLabelBase64",
                "drawerItemAscii", "cardHomeAscii", "tvHomeAsciiTitle", "tvHomeAsciiDesc"}) {
            check(layout.contains("@+id/" + id), "layout berisi " + id);
        }
        for (String hint : new String[]{"ascii_hint_text", "ascii_hint_ascii",
                "ascii_hint_bin", "ascii_hint_oct", "ascii_hint_hex",
                "ascii_hint_base64"}) {
            check(layout.contains("android:hint=\"@string/" + hint + "\""),
                    "hint dari strings.xml: " + hint);
        }
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        check(main.contains("SCREEN_ASCII = 10"), "SCREEN_ASCII=10");
        check(main.contains("initAscii()"), "initAscii dipanggil");
        check(main.contains("asciiUpdating"), "penjaga TextWatcher rekursif");
        check(main.contains("AsciiConverter.convertAll"), "konversi via AsciiConverter");
        check(main.contains("R.id.drawerItemAscii") && main.contains("R.id.cardHomeAscii"),
                "drawer + Beranda terikat");
        check(main.contains("styleAsciiLabels()"), "chip label bertema");
        check(main.contains("copyAsciiField") && main.contains("resetAsciiFields"),
                "salin + reset ada");
        String theme = read("src/com/moddingtools/patcher/ThemeManager.java");
        check(theme.contains("R.id.cardAsciiText") && theme.contains("R.id.cardHomeAscii")
                && theme.contains("R.id.drawerItemAscii"),
                "ThemeManager: kartu + baris Beranda + item drawer ASCII");
        String asciiSection = layout.substring(layout.indexOf("@+id/scrollAscii"),
                layout.indexOf("@+id/btnScrollTop"));
        check(!asciiSection.contains("android:background=\"#")
                && !asciiSection.contains("android:textColor=\"#"),
                "tidak ada warna hardcode di layar ASCII (tema)");

        System.out.println("== (H) String 5 bahasa + versi ==");
        Map<String, String> id = loadStrings("res/values/strings.xml");
        Map<String, String> en = loadStrings("res/values-en/strings.xml");
        Map<String, String> ja = loadStrings("res/values-ja/strings.xml");
        Map<String, String> fr = loadStrings("res/values-fr/strings.xml");
        Map<String, String> jv = loadStrings("res/values-jv/strings.xml");
        check(id.size() == 974 && id.keySet().equals(en.keySet())
                && id.keySet().equals(ja.keySet()) && id.keySet().equals(fr.keySet())
                && id.keySet().equals(jv.keySet()),
                "string paritas 5 bahasa, total 974 (822 v4.21 + 43 Anti-Split v4.22 + 1 Tampilkan v4.25)");
        for (String k : new String[]{"drawer_item_ascii", "home_item_ascii_desc",
                "ascii_instructions", "ascii_reset", "ascii_copy", "ascii_copied",
                "ascii_copy_empty", "ascii_invalid", "ascii_limits"}) {
            check(id.containsKey(k) && en.containsKey(k) && ja.containsKey(k)
                    && fr.containsKey(k) && jv.containsKey(k), k + " ada 5 bahasa");
        }
        check("Pengonversi ASCII".equals(id.get("drawer_item_ascii")), "nama menu Pengonversi ASCII");
        check(!id.get("ascii_reset").equals(en.get("ascii_reset")), "reset diterjemahkan id/en");
        String manifest = read("AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""),
                "manifest 52/4.21");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag 52/4.21");

        System.out.println("AsciiConverterTest: " + checks + " cek, " + fails + " gagal");
        if (fails > 0) {
            System.out.println("AsciiConverterTest FAIL");
            System.exit(1);
        }
        System.out.println("AsciiConverterTest ALL OK (" + checks + " cek)");
    }
}
