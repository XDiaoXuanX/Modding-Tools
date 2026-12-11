package com.moddingtools.patcher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Resolver RVA method IL2CPP dari libil2cpp.so + global-metadata.dat (v1.1).
 *
 * Latar: global-metadata.dat TIDAK berisi RVA. RVA tiap method (index i,
 * 0-based, dari Il2CppMetadataParser) tersimpan di array methodPointers
 * milik Il2CppCodeRegistration di dalam libil2cpp.so — array pointer
 * 8-byte per method, yang menunjuk ke awal body method di segmen executable.
 *
 * Cara menemukan array itu (terbukti di host pada MBS 1.0.9, Unity 6.x):
 *  1. Nilai mentah di .data.rel.ro BUKAN alamat runtime. Pointer runtime
 *     didapat dari relokasi .rela.dyn tipe R_AARCH64_RELATIVE (1027):
 *     pointer runtime slot VA = addend relokasi untuk slot itu.
 *  2. Bangun peta relokasi RELATIVE hanya untuk rentang .data.rel.ro
 *     (dua array long terurut + binary search — hemat memori di HP, bukan
 *     HashMap 340 ribu entri). Bila section header hilang, pakai segmen
 *     PT_DYNAMIC (DT_RELA/DT_RELASZ/DT_RELAENT) dan scan segmen PT_LOAD RW.
 *  3. Scan slot 8-byte di .data.rel.ro (pointer ter-resolusi), cari RUN
 *     TERPANJANG pointer yang menunjuk ke segmen executable (PT_LOAD R-X,
 *     %4==0). Run itu adalah badan array methodPointers.
 *  4. Bila slot tepat SEBELUM run ter-resolusi = 0, sertakan slot itu
 *     sebagai slot-0 (method 0 = icall tanpa body): base = runStart - 8.
 *  5. Validasi: runLength >= methodCount, dan >=95% dari methodCount slot
 *     pertama adalah pointer exec atau null. Bila gagal -> ok=false dengan
 *     alasan jelas, dan aplikasi jatuh kembali ke offset manual (v1.0).
 *     TIDAK PERNAH mengarang RVA.
 *
 * Validasi tambahan: ada field pointer struct (di .data.rel.ro, di luar
 * array) yang menunjuk tepat ke array base — dicatat bila ditemukan.
 * Untuk MBS: arrayBase=0x33a8d20, runLength=75076, field itu di 0x3326130.
 *
 * Hipotesis yang SUDAH DITOLAK (jangan dipakai): array di .data (hanya
 * 12% exec di 70685 slot pertama) dan membaca qword mentah .data.rel.ro
 * tanpa relokasi (isinya count kecil/0, bukan pointer).
 */
public final class RvaResolver {

    public static final int R_AARCH64_RELATIVE = 1027;
    private static final int SHT_RELA = 4;
    private static final int PT_DYNAMIC = 2;
    private static final long DT_RELA = 7;
    private static final long DT_RELASZ = 8;
    private static final long DT_RELAENT = 9;

    private RvaResolver() {}

    public static class Result {
        public boolean ok;
        public String error = "";
        public long arrayBase;
        public int runLength;          // termasuk slot-0 bila disertakan
        public int methodCount;
        public int execCount;          // dari methodCount slot pertama
        public int nullCount;
        public int otherCount;
        public long[] methodRvas;      // panjang methodCount; 0 = UNKNOWN
        public long[] methodFileOffsets; // paralel; -1 = UNKNOWN
        public boolean structPointerFound;
        public long structPointerVa = -1;
        public String scanRangeName = "";

        public long rvaForMethod(int index) {
            if (methodRvas == null || index < 0 || index >= methodRvas.length) return 0;
            return methodRvas[index];
        }

        public long fileOffsetForMethod(int index) {
            if (methodFileOffsets == null || index < 0 || index >= methodFileOffsets.length) return -1;
            return methodFileOffsets[index];
        }

        public String summary() {
            if (!ok) return "Resolver RVA GAGAL: " + error + " — pakai offset manual (v1.0).";
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("RVA resolver OK: arrayBase=0x%X runLength=%d methodCount=%d",
                    arrayBase, runLength, methodCount));
            sb.append(String.format(" | method ber-RVA: %d exec + %d null (UNKNOWN) + %d lain",
                    execCount, nullCount, otherCount));
            if (structPointerFound) {
                sb.append(String.format(" | struct pointer -> array di 0x%X", structPointerVa));
            }
            return sb.toString();
        }
    }

    private static class ScanRange {
        long va;       // alamat virtual awal
        long fileOff;  // offset file awal
        long size;     // ukuran byte
        String name;
    }

    private static long u64(byte[] d, int off) {
        return ByteBuffer.wrap(d, off, 8).order(ByteOrder.LITTLE_ENDIAN).getLong();
    }

    private static long u32(byte[] d, int off) {
        return ByteBuffer.wrap(d, off, 4).order(ByteOrder.LITTLE_ENDIAN).getInt() & 0xFFFFFFFFL;
    }

    private static int i32(byte[] d, int off) {
        return ByteBuffer.wrap(d, off, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    private static int i16(byte[] d, int off) {
        return ByteBuffer.wrap(d, off, 2).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
    }

    /** Binary search pada array long terurut; -1 bila tidak ketemu. */
    private static int binarySearch(long[] a, int len, long key) {
        int lo = 0, hi = len - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            long v = a[mid];
            if (v < key) lo = mid + 1;
            else if (v > key) hi = mid - 1;
            else return mid;
        }
        return -1;
    }

    /** Quicksort paralel untuk dua array long (offsets + addends). */
    private static void sortPairs(long[] keys, long[] vals, int lo, int hi) {
        while (lo < hi) {
            int i = lo, j = hi;
            long pivot = keys[lo + ((hi - lo) >>> 1)];
            while (i <= j) {
                while (keys[i] < pivot) i++;
                while (keys[j] > pivot) j--;
                if (i <= j) {
                    long t = keys[i]; keys[i] = keys[j]; keys[j] = t;
                    t = vals[i]; vals[i] = vals[j]; vals[j] = t;
                    i++; j--;
                }
            }
            if (j - lo < hi - i) {
                if (lo < j) sortPairs(keys, vals, lo, j);
                lo = i;
            } else {
                if (i < hi) sortPairs(keys, vals, i, hi);
                hi = j;
            }
        }
    }

    private static boolean isExec(ElfParser.ElfInfo elf, long va) {
        if (va == 0 || (va & 3) != 0) return false;
        return ElfParser.isInExecutableSegment(elf, va);
    }

    /**
     * Resolve semua RVA method.
     *
     * @param soData      byte libil2cpp.so utuh
     * @param elf         info ELF (PT_LOAD) dari ElfParser
     * @param methodCount jumlah method dari metadata (r.methods.size())
     */
    public static Result resolve(byte[] soData, ElfParser.ElfInfo elf, int methodCount) {
        Result res = new Result();
        res.methodCount = methodCount;
        if (soData == null || soData.length < 64) {
            res.error = "file .so terlalu kecil";
            return res;
        }
        if (methodCount <= 0) {
            res.error = "methodCount metadata = 0";
            return res;
        }
        try {
            // ---- 1. Tentukan scan range: .data.rel.ro (section) atau segmen RW ----
            List<ScanRange> ranges = new ArrayList<ScanRange>();
            ScanRange drr = findDataRelRo(soData, elf);
            if (drr != null) {
                ranges.add(drr);
                res.scanRangeName = ".data.rel.ro";
            } else {
                for (ElfParser.Segment s : elf.loadSegments) {
                    // RW, bukan executable: PF_W=2, PF_X=0
                    if ((s.flags & 2) != 0 && (s.flags & 1) == 0 && s.filesz > 0) {
                        ScanRange r = new ScanRange();
                        r.va = s.vaddr; r.fileOff = s.offset; r.size = s.filesz;
                        r.name = "PT_LOAD RW";
                        ranges.add(r);
                    }
                }
                res.scanRangeName = "PT_LOAD RW (section header .data.rel.ro tidak ditemukan)";
                if (ranges.isEmpty()) {
                    res.error = "tidak ada .data.rel.ro dan tidak ada segmen PT_LOAD RW";
                    return res;
                }
            }

            // ---- 2. Peta relokasi RELATIVE untuk semua scan range ----
            long[] relOffs;
            long[] relAdds;
            {
                long[] rela = findRelaDyn(soData, elf); // {fileOff, size, entsize} atau null
                List<Long> offList = new ArrayList<Long>();
                List<Long> addList = new ArrayList<Long>();
                if (rela != null) {
                    long relaOff = rela[0], relaSize = rela[1];
                    long ent = rela[2] > 0 ? rela[2] : 24;
                    long count = relaSize / ent;
                    for (long i = 0; i < count; i++) {
                        long base = relaOff + i * ent;
                        if (base + 24 > soData.length) break;
                        long rOffset = u64(soData, (int) base);
                        long rInfo = u64(soData, (int) base + 8);
                        long rAddend = u64(soData, (int) base + 16);
                        if ((rInfo & 0xFFFFFFFFL) != R_AARCH64_RELATIVE) continue;
                        if (!inRanges(ranges, rOffset)) continue;
                        offList.add(rOffset);
                        addList.add(rAddend);
                    }
                }
                int n = offList.size();
                relOffs = new long[n];
                relAdds = new long[n];
                for (int i = 0; i < n; i++) {
                    relOffs[i] = offList.get(i);
                    relAdds[i] = addList.get(i);
                }
                // .rela.dyn normalnya sudah terurut per r_offset; urutkan bila perlu.
                boolean sorted = true;
                for (int i = 1; i < n; i++) {
                    if (relOffs[i] < relOffs[i - 1]) { sorted = false; break; }
                }
                if (!sorted && n > 1) sortPairs(relOffs, relAdds, 0, n - 1);
                if (n == 0) {
                    res.error = "tidak ada relokasi R_AARCH64_RELATIVE di rentang scan — "
                            + ".so mungkin di-strip total / tanpa .rela.dyn";
                    return res;
                }
            }
            final long[] fRelOffs = relOffs;
            final long[] fRelAdds = relAdds;
            final int fRelCount = relOffs.length;

            // Helper resolve satu slot: lihat resolveSlotValue() di bawah.
            // ---- 3. Scan: run terpanjang pointer exec di semua range ----
            long bestRunStartVa = -1;
            int bestRunLen = 0;
            ScanRange bestRange = null;
            int bestRunStartSlot = -1;
            for (ScanRange r : ranges) {
                int nSlots = (int) (r.size / 8);
                int curStart = -1, curLen = 0;
                for (int k = 0; k < nSlots; k++) {
                    long va = r.va + (long) k * 8;
                    long p = resolveSlotValue(soData, ranges, fRelOffs, fRelAdds, fRelCount, va);
                    if (isExec(elf, p)) {
                        if (curStart < 0) { curStart = k; curLen = 1; }
                        else curLen++;
                        if (curLen > bestRunLen) {
                            bestRunLen = curLen;
                            bestRunStartSlot = curStart;
                            bestRunStartVa = r.va + (long) curStart * 8;
                            bestRange = r;
                        }
                    } else {
                        curStart = -1; curLen = 0;
                    }
                }
            }
            if (bestRange == null || bestRunLen <= 0) {
                res.error = "tidak ditemukan run pointer executable di " + res.scanRangeName;
                return res;
            }

            // ---- 4. Sertakan slot-0 bila slot sebelum run = 0 ----
            long arrayBase = bestRunStartVa;
            int runLength = bestRunLen;
            if (bestRunStartSlot > 0) {
                long prevVa = bestRunStartVa - 8;
                if (resolveSlotValue(soData, ranges, fRelOffs, fRelAdds, fRelCount, prevVa) == 0) {
                    arrayBase = prevVa;
                    runLength = bestRunLen + 1;
                }
            }

            // ---- 5. Validasi terhadap methodCount ----
            if (runLength < methodCount) {
                res.error = String.format(
                        "run terpanjang (%d slot, base 0x%X) lebih pendek dari jumlah method metadata (%d)",
                        runLength, arrayBase, methodCount);
                res.arrayBase = arrayBase;
                res.runLength = runLength;
                return res;
            }
            res.arrayBase = arrayBase;
            res.runLength = runLength;
            res.methodRvas = new long[methodCount];
            res.methodFileOffsets = new long[methodCount];
            Arrays.fill(res.methodFileOffsets, -1);
            int exec = 0, nul = 0, other = 0;
            for (int i = 0; i < methodCount; i++) {
                long p = resolveSlotValue(soData, ranges, fRelOffs, fRelAdds, fRelCount, arrayBase + (long) i * 8);
                if (p == 0) {
                    nul++;
                    res.methodRvas[i] = 0;
                } else if (isExec(elf, p)) {
                    exec++;
                    res.methodRvas[i] = p;
                    res.methodFileOffsets[i] = ElfParser.rvaToFileOffset(elf, p);
                } else {
                    other++;
                    res.methodRvas[i] = 0; // UNKNOWN: bukan pointer exec
                }
            }
            res.execCount = exec;
            res.nullCount = nul;
            res.otherCount = other;
            int valid = exec + nul;
            if (valid * 100 < methodCount * 95) {
                res.ok = false;
                res.error = String.format(
                        "hanya %d/%d slot pertama (%.1f%%) yang exec/null — array yang ditemukan "
                                + "bukan methodPointers (base 0x%X)",
                        valid, methodCount, valid * 100.0 / methodCount, arrayBase);
                return res;
            }

            // ---- 6. Validasi struct pointer: ada slot di luar array yang -> arrayBase ----
            for (ScanRange r : ranges) {
                int nSlots = (int) (r.size / 8);
                for (int k = 0; k < nSlots; k++) {
                    long va = r.va + (long) k * 8;
                    if (va >= arrayBase && va < arrayBase + (long) runLength * 8) continue;
                    if (resolveSlotValue(soData, ranges, fRelOffs, fRelAdds, fRelCount, va) == arrayBase) {
                        res.structPointerFound = true;
                        res.structPointerVa = va;
                        break;
                    }
                }
                if (res.structPointerFound) break;
            }

            res.ok = true;
            return res;
        } catch (Exception e) {
            res.ok = false;
            res.error = "exception resolver: " + e.getMessage();
            return res;
        }
    }

    /** Resolve satu slot 8-byte: relokasi RELATIVE (addend) bila ada, else qword mentah. */
    private static long resolveSlotValue(byte[] soData, List<ScanRange> ranges,
            long[] relOffs, long[] relAdds, int relCount, long slotVa) {
        for (ScanRange r : ranges) {
            if (slotVa >= r.va && slotVa < r.va + r.size) {
                long fo = slotVa - r.va + r.fileOff;
                if (fo + 8 <= soData.length) {
                    long raw = u64(soData, (int) fo);
                    int idx = binarySearch(relOffs, relCount, slotVa);
                    if (idx >= 0) return relAdds[idx];
                    return raw;
                }
            }
        }
        return 0;
    }

    private static boolean inRanges(List<ScanRange> ranges, long va) {
        for (ScanRange r : ranges) {
            if (va >= r.va && va < r.va + r.size) return true;
        }
        return false;
    }

    /** Cari section .data.rel.ro via section header. Null bila tidak ada. */
    private static ScanRange findDataRelRo(byte[] soData, ElfParser.ElfInfo elf) {
        try {
            if (soData.length < 64) return null;
            long shoff = u64(soData, 40);
            int shentsize = i16(soData, 58);
            int shnum = i16(soData, 60);
            int shstrndx = i16(soData, 62);
            if (shoff <= 0 || shnum <= 0 || shnum > 512 || shentsize < 64) return null;
            if (shoff + (long) shnum * shentsize > soData.length) return null;
            if (shstrndx < 0 || shstrndx >= shnum) return null;
            long strBase = shoff + (long) shstrndx * shentsize;
            long strOff = u64(soData, (int) strBase + 24);
            long strSize = u64(soData, (int) strBase + 32);
            for (int i = 0; i < shnum; i++) {
                long base = shoff + (long) i * shentsize;
                int nameOff = i32(soData, (int) base);
                long secAddr = u64(soData, (int) base + 16);
                long secOff = u64(soData, (int) base + 24);
                long secSize = u64(soData, (int) base + 32);
                if (nameOff < 0 || nameOff >= strSize) continue;
                int start = (int) (strOff + nameOff);
                int end = start;
                while (end < soData.length && soData[end] != 0) end++;
                String name = new String(soData, start, end - start, "UTF-8");
                if (".data.rel.ro".equals(name)) {
                    ScanRange r = new ScanRange();
                    r.va = secAddr; r.fileOff = secOff; r.size = secSize;
                    r.name = ".data.rel.ro";
                    return r;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * Cari tabel .rela.dyn: utamakan section bernama ".rela.dyn" / SHT_RELA,
     * fallback PT_DYNAMIC (DT_RELA/DT_RELASZ/DT_RELAENT).
     * @return {fileOffset, size, entsize} atau null.
     */
    private static long[] findRelaDyn(byte[] soData, ElfParser.ElfInfo elf) {
        try {
            long shoff = u64(soData, 40);
            int shentsize = i16(soData, 58);
            int shnum = i16(soData, 60);
            int shstrndx = i16(soData, 62);
            if (shoff > 0 && shnum > 0 && shnum <= 512 && shentsize >= 64
                    && shoff + (long) shnum * shentsize <= soData.length
                    && shstrndx >= 0 && shstrndx < shnum) {
                long strBase = shoff + (long) shstrndx * shentsize;
                long strOff = u64(soData, (int) strBase + 24);
                long strSize = u64(soData, (int) strBase + 32);
                for (int i = 0; i < shnum; i++) {
                    long base = shoff + (long) i * shentsize;
                    int type = i32(soData, (int) base + 4);
                    if (type != SHT_RELA) continue;
                    int nameOff = i32(soData, (int) base);
                    String name = "";
                    if (nameOff >= 0 && nameOff < strSize) {
                        int start = (int) (strOff + nameOff);
                        int end = start;
                        while (end < soData.length && soData[end] != 0) end++;
                        name = new String(soData, start, end - start, "UTF-8");
                    }
                    if (".rela.dyn".equals(name) || ".rela.plt".equals(name)) {
                        // .rela.plt relokasinya JUMP_SLOT, bukan RELATIVE — lewati
                        // bila namanya jelas .rela.plt; tapi SHT_RELA pertama yang
                        // bernama .rela.dyn adalah yang dipakai.
                        if (".rela.plt".equals(name)) continue;
                        long secOff = u64(soData, (int) base + 24);
                        long secSize = u64(soData, (int) base + 32);
                        long secEnt = u64(soData, (int) base + 56);
                        return new long[]{secOff, secSize, secEnt > 0 ? secEnt : 24};
                    }
                }
                // Tidak ada yang bernama .rela.dyn: pakai SHT_RELA pertama yang
                // bukan .rela.plt (dinamai lain oleh linker tertentu).
                for (int i = 0; i < shnum; i++) {
                    long base = shoff + (long) i * shentsize;
                    int type = i32(soData, (int) base + 4);
                    if (type != SHT_RELA) continue;
                    int nameOff = i32(soData, (int) base);
                    String name = "";
                    if (nameOff >= 0 && nameOff < strSize) {
                        int start = (int) (strOff + nameOff);
                        int end = start;
                        while (end < soData.length && soData[end] != 0) end++;
                        name = new String(soData, start, end - start, "UTF-8");
                    }
                    if (".rela.plt".equals(name)) continue;
                    long secOff = u64(soData, (int) base + 24);
                    long secSize = u64(soData, (int) base + 32);
                    long secEnt = u64(soData, (int) base + 56);
                    return new long[]{secOff, secSize, secEnt > 0 ? secEnt : 24};
                }
            }
        } catch (Exception ignored) {
        }
        // Fallback: PT_DYNAMIC.
        try {
            ByteBuffer bb = ByteBuffer.wrap(soData).order(ByteOrder.LITTLE_ENDIAN);
            long phoff = bb.getLong(32);
            int phentsize = bb.getShort(54) & 0xFFFF;
            int phnum = bb.getShort(56) & 0xFFFF;
            for (int i = 0; i < phnum; i++) {
                long base = phoff + (long) i * phentsize;
                if (base + 56 > soData.length) break;
                int type = bb.getInt((int) base);
                if (type != PT_DYNAMIC) continue;
                long dynOff = bb.getLong((int) base + 8);
                long dynSize = bb.getLong((int) base + 32);
                long relaVa = -1, relaSize = -1, relaEnt = 24;
                for (long off = dynOff; off + 16 <= dynOff + dynSize; off += 16) {
                    long tag = u64(soData, (int) off);
                    long val = u64(soData, (int) off + 8);
                    if (tag == DT_RELA) relaVa = val;
                    else if (tag == DT_RELASZ) relaSize = val;
                    else if (tag == DT_RELAENT) relaEnt = val;
                }
                if (relaVa > 0 && relaSize > 0) {
                    long fileOff = ElfParser.rvaToFileOffset(elf, relaVa);
                    if (fileOff >= 0) return new long[]{fileOff, relaSize, relaEnt};
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
