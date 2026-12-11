import com.moddingtools.patcher.*;
import com.moddingtools.protector.pairip.PairipCheck;

import org.jf.dexlib2.Opcode;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.Field;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.MethodImplementation;
import org.jf.dexlib2.iface.MethodParameter;
import org.jf.dexlib2.iface.TryBlock;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.iface.reference.StringReference;
import org.jf.dexlib2.iface.value.StringEncodedValue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host untuk Protector v3.0 BAGIAN 3 — Pairip (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -encoding UTF-8 -cp <android.jar>:<libs> -d /tmp/il2cpp-test-classes \
 *     <logic sources> prot-pairip-src/.../PairipCheck.java test/PairipTest.java
 *   java -cp /tmp/il2cpp-test-classes PairipTest [patcher-v3.0.apk] [base.apk] [work]
 *
 * Yang diuji (tanpa HP, memakai base.apk MBS 1.0.9 asli):
 *  (a) AXML editor: getLauncherActivity(manifest MBS) =
 *      com.unity3d.player.UnityPlayerActivity (ground truth aapt2).
 *  (b) Pairip build pada base.apk: class cek ada di dex, onCreate
 *      launcher diawali invoke PairipCheck.check, sidik jari yang
 *      dibakar SAMA dengan sidik jari kunci signing protector,
 *      placeholder HILANG dari dex, field EXPECTED_SHA256 = sidik jari,
 *      try block onCreate digeser +3 code unit.
 *  (c) Logika cek (murni, pola SignatureCheckTest): matches() lolos
 *      bila sidik jari cocok, gagal bila beda/kosong/null; sha256Hex
 *      nilai standar. Bagian verify(Context) tidak bisa jalan di host.
 *  (d) rebuild + sign V1+V2 OK pada APK hasil Pairip.
 *  (e) Rantai mode Semuanya (R8 -> Pairip -> FakeDex): APK hasil valid
 *      — identifier ter-obfuscate, blob terdekripsi byte-identik dengan
 *      dex Pairip, class cek + hook ada di dex hasil dekripsi, struktur
 *      fake dex utuh.
 */
public class PairipTest {
    static int checks = 0;
    static int fails = 0;

    static final String LAUNCHER_DOT = "com.unity3d.player.UnityPlayerActivity";
    static final String LAUNCHER_DESC = "Lcom/unity3d/player/UnityPlayerActivity;";
    static String HOME = System.getenv("HOME") != null
            ? System.getenv("HOME") : System.getProperty("user.home");
    static String BT = HOME + "/workspace/tools/bt/android-14";

    static void check(boolean cond, String name) {
        checks++;
        if (cond) {
            System.out.println("  OK: " + name);
        } else {
            fails++;
            System.out.println("  FAIL: " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        File patcherApk = new File(args.length > 0 ? args[0]
                : HOME + "/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v3.0.apk");
        File baseApk = new File(args.length > 1 ? args[1]
                : HOME + "/workspace/mbs-work/orig/base.apk");
        File work = new File(args.length > 2 ? args[2] : "build/pairip-test");
        deleteRecursively(work);
        work.mkdirs();

        System.out.println("== (a) AXML editor: getLauncherActivity ==");
        byte[] manifest = DexExporter.readEntryBytes(baseApk, "AndroidManifest.xml");
        String launcher = AxmlEditor.getLauncherActivity(manifest);
        check(LAUNCHER_DOT.equals(launcher),
                "(a) launcher MBS = " + launcher + " (diharapkan " + LAUNCHER_DOT + ")");
        String tree = runAapt2Xmltree(baseApk);
        int actPos = tree.indexOf("UnityPlayerActivity");
        int launchPos = tree.indexOf("android.intent.category.LAUNCHER");
        check(actPos >= 0 && launchPos > actPos,
                "(a) aapt2 xmltree: LAUNCHER ada di dalam UnityPlayerActivity");

        System.out.println("== (b) Pairip build pada base.apk MBS ==");
        check(patcherApk.isFile(), "(b) APK patcher v3.0 ada: " + patcherApk.getName());
        byte[] stubDex = readZipEntry(patcherApk, "assets/pairip-stub.dex");
        check(stubDex != null && stubDex.length > 100,
                "(b) stub dex dibaca dari asset patcher ("
                + (stubDex == null ? 0 : stubDex.length) + " byte)");
        DexInfo.requireDex(stubDex, "pairip-stub.dex");
        File keyDir = new File(work, "signing");
        ApkSigner.KeyMaterial km = ApkSigner.getOrCreateKey(keyDir);
        String fingerprint = PairipInjector.sha256Hex(km.certDer);
        check(fingerprint.length() == 64,
                "(b) sidik jari kunci signing 64 hex: " + fingerprint.substring(0, 8) + "...");
        String[] paths = {"classes.dex", "classes2.dex", "classes3.dex"};
        List<byte[]> origDex = new ArrayList<byte[]>();
        for (String p : paths) origDex.add(DexExporter.readEntryBytes(baseApk, p));
        int launcherIdx = PairipInjector.findLauncherDexIndex(origDex, LAUNCHER_DESC);
        check(launcherIdx >= 0,
                "(b) dex launcher ditemukan: " + paths[launcherIdx] + " (index " + launcherIdx + ")");
        check(PairipInjector.findLauncherDexIndex(origDex,
                "Lcom/tidak/ada/Activity;") < 0,
                "(b) class tidak ada -> findLauncherDexIndex = -1");
        // Keadaan onCreate asli (untuk perbandingan sesudah inject).
        DexBackedDexFile origLauncherDex = loadDex(origDex.get(launcherIdx));
        Method origOnCreate = findOnCreate(origLauncherDex, LAUNCHER_DESC);
        check(origOnCreate != null, "(b) onCreate asli ditemukan");
        Opcode origFirstOp = firstOpcode(origOnCreate.getImplementation());
        int origTryCount = origOnCreate.getImplementation().getTryBlocks().size();
        List<Integer> origTryStarts = new ArrayList<Integer>();
        List<Integer> origHandlerAddrs = new ArrayList<Integer>();
        for (TryBlock<?> tb : origOnCreate.getImplementation().getTryBlocks()) {
            origTryStarts.add(tb.getStartCodeAddress());
            for (Object h : tb.getExceptionHandlers()) {
                origHandlerAddrs.add(
                        ((org.jf.dexlib2.iface.ExceptionHandler) h).getHandlerCodeAddress());
            }
        }
        PairipInjector.Result pr = PairipInjector.inject(
                origDex.get(launcherIdx), stubDex, LAUNCHER_DESC, fingerprint);
        check(pr.dex != null && pr.dex.length > 0, "(b) dex hasil inject ada + berisi");
        check(LAUNCHER_DOT.equals(pr.launcherActivity),
                "(b) result.launcherActivity = " + pr.launcherActivity);
        check(fingerprint.equals(pr.fingerprint),
                "(b) result.fingerprint = sidik jari kunci signing");
        check(pr.replacedStrings >= 2,
                "(b) placeholder diganti " + pr.replacedStrings + "x (const-string + field)");
        DexBackedDexFile outDex = loadDex(pr.dex);
        int outClasses = 0;
        ClassDef checkClass = null;
        ClassDef outLauncher = null;
        for (ClassDef cd : outDex.getClasses()) {
            outClasses++;
            if (PairipInjector.CHECK_TYPE.equals(cd.getType())) checkClass = cd;
            if (LAUNCHER_DESC.equals(cd.getType())) outLauncher = cd;
        }
        int origCount = 0;
        for (ClassDef cd : origLauncherDex.getClasses()) origCount++;
        check(outClasses == origCount + 1,
                "(b) class hasil = asli + 1 PairipCheck (" + outClasses + ")");
        check(checkClass != null, "(b) PairipCheck ada di dex hasil");
        check(outLauncher != null, "(b) Activity launcher tetap ada di dex hasil");
        // Field sidik jari yang dibakar.
        String fieldVal = null;
        if (checkClass != null) {
            for (Field f : checkClass.getFields()) {
                if (PairipInjector.FINGERPRINT_FIELD.equals(f.getName())
                        && f.getInitialValue() instanceof StringEncodedValue) {
                    fieldVal = ((StringEncodedValue) f.getInitialValue()).getValue();
                }
            }
        }
        check(fingerprint.equals(fieldVal),
                "(b) field EXPECTED_SHA256 = sidik jari kunci signing");
        // Hook di awal onCreate.
        Method outOnCreate = findOnCreate(outDex, LAUNCHER_DESC);
        check(outOnCreate != null, "(b) onCreate hasil ditemukan");
        List<Instruction> outInsns = insnList(outOnCreate.getImplementation());
        check(!outInsns.isEmpty(), "(b) onCreate hasil punya instruksi");
        boolean hookOk = false;
        if (!outInsns.isEmpty()) {
            Instruction first = outInsns.get(0);
            if (first.getOpcode() == Opcode.INVOKE_STATIC
                    && first instanceof ReferenceInstruction) {
                Object ref = ((ReferenceInstruction) first).getReference();
                if (ref instanceof MethodReference) {
                    MethodReference mr = (MethodReference) ref;
                    hookOk = PairipInjector.CHECK_TYPE.equals(mr.getDefiningClass())
                            && "check".equals(mr.getName())
                            && mr.getParameterTypes().size() == 1
                            && "Landroid/content/Context;".equals(
                                    mr.getParameterTypes().get(0).toString())
                            && "V".equals(mr.getReturnType());
                }
            }
        }
        check(hookOk, "(b) instruksi pertama onCreate = invoke-static PairipCheck.check(Context)");
        check(outInsns.size() > 1 && outInsns.get(1).getOpcode() == origFirstOp,
                "(b) instruksi kedua onCreate = instruksi asli pertama (" + origFirstOp + ")");
        check(outOnCreate.getImplementation().getRegisterCount()
                == origOnCreate.getImplementation().getRegisterCount(),
                "(b) register count onCreate tidak berubah");
        // Try block digeser +3 code unit.
        List<TryBlock<?>> outTries = new ArrayList<TryBlock<?>>();
        for (TryBlock<?> tb : outOnCreate.getImplementation().getTryBlocks()) outTries.add(tb);
        check(outTries.size() == origTryCount,
                "(b) jumlah try block onCreate tetap " + origTryCount);
        boolean shiftOk = true;
        for (int i = 0; i < outTries.size() && i < origTryStarts.size(); i++) {
            if (outTries.get(i).getStartCodeAddress() != origTryStarts.get(i) + 3) shiftOk = false;
        }
        int hi = 0;
        for (TryBlock<?> tb : outTries) {
            for (Object h : tb.getExceptionHandlers()) {
                int addr = ((org.jf.dexlib2.iface.ExceptionHandler) h).getHandlerCodeAddress();
                if (hi < origHandlerAddrs.size() && addr != origHandlerAddrs.get(hi) + 3) {
                    shiftOk = false;
                }
                hi++;
            }
        }
        check(shiftOk, "(b) try block onCreate digeser +3 code unit"
                + (origTryCount == 0 ? " (tidak ada try block — vacuously OK)" : ""));
        // Placeholder hilang, sidik jari ada di string pool.
        DexInfo outInfo = DexInfo.parse(pr.dex);
        check(!outInfo.strings.contains(PairipInjector.PLACEHOLDER),
                "(b) placeholder TIDAK ada lagi di string pool dex hasil");
        check(outInfo.strings.contains(fingerprint),
                "(b) sidik jari ada di string pool dex hasil");
        // matches() di dex hasil memuat const-string sidik jari.
        boolean matchesHasFp = false;
        if (checkClass != null) {
            for (Method m : checkClass.getMethods()) {
                if ("matches".equals(m.getName()) && m.getImplementation() != null) {
                    for (Instruction insn : m.getImplementation().getInstructions()) {
                        if (insn.getOpcode() == Opcode.CONST_STRING
                                && insn instanceof ReferenceInstruction) {
                            Object ref = ((ReferenceInstruction) insn).getReference();
                            if (ref instanceof StringReference
                                    && fingerprint.equals(
                                            ((StringReference) ref).getString())) {
                                matchesHasFp = true;
                            }
                        }
                    }
                }
            }
        }
        check(matchesHasFp, "(b) matches() di dex hasil memuat const-string sidik jari");
        // Rakit APK hasil Pairip.
        File pairipApk = new File(work, "pairip-out.apk");
        {
            File cur = baseApk;
            File tmp1 = new File(work, "b-tmp1.apk");
            File tmp2 = new File(work, "b-tmp2.apk");
            for (int i = 0; i < 3; i++) {
                byte[] d = (i == launcherIdx) ? pr.dex : origDex.get(i);
                File next = (i == 2) ? pairipApk : ((i % 2 == 0) ? tmp1 : tmp2);
                ApkRebuilder.rebuildApk(cur, d, paths[i], next);
                cur = next;
            }
            tmp1.delete();
            tmp2.delete();
        }
        check(pairipApk.exists() && pairipApk.length() > 0,
                "(b) APK hasil Pairip ada + berisi (" + pairipApk.length() + " byte)");

        System.out.println("== (c) logika cek PairipCheck (murni) ==");
        check("E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855"
                        .equals(PairipCheck.sha256Hex(new byte[0])),
                "(c) sha256Hex([]) = nilai standar");
        check("".equals(PairipCheck.sha256Hex(null)), "(c) sha256Hex(null) = kosong");
        // Template memakai placeholder sebagai EXPECTED — logika matches
        // diuji terhadap nilai itu (nilai asli dibakar saat Build, dan
        // penggantiannya sudah dibuktikan di (b)).
        check(PairipCheck.matches(PairipInjector.PLACEHOLDER),
                "(c) matches(placeholder) LULUS (template)");
        check(!PairipCheck.matches(fingerprint),
                "(c) matches(sidik jari lain) GAGAL (template)");
        check(!PairipCheck.matches(""), "(c) matches(\"\") GAGAL");
        check(!PairipCheck.matches(null), "(c) matches(null) GAGAL");
        check(!PairipCheck.matches("ZZZZ"), "(c) matches(\"ZZZZ\") GAGAL");
        check(PairipCheck.matches(PairipInjector.PLACEHOLDER.toLowerCase()),
                "(c) normalisasi huruf kecil -> LULUS");
        check("".equals(PairipCheck.normalize(null)), "(c) normalize(null) = kosong");

        System.out.println("== (d) sign V1+V2 pada APK hasil Pairip ==");
        File signed = new File(work, "pairip-out-signed.apk");
        ApkSigner.SignOptions o = new ApkSigner.SignOptions();
        o.v1 = true; o.v2 = true; o.v3 = false; o.v4 = false;
        ApkSigner.signApkWithOptions(pairipApk, signed, keyDir, o,
                new File(work, "pairip-out-signed.apk.idsig"));
        check(signed.exists() && signed.length() > 0, "(d) signed.apk ada + berisi");
        ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(signed, null);
        check(rep.v1, "(d) verifySchemes.v1=true");
        check(rep.v2, "(d) verifySchemes.v2=true");
        System.out.println("  (laporan skema: " + rep.details + ")");

        System.out.println("== (e) rantai Semuanya: R8 -> Pairip -> FakeDex ==");
        Set<String> keep = DexObfuscator.keepClassNamesFromManifest(manifest);
        DexObfuscator.Session s = new DexObfuscator.Session();
        for (int i = 0; i < 3; i++) s.addDex(origDex.get(i), keep);
        List<byte[]> obf = s.obfuscateAll(new DexObfuscator.Log() {
            @Override public void log(String x) {}
        });
        check(obf.size() == 3, "(e) obfuscateAll mengembalikan 3 dex");
        File r8Tmp = new File(work, "e-r8-tmp.apk");
        {
            File cur = baseApk;
            File tmp1 = new File(work, "e-tmp1.apk");
            File tmp2 = new File(work, "e-tmp2.apk");
            for (int i = 0; i < 3; i++) {
                File next = (i == 2) ? r8Tmp : ((i % 2 == 0) ? tmp1 : tmp2);
                ApkRebuilder.rebuildApk(cur, obf.get(i), paths[i], next);
                cur = next;
            }
            tmp1.delete();
            tmp2.delete();
        }
        int obfLauncherIdx = PairipInjector.findLauncherDexIndex(obf, LAUNCHER_DESC);
        check(obfLauncherIdx == launcherIdx,
                "(e) dex launcher sesudah R8 tetap index " + launcherIdx
                + " (nama manifest di-keep)");
        PairipInjector.Result pr2 = PairipInjector.inject(
                obf.get(obfLauncherIdx), stubDex, LAUNCHER_DESC, fingerprint);
        List<byte[]> pairipDexes = new ArrayList<byte[]>(obf);
        pairipDexes.set(obfLauncherIdx, pr2.dex);
        check(pr2.replacedStrings >= 2, "(e) Pairip di atas hasil R8: placeholder diganti");
        File pairipTmp = new File(work, "e-pairip-tmp.apk");
        {
            File cur = r8Tmp;
            File tmp1 = new File(work, "e-tmp1.apk");
            File tmp2 = new File(work, "e-tmp2.apk");
            for (int i = 0; i < 3; i++) {
                File next = (i == 2) ? pairipTmp : ((i % 2 == 0) ? tmp1 : tmp2);
                ApkRebuilder.rebuildApk(cur, pairipDexes.get(i), paths[i], next);
                cur = next;
            }
            tmp1.delete();
            tmp2.delete();
        }
        byte[] fdStub = readZipEntry(patcherApk, "assets/fd-stub.dex");
        check(fdStub != null && fdStub.length > 100, "(e) fd-stub.dex dibaca dari asset patcher");
        List<FakeDexBuilder.DexInput> inputs = new ArrayList<FakeDexBuilder.DexInput>();
        for (int i = 0; i < 3; i++) {
            inputs.add(new FakeDexBuilder.DexInput(paths[i], pairipDexes.get(i)));
        }
        File out2 = new File(work, "pairip-all-out.apk");
        FakeDexBuilder.Result r2 = FakeDexBuilder.build(pairipTmp, inputs, fdStub, out2, null);
        check(r2.dexCount == 3, "(e) FakeDex di atas hasil Pairip: 3 dex");
        check(FakeDexBuilder.STUB_APPLICATION.equals(
                AxmlEditor.getApplicationName(
                        DexExporter.readEntryBytes(out2, "AndroidManifest.xml"))),
                "(e) manifest hasil rantai: android:name = stub FakeDex");
        byte[] cfg2 = DexExporter.readEntryBytes(out2, "assets/fakedex/config.txt");
        Map<String, String> cfgMap2 = FakeDexBuilder.parseConfig(cfg2);
        byte[] key2 = FakeDexBuilder.deobfuscateKey(
                FakeDexBuilder.hexToBytes(cfgMap2.get("key")));
        boolean blobs2Ok = true;
        for (int i = 0; i < 3; i++) {
            byte[] blob = DexExporter.readEntryBytes(out2, "assets/fakedex/dex" + i + ".enc");
            if (!Arrays.equals(FakeDexBuilder.decryptBlob(blob, key2), pairipDexes.get(i))) {
                blobs2Ok = false;
            }
        }
        check(blobs2Ok, "(e) blob terdekripsi byte-identik dengan dex PAIRIP (bukan dex asli)");
        // Dex launcher hasil dekripsi: class cek + hook ada, dan
        // identifier ter-obfuscate (bukan nama asli lagi).
        byte[] blobLauncher = DexExporter.readEntryBytes(out2,
                "assets/fakedex/dex" + obfLauncherIdx + ".enc");
        byte[] decLauncher = FakeDexBuilder.decryptBlob(blobLauncher, key2);
        DexBackedDexFile decDex = loadDex(decLauncher);
        boolean decHasCheck = false;
        boolean decHasHook = false;
        int decTotal = 0;
        int decRenamed = 0;
        Set<String> origLauncherTypes = new java.util.HashSet<String>();
        for (ClassDef cd : origLauncherDex.getClasses()) {
            origLauncherTypes.add(cd.getType());
        }
        for (ClassDef cd : decDex.getClasses()) {
            decTotal++;
            if (PairipInjector.CHECK_TYPE.equals(cd.getType())) { decHasCheck = true; continue; }
            if (!origLauncherTypes.contains(cd.getType())) decRenamed++;
            if (LAUNCHER_DESC.equals(cd.getType())) {
                Method oc = findOnCreate(decDex, LAUNCHER_DESC);
                if (oc != null) {
                    List<Instruction> li = insnList(oc.getImplementation());
                    if (!li.isEmpty() && li.get(0).getOpcode() == Opcode.INVOKE_STATIC) {
                        decHasHook = true;
                    }
                }
            }
        }
        check(decHasCheck, "(e) dex hasil dekripsi berisi PairipCheck");
        check(decHasHook, "(e) dex hasil dekripsi: onCreate diawali invoke-static hook");
        check(decTotal == origCount + 1,
                "(e) dex hasil dekripsi: jumlah class = asli + 1 (" + decTotal + ")");
        check(decRenamed > 1000,
                "(e) dex hasil dekripsi: " + decRenamed + " class ter-obfuscate (descriptor berubah)");
        byte[] outClassesDex = DexExporter.readEntryBytes(out2, "classes.dex");
        check(outClassesDex.length < 100000,
                "(e) classes.dex hasil KECIL (fake: " + outClassesDex.length + " byte)");
        pairipApk.delete();
        signed.delete();
        out2.delete();
        r8Tmp.delete();
        pairipTmp.delete();

        System.out.println("== HASIL: " + checks + " cek, " + fails + " GAGAL ==");
        if (fails > 0) System.exit(1);
        System.out.println("PairipTest: ALL OK");
    }

    // ---- helper ----

    static DexBackedDexFile loadDex(byte[] dexBytes) throws Exception {
        DexInfo.requireDex(dexBytes, "dex input");
        String version = new String(new byte[]{dexBytes[4], dexBytes[5], dexBytes[6]},
                StandardCharsets.UTF_8);
        Opcodes op;
        try { op = Opcodes.forDexVersion(Integer.parseInt(version)); }
        catch (Exception e) { op = Opcodes.forApi(28); }
        return new DexBackedDexFile(op, dexBytes);
    }

    static Method findOnCreate(DexBackedDexFile dex, String launcherDesc) {
        for (ClassDef cd : dex.getClasses()) {
            if (!launcherDesc.equals(cd.getType())) continue;
            for (Method m : cd.getMethods()) {
                if (!"onCreate".equals(m.getName())) continue;
                if (!"V".equals(m.getReturnType())) continue;
                List<? extends MethodParameter> params = m.getParameters();
                if (params.size() == 1
                        && "Landroid/os/Bundle;".equals(params.get(0).getType())) {
                    return m;
                }
            }
        }
        return null;
    }

    static Opcode firstOpcode(MethodImplementation impl) {
        if (impl == null) return null;
        for (Instruction insn : impl.getInstructions()) return insn.getOpcode();
        return null;
    }

    static List<Instruction> insnList(MethodImplementation impl) {
        List<Instruction> out = new ArrayList<Instruction>();
        if (impl == null) return out;
        for (Instruction insn : impl.getInstructions()) out.add(insn);
        return out;
    }

    static byte[] readZipEntry(File zip, String name) throws Exception {
        ZipFile zf = new ZipFile(zip);
        try {
            ZipEntry ze = zf.getEntry(name);
            if (ze == null) return null;
            InputStream in = zf.getInputStream(ze);
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                return out.toByteArray();
            } finally {
                in.close();
            }
        } finally {
            zf.close();
        }
    }

    static String runAapt2Xmltree(File apk) throws Exception {
        Process p = new ProcessBuilder(BT + "/aapt2", "dump", "xmltree",
                apk.getAbsolutePath(), "--file", "AndroidManifest.xml")
                .redirectErrorStream(true).start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        InputStream in = p.getInputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        int rc = p.waitFor();
        if (rc != 0) throw new RuntimeException("aapt2 xmltree gagal (rc=" + rc + ")");
        return new String(out.toByteArray(), "UTF-8");
    }

    static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (int i = 0; i < kids.length; i++) deleteRecursively(kids[i]);
        }
        f.delete();
    }
}
