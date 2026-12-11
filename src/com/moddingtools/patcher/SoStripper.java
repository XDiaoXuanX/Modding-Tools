package com.moddingtools.patcher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Strip simbol/debug .so — Protector v3.1 BAGIAN 4 (mode "Obfuscator OLLVM").
 *
 * PERNYATAAN JUJUR (baca dulu): OLLVM penuh adalah tool COMPILE-TIME
 * untuk source C/C++ dan TIDAK BISA mengubah .so yang sudah dikompilasi
 * di HP. Yang DILAKUKAN di sini — satu-satunya yang jujur bisa dilakukan
 * di HP terhadap .so hasil kompilasi — adalah menghapus tabel simbol
 * dan info debug dari file .so: section {@code .symtab} (+ {@code .strtab}
 * yang terikat padanya) dan semua section {@code .debug_*}. Kode mesin
 * (.text) TIDAK disentuh sama sekali; {@code .dynsym}/{@code .dynstr}
 * (dibutuhkan dynamic linker) TIDAK disentuh; section lain tidak
 * disentuh. Di UI mode ini disebut "Strip Simbol/Debug .so (batas
 * OLLVM di HP)" — BUKAN "OLLVM penuh".
 *
 * Cara kerja: parse section header ELF64, tentukan section yang bisa
 * dihapus, PASTIKAN section itu tidak tumpang-tindih dengan segmen
 * PT_LOAD mana pun (data yang dimuat runtime tidak boleh hilang) dan
 * tidak tumpang-tindih dengan section lain yang dipertahankan, lalu
 * bangun ulang file dengan data section itu dibuang: header section
 * yang dihapus di-nol-kan (SHT_NULL, indeks dipertahankan supaya
 * sh_link/sh_info section lain tetap valid), sh_offset section yang
 * dipertahankan dan e_shoff digeser mengikuti byte yang dibuang.
 *
 * Bila .so sudah bersih (tidak ada .symtab/.debug_*) -> hasil
 * melaporkan alreadyClean = true dan mengembalikan byte ASLI apa
 * adanya (kasus libil2cpp.so MBS 1.0.9: sudah di-strip pabrik).
 * Hanya ELF64 little-endian yang didukung (sama seperti ElfParser).
 */
public final class SoStripper {

    private static final int SHT_NULL = 0;
    private static final int SHT_SYMTAB = 2;
    private static final int SHT_STRTAB = 3;
    private static final int SHT_NOBITS = 8;

    /** Satu section header ELF64. */
    public static class Section {
        public String name = "";
        public int nameOff;
        public int type;
        public long flags;
        public long addr;
        public long offset;
        public long size;
        public int link;
        public int info;
        public long addralign;
        public long entsize;
        public int index;
    }

    /** Hasil strip satu .so. */
    public static class Result {
        /** .so baru (atau byte asli bila alreadyClean). */
        public byte[] so;
        /** True bila tidak ada .symtab/.debug_* — tidak ada yang dihapus. */
        public boolean alreadyClean;
        /** Jumlah section yang dihapus. */
        public int removedSections;
        /** Jumlah byte data yang dibuang. */
        public long removedBytes;
        /** Nama section yang dihapus. */
        public List<String> removedNames = new ArrayList<String>();
        /** Ukuran .so asli. */
        public long originalSize;
        public String summary = "";
    }

    private SoStripper() {}

    /** Daftar section ELF64 (nama dari .shstrtab). */
    public static List<Section> listSections(byte[] data) throws IOException {
        ElfHeader h = parseHeader(data);
        List<Section> out = new ArrayList<Section>();
        ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < h.shnum; i++) {
            long base = h.shoff + (long) i * h.shentsize;
            Section s = readSection(bb, base, i);
            out.add(s);
        }
        // Nama section dari .shstrtab.
        if (h.shstrndx >= 0 && h.shstrndx < out.size()) {
            Section str = out.get(h.shstrndx);
            for (Section s : out) {
                s.name = readCString(data, str.offset, str.size, s.nameOff);
            }
        }
        return out;
    }

    private static String readCString(byte[] data, long tableOff, long tableSize, int nameOff) {
        if (nameOff < 0 || tableOff < 0) return "";
        long pos = tableOff + nameOff;
        if (pos < 0 || pos >= data.length) return "";
        long end = pos;
        long limit = Math.min(data.length, tableOff + tableSize);
        while (end < limit && data[(int) end] != 0) end++;
        if (end == pos) return "";
        return new String(data, (int) pos, (int) (end - pos), java.nio.charset.StandardCharsets.UTF_8);
    }

    private static Section readSection(ByteBuffer bb, long base, int index) throws IOException {
        if (base < 0 || base + 64 > bb.capacity()) {
            throw new IOException("Section header ELF di luar file (index " + index + ")");
        }
        Section s = new Section();
        s.index = index;
        s.nameOff = bb.getInt((int) base);
        s.type = bb.getInt((int) base + 4);
        s.flags = bb.getLong((int) base + 8) & 0xFFFFFFFFFFFFFFFFL;
        s.addr = bb.getLong((int) base + 16);
        s.offset = bb.getLong((int) base + 24);
        s.size = bb.getLong((int) base + 32);
        s.link = bb.getInt((int) base + 40);
        s.info = bb.getInt((int) base + 44);
        s.addralign = bb.getLong((int) base + 48);
        s.entsize = bb.getLong((int) base + 56);
        return s;
    }

    private static final class ElfHeader {
        long shoff;
        int shentsize;
        int shnum;
        int shstrndx;
    }

    private static ElfHeader parseHeader(byte[] data) throws IOException {
        if (data == null || data.length < 64) {
            throw new IOException("File terlalu kecil untuk ELF");
        }
        if (data[0] != 0x7F || data[1] != 'E' || data[2] != 'L' || data[3] != 'F') {
            throw new IOException("Bukan file ELF (magic salah)");
        }
        if (data[4] != 2) throw new IOException("Hanya ELF64 yang didukung");
        if (data[5] != 1) throw new IOException("Hanya ELF little-endian yang didukung");
        ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        ElfHeader h = new ElfHeader();
        // Header ELF64: e_phoff @ 0x20, e_shoff @ 0x28 (JANGAN tertukar —
        // 0x20 adalah program header, bukan section header).
        h.shoff = bb.getLong(0x28);
        h.shentsize = bb.getShort(0x3A) & 0xFFFF;
        h.shnum = bb.getShort(0x3C) & 0xFFFF;
        h.shstrndx = bb.getShort(0x3E) & 0xFFFF;
        if (h.shoff <= 0 || h.shentsize < 64) {
            throw new IOException("Section header ELF tidak valid (shoff="
                    + h.shoff + ", shentsize=" + h.shentsize + ")");
        }
        // Penomoran panjang (extended numbering): jumlah asli di sh_size
        // section 0, index shstrtab di sh_link section 0.
        if (h.shnum == 0 || h.shstrndx == 0xFFFF) {
            Section zero = readSection(bb, h.shoff, 0);
            if (h.shnum == 0) {
                if (zero.size <= 0 || zero.size > 100000) {
                    throw new IOException("Jumlah section ELF tidak bisa dibaca");
                }
                h.shnum = (int) zero.size;
            }
            if (h.shstrndx == 0xFFFF) h.shstrndx = zero.link;
        }
        if (h.shoff + (long) h.shnum * h.shentsize > data.length) {
            throw new IOException("Section header ELF terpotong");
        }
        return h;
    }

    /**
     * Strip .symtab (+ .strtab terikat) dan .debug_* dari satu .so.
     * @return Result (alreadyClean=true bila tidak ada yang bisa dihapus)
     */
    public static Result strip(byte[] data) throws IOException {
        ElfHeader h = parseHeader(data);
        List<Section> sections = listSections(data);
        // Validasi silang dengan program header: section yang dihapus
        // TIDAK BOLEH berada di dalam segmen PT_LOAD.
        ElfParser.ElfInfo info = ElfParser.parse(data);
        Set<Integer> remove = new HashSet<Integer>();
        List<String> removedNames = new ArrayList<String>();
        // 1) .symtab (+ strtab terikatnya) dan .debug_*.
        for (Section s : sections) {
            boolean symtab = (s.type == SHT_SYMTAB) || ".symtab".equals(s.name);
            boolean debug = s.name != null && s.name.startsWith(".debug");
            if (!symtab && !debug) continue;
            if (s.index == h.shstrndx) continue; // jangan hapus .shstrtab
            if (overlapsLoadSegment(s, info)) continue; // data runtime — jangan sentuh
            remove.add(s.index);
            removedNames.add(s.name);
            if (symtab && s.link >= 0 && s.link < sections.size()) {
                Section str = sections.get(s.link);
                if (str.type == SHT_STRTAB && ".strtab".equals(str.name)
                        && str.index != h.shstrndx
                        && !overlapsLoadSegment(str, info)) {
                    remove.add(str.index);
                    removedNames.add(str.name);
                }
            }
        }
        Result r = new Result();
        r.originalSize = data.length;
        if (remove.isEmpty()) {
            r.so = Arrays.copyOf(data, data.length);
            r.alreadyClean = true;
            r.removedSections = 0;
            r.removedBytes = 0;
            r.summary = "sudah bersih (tidak ada .symtab/.debug_*) — tidak ada yang dihapus";
            return r;
        }
        // 2) Bangun ulang: buang data section yang dihapus, geser offset.
        List<long[]> ranges = new ArrayList<long[]>();
        long removedBytes = 0;
        for (int idx : remove) {
            Section s = sections.get(idx);
            if (s.type == SHT_NOBITS || s.size <= 0) continue; // tidak ada data file
            long start = s.offset;
            long end = s.offset + s.size;
            if (end > data.length) {
                throw new IOException("Section " + s.name + " melampaui akhir file");
            }
            if (h.shoff >= start && h.shoff < end) {
                throw new IOException("Section header table bertabrakan dengan section "
                        + s.name + " — strip dibatalkan (aman)");
            }
            ranges.add(new long[]{start, end});
            removedBytes += s.size;
        }
        // Range tidak boleh tumpang-tindih satu sama lain maupun dengan
        // section yang dipertahankan (file ELF yang waras tidak begitu).
        Collections.sort(ranges, new Comparator<long[]>() {
            @Override public int compare(long[] a, long[] b) {
                return a[0] < b[0] ? -1 : (a[0] > b[0] ? 1 : 0);
            }
        });
        for (int i = 1; i < ranges.size(); i++) {
            if (ranges.get(i)[0] < ranges.get(i - 1)[1]) {
                throw new IOException("Section yang dihapus tumpang-tindih — strip dibatalkan");
            }
        }
        for (Section s : sections) {
            if (remove.contains(s.index)) continue;
            if (s.type == SHT_NOBITS || s.size <= 0) continue;
            for (long[] rg : ranges) {
                if (s.offset < rg[1] && (s.offset + s.size) > rg[0]) {
                    throw new IOException("Section " + s.name
                            + " tumpang-tindih dengan section yang dihapus — strip dibatalkan");
                }
            }
        }
        byte[] out = rebuild(data, h, sections, remove, ranges);
        // 3) Validasi hasil: masih ELF valid + section terlarang hilang.
        ElfParser.parse(out);
        List<Section> after = listSections(out);
        for (Section s : after) {
            if (".symtab".equals(s.name) || (s.name != null && s.name.startsWith(".debug"))) {
                throw new IOException("Strip gagal: section " + s.name + " masih ada di hasil");
            }
        }
        r.so = out;
        r.alreadyClean = false;
        r.removedSections = remove.size();
        r.removedBytes = removedBytes;
        r.removedNames = removedNames;
        r.summary = remove.size() + " section dihapus (" + removedBytes + " byte): "
                + joinNames(removedNames);
        return r;
    }

    private static String joinNames(List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(names.get(i));
        }
        return sb.toString();
    }

    /** True bila range data section berada di dalam segmen PT_LOAD. */
    private static boolean overlapsLoadSegment(Section s, ElfParser.ElfInfo info) {
        if (s.type == SHT_NOBITS || s.size <= 0) return false;
        long start = s.offset;
        long end = s.offset + s.size;
        for (ElfParser.Segment seg : info.loadSegments) {
            long ss = seg.offset;
            long se = seg.offset + seg.filesz;
            if (start < se && end > ss) return true;
        }
        return false;
    }

    /**
     * Bangun ulang file: salin semua byte kecuali range yang dibuang,
     * tulis ulang section header (yang dihapus di-nol-kan, yang lain
     * sh_offset-nya digeser), dan perbarui e_shoff.
     */
    private static byte[] rebuild(byte[] data, ElfHeader h, List<Section> sections,
            Set<Integer> remove, List<long[]> ranges) {
        // Fungsi geser: offset lama -> offset baru (kurangi byte yang
        // dibuang SEBELUM offset itu).
        long newShoff = shiftOffset(h.shoff, ranges);
        long removedTotal = 0;
        for (long[] rg : ranges) removedTotal += rg[1] - rg[0];
        byte[] out = new byte[(int) (data.length - removedTotal)];
        // Salin isi file (kecuali range yang dibuang).
        int dst = 0;
        long src = 0;
        for (long[] rg : ranges) {
            int len = (int) (rg[0] - src);
            System.arraycopy(data, (int) src, out, dst, len);
            dst += len;
            src = rg[1];
        }
        System.arraycopy(data, (int) src, out, dst, (int) (data.length - src));
        // e_shoff baru (offset 0x28 — 0x20 adalah e_phoff, jangan tertukar).
        putLong(out, 0x28, newShoff);
        // Section header baru di newShoff.
        ByteBuffer bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN);
        for (Section s : sections) {
            long base = newShoff + (long) s.index * h.shentsize;
            if (remove.contains(s.index)) {
                for (int i = 0; i < 64; i++) out[(int) base + i] = 0;
            } else {
                long newOff = s.offset;
                if (s.type != SHT_NOBITS && s.size > 0 && s.offset > 0) {
                    newOff = shiftOffset(s.offset, ranges);
                }
                bb.putLong((int) base + 24, newOff);
            }
        }
        return out;
    }

    private static long shiftOffset(long off, List<long[]> ranges) {
        long shift = 0;
        for (long[] rg : ranges) {
            if (rg[1] <= off) shift += rg[1] - rg[0];
            else break;
        }
        return off - shift;
    }

    private static void putLong(byte[] out, int pos, long v) {
        for (int i = 0; i < 8; i++) {
            out[pos + i] = (byte) ((v >> (i * 8)) & 0xFF);
        }
    }
}
