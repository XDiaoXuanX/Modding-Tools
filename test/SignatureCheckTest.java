import com.moddingtools.patcher.*;

import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.util.ArrayList;
import java.util.List;

/**
 * Harness host untuk SignatureCheck v2.5 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -cp <android.jar> -d /tmp/il2cpp-test-classes \
 *     stub-src/com/moddingtools/patcher/SignatureCheck.java test/SignatureCheckTest.java
 *   java -cp /tmp/il2cpp-test-classes SignatureCheckTest
 *
 * Yang diuji (logika murni — bagian Android verify(Context) tidak bisa
 * jalan di host, hanya di HP):
 *  (a) sidik jari sertifikat patcher.keystore ASLI (dibaca langsung dari
 *      keystore, bukan dari string hardcode) -> matches() LULUS, dan
 *      nilainya SAMA dengan konstanta EXPECTED_SHA256 di SignatureCheck.
 *  (b) sertifikat dari keystore BEDA (dibuat sekali-pakai dengan keytool)
 *      -> matches() GAGAL.
 *  (c) sidik jari kosong / null / rusak -> GAGAL.
 *  (d) normalisasi format: huruf kecil, pemisah ":", spasi, "-" -> LULUS.
 *  (e) sha256Hex: SHA-256 array kosong = nilai standar yang diketahui.
 *  (f) matchesAny: cocok bila SALAH SATU cocok (multi-signer).
 */
public class SignatureCheckTest {
    static int checks = 0;
    static int fails = 0;

    static void check(String name, boolean cond) {
        checks++;
        if (cond) {
            System.out.println("  OK   " + name);
        } else {
            fails++;
            System.out.println("  FAIL " + name);
        }
    }

    static String fingerprintOfKeystore(File ksFile, String storePass, String alias) throws Exception {
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        FileInputStream fis = new FileInputStream(ksFile);
        try {
            ks.load(fis, storePass.toCharArray());
        } finally {
            fis.close();
        }
        Certificate cert = ks.getCertificate(alias);
        if (cert == null) throw new IllegalStateException("alias " + alias + " tidak ada di " + ksFile);
        return SignatureCheck.sha256Hex(cert.getEncoded());
    }

    static String findKeytool() {
        String[] candidates = {
            "keytool",
            System.getProperty("user.home") + "/workspace/tools/jdk17/jdk-17.0.21.1+2/bin/keytool",
            "/usr/bin/keytool",
        };
        for (String c : candidates) {
            try {
                Process p = new ProcessBuilder(c, "-help").start();
                p.waitFor();
                if (p.exitValue() == 0) return c;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("SignatureCheckTest");

        // (e) sha256Hex sanity: SHA-256 dari array kosong (nilai standar).
        check("sha256Hex([]) = nilai standar",
                "E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855"
                        .equals(SignatureCheck.sha256Hex(new byte[0])));
        check("sha256Hex(null) = kosong", "".equals(SignatureCheck.sha256Hex(null)));

        // (a) keystore patcher asli — dibaca langsung dari file keystore.
        File patcherKs = new File("/home/hatch/workspace/il2cpp-patcher-app/patcher.keystore");
        String realFp = fingerprintOfKeystore(patcherKs, "moddingtools", "patcher");
        System.out.println("  sidik jari keystore patcher: " + realFp);
        check("sidik jari keystore == konstanta EXPECTED_SHA256",
                SignatureCheck.EXPECTED_SHA256.equals(realFp));
        check("keystore patcher asli -> matches() LULUS", SignatureCheck.matches(realFp));
        check("keystore patcher asli (format keytool, huruf kecil + ':') -> LULUS",
                SignatureCheck.matches(realFp.toLowerCase().replaceAll("(?<=..)(?=..)", ":")));

        // (b) keystore beda (sekali-pakai) -> GAGAL.
        String keytool = findKeytool();
        if (keytool == null) {
            System.out.println("  SKIP keystore beda: keytool tidak ditemukan");
        } else {
            File otherKs = new File("/tmp/sigtest-other.keystore");
            if (otherKs.exists()) otherKs.delete();
            List<String> cmd = new ArrayList<String>();
            cmd.add(keytool);
            cmd.add("-genkeypair");
            cmd.add("-keystore"); cmd.add(otherKs.getAbsolutePath());
            cmd.add("-alias"); cmd.add("other");
            cmd.add("-keyalg"); cmd.add("RSA");
            cmd.add("-keysize"); cmd.add("2048");
            cmd.add("-validity"); cmd.add("1");
            cmd.add("-storepass"); cmd.add("test123");
            cmd.add("-keypass"); cmd.add("test123");
            cmd.add("-dname"); cmd.add("CN=Other, O=Other, C=ID");
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            p.waitFor();
            if (p.exitValue() != 0) {
                System.out.println("  SKIP keystore beda: keytool gagal (exit " + p.exitValue() + ")");
            } else {
                String otherFp = fingerprintOfKeystore(otherKs, "test123", "other");
                System.out.println("  sidik jari keystore lain:  " + otherFp);
                check("keystore beda -> matches() GAGAL", !SignatureCheck.matches(otherFp));
                check("keystore beda != sidik jari patcher", !otherFp.equals(realFp));
                otherKs.delete();
            }
        }

        // (c) kosong / null / rusak -> GAGAL.
        check("matches(\"\") GAGAL", !SignatureCheck.matches(""));
        check("matches(null) GAGAL", !SignatureCheck.matches(null));
        check("matches(\"ZZZZ\") GAGAL", !SignatureCheck.matches("ZZZZ"));
        check("matches(63 hex) GAGAL", !SignatureCheck.matches(realFp.substring(1)));
        check("matches(65 hex) GAGAL", !SignatureCheck.matches(realFp + "00"));
        check("matchesAny(null) GAGAL", !SignatureCheck.matchesAny(null));
        check("matchesAny([]) GAGAL", !SignatureCheck.matchesAny(new String[0]));

        // (d) normalisasi format.
        String withColons = realFp.replaceAll("(?<=..)(?=..)", ":");
        check("normalisasi ':' -> LULUS", SignatureCheck.matches(withColons));
        check("normalisasi huruf kecil -> LULUS", SignatureCheck.matches(realFp.toLowerCase()));
        check("normalisasi spasi -> LULUS",
                SignatureCheck.matches(realFp.replaceAll("(?<=....)(?=....)", " ")));
        check("normalisasi '-' -> LULUS",
                SignatureCheck.matches(realFp.replaceAll("(?<=..)(?=..)", "-")));
        check("normalize(null) = kosong", "".equals(SignatureCheck.normalize(null)));

        // (f) matchesAny multi-signer.
        check("matchesAny([lain, asli]) LULUS",
                SignatureCheck.matchesAny(new String[]{
                        "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                        realFp}));
        check("matchesAny([lain, lain]) GAGAL",
                !SignatureCheck.matchesAny(new String[]{
                        "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                        "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB"}));

        System.out.println("SignatureCheckTest: " + (checks - fails) + "/" + checks + " OK"
                + (fails == 0 ? " — ALL OK" : " — ADA " + fails + " FAIL"));
        if (fails > 0) System.exit(1);
    }
}
