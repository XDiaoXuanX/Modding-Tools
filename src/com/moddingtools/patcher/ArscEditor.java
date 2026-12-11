package com.moddingtools.patcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Editor resources.arsc murni Java, tanpa dependensi Android —
 * dipakai Tool Lain v4.12 (Refactor nama resource yang dikaburkan +
 * Klon APK).
 *
 * Yang ditangani:
 *  - rename nama package di header chunk package (field UTF-16
 *    128 karakter, diganti di tempat — ukuran file tidak berubah);
 *  - rename nama resource di "key string pool" tiap package
 *    (pool kedua dalam chunk package): nama yang terlihat hasil
 *    obfuscation (1-2 karakter huruf kecil/angka/underscore)
 *    diganti jadi "res_&lt;index&gt;" yang unik dan stabil.
 *    ID resource TIDAK berubah (ID memakai INDEX string, bukan
 *    isinya), jadi tidak ada referensi lain yang perlu diperbaiki.
 *    Pool di-rebuild (offset dihitung ulang, ukuran chunk + ukuran
 *    package + ukuran file diperbarui).
 *
 * Batasan jujur: nama yang di-rename hanyalah nama — "res_12"
 * bukan nama asli yang bermakna (nama asli hilang saat obfuscation
 * dan tidak bisa dikembalikan). String pool dengan style
 * (styleCount != 0) DITOLAK dengan jelas daripada dirusak.
 */
public final class ArscEditor {

    private ArscEditor() {}

    /** Hasil rename package. */
    public static class PackageRenameResult {
        public byte[] arsc;
        public int renamed;
    }

    /** Hasil refactor nama resource. */
    public static class RenameResult {
        public byte[] arsc;
        public int renamed;
        public List<String> mapping = new ArrayList<String>();
    }

    /** Nama package di semua chunk package resources.arsc. */
    public static List<String> listPackageNames(byte[] arsc) throws IOException {
        requireArsc(arsc);
        List<String> out = new ArrayList<String>();
        for (int pkgPos : packagePositions(arsc)) {
            out.add(readPackageName(arsc, pkgPos));
        }
        return out;
    }

    /**
     * Ganti nama package (header chunk package) dari oldPkg ke newPkg
     * di semua package yang namanya cocok. Ukuran file tidak berubah
     * (field 128 karakter UTF-16, diisi nol bila nama lebih pendek).
     */
    public static PackageRenameResult renamePackageName(byte[] arsc, String oldPkg,
            String newPkg) throws IOException {
        requireArsc(arsc);
        if (newPkg == null || newPkg.length() == 0 || newPkg.length() > 128) {
            throw new IOException("Nama package baru tidak valid (1-128 karakter): " + newPkg);
        }
        byte[] out = arsc.clone();
        int renamed = 0;
        for (int pkgPos : packagePositions(out)) {
            String cur = readPackageName(out, pkgPos);
            if (oldPkg != null && !oldPkg.equals(cur)) continue;
            writePackageName(out, pkgPos, newPkg);
            renamed++;
        }
        PackageRenameResult r = new PackageRenameResult();
        r.arsc = out;
        r.renamed = renamed;
        return r;
    }

    /**
     * Rename semua nama resource yang terlihat hasil obfuscation di
     * key string pool tiap package: nama 1-2 karakter [a-z0-9_]
     * menjadi "res_&lt;index&gt;".
     */
    public static RenameResult renameObfuscatedKeys(byte[] arsc) throws IOException {
        requireArsc(arsc);
        byte[] work = arsc.clone();
        RenameResult result = new RenameResult();
        // Proses package dari BELAKANG ke depan — ukuran package yang
        // sudah diedit tidak menggeser posisi package sebelumnya.
        List<Integer> pkgs = packagePositions(work);
        for (int i = pkgs.size() - 1; i >= 0; i--) {
            int pkgPos = pkgs.get(i);
            int pkgSize = getInt(work, pkgPos + 4);
            int pkgHeaderSize = getShort(work, pkgPos + 2);
            if (pkgHeaderSize < 8) pkgHeaderSize = 288;
            // Cari string pool di dalam package: pool pertama = type,
            // pool kedua = key (nama resource).
            List<Integer> pools = new ArrayList<Integer>();
            int p = pkgPos + pkgHeaderSize;
            int pkgEnd = pkgPos + pkgSize;
            while (p + 8 <= pkgEnd) {
                int type = getShort(work, p);
                int size = getInt(work, p + 4);
                if (size < 8 || p + size > pkgEnd) break;
                if (type == 0x0001) pools.add(p);
                p += size;
            }
            if (pools.size() < 2) continue; // tidak ada key pool
            int keyPos = pools.get(1);
            int keySize = getInt(work, keyPos + 4);
            Pool pool = parsePool(work, keyPos, keySize);
            List<String> renamed = new ArrayList<String>(pool.strings);
            boolean changed = false;
            for (int j = 0; j < renamed.size(); j++) {
                String s = renamed.get(j);
                if (isObfuscated(s)) {
                    String n = "res_" + j;
                    result.mapping.add(s + " -> " + n);
                    renamed.set(j, n);
                    changed = true;
                    result.renamed++;
                }
            }
            if (!changed) continue;
            byte[] newChunk = buildPoolChunk(renamed, pool.utf8);
            int delta = newChunk.length - keySize;
            byte[] out = new byte[work.length + delta];
            System.arraycopy(work, 0, out, 0, keyPos);
            System.arraycopy(newChunk, 0, out, keyPos, newChunk.length);
            System.arraycopy(work, keyPos + keySize, out, keyPos + newChunk.length,
                    work.length - (keyPos + keySize));
            putInt(out, pkgPos + 4, pkgSize + delta); // ukuran chunk package
            putInt(out, 4, out.length); // ukuran file
            work = out;
        }
        result.arsc = work;
        return result;
    }

    // ---- v4.15 Editor APK: daftar entri + edit nilai ----

    /** Satu entri resource (tipe/nama/nilai) untuk editor ARSC. */
    public static class EntryInfo {
        public int pkgIndex;
        public int typeOrdinal; // urutan chunk type dalam package
        public int typeId;
        public String typeName = "";
        public int entryIndex;
        public String keyName = "";
        public int dataType;
        public int data;
        public String value = "";
        public boolean complex; // bag/map (style dll.) — tidak diedit
        public boolean editable;
    }

    /** Semua entri resource semua package, urutan dokumen. */
    public static List<EntryInfo> listEntries(byte[] arsc) throws IOException {
        requireArsc(arsc);
        List<String> global = globalPoolStrings(arsc);
        List<EntryInfo> out = new ArrayList<EntryInfo>();
        List<Integer> pkgs = packagePositions(arsc);
        for (int pi = 0; pi < pkgs.size(); pi++) {
            int pkgPos = pkgs.get(pi);
            List<String> typeNames = new ArrayList<String>();
            List<String> keyNames = new ArrayList<String>();
            List<int[]> typeChunks = typeChunks(arsc, pkgPos, typeNames, keyNames);
            for (int ti = 0; ti < typeChunks.size(); ti++) {
                int pos = typeChunks.get(ti)[0];
                int typeId = arsc[pos + 8] & 0xFF;
                String typeName = (typeId >= 1 && typeId <= typeNames.size())
                        ? typeNames.get(typeId - 1) : ("type" + typeId);
                for (int[] loc : entryLocations(arsc, pos)) {
                    int entryIndex = loc[0];
                    int ePos = loc[1];
                    EntryInfo e = new EntryInfo();
                    e.pkgIndex = pi;
                    e.typeOrdinal = ti;
                    e.typeId = typeId;
                    e.typeName = typeName;
                    e.entryIndex = entryIndex;
                    int keyIdx = getInt(arsc, ePos + 4);
                    e.keyName = (keyIdx >= 0 && keyIdx < keyNames.size())
                            ? keyNames.get(keyIdx) : ("#" + keyIdx);
                    int flags = getShort(arsc, ePos + 2);
                    e.complex = (flags & 0x0001) != 0;
                    if (!e.complex && ePos + 16 <= arsc.length) {
                        e.dataType = arsc[ePos + 8 + 3] & 0xFF;
                        e.data = getInt(arsc, ePos + 12);
                        e.value = formatValue(global, e.dataType, e.data);
                        e.editable = isEditableType(e.dataType);
                    } else {
                        e.dataType = -1;
                        e.value = "(complex)";
                        e.editable = false;
                    }
                    out.add(e);
                }
            }
        }
        return out;
    }

    /**
     * Edit nilai satu entri (koordinat dari listEntries). Tipe nilai
     * dipertahankan. Nilai string: string baru DITAMBAHKAN ke global
     * string pool dan entri diarahkan ke sana — entri lain yang memakai
     * string lama tidak ikut berubah. Entri complex ditolak jelas.
     */
    public static byte[] setEntryValue(byte[] arsc, int pkgIndex,
            int typeOrdinal, int entryIndex, String newValue) throws IOException {
        requireArsc(arsc);
        if (newValue == null) throw new IOException("Nilai resource baru kosong");
        byte[] work = arsc.clone();
        int ePos = locateEntry(work, pkgIndex, typeOrdinal, entryIndex);
        if (ePos < 0) {
            throw new IOException("Entri resource tidak ditemukan (package "
                    + pkgIndex + ", type " + typeOrdinal + ", entri " + entryIndex + ")");
        }
        int flags = getShort(work, ePos + 2);
        if ((flags & 0x0001) != 0) {
            throw new IOException("Entri complex (bag/map) tidak bisa diedit editor ini");
        }
        int dataType = work[ePos + 8 + 3] & 0xFF;
        if (!isEditableType(dataType)) {
            throw new IOException("Tipe nilai resource 0x"
                    + Integer.toHexString(dataType) + " tidak bisa diedit editor ini");
        }
        if (dataType == 0x03) { // TYPE_STRING
            List<String> global = globalPoolStrings(work);
            int idx = global.indexOf(newValue);
            if (idx < 0) {
                work = appendGlobalString(work, newValue);
                idx = global.size();
                ePos = locateEntry(work, pkgIndex, typeOrdinal, entryIndex);
                if (ePos < 0) throw new IOException("Entri hilang setelah rebuild pool");
            }
            putInt(work, ePos + 12, idx);
            return work;
        }
        int data = parseValue(dataType, newValue.trim());
        putInt(work, ePos + 12, data);
        return work;
    }

    private static boolean isEditableType(int dataType) {
        return dataType == 0x03 || dataType == 0x12 || dataType == 0x10
                || dataType == 0x11 || dataType == 0x04 || dataType == 0x01
                || dataType == 0x02 || dataType == 0x05 || dataType == 0x06
                || (dataType >= 0x1c && dataType <= 0x1f);
    }

    private static String formatValue(List<String> global, int dataType, int data) {
        switch (dataType) {
            case 0x03:
                return (data >= 0 && data < global.size()) ? global.get(data) : ("#" + data);
            case 0x10: return Integer.toString(data);
            case 0x11: return "0x" + Integer.toHexString(data);
            case 0x12: return data != 0 ? "true" : "false";
            case 0x04: return Float.toString(Float.intBitsToFloat(data));
            case 0x01: return "@0x" + Integer.toHexString(data);
            case 0x02: return "?0x" + Integer.toHexString(data);
            case 0x1c: case 0x1d: case 0x1e: case 0x1f:
                return String.format("#%08X", data);
            case 0x00: return "";
            default: return "0x" + Integer.toHexString(data);
        }
    }

    private static int parseValue(int dataType, String v) throws IOException {
        try {
            switch (dataType) {
                case 0x12:
                    if ("true".equalsIgnoreCase(v) || "1".equals(v)) return -1;
                    if ("false".equalsIgnoreCase(v) || "0".equals(v)) return 0;
                    throw new IOException("Nilai boolean harus true/false: " + v);
                case 0x10: case 0x05: case 0x06:
                    return Integer.parseInt(v);
                case 0x11: case 0x01: case 0x02: {
                    String h = v;
                    if (h.startsWith("@") || h.startsWith("?")) h = h.substring(1);
                    if (h.startsWith("0x") || h.startsWith("0X")) h = h.substring(2);
                    return (int) Long.parseLong(h, 16);
                }
                case 0x04:
                    return Float.floatToIntBits(Float.parseFloat(v));
                case 0x1c: case 0x1d: case 0x1e: case 0x1f: {
                    String h = v.startsWith("#") ? v.substring(1) : v;
                    if (h.length() == 6) h = "FF" + h;
                    if (h.length() != 8) {
                        throw new IOException("Warna harus #RRGGBB atau #AARRGGBB: " + v);
                    }
                    return (int) Long.parseLong(h, 16);
                }
                default:
                    throw new IOException("Tipe nilai 0x"
                            + Integer.toHexString(dataType) + " tidak bisa diedit");
            }
        } catch (NumberFormatException e) {
            throw new IOException("Nilai tidak valid untuk tipe 0x"
                    + Integer.toHexString(dataType) + ": " + v);
        }
    }

    /** String global pool (pool pertama file), kosong bila tidak ada. */
    private static List<String> globalPoolStrings(byte[] arsc) throws IOException {
        int headerSize = getShort(arsc, 2);
        if (headerSize < 12) headerSize = 12;
        if (headerSize + 8 > arsc.length || getShort(arsc, headerSize) != 0x0001) {
            return new ArrayList<String>();
        }
        int size = getInt(arsc, headerSize + 4);
        return parsePool(arsc, headerSize, size).strings;
    }

    /** Tambah satu string ke global pool (chunk di-rebuild + displice). */
    private static byte[] appendGlobalString(byte[] arsc, String value)
            throws IOException {
        int headerSize = getShort(arsc, 2);
        if (headerSize < 12) headerSize = 12;
        if (headerSize + 8 > arsc.length || getShort(arsc, headerSize) != 0x0001) {
            throw new IOException("resources.arsc tidak punya global string pool");
        }
        int size = getInt(arsc, headerSize + 4);
        Pool pool = parsePool(arsc, headerSize, size);
        List<String> strings = new ArrayList<String>(pool.strings);
        strings.add(value);
        byte[] newChunk = buildPoolChunk(strings, pool.utf8);
        byte[] out = new byte[arsc.length - size + newChunk.length];
        System.arraycopy(arsc, 0, out, 0, headerSize);
        System.arraycopy(newChunk, 0, out, headerSize, newChunk.length);
        System.arraycopy(arsc, headerSize + size, out,
                headerSize + newChunk.length, arsc.length - (headerSize + size));
        putInt(out, 4, out.length);
        return out;
    }

    /**
     * Chunk type (0x0201) dalam satu package + isi type/key pool-nya.
     * Mengembalikan daftar {posisiChunk} urutan dokumen.
     */
    private static List<int[]> typeChunks(byte[] data, int pkgPos,
            List<String> typeNames, List<String> keyNames) throws IOException {
        List<int[]> out = new ArrayList<int[]>();
        int pkgSize = getInt(data, pkgPos + 4);
        int pkgHeaderSize = getShort(data, pkgPos + 2);
        if (pkgHeaderSize < 8) pkgHeaderSize = 288;
        int p = pkgPos + pkgHeaderSize;
        int pkgEnd = Math.min(data.length, pkgPos + pkgSize);
        int poolSeen = 0;
        while (p + 8 <= pkgEnd) {
            int type = getShort(data, p);
            int size = getInt(data, p + 4);
            if (size < 8 || p + size > pkgEnd) break;
            if (type == 0x0001) {
                Pool pool = parsePool(data, p, size);
                if (poolSeen == 0) typeNames.addAll(pool.strings);
                else if (poolSeen == 1) keyNames.addAll(pool.strings);
                poolSeen++;
            } else if (type == 0x0201) {
                out.add(new int[]{p});
            }
            p += size;
        }
        return out;
    }

    /**
     * Lokasi entri dalam satu chunk type: daftar {entryIndex, posisi}.
     * Menangani offset biasa (uint32), FLAG_SPARSE (0x01: pasangan
     * idx+offset/4 uint16) dan FLAG_OFFSET16 (0x02: offset uint16/4).
     */
    private static List<int[]> entryLocations(byte[] data, int chunkPos)
            throws IOException {
        List<int[]> out = new ArrayList<int[]>();
        int headerSize = getShort(data, chunkPos + 2);
        int chunkSize = getInt(data, chunkPos + 4);
        int typeFlags = data[chunkPos + 9] & 0xFF;
        int entryCount = getInt(data, chunkPos + 12);
        int entriesStart = getInt(data, chunkPos + 16);
        if (headerSize < 20 || entriesStart < headerSize
                || chunkPos + entriesStart > data.length) {
            return out;
        }
        int offsetsBase = chunkPos + headerSize;
        int chunkEnd = Math.min(data.length, chunkPos + chunkSize);
        if ((typeFlags & 0x01) != 0) { // FLAG_SPARSE
            for (int i = 0; i < entryCount; i++) {
                int o = offsetsBase + i * 4;
                if (o + 4 > chunkEnd) break;
                int idx = getShort(data, o);
                int off = getShort(data, o + 2) * 4;
                int ePos = chunkPos + entriesStart + off;
                if (ePos + 8 <= chunkEnd) out.add(new int[]{idx, ePos});
            }
        } else if ((typeFlags & 0x02) != 0) { // FLAG_OFFSET16
            for (int i = 0; i < entryCount; i++) {
                int o = offsetsBase + i * 2;
                if (o + 2 > chunkEnd) break;
                int off = getShort(data, o);
                if (off == 0xFFFF) continue;
                int ePos = chunkPos + entriesStart + off * 4;
                if (ePos + 8 <= chunkEnd) out.add(new int[]{i, ePos});
            }
        } else {
            for (int i = 0; i < entryCount; i++) {
                int o = offsetsBase + i * 4;
                if (o + 4 > chunkEnd) break;
                int off = getInt(data, o);
                if (off == -1) continue;
                int ePos = chunkPos + entriesStart + off;
                if (ePos + 8 <= chunkEnd) out.add(new int[]{i, ePos});
            }
        }
        return out;
    }

    /** Posisi entri dari koordinat listEntries, atau -1. */
    private static int locateEntry(byte[] data, int pkgIndex,
            int typeOrdinal, int entryIndex) throws IOException {
        List<Integer> pkgs = packagePositions(data);
        if (pkgIndex < 0 || pkgIndex >= pkgs.size()) return -1;
        List<String> tn = new ArrayList<String>();
        List<String> kn = new ArrayList<String>();
        List<int[]> chunks = typeChunks(data, pkgs.get(pkgIndex), tn, kn);
        if (typeOrdinal < 0 || typeOrdinal >= chunks.size()) return -1;
        for (int[] loc : entryLocations(data, chunks.get(typeOrdinal)[0])) {
            if (loc[0] == entryIndex) return loc[1];
        }
        return -1;
    }

    /** True bila nama terlihat hasil obfuscation (1-2 karakter pendek). */
    public static boolean isObfuscated(String name) {
        if (name == null) return false;
        int n = name.length();
        if (n < 1 || n > 2) return false;
        for (int i = 0; i < n; i++) {
            char c = name.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_';
            if (!ok) return false;
        }
        return true;
    }

    // ---- parsing ----

    private static void requireArsc(byte[] arsc) throws IOException {
        if (arsc == null || arsc.length < 12) {
            throw new IOException("resources.arsc terlalu kecil");
        }
        if (getShort(arsc, 0) != 0x0002) {
            throw new IOException("Bukan resources.arsc (type 0x"
                    + Integer.toHexString(getShort(arsc, 0)) + ", diharapkan 0x2)");
        }
    }

    /** Posisi semua chunk package (type 0x0200) di level atas file. */
    private static List<Integer> packagePositions(byte[] data) throws IOException {
        List<Integer> out = new ArrayList<Integer>();
        int headerSize = getShort(data, 2);
        if (headerSize < 12) headerSize = 12;
        int p = headerSize;
        while (p + 8 <= data.length) {
            int type = getShort(data, p);
            int size = getInt(data, p + 4);
            if (size < 8 || p + size > data.length) break;
            if (type == 0x0200) out.add(p);
            p += size;
        }
        return out;
    }

    /** Nama package dari header chunk package (UTF-16LE 128 karakter). */
    private static String readPackageName(byte[] data, int pkgPos) throws IOException {
        int nameOff = pkgPos + 12;
        if (nameOff + 256 > data.length) {
            throw new IOException("resources.arsc: header package terpotong");
        }
        String s = new String(data, nameOff, 256, StandardCharsets.UTF_16LE);
        int nul = s.indexOf('\0');
        if (nul >= 0) s = s.substring(0, nul);
        return s;
    }

    private static void writePackageName(byte[] data, int pkgPos, String name)
            throws IOException {
        byte[] bytes = name.getBytes(StandardCharsets.UTF_16LE);
        if (bytes.length > 256) {
            throw new IOException("Nama package terlalu panjang untuk header ARSC");
        }
        int nameOff = pkgPos + 12;
        for (int i = 0; i < 256; i++) data[nameOff + i] = 0;
        System.arraycopy(bytes, 0, data, nameOff, bytes.length);
    }

    // ---- string pool (format sama seperti AXML) ----

    private static class Pool {
        List<String> strings = new ArrayList<String>();
        boolean utf8;
    }

    private static Pool parsePool(byte[] data, int pos, int chunkSize) throws IOException {
        if (chunkSize < 28 || pos + chunkSize > data.length) {
            throw new IOException("resources.arsc: string pool terpotong");
        }
        int stringCount = getInt(data, pos + 8);
        int styleCount = getInt(data, pos + 12);
        if (styleCount != 0) {
            throw new IOException("resources.arsc: string pool punya style ("
                    + styleCount + ") — tidak didukung editor ini");
        }
        int flags = getInt(data, pos + 16);
        int stringsStart = getInt(data, pos + 20);
        Pool pool = new Pool();
        pool.utf8 = (flags & 0x100) != 0;
        int offsetsBase = pos + 28;
        int dataBase = pos + stringsStart;
        for (int i = 0; i < stringCount; i++) {
            int off = getInt(data, offsetsBase + i * 4);
            pool.strings.add(readPoolString(data, dataBase + off, pool.utf8));
        }
        return pool;
    }

    /** Bangun chunk string pool baru dari daftar string (encoding sama). */
    private static byte[] buildPoolChunk(List<String> strings, boolean utf8)
            throws IOException {
        List<byte[]> encoded = new ArrayList<byte[]>(strings.size());
        int dataLen = 0;
        for (int i = 0; i < strings.size(); i++) {
            byte[] e = encodePoolString(strings.get(i), utf8);
            encoded.add(e);
            dataLen += e.length;
        }
        int newStringsStart = 28 + 4 * strings.size();
        int newChunkSize = newStringsStart + dataLen;
        int pad = (4 - (newChunkSize & 3)) & 3;
        newChunkSize += pad;
        byte[] out = new byte[newChunkSize];
        putShort(out, 0, 0x0001);
        putShort(out, 2, 28);
        putInt(out, 4, newChunkSize);
        putInt(out, 8, strings.size());
        putInt(out, 12, 0); // styleCount
        putInt(out, 16, utf8 ? 0x100 : 0x000); // flags
        putInt(out, 20, newStringsStart);
        putInt(out, 24, 0); // stylesStart
        int off = 0;
        for (int i = 0; i < strings.size(); i++) {
            putInt(out, 28 + i * 4, off);
            off += encoded.get(i).length;
        }
        int dp = newStringsStart;
        for (int i = 0; i < strings.size(); i++) {
            System.arraycopy(encoded.get(i), 0, out, dp, encoded.get(i).length);
            dp += encoded.get(i).length;
        }
        return out;
    }

    private static String readPoolString(byte[] data, int off, boolean utf8)
            throws IOException {
        if (off < 0 || off + 2 > data.length) {
            throw new IOException("Offset string ARSC di luar file: " + off);
        }
        if (utf8) {
            int[] l1 = readMutf8Length(data, off);
            int p = off + l1[1];
            int[] l2 = readMutf8Length(data, p);
            p += l2[1];
            int len = l2[0];
            if (p + len > data.length) throw new IOException("String UTF-8 ARSC terpotong");
            return new String(data, p, len, StandardCharsets.UTF_8);
        } else {
            int p = off;
            int len = (data[p] & 0xFF) | ((data[p + 1] & 0xFF) << 8);
            p += 2;
            if ((len & 0x8000) != 0) {
                if (p + 2 > data.length) throw new IOException("String UTF-16 ARSC terpotong");
                int lo = (data[p] & 0xFF) | ((data[p + 1] & 0xFF) << 8);
                len = ((len & 0x7FFF) << 16) | lo;
                p += 2;
            }
            if (p + len * 2 > data.length) throw new IOException("String UTF-16 ARSC terpotong");
            return new String(data, p, len * 2, StandardCharsets.UTF_16LE);
        }
    }

    private static int[] readMutf8Length(byte[] d, int p) throws IOException {
        if (p >= d.length) throw new IOException("String ARSC terpotong");
        int b0 = d[p] & 0xFF;
        if ((b0 & 0x80) == 0) return new int[]{b0, 1};
        if (p + 1 >= d.length) throw new IOException("String ARSC terpotong");
        return new int[]{((b0 & 0x7F) << 8) | (d[p + 1] & 0xFF), 2};
    }

    private static byte[] encodePoolString(String s, boolean utf8) throws IOException {
        if (utf8) {
            byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
            int utf16Len = s.length();
            if (utf16Len > 0x7FFF || bytes.length > 0x7FFF) {
                throw new IOException("String terlalu panjang untuk pool ARSC: " + s);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            writeMutf8Length(out, utf16Len);
            writeMutf8Length(out, bytes.length);
            out.write(bytes);
            out.write(0);
            return out.toByteArray();
        } else {
            byte[] bytes = s.getBytes(StandardCharsets.UTF_16LE);
            int utf16Len = s.length();
            if (utf16Len > 0x7FFF) {
                throw new IOException("String terlalu panjang untuk pool ARSC: " + s);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(utf16Len & 0xFF);
            out.write((utf16Len >> 8) & 0xFF);
            out.write(bytes);
            out.write(0);
            out.write(0);
            return out.toByteArray();
        }
    }

    private static void writeMutf8Length(ByteArrayOutputStream out, int len) {
        if (len < 0x80) {
            out.write(len);
        } else {
            out.write(0x80 | ((len >> 8) & 0x7F));
            out.write(len & 0xFF);
        }
    }

    // ---- akses little-endian ----

    private static int getShort(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8);
    }

    private static int getInt(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8)
                | ((d[p + 2] & 0xFF) << 16) | ((d[p + 3] & 0xFF) << 24);
    }

    private static void putShort(byte[] d, int p, int v) {
        d[p] = (byte) (v & 0xFF);
        d[p + 1] = (byte) ((v >> 8) & 0xFF);
    }

    private static void putInt(byte[] d, int p, int v) {
        d[p] = (byte) (v & 0xFF);
        d[p + 1] = (byte) ((v >> 8) & 0xFF);
        d[p + 2] = (byte) ((v >> 16) & 0xFF);
        d[p + 3] = (byte) ((v >> 24) & 0xFF);
    }
}
