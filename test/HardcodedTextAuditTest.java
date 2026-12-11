import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * v4.27: penjaga teks hardcoded yang tampil ke user.
 *
 * TranslationAuditTest lama hanya menjaga paritas strings.xml, sehingga
 * teks Indonesia/Inggris di Java/layout bisa lolos dan tidak mengikuti
 * bahasa aktif. Tes ini memindai:
 *  - android:text/hint/label/contentDescription di layout + manifest;
 *  - literal dalam statement tampil Android-facing (setText/setHint/
 *    dialog/toast/log/throw/newPlainText/notifikasi/StringBuilder sb).
 *
 * Allowlist hanya simbol, label teknis yang memang tidak diterjemahkan
 * (R8/Pairip/OLLVM/Power/Protector/Level/TEXT/ASCII/BIN/OCT/HEX/BASE64),
 * nama file/path/kelas, dan fragmen format teknis. Teks kalimat baru
 * WAJIB masuk strings.xml lima bahasa.
 */
public class HardcodedTextAuditTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) System.out.println("  OK   " + name);
        else {
            fails++;
            System.out.println("  FAIL " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
    }

    static final Set<String> ALLOW_LAYOUT = new HashSet<String>(Arrays.asList(
            "", "☰", "←", "⌕", "⋮", "⚙", "↑", "↓",
            "TEXT", "ASCII", "BIN", "OCT", "HEX", "BASE64"));

    static final Set<String> ALLOW_LITERAL = new HashSet<String>(Arrays.asList(
            "v", "OK", "METHOD", "FIELD", "UTF-8", "transfer", "rt", ".apk",
            "dex: ", ", .so: ", ", IL2CPP: ", ", Flutter: ", ", Jiagu: ",
            "Flutter: ", "Jiagu: ", "Level: ", "META-INF: ",
            "V1 (JAR): ", "V2/V3 (APK Signing Block): ",
            "libapp.so: ", "libflutter.so: ", "libfrida-gadget.so",
            ", api ", ", sha256:", " ms)", " + .idsig", ") — signed.apk, ",
            "\\uD83D\\uDCC1", "\\uD83D\\uDCC4", "\\uD83D\\uDCE6"));

    static boolean allowedLiteral(String v) {
        if (!Pattern.compile("[A-Za-z]{2,}").matcher(v).find()) return true;
        if (ALLOW_LITERAL.contains(v)) return true;
        // Nama file/path/kelas/MIME dan fragmen teknis bukan kalimat UI.
        if (v.matches("[A-Za-z0-9_./-]+\\.(apk|apks|dex|so|xml|arsc|zip|txt|idsig)")) return true;
        if (v.matches("[a-z]+(\\.[a-z0-9_]+)+")) return true;
        if (v.matches("[A-Z0-9_./: -]+") && v.length() <= 12) return true;
        return false;
    }

    /** Hapus komentar Java tanpa merusak string/char literal. */
    static String stripComments(String s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        String state = "code";
        while (i < s.length()) {
            char c = s.charAt(i);
            char n = i + 1 < s.length() ? s.charAt(i + 1) : 0;
            if ("code".equals(state)) {
                if (c == '/' && n == '*') { out.append("  "); i += 2; state = "block"; }
                else if (c == '/' && n == '/') { out.append("  "); i += 2; state = "line"; }
                else if (c == '"') { out.append(c); i++; state = "str"; }
                else if (c == '\'') { out.append(c); i++; state = "char"; }
                else { out.append(c); i++; }
            } else if ("block".equals(state)) {
                if (c == '*' && n == '/') { out.append("  "); i += 2; state = "code"; }
                else { out.append(c == '\n' ? '\n' : ' '); i++; }
            } else if ("line".equals(state)) {
                out.append(c == '\n' ? '\n' : ' ');
                if (c == '\n') state = "code";
                i++;
            } else {
                out.append(c); i++;
                if (c == '\\' && i < s.length()) { out.append(s.charAt(i)); i++; }
                else if (("str".equals(state) && c == '"')
                        || ("char".equals(state) && c == '\'')) state = "code";
            }
        }
        return out.toString();
    }

    static List<String> statements(String s) {
        List<String> out = new ArrayList<String>();
        int start = 0;
        String state = "code";
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ("code".equals(state)) {
                if (c == '"') state = "str";
                else if (c == '\'') state = "char";
                else if (c == ';') {
                    out.add(s.substring(start, i + 1));
                    start = i + 1;
                }
            } else {
                if (c == '\\') i++;
                else if (("str".equals(state) && c == '"')
                        || ("char".equals(state) && c == '\'')) state = "code";
            }
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== Layout + manifest ==");
        List<String> badLayout = new ArrayList<String>();
        for (String path : new String[]{"res/layout/activity_main.xml",
                "AndroidManifest.xml"}) {
            String xml = read(path);
            Matcher m = Pattern.compile(
                    "android:(?:text|hint|label|contentDescription)=\"([^\"]*)\"")
                    .matcher(xml);
            while (m.find()) {
                String v = m.group(1);
                if (!v.startsWith("@") && !ALLOW_LAYOUT.contains(v)) {
                    badLayout.add(path + ": " + v);
                }
            }
        }
        check(badLayout.isEmpty(),
                "layout/manifest tanpa teks hardcoded (pelanggar: " + badLayout + ")");

        System.out.println("== Java Android-facing ==");
        String[] files = {
            "MainActivity.java", "InstallReceiver.java",
            "LocalizedInstallMessages.java", "TransferRuntime.java",
            "TransferService.java", "ModFileProvider.java",
            "PowerAccessibilityService.java", "ThemeManager.java",
            "ThemedSpinnerAdapter.java", "EffectOverlayView.java",
            "EffectSound.java", "PressAnim.java"
        };
        Pattern display = Pattern.compile(
                "\\b(?:setText|setHint|setTitle|setMessage|setPositiveButton|"
                + "setNegativeButton|setNeutralButton|toast|log\\w*|makeText|"
                + "newPlainText|setContentTitle|setContentText)\\s*\\("
                + "|\\bthrow\\s+new\\s+\\w*Exception\\s*\\("
                + "|\\bsb\\.append\\s*\\(");
        Pattern literal = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"");
        List<String> bad = new ArrayList<String>();
        for (String file : files) {
            String src = stripComments(read(
                    "src/com/moddingtools/patcher/" + file));
            for (String stmt : statements(src)) {
                if (!display.matcher(stmt).find()) continue;
                Matcher m = literal.matcher(stmt);
                while (m.find()) {
                    String v = m.group(1);
                    if (!allowedLiteral(v)) bad.add(file + ": \"" + v + "\"");
                }
            }
        }
        check(bad.isEmpty(),
                "literal tampil Java hanya allowlist teknis (pelanggar: " + bad + ")");

        System.out.println("== Jalur ringkasan/status lama tidak dipakai tampil ==");
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        String receiver = read("src/com/moddingtools/patcher/InstallReceiver.java");
        check(!main.contains("InstallSessionPlan.formatStatus")
                && !receiver.contains("InstallSessionPlan.formatStatus")
                && !receiver.contains("InstallConfirm.fallbackMessage"),
                "status/fallback install lewat LocalizedInstallMessages");
        check(!main.contains("r.summary") && !main.contains("res.summary;")
                && !main.contains("fd.summary") && !main.contains(".display()")
                && !main.contains("parseResult.summary()")
                && !main.contains("rvaResult.summary()"),
                "ringkasan murni diformat ulang dari strings.xml");
        check(main.contains("localizedDexExportSummary")
                && main.contains("localizedObfuscateSummary")
                && main.contains("localizedFakeDexSummary")
                && main.contains("localizedJiaguSummary")
                && main.contains("localizedPairipSummary")
                && main.contains("localizedStringObfuscatorSummary"),
                "helper ringkasan lokal ada");

        System.out.println();
        if (fails == 0) {
            System.out.println("HardcodedTextAuditTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("HardcodedTextAuditTest: " + fails
                    + " FAIL dari " + checks + " cek");
            System.exit(1);
        }
    }
}
