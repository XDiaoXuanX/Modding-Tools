import com.moddingtools.patcher.*;
import java.io.File;
import java.util.List;

/**
 * Harness host untuk RvaResolver (v1.1) — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes -cp <android.jar> <logic sources> test/RvaResolverTest.java
 *   java -cp /tmp/il2cpp-test-classes RvaResolverTest
 *
 * Oracle (diteliti di host dari libil2cpp.so + global-metadata.dat MBS 1.0.9 asli):
 *   arrayBase = 0x33a8d20, runLength = 75076,
 *   dari 70685 slot pertama: 70684 exec + 1 null,
 *   get_Money [45933] RVA=0x241FB38 fileOff=0x241BB38,
 *   set_Money [45934] RVA=0x2420B50,
 *   get_Quality [45711] RVA=0x24150AC fileOff=0x24110AC,
 *   CalculateQuality [44476] RVA=0x23DB1F0,
 *   struct pointer -> array di 0x3326130.
 * Bila ada oracle yang tidak cocok -> FAIL, jangan lanjut build.
 */
public class RvaResolverTest {
    static int failures = 0;

    static void check(String name, long got, long expected) {
        boolean ok = got == expected;
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": 0x" + Long.toHexString(got)
                + " (diharapkan 0x" + Long.toHexString(expected) + ")");
        if (!ok) failures++;
    }

    static void check(String name, int got, int expected) {
        boolean ok = got == expected;
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": " + got
                + " (diharapkan " + expected + ")");
        if (!ok) failures++;
    }

    static void checkTrue(String name, boolean cond) {
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) failures++;
    }

    public static void main(String[] args) throws Exception {
        File baseApk = new File("/home/hatch/workspace/mbs-work/orig/base.apk");
        File splitApk = new File("/home/hatch/workspace/mbs-work/orig/split_config.arm64_v8a.apk");
        File work = new File("/tmp/il2cpp-test");
        work.mkdirs();

        File metaFile = new File(work, "global-metadata.dat");
        File soFile = new File(work, "libil2cpp.so");
        ApkRebuilder.extractEntry(baseApk,
                "assets/bin/Data/Managed/Metadata/global-metadata.dat", metaFile);
        ApkRebuilder.extractEntry(splitApk, "lib/arm64-v8a/libil2cpp.so", soFile);
        System.out.println("metadata: " + metaFile.length() + " byte, libil2cpp.so: "
                + soFile.length() + " byte");

        Il2CppMetadataParser.ParseResult r =
                Il2CppMetadataParser.parseFile(metaFile);
        System.out.println("PARSE: " + r.summary());
        check("methods", r.methods.size(), 70685);
        check("types", r.types.size(), 10603);
        check("fields", r.fields.size(), 43674);

        byte[] soData = ZipUtil.readFile(soFile);
        ElfParser.ElfInfo elf = ElfParser.parse(soData);

        long t0 = System.currentTimeMillis();
        RvaResolver.Result res = RvaResolver.resolve(soData, elf, r.methods.size());
        long dt = System.currentTimeMillis() - t0;
        System.out.println("RESOLVE (" + dt + " ms): " + res.summary());
        checkTrue("resolver ok", res.ok);
        if (!res.ok) {
            System.out.println("RVATEST: FAIL — resolver gagal: " + res.error);
            System.exit(1);
        }
        check("arrayBase", res.arrayBase, 0x33a8d20L);
        check("runLength", res.runLength, 75076);
        check("execCount (70685 pertama)", res.execCount, 70684);
        check("nullCount (70685 pertama)", res.nullCount, 1);
        check("otherCount (70685 pertama)", res.otherCount, 0);
        checkTrue("structPointerFound", res.structPointerFound);
        check("structPointerVa", res.structPointerVa, 0x3326130L);

        // Index method dicari dari metadata (bukan hardcode buta — lalu
        // dicocokkan juga dengan index oracle).
        int idxMoney = findMethod(r, "MoneyManager", "get_Money");
        int idxSetMoney = findMethod(r, "MoneyManager", "set_Money");
        int idxQuality = findMethod(r, "EasySaveManager", "get_Quality");
        int idxCalcQ = findMethod(r, null, "CalculateQuality");
        System.out.println("index: get_Money=" + idxMoney + " set_Money=" + idxSetMoney
                + " get_Quality=" + idxQuality + " CalculateQuality=" + idxCalcQ);
        check("idx get_Money", idxMoney, 45933);
        check("idx set_Money", idxSetMoney, 45934);
        check("idx get_Quality", idxQuality, 45711);
        check("idx CalculateQuality", idxCalcQ, 44476);

        check("get_Money RVA", res.rvaForMethod(idxMoney), 0x241FB38L);
        check("get_Money fileOff", res.fileOffsetForMethod(idxMoney), 0x241BB38L);
        check("set_Money RVA", res.rvaForMethod(idxSetMoney), 0x2420B50L);
        check("get_Quality RVA", res.rvaForMethod(idxQuality), 0x24150AC);
        check("get_Quality fileOff", res.fileOffsetForMethod(idxQuality), 0x24110ACL);
        check("CalculateQuality RVA", res.rvaForMethod(idxCalcQ), 0x23DB1F0L);

        // Slot 0 = icall tanpa body -> UNKNOWN.
        check("method 0 RVA (UNKNOWN=0)", res.rvaForMethod(0), 0L);

        // Dump + offsets.txt mengandung RVA yang benar.
        String dumpTxt = Il2CppMetadataParser.buildDumpTxt(r, res);
        checkTrue("dump.txt berisi get_Money RVA 0x241FB38",
                dumpTxt.contains("get_Money") && dumpTxt.contains("RVA=0x241FB38"));
        String dumpCs = Il2CppMetadataParser.buildDumpCs(r, res);
        checkTrue("dump.cs berisi get_Money RVA 0x241FB38",
                dumpCs.contains("get_Money") && dumpCs.contains("RVA=0x241FB38"));
        String offsets = Il2CppMetadataParser.buildOffsetsTxt(r, res);
        String moneyLine = null;
        for (String line : offsets.split("\n")) {
            if (line.startsWith("45933 | ")) moneyLine = line;
        }
        System.out.println("  offsets line 45933: " + moneyLine);
        checkTrue("offsets.txt baris 45933 benar",
                moneyLine != null && moneyLine.contains("MoneyManager::get_Money")
                        && moneyLine.contains("RVA=0x241FB38")
                        && moneyLine.contains("fileOffset=0x241BB38"));
        int unknownLines = 0;
        for (String line : offsets.split("\n")) {
            if (line.contains("RVA=UNKNOWN")) unknownLines++;
        }
        System.out.println("  baris RVA=UNKNOWN di offsets.txt: " + unknownLines);
        checkTrue("offsets.txt punya baris UNKNOWN (icall ada)", unknownLines > 0);

        // SearchResult membawa RVA (seperti yang dipakai MainActivity).
        List<Il2CppMetadataParser.SearchResult> found =
                Il2CppMetadataParser.search(r, "get_Money", 50);
        Il2CppMetadataParser.SearchResult sr = null;
        for (Il2CppMetadataParser.SearchResult s : found) {
            if ("MoneyManager".equals(s.typeName) && "get_Money".equals(s.name)) sr = s;
        }
        checkTrue("search menemukan MoneyManager::get_Money", sr != null);
        if (sr != null) {
            sr.rva = res.rvaForMethod(sr.index);
            sr.fileOffset = res.fileOffsetForMethod(sr.index);
            System.out.println("  search display: " + sr.display());
            checkTrue("search display berisi RVA=0x241FB38",
                    sr.display().contains("RVA=0x241FB38"));
        }

        if (failures > 0) {
            System.out.println("RVATEST: FAIL (" + failures + " oracle tidak cocok) — JANGAN lanjut build.");
            System.exit(1);
        }
        System.out.println("RVATEST: ALL OK");
    }

    private static int findMethod(Il2CppMetadataParser.ParseResult r,
            String typeName, String methodName) {
        for (Il2CppMetadataParser.MethodDef m : r.methods) {
            if (!methodName.equals(m.name)) continue;
            String t = (m.declaringType >= 0 && m.declaringType < r.types.size())
                    ? r.types.get(m.declaringType).name : "?";
            if (typeName == null || typeName.equals(t)) return m.index;
        }
        return -1;
    }
}
