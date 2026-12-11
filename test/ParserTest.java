import com.moddingtools.patcher.*;
import java.io.File;
import java.util.List;

/**
 * Harness host untuk Il2CppMetadataParser + ElfParser + Patcher.
 * Dijalankan dengan JDK sistem (bukan di HP):
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/ParserTest.java
 *   java -cp /tmp/il2cpp-test-classes ParserTest
 */
public class ParserTest {
    public static void main(String[] args) throws Exception {
        File baseApk = new File("/home/hatch/workspace/mbs-work/orig/base.apk");
        File splitApk = new File("/home/hatch/workspace/mbs-work/orig/split_config.arm64_v8a.apk");
        File work = new File("/tmp/il2cpp-test");
        work.mkdirs();

        // --- ekstrak ---
        File metaFile = new File(work, "global-metadata.dat");
        File soFile = new File(work, "libil2cpp.so");
        ApkRebuilder.extractEntry(baseApk,
                "assets/bin/Data/Managed/Metadata/global-metadata.dat", metaFile);
        ApkRebuilder.extractEntry(splitApk, "lib/arm64-v8a/libil2cpp.so", soFile);
        System.out.println("metadata: " + metaFile.length() + " byte");
        System.out.println("libil2cpp.so: " + soFile.length() + " byte");

        // --- parse metadata ---
        Il2CppMetadataParser.ParseResult r =
                Il2CppMetadataParser.parseFile(metaFile);
        System.out.println("PARSE: " + r.summary());
        if (r.types.isEmpty() || r.methods.isEmpty() || r.fields.isEmpty()) {
            throw new RuntimeException("FAIL: tabel kosong");
        }
        if (r.version != 39) System.out.println("NOTE: versi bukan 39: " + r.version);

        // --- search Money ---
        List<Il2CppMetadataParser.SearchResult> res =
                Il2CppMetadataParser.search(r, "Money", 50);
        System.out.println("SEARCH 'Money': " + res.size() + " hasil");
        boolean foundGetter = false;
        for (Il2CppMetadataParser.SearchResult s : res) {
            System.out.println("  " + s.display());
            if (s.display().contains("MoneyManager::get_Money")) foundGetter = true;
        }
        if (!foundGetter) throw new RuntimeException("FAIL: MoneyManager::get_Money tidak ditemukan");

        // --- dump ---
        String dumpTxt = Il2CppMetadataParser.buildDumpTxt(r);
        String dumpCs = Il2CppMetadataParser.buildDumpCs(r);
        System.out.println("dump.txt: " + dumpTxt.length() + " karakter, dump.cs: "
                + dumpCs.length() + " karakter");
        if (!dumpTxt.contains("MoneyManager") || !dumpCs.contains("get_Money")) {
            throw new RuntimeException("FAIL: dump tidak berisi MoneyManager");
        }

        // --- ELF RVA -> offset ---
        ElfParser.ElfInfo elf = ElfParser.parse(soFile);
        System.out.println("ELF machine=" + elf.machine + " (183=ARM64), PT_LOAD="
                + elf.loadSegments.size());
        long off1 = ElfParser.rvaToFileOffset(elf, 0x13AE410L); // awal segmen exec
        System.out.println("RVA 0x13AE410 -> file offset 0x" + Long.toHexString(off1)
                + " (diharapkan 0x13AA410)");
        if (off1 != 0x13AA410L) throw new RuntimeException("FAIL: konversi RVA salah");
        long off2 = ElfParser.rvaToFileOffset(elf, 0x2000000L);
        System.out.println("RVA 0x2000000 -> file offset 0x" + Long.toHexString(off2)
                + " exec=" + ElfParser.isInExecutableSegment(elf, 0x2000000L));

        // --- Patcher ---
        byte[] p999999 = Patcher.generateGetterPatch(999999);
        String hex = ZipUtil.toHex(p999999);
        System.out.println("patch(999999) = " + hex
                + " (diharapkan e0478852e001a072c0035fd6)");
        if (!hex.equals("e0478852e001a072c0035fd6")) {
            throw new RuntimeException("FAIL: encoding patch 999999 salah");
        }
        byte[] p100 = Patcher.generateGetterPatch(100);
        System.out.println("patch(100) = " + ZipUtil.toHex(p100) + " (diharapkan 800c8052c0035fd6)");
        if (!ZipUtil.toHex(p100).equals("800c8052c0035fd6")) {
            throw new RuntimeException("FAIL: encoding patch 100 salah");
        }
        byte[] soData = ZipUtil.readFile(soFile);
        Patcher.ApplyResult ar = Patcher.applyPatch(soData, off2, p999999);
        if (soData[(int) off2] != (byte) 0xE0) throw new RuntimeException("FAIL: applyPatch");
        System.out.println("applyPatch OK di 0x" + Long.toHexString(off2)
                + ", byte asli: " + ZipUtil.toHex(ar.originalBytes));

        System.out.println("PARSERTEST: ALL OK");
    }
}
