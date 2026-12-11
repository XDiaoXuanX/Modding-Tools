import com.moddingtools.patcher.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Harness host untuk sign V1-V4 + alur bertahap v1.5 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/SignSchemesTest.java
 *   java -cp /tmp/il2cpp-test-classes SignSchemesTest
 *
 * Yang diuji (tanpa HP, memakai split MBS 1.0.9 asli):
 *  (a) KEDELAPAN skema Spinner (posisi 0-7, sama seperti MainActivity):
 *      sign unsigned.apk hasil rebuild -> periksa dengan `apksigner verify
 *      --verbose` skema mana yang true, dengan verifySchemes() internal,
 *      keberadaan .idsig, dan verifyV4() manual.
 *      - V1 saja -> apksigner v1=true (tanpa blok v2/v3, quirk tidak muncul).
 *      - V4 saja -> V2 diaktifkan OTOMATIS + .idsig ada + verifyV4 OK.
 *      - apksigner 0.9 (build-tools r34) DOKUMENTASI quirks: v1=false begitu
 *        ada blok v2/v3 (padahal jarsigner "jar verified" + verifySchemes
 *        v1=true), dan v4=false bahkan untuk .idsig buatannya sendiri —
 *        keduanya BUKAN kegagalan sign, dan test mengasersi perilaku itu
 *        secara eksplisit supaya tidak disalahartikan.
 *  (b) Callback progres tahap sign: urutan + jumlah tahap sesuai skema
 *      (V1+V2+V3+V4 -> 4 tahap; V4 saja -> 2 tahap [V2, V4]).
 *  (c) Progres rebuild: listener menerima nilai naik dan berakhir 100%.
 *  (d) Alur bertahap (logika): rebuild saja -> unsigned ADA + signed
 *      BELUM ADA; sign -> signed ADA; "save" (salin) -> file ADA di
 *      folder tujuan dengan SHA-256 sama.
 * Catatan /tmp VM hanya 512 MB: tiap signed APK dihapus setelah dicek.
 */
public class SignSchemesTest {
    static int failures = 0;

    static void checkTrue(String name, boolean cond) {
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) failures++;
    }

    static void checkEqStr(String name, String got, String want) {
        boolean ok = want.equals(got);
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": \"" + got + "\""
                + (ok ? "" : " (diharapkan \"" + want + "\")"));
        if (!ok) failures++;
    }

    static void deleteRecursively(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursively(k);
        }
        f.delete();
    }

    /** Jalankan apksigner verify --verbose, kembalikan seluruh output. */
    static String apksignerVerify(File apk) throws Exception {
        String apksigner = "/home/hatch/workspace/tools/bt/android-14/apksigner";
        ProcessBuilder pb = new ProcessBuilder(apksigner, "verify", "--verbose",
                "--min-sdk-version", "24", apk.getAbsolutePath());
        pb.redirectErrorStream(true);
        Process p = pb.start();
        StringBuilder sb = new StringBuilder();
        BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
        String line;
        while ((line = br.readLine()) != null) sb.append(line).append("\n");
        int code = p.waitFor();
        sb.append("[exit=").append(code).append("]");
        return sb.toString();
    }

    /** Parse "Verified using vN scheme ...: true/false" dari output apksigner. */
    static boolean apksignerScheme(String out, String scheme) {
        // Baris: "Verified using v1 scheme (APK Signature Scheme v1): true"
        String needle = "Verified using " + scheme + " scheme";
        for (String line : out.split("\n")) {
            if (line.contains(needle)) return line.trim().endsWith(": true");
        }
        return false;
    }

    static ApkSigner.SignOptions opts(boolean v1, boolean v2, boolean v3, boolean v4) {
        ApkSigner.SignOptions o = new ApkSigner.SignOptions();
        o.v1 = v1; o.v2 = v2; o.v3 = v3; o.v4 = v4;
        return o;
    }

    public static void main(String[] args) throws Exception {
        File home = new File("/home/hatch");
        File splitApk = new File(home, "workspace/mbs-work/orig/split_config.arm64_v8a.apk");
        File work = new File("/tmp/il2cpp-sign-test");
        deleteRecursively(work);
        work.mkdirs();
        try {
            // ---- siapkan unsigned.apk (rebuild split dengan .so asli) ----
            File soFile = new File("/tmp/il2cpp-test/libil2cpp.so");
            if (!soFile.exists()) {
                soFile = new File(work, "libil2cpp.so");
                if (!ApkRebuilder.extractEntry(splitApk, "lib/arm64-v8a/libil2cpp.so", soFile)) {
                    throw new RuntimeException("FAIL: libil2cpp.so tidak bisa diekstrak dari split");
                }
            }
            byte[] so = ZipUtil.readFile(soFile);
            final List<Integer> rebuildPercents = new ArrayList<Integer>();
            File unsignedApk = new File(work, "unsigned.apk");
            ApkRebuilder.rebuildApk(splitApk, so, "lib/arm64-v8a/libil2cpp.so", unsignedApk,
                    new ApkRebuilder.ProgressListener() {
                        @Override public void onProgress(long done, long total) {
                            int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                            rebuildPercents.add(pct);
                        }
                    });
            checkTrue("rebuild unsigned.apk ada + berisi", unsignedApk.exists() && unsignedApk.length() > 0);
            boolean mono = true, ends100 = false;
            int prev = -1;
            for (int pct : rebuildPercents) {
                if (pct < prev) mono = false;
                prev = pct;
            }
            if (!rebuildPercents.isEmpty()) ends100 = rebuildPercents.get(rebuildPercents.size() - 1) == 100;
            checkTrue("progres rebuild naik monoton", mono);
            checkTrue("progres rebuild berakhir 100%", ends100);
            System.out.println("  (rebuild: " + rebuildPercents.size() + " laporan progres, unsigned "
                    + unsignedApk.length() + " byte)");

            File keyDir = new File(work, "signing");

            // ---- (a) kedelapan skema ----
            // {label, reqV1, reqV2, reqV3, reqV4, effV1, effV2, effV3, effV4, tahap...}
            Object[][] schemes = new Object[][]{
                    {"V1 saja", true, false, false, false, true, false, false, false, new String[]{"V1"}},
                    {"V2 saja", false, true, false, false, false, true, false, false, new String[]{"V2"}},
                    {"V3 saja", false, false, true, false, false, false, true, false, new String[]{"V3"}},
                    {"V1+V2 (default)", true, true, false, false, true, true, false, false, new String[]{"V1", "V2"}},
                    {"V2+V3", false, true, true, false, false, true, true, false, new String[]{"V2", "V3"}},
                    {"V1+V2+V3", true, true, true, false, true, true, true, false, new String[]{"V1", "V2", "V3"}},
                    {"V1+V2+V3+V4", true, true, true, true, true, true, true, true, new String[]{"V1", "V2", "V3", "V4"}},
                    {"V4 saja (otomatis V2 + .idsig)", false, false, false, true, false, true, false, true, new String[]{"V2", "V4"}},
            };
            for (int i = 0; i < schemes.length; i++) {
                String label = (String) schemes[i][0];
                ApkSigner.SignOptions o = opts((Boolean) schemes[i][1], (Boolean) schemes[i][2],
                        (Boolean) schemes[i][3], (Boolean) schemes[i][4]);
                boolean effV1 = (Boolean) schemes[i][5];
                boolean effV2 = (Boolean) schemes[i][6];
                boolean effV3 = (Boolean) schemes[i][7];
                boolean effV4 = (Boolean) schemes[i][8];
                String[] stages = (String[]) schemes[i][9];
                System.out.println("Skema [" + i + "] " + label + ":");
                File signed = new File(work, "signed-" + i + ".apk");
                File idsig = new File(work, "signed-" + i + ".apk.idsig");
                final List<String> seenStages = new ArrayList<String>();
                ApkSigner.SignResult res = ApkSigner.signApkWithOptions(unsignedApk, signed, keyDir,
                        o, idsig, new ApkSigner.SignProgressListener() {
                            @Override public void onStage(String stage, int done, int total) {
                                seenStages.add(stage);
                            }
                        });
                checkTrue("  [" + i + "] signed.apk ada + berisi", signed.exists() && signed.length() > 0);
                checkTrue("  [" + i + "] res.v1=" + effV1, res.v1 == effV1);
                checkTrue("  [" + i + "] res.v2=" + effV2, res.v2 == effV2);
                checkTrue("  [" + i + "] res.v3=" + effV3, res.v3 == effV3);
                checkTrue("  [" + i + "] res.v4=" + effV4, res.v4 == effV4);
                StringBuilder sb = new StringBuilder();
                for (String s : seenStages) { if (sb.length() > 0) sb.append(","); sb.append(s); }
                StringBuilder want = new StringBuilder();
                for (String s : stages) { if (want.length() > 0) want.append(","); want.append(s); }
                checkEqStr("  [" + i + "] tahap sign", sb.toString(), want.toString());

                // verifySchemes internal (deteksi, bukan apksigner)
                ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(signed, effV4 ? idsig : null);
                checkTrue("  [" + i + "] verifySchemes.v1=" + effV1, rep.v1 == effV1);
                checkTrue("  [" + i + "] verifySchemes.v2=" + effV2, rep.v2 == effV2);
                checkTrue("  [" + i + "] verifySchemes.v3=" + effV3, rep.v3 == effV3);
                checkTrue("  [" + i + "] verifySchemes.v4=" + effV4, rep.v4 == effV4);
                System.out.println("    laporan skema: " + rep.details);

                // apksigner resmi (quirk v1/v4 didokumentasikan)
                String out = apksignerVerify(signed);
                boolean aV1 = apksignerScheme(out, "v1");
                boolean aV2 = apksignerScheme(out, "v2");
                boolean aV3 = apksignerScheme(out, "v3");
                boolean aV4 = apksignerScheme(out, "v4");
                checkTrue("  [" + i + "] apksigner v2=" + effV2, aV2 == effV2);
                checkTrue("  [" + i + "] apksigner v3=" + effV3, aV3 == effV3);
                if (effV1 && !effV2 && !effV3) {
                    checkTrue("  [" + i + "] apksigner v1=true (tanpa blok v2/v3)", aV1);
                } else if (effV1) {
                    // Quirk apksigner 0.9: v1=false begitu ada blok v2/v3.
                    checkTrue("  [" + i + "] apksigner v1=false (QUIRK 0.9, bukan cacat)", !aV1);
                } else {
                    checkTrue("  [" + i + "] apksigner v1=false (tidak diminta)", !aV1);
                }
                // Quirk apksigner 0.9: v4=false bahkan untuk .idsig buatannya sendiri.
                checkTrue("  [" + i + "] apksigner v4=false (QUIRK 0.9, bukan cacat)", !aV4);

                if (effV4) {
                    checkTrue("  [" + i + "] file .idsig ada", idsig.exists() && idsig.length() > 0);
                    ApkSigner.VerifyResult v4r = ApkSigner.verifyV4(signed, idsig);
                    checkTrue("  [" + i + "] verifyV4 manual OK (" + v4r.details + ")", v4r.ok);
                } else {
                    checkTrue("  [" + i + "] file .idsig TIDAK ada", !idsig.exists());
                }
                // Hemat /tmp: hapus hasil tiap skema setelah dicek.
                signed.delete();
                idsig.delete();
            }

            // ---- (d) alur bertahap (logika): rebuild -> sign -> save ----
            System.out.println("Alur bertahap (logika):");
            File stageUnsigned = new File(work, "stage-unsigned.apk");
            File stageSigned = new File(work, "stage-signed.apk");
            File fakeModDir = new File(work, "Modding Games");
            fakeModDir.mkdirs();
            ApkRebuilder.rebuildApk(splitApk, so, "lib/arm64-v8a/libil2cpp.so", stageUnsigned);
            checkTrue("  rebuild saja: unsigned ADA", stageUnsigned.exists());
            checkTrue("  rebuild saja: signed BELUM ADA", !stageSigned.exists());
            ApkSigner.signApkWithOptions(stageUnsigned, stageSigned, keyDir,
                    opts(true, true, false, false), new File(work, "stage-signed.apk.idsig"));
            checkTrue("  setelah sign: signed ADA", stageSigned.exists());
            File saved = new File(fakeModDir, "Mobile Bus Simulator_1.0.9-mod-split_config.arm64_v8a.apk");
            ZipUtil.writeFile(saved, ZipUtil.readFile(stageSigned));
            checkTrue("  setelah save: file ADA di folder tujuan", saved.exists());
            checkEqStr("  setelah save: SHA-256 sama dengan signed",
                    ZipUtil.sha256Hex(saved), ZipUtil.sha256Hex(stageSigned));

            System.out.println(failures == 0 ? "SIGNSCHEMESTEST: ALL OK"
                    : "SIGNSCHEMESTEST: " + failures + " KEGAGALAN");
            if (failures > 0) System.exit(1);
        } finally {
            deleteRecursively(work);
        }
    }
}
