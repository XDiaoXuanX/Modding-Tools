import com.moddingtools.patcher.*;

import org.jf.dexlib2.Opcode;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.MethodImplementation;
import org.jf.dexlib2.iface.TryBlock;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.NarrowLiteralInstruction;
import org.jf.dexlib2.iface.instruction.OffsetInstruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.iface.reference.StringReference;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host untuk Protector v3.1 BAGIAN 4 — Obfuscator + Obfuscator OLLVM
 * (BUKAN bagian APK). Dijalankan dengan JDK sistem:
 *   javac -encoding UTF-8 -cp <android.jar>:<libs> -d /tmp/il2cpp-test-classes \
 *     <logic sources> test/ObfuscatorTest.java
 *   java -cp /tmp/il2cpp-test-classes ObfuscatorTest [patcher-v3.1.apk] [base.apk] [split.apk] [work]
 *
 * Yang diuji (tanpa HP, memakai base.apk + split MBS 1.0.9 asli):
 *  (a) Obfuscator pada classes.dex MBS: sejumlah const-string berubah
 *      jadi panggilan StrDec.d, helper ada di dex + KEY terganti,
 *      string skip-set (nama class manifest dkk.) TIDAK berubah,
 *      dekripsi offline string hasil = string asli (round-trip),
 *      cabang/try block tetap valid, rebuild + sign V1+V2 OK; dex
 *      tanpa const-string (stub itu sendiri) dikembalikan apa adanya.
 *  (b) OLLVM-strip: .so sintetik (gcc -g) kehilangan .symtab/.debug_*
 *      dan mengecil tapi tetap valid (ElfParser + readelf); .so yang
 *      sama dimasukkan ke APK lalu diganti hasil strip-nya (jalur
 *      rebuild APK runProtOllvmStrip); libil2cpp.so MBS sudah bersih.
 *  (c) Rantai Semuanya (R8 -> Pairip -> Obfuscator -> OLLVM -> FakeDex):
 *      APK hasil valid — dex ter-obfuscate + PairipCheck + string
 *      terenkripsi + .so ter-strip (laporan) + struktur fake dex utuh.
 */
public class ObfuscatorTest {
    static int checks = 0;
    static int fails = 0;

    static final String LAUNCHER_DESC = "Lcom/unity3d/player/UnityPlayerActivity;";
    static final String[] DEX_PATHS = {"classes.dex", "classes2.dex", "classes3.dex"};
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
                : HOME + "/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v3.1.apk");
        File baseApk = new File(args.length > 1 ? args[1]
                : HOME + "/workspace/mbs-work/orig/base.apk");
        File splitApk = new File(args.length > 2 ? args[2]
                : HOME + "/workspace/mbs-work/orig/split_config.arm64_v8a.apk");
        File work = new File(args.length > 3 ? args[3] : "build/obfuscator-test");
        deleteRecursively(work);
        work.mkdirs();

        System.out.println("== (a) Obfuscator pada classes.dex MBS ==");
        check(patcherApk.isFile(), "(a) APK patcher v3.1 ada: " + patcherApk.getName());
        byte[] stubDex = readZipEntry(patcherApk, "assets/obf-stub.dex");
        check(stubDex != null && stubDex.length > 100,
                "(a) stub dex dibaca dari asset patcher ("
                + (stubDex == null ? 0 : stubDex.length) + " byte)");
        DexInfo.requireDex(stubDex, "obf-stub.dex");
        byte[] manifest = DexExporter.readEntryBytes(baseApk, "AndroidManifest.xml");
        Set<String> keep = DexObfuscator.keepClassNamesFromManifest(manifest);
        List<byte[]> origDex = new ArrayList<byte[]>();
        for (String p : DEX_PATHS) origDex.add(DexExporter.readEntryBytes(baseApk, p));
        Set<String> skip = StringObfuscator.collectSkipStrings(origDex, keep);
        check(skip.size() > 10000, "(a) skip-set global besar (class dex + manifest): " + skip.size());
        int key = 0x12345678;
        StringObfuscator.Result r = StringObfuscator.obfuscate(origDex.get(0), stubDex,
                key, skip, new StringObfuscator.Log() {
                    @Override public void log(String s) { System.out.println("  log: " + s); }
                });
        System.out.println("  hasil: " + r.summary + " (total const-string " + r.totalConstStrings + ")");
        check(r.encrypted > 1000, "(a) banyak string dienkripsi: " + r.encrypted);
        check(r.skipped > 0, "(a) ada string dilewati: " + r.skipped);
        check(r.key == key, "(a) kunci hasil = kunci build");
        DexInfo.requireDex(r.dex, "dex hasil Obfuscator");
        DexBackedDexFile out = loadDex(r.dex);
        boolean helperFound = false;
        boolean keyReplaced = false;
        boolean placeholderGone = true;
        int decryptCalls = 0;
        String sampleHex = null;
        for (ClassDef cd : out.getClasses()) {
            if (StringObfuscator.HELPER_TYPE.equals(cd.getType())) helperFound = true;
            for (Method m : cd.getMethods()) {
                if (m.getImplementation() == null) continue;
                for (Instruction insn : m.getImplementation().getInstructions()) {
                    if (insn instanceof ReferenceInstruction) {
                        Object ref = ((ReferenceInstruction) insn).getReference();
                        if (ref instanceof MethodReference) {
                            MethodReference mr = (MethodReference) ref;
                            if (StringObfuscator.HELPER_TYPE.equals(mr.getDefiningClass())
                                    && "d".equals(mr.getName())) decryptCalls++;
                        }
                        if (ref instanceof StringReference) {
                            String s = ((StringReference) ref).getString();
                            if (s != null && s.matches("[0-9a-f]{8,}") && sampleHex == null) {
                                sampleHex = s;
                            }
                        }
                    }
                    if (insn.getOpcode() == Opcode.CONST) {
                        int lit = ((NarrowLiteralInstruction) insn).getNarrowLiteral();
                        if (lit == StringObfuscator.KEY_PLACEHOLDER) placeholderGone = false;
                        if (lit == key && StringObfuscator.HELPER_TYPE.equals(cd.getType())) {
                            keyReplaced = true;
                        }
                    }
                }
            }
        }
        check(helperFound, "(a) helper StrDec ada di dex hasil");
        check(keyReplaced, "(a) KEY helper diganti kunci build (0x12345678)");
        check(placeholderGone, "(a) placeholder KEY 0x4F424653 hilang dari dex");
        check(decryptCalls == r.encrypted,
                "(a) panggilan StrDec.d == encrypted (" + decryptCalls + " vs " + r.encrypted + ")");
        check(sampleHex != null, "(a) ada string hex hasil enkripsi di dex");
        if (sampleHex != null) {
            String back = StringObfuscator.decrypt(sampleHex, key);
            check(back != null && back.length() > 0,
                    "(a) round-trip decrypt sample hex -> \"" + back + "\"");
            check(!back.equals(sampleHex), "(a) hasil dekripsi beda dari hex (bukan identitas)");
        }
        // String skip-set yang ADA sebagai const-string di dex ASLI harus
        // TETAP polos di dex hasil (tidak boleh muncul sebagai hex).
        Set<String> skipPlainOrig = collectConstStrings(origDex.get(0), skip);
        Set<String> plainInOut = new HashSet<String>();
        Set<String> hexDecryptedInOut = new HashSet<String>();
        for (ClassDef cd : out.getClasses()) {
            for (Method m : cd.getMethods()) {
                if (m.getImplementation() == null) continue;
                for (Instruction insn : m.getImplementation().getInstructions()) {
                    if (insn instanceof ReferenceInstruction) {
                        Object ref = ((ReferenceInstruction) insn).getReference();
                        if (ref instanceof StringReference) {
                            String s = ((StringReference) ref).getString();
                            if (s == null) continue;
                            plainInOut.add(s);
                            if (s.matches("[0-9a-f]{8,}")) {
                                try { hexDecryptedInOut.add(StringObfuscator.decrypt(s, key)); }
                                catch (Exception ignored) {}
                            }
                        }
                    }
                }
            }
        }
        int skipStillPlain = 0;
        for (String s : skipPlainOrig) if (plainInOut.contains(s)) skipStillPlain++;
        int skipLeakedAsHex = 0;
        for (String s : skipPlainOrig) if (hexDecryptedInOut.contains(s)) skipLeakedAsHex++;
        System.out.println("  skip const-string asli=" + skipPlainOrig.size()
                + " tetap polos=" + skipStillPlain + " bocor sbg hex=" + skipLeakedAsHex);
        check(skipPlainOrig.size() > 0 && skipStillPlain == skipPlainOrig.size(),
                "(a) SEMUA string skip-set tetap polos di dex hasil");
        check(skipLeakedAsHex == 0,
                "(a) TIDAK ADA string skip-set yang muncul sebagai hex terenkripsi");
        // Integritas cabang: semua target cabang + try block di batas instruksi.
        int branchChecked = 0;
        int branchBad = 0;
        for (ClassDef cd : out.getClasses()) {
            for (Method m : cd.getMethods()) {
                MethodImplementation impl = m.getImplementation();
                if (impl == null) continue;
                List<Integer> starts = new ArrayList<Integer>();
                int pos = 0;
                List<Instruction> insns = new ArrayList<Instruction>();
                for (Instruction i : impl.getInstructions()) {
                    insns.add(i);
                    starts.add(pos);
                    pos += i.getCodeUnits();
                }
                Set<Integer> startSet = new HashSet<Integer>(starts);
                startSet.add(pos);
                for (int i = 0; i < insns.size(); i++) {
                    Instruction insn = insns.get(i);
                    if (insn instanceof OffsetInstruction) {
                        int target = starts.get(i)
                                + ((OffsetInstruction) insn).getCodeOffset();
                        branchChecked++;
                        if (!startSet.contains(target)) branchBad++;
                    }
                }
                for (TryBlock<?> tb : impl.getTryBlocks()) {
                    if (!startSet.contains(tb.getStartCodeAddress())) branchBad++;
                    if (!startSet.contains(tb.getStartCodeAddress() + tb.getCodeUnitCount())) {
                        branchBad++;
                    }
                    for (Object h : tb.getExceptionHandlers()) {
                        int ha = ((org.jf.dexlib2.iface.ExceptionHandler) h)
                                .getHandlerCodeAddress();
                        if (!startSet.contains(ha)) branchBad++;
                    }
                }
            }
        }
        System.out.println("  branch checked=" + branchChecked + " bad=" + branchBad);
        check(branchBad == 0, "(a) semua target cabang + try block di batas instruksi");
        // Dex tanpa const-string -> dikembalikan apa adanya (byte-identik).
        StringObfuscator.Result r0 = StringObfuscator.obfuscate(stubDex, stubDex, key,
                new HashSet<String>(), null);
        check(r0.encrypted == 0, "(a) stub dex sendiri: 0 string dienkripsi");
        check(Arrays.equals(r0.dex, stubDex),
                "(a) stub dex sendiri: dex dikembalikan byte-identik (tanpa rebuild)");
        // Rebuild + sign V1+V2 pada APK hasil Obfuscator.
        File obfApk = new File(work, "obf-out.apk");
        ApkRebuilder.rebuildApk(baseApk, r.dex, "classes.dex", obfApk);
        File keyDir = new File(work, "signing");
        File obfSigned = new File(work, "obf-out-signed.apk");
        ApkSigner.SignOptions o = new ApkSigner.SignOptions();
        o.v1 = true; o.v2 = true; o.v3 = false; o.v4 = false;
        ApkSigner.signApkWithOptions(obfApk, obfSigned, keyDir, o,
                new File(work, "obf-out-signed.apk.idsig"));
        ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(obfSigned, null);
        check(rep.v1, "(a) rebuild+sign: verifySchemes.v1=true");
        check(rep.v2, "(a) rebuild+sign: verifySchemes.v2=true");

        System.out.println("== (b) OLLVM-strip .so ==");
        File cFile = new File(work, "test.c");
        writeFile(cFile, "int helper_fn(int x) { return x * 42 + 7; }\n"
                + "int exported_fn(const char *s) { return helper_fn((int)s[0]); }\n");
        File testSoFile = new File(work, "test.so");
        int gccRc = runCmd(new String[]{"gcc", "-shared", "-fPIC", "-g", "-O0",
                "-o", testSoFile.getAbsolutePath(), cFile.getAbsolutePath()});
        check(gccRc == 0, "(b) gcc -g membangun .so sintetik (rc=" + gccRc + ")");
        byte[] testSo = readFile(testSoFile);
        String readelfBefore = runReadelf(testSoFile);
        check(readelfBefore.contains(".symtab") && readelfBefore.contains(".debug_info"),
                "(b) .so sintetik punya .symtab + .debug_info (readelf)");
        SoStripper.Result sr = SoStripper.strip(testSo);
        System.out.println("  strip: " + sr.summary + " " + sr.originalSize
                + " -> " + sr.so.length);
        check(!sr.alreadyClean && sr.removedSections > 0,
                "(b) section simbol/debug dihapus: " + sr.removedSections);
        check(sr.so.length < testSo.length, "(b) ukuran .so mengecil");
        ElfParser.parse(sr.so);
        check(true, "(b) .so hasil strip tetap valid (ElfParser bisa baca)");
        File strippedSoFile = new File(work, "test-stripped.so");
        writeFileBytes(strippedSoFile, sr.so);
        String readelfAfter = runReadelf(strippedSoFile);
        check(!readelfAfter.contains(".symtab") && !readelfAfter.contains(".debug_info"),
                "(b) readelf hasil: .symtab/.debug_info hilang");
        // .so yang sama di dalam APK -> ganti hasil strip (jalur runProtOllvmStrip).
        File soApk = new File(work, "so-test.apk");
        List<ApkRebuilder.EntryData> soEntries = ApkRebuilder.readAllEntries(baseApk);
        ApkRebuilder.EntryData soEd = new ApkRebuilder.EntryData();
        soEd.name = "lib/arm64-v8a/libtest.so";
        soEd.method = 0;
        soEd.time = -1;
        soEd.data = testSo;
        soEntries.add(soEd);
        ApkRebuilder.writeApk(soApk, soEntries);
        File soApkStripped = new File(work, "so-test-stripped.apk");
        ApkRebuilder.rebuildApk(soApk, sr.so, "lib/arm64-v8a/libtest.so", soApkStripped);
        byte[] soInApk = DexExporter.readEntryBytes(soApkStripped, "lib/arm64-v8a/libtest.so");
        check(Arrays.equals(soInApk, sr.so),
                "(b) .so hasil strip di dalam APK = .so hasil strip langsung");
        ElfParser.parse(soInApk);
        check(true, "(b) .so di dalam APK hasil tetap valid (ElfParser bisa baca)");
        // libil2cpp.so MBS sudah bersih.
        byte[] mbsSo = DexExporter.readEntryBytes(splitApk, "lib/arm64-v8a/libil2cpp.so");
        SoStripper.Result mbsStrip = SoStripper.strip(mbsSo);
        check(mbsStrip.alreadyClean, "(b) libil2cpp.so MBS sudah bersih (alreadyClean)");
        check(mbsStrip.so.length == mbsSo.length, "(b) libil2cpp.so MBS tidak berubah ukurannya");

        System.out.println("== (c) rantai Semuanya: R8 -> Pairip -> Obfuscator -> OLLVM -> FakeDex ==");
        // R8 dulu (pola FakeDexTest (e)).
        DexObfuscator.Session session = new DexObfuscator.Session();
        for (int i = 0; i < 3; i++) session.addDex(origDex.get(i), keep);
        List<byte[]> r8Dexes = session.obfuscateAll(new DexObfuscator.Log() {
            @Override public void log(String x) {}
        });
        check(r8Dexes.size() == 3, "(c) R8: 3 dex hasil");
        // Pairip di atas hasil R8 (pola PairipTest (b)).
        ApkSigner.KeyMaterial km = ApkSigner.getOrCreateKey(keyDir);
        String fingerprint = PairipInjector.sha256Hex(km.certDer);
        check(fingerprint.length() == 64, "(c) sidik jari kunci signing 64 hex");
        int launcherIdx = PairipInjector.findLauncherDexIndex(r8Dexes, LAUNCHER_DESC);
        check(launcherIdx >= 0, "(c) dex launcher ditemukan setelah R8: " + DEX_PATHS[launcherIdx]);
        byte[] fdStubDex = readZipEntry(patcherApk, "assets/fd-stub.dex");
        check(fdStubDex != null && fdStubDex.length > 100,
                "(c) fd-stub.dex dibaca dari asset patcher");
        PairipInjector.Result pr = PairipInjector.inject(r8Dexes.get(launcherIdx),
                readZipEntry(patcherApk, "assets/pairip-stub.dex"), LAUNCHER_DESC, fingerprint);
        List<byte[]> pairipDexes = new ArrayList<byte[]>(r8Dexes);
        pairipDexes.set(launcherIdx, pr.dex);
        check(pr.replacedStrings >= 1, "(c) Pairip: placeholder sidik jari terganti");
        // Obfuscator di atas hasil Pairip (kunci SAMA untuk semua dex).
        int chainKey = 0x0BADF00D;
        Set<String> chainSkip = StringObfuscator.collectSkipStrings(pairipDexes, keep);
        List<byte[]> obfDexes = new ArrayList<byte[]>();
        int chainEnc = 0;
        for (int i = 0; i < 3; i++) {
            StringObfuscator.Result or = StringObfuscator.obfuscate(pairipDexes.get(i),
                    stubDex, chainKey, chainSkip, null);
            obfDexes.add(or.dex);
            chainEnc += or.encrypted;
        }
        check(chainEnc > 1000, "(c) Obfuscator dalam rantai: " + chainEnc + " string dienkripsi");
        // OLLVM: .so MBS sudah bersih (laporan jujur) + .so sintetik ter-strip.
        byte[] mbsSo2 = DexExporter.readEntryBytes(splitApk, "lib/arm64-v8a/libil2cpp.so");
        SoStripper.Result chainStrip = SoStripper.strip(mbsSo2);
        check(chainStrip.alreadyClean,
                "(c) OLLVM dalam rantai: libil2cpp.so MBS sudah bersih (laporan, bukan gagal)");
        SoStripper.Result chainStripSynthetic = SoStripper.strip(testSo);
        check(!chainStripSynthetic.alreadyClean && chainStripSynthetic.removedSections > 0,
                "(c) OLLVM dalam rantai: .so sintetik ter-strip ("
                + chainStripSynthetic.removedSections + " section)");
        // FakeDex di atas hasil Obfuscator (pola FakeDexTest (e)).
        File cur = baseApk;
        File tmp1 = new File(work, "c-tmp1.apk");
        File tmp2 = new File(work, "c-tmp2.apk");
        for (int i = 0; i < 3; i++) {
            File next = (i == 2) ? new File(work, "c-chain-tmp.apk")
                    : ((i % 2 == 0) ? tmp1 : tmp2);
            ApkRebuilder.rebuildApk(cur, obfDexes.get(i), DEX_PATHS[i], next);
            cur = next;
        }
        File chainTmp = new File(work, "c-chain-tmp.apk");
        List<FakeDexBuilder.DexInput> inputs = new ArrayList<FakeDexBuilder.DexInput>();
        for (int i = 0; i < 3; i++) {
            inputs.add(new FakeDexBuilder.DexInput(DEX_PATHS[i], obfDexes.get(i)));
        }
        File chainOut = new File(work, "chain-out.apk");
        FakeDexBuilder.Result fr = FakeDexBuilder.build(chainTmp, inputs, fdStubDex, chainOut, null);
        check(fr.dexCount == 3, "(c) FakeDex dalam rantai: 3 dex dienkripsi");
        byte[] outClasses = DexExporter.readEntryBytes(chainOut, "classes.dex");
        check(outClasses.length < 100000, "(c) classes.dex hasil KECIL (fake: "
                + outClasses.length + " byte)");
        byte[] cfgBytes = DexExporter.readEntryBytes(chainOut, "assets/fakedex/config.txt");
        Map<String, String> cfg = FakeDexBuilder.parseConfig(cfgBytes);
        byte[] fdKey = FakeDexBuilder.deobfuscateKey(
                FakeDexBuilder.hexToBytes(cfg.get("key")));
        boolean blobsOk = true;
        for (int i = 0; i < 3; i++) {
            byte[] blob = DexExporter.readEntryBytes(chainOut, "assets/fakedex/dex" + i + ".enc");
            if (!Arrays.equals(FakeDexBuilder.decryptBlob(blob, fdKey), obfDexes.get(i))) {
                blobsOk = false;
            }
        }
        check(blobsOk, "(c) blob terdekripsi byte-identik dengan dex OBFUSCATOR (bukan dex asli)");
        byte[] outManifest = DexExporter.readEntryBytes(chainOut, "AndroidManifest.xml");
        check(FakeDexBuilder.STUB_APPLICATION.equals(
                AxmlEditor.getApplicationName(outManifest)),
                "(c) manifest hasil rantai: android:name = stub FakeDex");
        // Dex hasil dekripsi: PairipCheck + hook + StrDec + string terenkripsi.
        byte[] decLauncher = FakeDexBuilder.decryptBlob(
                DexExporter.readEntryBytes(chainOut, "assets/fakedex/dex" + launcherIdx + ".enc"),
                fdKey);
        DexBackedDexFile decDex = loadDex(decLauncher);
        boolean pairipCheckFound = false;
        boolean strDecFound = false;
        boolean hookFirst = false;
        boolean fingerprintRecoverable = false;
        int chainDecryptCalls = 0;
        for (ClassDef cd : decDex.getClasses()) {
            if (PairipInjector.CHECK_TYPE.equals(cd.getType())) pairipCheckFound = true;
            if (StringObfuscator.HELPER_TYPE.equals(cd.getType())) strDecFound = true;
            for (Method m : cd.getMethods()) {
                if (m.getImplementation() == null) continue;
                boolean firstInsn = true;
                for (Instruction insn : m.getImplementation().getInstructions()) {
                    if (insn instanceof ReferenceInstruction) {
                        Object ref = ((ReferenceInstruction) insn).getReference();
                        if (ref instanceof MethodReference) {
                            MethodReference mr = (MethodReference) ref;
                            if (PairipInjector.CHECK_TYPE.equals(mr.getDefiningClass())
                                    && "check".equals(mr.getName()) && firstInsn) {
                                hookFirst = true;
                            }
                            if (StringObfuscator.HELPER_TYPE.equals(mr.getDefiningClass())
                                    && "d".equals(mr.getName())) chainDecryptCalls++;
                        }
                        if (ref instanceof StringReference) {
                            String s = ((StringReference) ref).getString();
                            if (s != null && s.matches("[0-9a-f]{64,}")) {
                                try {
                                    if (fingerprint.equals(
                                            StringObfuscator.decrypt(s, chainKey))) {
                                        fingerprintRecoverable = true;
                                    }
                                } catch (Exception ignored) {}
                            }
                        }
                    }
                    firstInsn = false;
                }
            }
        }
        check(pairipCheckFound, "(c) dex hasil dekripsi berisi PairipCheck");
        check(strDecFound, "(c) dex hasil dekripsi berisi StrDec");
        check(hookFirst, "(c) onCreate launcher diawali invoke PairipCheck.check");
        check(fingerprintRecoverable,
                "(c) sidik jari Pairip bisa dipulihkan dari string terenkripsi (dekripsi hex)");
        check(chainDecryptCalls > 0,
                "(c) dex hasil dekripsi berisi panggilan StrDec.d: " + chainDecryptCalls);
        // Nama class ter-obfuscate (R8) di dex hasil dekripsi.
        DexInfo decInfo = DexInfo.parse(decLauncher);
        boolean anyRenamed = false;
        for (String cn : decInfo.classNames) {
            // DexObfuscator: paket 1 huruf + nama pendek, mis. Laavc; / Lzzj;
            if (cn.matches("L[a-z];") || cn.matches("L[a-z][a-z]{1,};")) {
                anyRenamed = true; break;
            }
        }
        check(anyRenamed, "(c) dex hasil dekripsi berisi class ter-obfuscate R8");
        // Sign V1+V2 pada APK hasil rantai.
        File chainSigned = new File(work, "chain-out-signed.apk");
        ApkSigner.SignOptions o2 = new ApkSigner.SignOptions();
        o2.v1 = true; o2.v2 = true; o2.v3 = false; o2.v4 = false;
        ApkSigner.signApkWithOptions(chainOut, chainSigned, keyDir, o2,
                new File(work, "chain-out-signed.apk.idsig"));
        ApkSigner.SchemeReport rep2 = ApkSigner.verifySchemes(chainSigned, null);
        check(rep2.v1, "(c) rantai: verifySchemes.v1=true");
        check(rep2.v2, "(c) rantai: verifySchemes.v2=true");

        System.out.println("== HASIL: " + checks + " cek, " + fails + " GAGAL ==");
        if (fails > 0) System.exit(1);
        System.out.println("ObfuscatorTest: ALL OK");
    }

    // ---- helper ----

    static org.jf.dexlib2.Opcodes loadDexOpcodes(byte[] dexBytes) throws Exception {
        String version = new String(new byte[]{dexBytes[4], dexBytes[5], dexBytes[6]},
                StandardCharsets.UTF_8);
        try { return org.jf.dexlib2.Opcodes.forDexVersion(Integer.parseInt(version)); }
        catch (Exception e) { return org.jf.dexlib2.Opcodes.forApi(28); }
    }

    static DexBackedDexFile loadDex(byte[] dexBytes) throws Exception {
        DexInfo.requireDex(dexBytes, "dex input");
        return new DexBackedDexFile(loadDexOpcodes(dexBytes), dexBytes);
    }

    /** Semua const-string di satu dex yang ada di skip-set. */
    static Set<String> collectConstStrings(byte[] dexBytes, Set<String> skip) throws Exception {
        Set<String> out = new HashSet<String>();
        DexBackedDexFile dex = loadDex(dexBytes);
        for (ClassDef cd : dex.getClasses()) {
            for (Method m : cd.getMethods()) {
                if (m.getImplementation() == null) continue;
                for (Instruction insn : m.getImplementation().getInstructions()) {
                    if (insn instanceof ReferenceInstruction) {
                        Object ref = ((ReferenceInstruction) insn).getReference();
                        if (ref instanceof StringReference) {
                            String s = ((StringReference) ref).getString();
                            if (s != null && skip.contains(s)) out.add(s);
                        }
                    }
                }
            }
        }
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

    static byte[] readFile(File f) throws Exception {
        return java.nio.file.Files.readAllBytes(f.toPath());
    }

    static void writeFile(File f, String content) throws Exception {
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        } finally {
            out.close();
        }
    }

    static void writeFileBytes(File f, byte[] data) throws Exception {
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(data);
        } finally {
            out.close();
        }
    }

    static int runCmd(String[] cmd) throws Exception {
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        InputStream in = p.getInputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        int rc = p.waitFor();
        if (rc != 0) System.out.println("  (cmd gagal: " + out.toString("UTF-8") + ")");
        return rc;
    }

    static String runReadelf(File so) throws Exception {
        Process p = new ProcessBuilder("readelf", "-S", so.getAbsolutePath())
                .redirectErrorStream(true).start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        InputStream in = p.getInputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        int rc = p.waitFor();
        if (rc != 0) throw new RuntimeException("readelf gagal (rc=" + rc + ")");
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
