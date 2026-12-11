package com.moddingtools.patcher;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser ELF64 minimal (header + program headers).
 * Dipakai untuk: cek ARM64, dan konversi RVA -> file offset di libil2cpp.so.
 *
 * Rumus (hanya segmen PT_LOAD): bila p_vaddr <= rva < p_vaddr + p_memsz,
 * fileOffset = rva - p_vaddr + p_offset.
 */
public final class ElfParser {

    public static final int PT_LOAD = 1;
    public static final int EM_AARCH64 = 183;

    public static class Segment {
        public int type;
        public int flags;
        public long offset;
        public long vaddr;
        public long filesz;
        public long memsz;
    }

    public static class ElfInfo {
        public boolean is64Bit;
        public boolean isLittleEndian;
        public int machine;
        public List<Segment> loadSegments = new ArrayList<Segment>();
        public long fileSize;
    }

    public static ElfInfo parse(byte[] data) throws IOException {
        if (data == null || data.length < 64) throw new IOException("File terlalu kecil untuk ELF");
        if (data[0] != 0x7F || data[1] != 'E' || data[2] != 'L' || data[3] != 'F')
            throw new IOException("Bukan file ELF (magic salah)");
        ElfInfo info = new ElfInfo();
        info.is64Bit = (data[4] == 2);
        info.isLittleEndian = (data[5] == 1);
        info.fileSize = data.length;
        if (!info.is64Bit) throw new IOException("Hanya ELF64 yang didukung (libil2cpp arm64-v8a)");
        if (!info.isLittleEndian) throw new IOException("Hanya ELF little-endian yang didukung");
        ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        info.machine = bb.getShort(18) & 0xFFFF;
        long phoff = bb.getLong(32);
        int phentsize = bb.getShort(54) & 0xFFFF;
        int phnum = bb.getShort(56) & 0xFFFF;
        if (phoff <= 0 || phnum <= 0 || phnum > 512) throw new IOException("Program header ELF tidak valid");
        if (phentsize < 56) throw new IOException("Ukuran program header ELF tidak dikenal: " + phentsize);
        for (int i = 0; i < phnum; i++) {
            long base = phoff + (long) i * phentsize;
            if (base + 56 > data.length) break;
            Segment s = new Segment();
            s.type = bb.getInt((int) base);
            s.flags = bb.getInt((int) base + 4);
            s.offset = bb.getLong((int) base + 8);
            s.vaddr = bb.getLong((int) base + 16);
            s.filesz = bb.getLong((int) base + 32);
            s.memsz = bb.getLong((int) base + 40);
            if (s.type == PT_LOAD) info.loadSegments.add(s);
        }
        if (info.loadSegments.isEmpty()) throw new IOException("Tidak ada segmen PT_LOAD di ELF");
        return info;
    }

    public static ElfInfo parse(File f) throws IOException {
        return parse(ZipUtil.readFile(f));
    }

    /** Konversi RVA (alamat virtual saat runtime) -> offset file. -1 bila tidak ketemu. */
    public static long rvaToFileOffset(ElfInfo info, long rva) {
        for (Segment s : info.loadSegments) {
            if (rva >= s.vaddr && rva < s.vaddr + s.memsz) {
                long off = rva - s.vaddr + s.offset;
                if (off >= 0 && off < info.fileSize) return off;
                return -1;
            }
        }
        return -1;
    }

    /** Cek apakah RVA berada di segmen executable (R-X). Berguna untuk validasi offset method. */
    public static boolean isInExecutableSegment(ElfInfo info, long rva) {
        for (Segment s : info.loadSegments) {
            if (rva >= s.vaddr && rva < s.vaddr + s.memsz) {
                return (s.flags & 1) != 0; // PF_X
            }
        }
        return false;
    }
}
