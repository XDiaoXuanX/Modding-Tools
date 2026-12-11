package com.moddingtools.patcher;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser DEX lengkap (v2.2 bagian 1 — diadaptasi dari SO Extractor
 * DexInfo.java, package diubah ke com.moddingtools.patcher): header +
 * semua tabel id (string/type/proto/field/method/class_def) +
 * class_data (field &amp; method tiap class, beserta code item) +
 * map_list. Java murni, tanpa dependensi Android — bisa diuji host.
 * Hanya MEMBACA — tidak pernah mengubah byte .dex.
 *
 * Dipakai layar "Dex Patches": export .dex ke ZIP (file .dex utuh +
 * tabel .bin + class .txt + strings berindeks) dan validasi .dex
 * sebelum rebuild. Smali (dex -> smali lengkap + rakit balik)
 * adalah BAGIAN 2 — di bagian 1 ini .txt hanya INFO, mengeditnya
 * TIDAK mengubah .dex; rebuild memakai file .dex UTUH dari ZIP.
 */
public final class DexInfo {

    public static class Table {
        public String name;      // string_ids, type_ids, proto_ids, field_ids, method_ids, class_defs, map_list, header
        public long offset;
        public long byteSize;
        public long count;
        public int itemSize;
        @Override public String toString() {
            return name + " off=0x" + Long.toHexString(offset) + " size=" + byteSize + " count=" + count;
        }
    }

    public static class Proto {
        public String shorty = "";
        public String returnType = "";
        public List<String> params = new ArrayList<String>();
        public String signature() {
            StringBuilder sb = new StringBuilder();
            sb.append(returnType).append(" (");
            for (int i = 0; i < params.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(params.get(i));
            }
            sb.append(")");
            return sb.toString();
        }
    }

    public static class DexField {
        public String name = "";
        public String type = "";
        public String className = "";
        public int accessFlags;
    }

    public static class DexMethod {
        public String name = "";
        public String className = "";
        public String proto = "";
        public int accessFlags;
        public long codeOff;
        public int registersSize;
        public int insSize;
        public int outsSize;
        public int triesSize;
        public int insnsSize;
        /** Panjang byte code item yang ditulis ke .code.bin (header 16 + insns + try_items, tanpa catch handlers). */
        public long codeByteSize;
        // Dipakai hanya selama parseClassData: posisi & indeks berikutnya.
        public int _nextMethodIdx;
        public int _nextPos;
    }

    public static class ClassDef {
        public String className = "";
        public String superclassName = "";
        public List<String> interfaces = new ArrayList<String>();
        public String sourceFile = "";
        public int accessFlags;
        public List<DexField> fields = new ArrayList<DexField>();
        public List<DexMethod> directMethods = new ArrayList<DexMethod>();
        public List<DexMethod> virtualMethods = new ArrayList<DexMethod>();
        public List<DexMethod> allMethods() {
            List<DexMethod> out = new ArrayList<DexMethod>();
            out.addAll(directMethods);
            out.addAll(virtualMethods);
            return out;
        }
    }

    public String version = "";      // mis. "035"
    public long checksum;            // adler32 header (offset 8)
    public byte[] signature = new byte[20]; // SHA-1 (offset 12)
    public long fileSize;
    public long headerSize;
    public long endianTag;
    public long stringIdsSize;
    public long typeIdsSize;
    public long protoIdsSize;
    public long fieldIdsSize;
    public long methodIdsSize;
    public long classDefsSize;
    public long stringIdsOff;
    public long typeIdsOff;
    public long protoIdsOff;
    public long fieldIdsOff;
    public long methodIdsOff;
    public long classDefsOff;
    public long mapListOff;
    public long dataOff;
    public long dataSize;
    public List<String> strings = new ArrayList<String>();
    public List<String> typeDescriptors = new ArrayList<String>();
    public List<Proto> protos = new ArrayList<Proto>();
    public List<DexField> fields = new ArrayList<DexField>();
    public List<DexMethod> methods = new ArrayList<DexMethod>();
    public List<ClassDef> classDefs = new ArrayList<ClassDef>();
    public List<String> classNames = new ArrayList<String>();
    public boolean classListTruncated;

    private DexInfo() {}

    /** True bila 8 byte pertama = "dex\n" + 3 digit versi + 0. Tidak melempar. */
    public static boolean isDex(byte[] data) {
        if (data == null || data.length < 8) return false;
        if (data[0] != 'd' || data[1] != 'e' || data[2] != 'x' || data[3] != '\n') return false;
        if (data[7] != 0) return false;
        for (int i = 4; i < 7; i++) {
            if (data[i] < '0' || data[i] > '9') return false;
        }
        return true;
    }

    public static boolean isDex(File f) throws IOException {
        return isDex(ZipUtil.readFile(f));
    }

    /** Validasi magic DEX — melempar IOException dengan pesan jelas bila bukan DEX. */
    public static void requireDex(byte[] data, String displayName) throws IOException {
        if (data == null || data.length < 8)
            throw new IOException("File bukan DEX: " + displayName
                    + " (terlalu kecil, " + (data == null ? 0 : data.length) + " byte)");
        if (!isDex(data))
            throw new IOException("File bukan DEX: " + displayName
                    + " — 8 byte pertama bukan \"dex\\n\" + 3 digit versi + 0. "
                    + "Hanya file .dex (Dalvik Executable) yang bisa dipakai untuk rebuild mode .dex.");
    }

    private static int u32(ByteBuffer bb, int off) {
        return bb.getInt(off);
    }

    /** Decode unsigned LEB128 pada offset; kembalikan {nilai, panjang byte}. */
    private static long[] readUleb128(byte[] data, int off) throws IOException {
        long result = 0;
        int shift = 0;
        int i = off;
        while (true) {
            if (i >= data.length) throw new IOException("ULEB128 melewati akhir data");
            int b = data[i++] & 0xFF;
            result |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) break;
            shift += 7;
            if (shift > 63) throw new IOException("ULEB128 terlalu panjang");
        }
        return new long[]{result, i - off};
    }

    /** Baca satu string DEX (string_data_item) pada offset absolut. */
    private static String readDexString(byte[] data, int off) throws IOException {
        long[] len = readUleb128(data, off);
        int strOff = (int) (off + len[1]);
        int end = strOff;
        while (end < data.length && data[end] != 0) end++;
        byte[] raw = new byte[end - strOff];
        System.arraycopy(data, strOff, raw, 0, raw.length);
        try {
            return new String(raw, "UTF-8");
        } catch (Exception e) {
            return new String(raw);
        }
    }

    private static String strAt(List<String> list, int idx) {
        if (idx < 0 || idx >= list.size()) return "?";
        return list.get(idx);
    }

    private static String typeAt(List<String> types, int idx) {
        return strAt(types, idx);
    }

    /** Daftar tabel id + header + map_list, dengan offset &amp; ukuran byte tiap tabel. */
    public List<Table> tables() {
        List<Table> out = new ArrayList<Table>();
        Table h = new Table(); h.name = "header"; h.offset = 0; h.byteSize = 112; h.count = 1; h.itemSize = 112;
        out.add(h);
        addTable(out, "string_ids", stringIdsOff, stringIdsSize, 4);
        addTable(out, "type_ids", typeIdsOff, typeIdsSize, 4);
        addTable(out, "proto_ids", protoIdsOff, protoIdsSize, 12);
        addTable(out, "field_ids", fieldIdsOff, fieldIdsSize, 8);
        addTable(out, "method_ids", methodIdsOff, methodIdsSize, 8);
        addTable(out, "class_defs", classDefsOff, classDefsSize, 32);
        if (mapListOff > 0) {
            Table m = new Table(); m.name = "map_list"; m.offset = mapListOff; m.count = -1; m.itemSize = 12;
            m.byteSize = -1; // ukuran dihitung dari isi map_list saat export (4 + count*12)
            out.add(m);
        }
        return out;
    }

    private static void addTable(List<Table> out, String name, long off, long count, int itemSize) {
        if (off <= 0 || count <= 0) return;
        Table t = new Table();
        t.name = name; t.offset = off; t.count = count; t.itemSize = itemSize;
        t.byteSize = count * itemSize;
        out.add(t);
    }

    /** Nama class disanitasi untuk nama file: "Lcom/example/Test;" -> "com_example_Test". */
    public static String sanitizeClassName(String className) {
        String n = (className == null) ? "" : className;
        if (n.startsWith("L")) n = n.substring(1);
        if (n.endsWith(";")) n = n.substring(0, n.length() - 1);
        n = n.replaceAll("[^A-Za-z0-9._-]+", "_");
        if (n.length() == 0) n = "UnknownClass";
        return n;
    }

    public static String sanitizeMethodName(String name) {
        String n = (name == null) ? "" : name.replaceAll("[^A-Za-z0-9._$-]+", "_");
        if (n.length() == 0) n = "method";
        return n;
    }

    public static String accessFlagsText(int flags, boolean isClass) {
        StringBuilder sb = new StringBuilder();
        if ((flags & 0x1) != 0) sb.append("public ");
        if ((flags & 0x2) != 0) sb.append("private ");
        if ((flags & 0x4) != 0) sb.append("protected ");
        if ((flags & 0x8) != 0) sb.append("static ");
        if ((flags & 0x10) != 0) sb.append("final ");
        if ((flags & 0x20) != 0) sb.append("synchronized ");
        if ((flags & 0x40) != 0) sb.append("volatile ");
        if ((flags & 0x80) != 0) sb.append("transient ");
        if ((flags & 0x100) != 0) sb.append("native ");
        if ((flags & 0x200) != 0) sb.append("interface ");
        if ((flags & 0x400) != 0) sb.append("abstract ");
        if ((flags & 0x1000) != 0) sb.append("synthetic ");
        if ((flags & 0x4000) != 0) sb.append("enum ");
        if ((flags & 0x10000) != 0) sb.append("constructor ");
        String s = sb.toString().trim();
        return s.length() == 0 ? "(none)" : s;
    }

    /** Parse header DEX + semua tabel + class_data. Bagian yang rusak dilewati, bukan crash. */
    public static DexInfo parse(byte[] data) throws IOException {
        requireDex(data, "data DEX");
        if (data.length < 112) throw new IOException("File terlalu kecil untuk header DEX (112 byte)");
        DexInfo info = new DexInfo();
        info.version = new String(new byte[]{data[4], data[5], data[6]}, "UTF-8");
        ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        info.checksum = u32(bb, 8) & 0xFFFFFFFFL;
        System.arraycopy(data, 12, info.signature, 0, 20);
        info.fileSize = u32(bb, 32) & 0xFFFFFFFFL;
        info.headerSize = u32(bb, 36) & 0xFFFFFFFFL;
        info.endianTag = u32(bb, 40) & 0xFFFFFFFFL;
        if (info.endianTag != 0x12345678L)
            throw new IOException("Endian tag DEX tidak dikenal: 0x" + Long.toHexString(info.endianTag));
        info.mapListOff = u32(bb, 52) & 0xFFFFFFFFL;
        info.stringIdsSize = u32(bb, 56) & 0xFFFFFFFFL;
        info.stringIdsOff = u32(bb, 60) & 0xFFFFFFFFL;
        info.typeIdsSize = u32(bb, 64) & 0xFFFFFFFFL;
        info.typeIdsOff = u32(bb, 68) & 0xFFFFFFFFL;
        info.protoIdsSize = u32(bb, 72) & 0xFFFFFFFFL;
        info.protoIdsOff = u32(bb, 76) & 0xFFFFFFFFL;
        info.fieldIdsSize = u32(bb, 80) & 0xFFFFFFFFL;
        info.fieldIdsOff = u32(bb, 84) & 0xFFFFFFFFL;
        info.methodIdsSize = u32(bb, 88) & 0xFFFFFFFFL;
        info.methodIdsOff = u32(bb, 92) & 0xFFFFFFFFL;
        info.classDefsSize = u32(bb, 96) & 0xFFFFFFFFL;
        info.classDefsOff = u32(bb, 100) & 0xFFFFFFFFL;
        info.dataSize = u32(bb, 104) & 0xFFFFFFFFL;
        info.dataOff = u32(bb, 108) & 0xFFFFFFFFL;

        // string_ids -> string_data_item
        if (info.stringIdsOff > 0 && info.stringIdsSize > 0 && info.stringIdsSize <= 1000000) {
            for (long i = 0; i < info.stringIdsSize; i++) {
                long pos = info.stringIdsOff + i * 4;
                if (pos + 4 > data.length) break;
                long strOff = u32(bb, (int) pos) & 0xFFFFFFFFL;
                if (strOff <= 0 || strOff >= data.length) { info.strings.add(""); continue; }
                try {
                    info.strings.add(readDexString(data, (int) strOff));
                } catch (Exception e) {
                    info.strings.add("");
                }
            }
        }
        // type_ids -> descriptor_idx
        List<Integer> typeDescIdx = new ArrayList<Integer>();
        if (info.typeIdsOff > 0 && info.typeIdsSize > 0 && info.typeIdsSize <= 1000000) {
            for (long i = 0; i < info.typeIdsSize; i++) {
                long pos = info.typeIdsOff + i * 4;
                if (pos + 4 > data.length) break;
                int d = u32(bb, (int) pos);
                typeDescIdx.add(d);
                info.typeDescriptors.add(strAt(info.strings, d));
            }
        }
        // proto_ids
        if (info.protoIdsOff > 0 && info.protoIdsSize > 0 && info.protoIdsSize <= 1000000) {
            for (long i = 0; i < info.protoIdsSize; i++) {
                long pos = info.protoIdsOff + i * 12;
                if (pos + 12 > data.length) break;
                Proto pr = new Proto();
                int shortyIdx = u32(bb, (int) pos);
                int returnIdx = u32(bb, (int) pos + 4);
                long paramsOff = u32(bb, (int) pos + 8) & 0xFFFFFFFFL;
                pr.shorty = strAt(info.strings, shortyIdx);
                pr.returnType = typeAt(info.typeDescriptors, returnIdx);
                if (paramsOff > 0 && paramsOff + 4 <= data.length) {
                    try {
                        long n = u32(bb, (int) paramsOff) & 0xFFFFFFFFL;
                        for (long j = 0; j < n && j < 10000; j++) {
                            long ppos = paramsOff + 4 + j * 2;
                            if (ppos + 2 > data.length) break;
                            int tIdx = bb.getShort((int) ppos) & 0xFFFF;
                            pr.params.add(typeAt(info.typeDescriptors, tIdx));
                        }
                    } catch (Exception ignored) {}
                }
                info.protos.add(pr);
            }
        }
        // field_ids
        if (info.fieldIdsOff > 0 && info.fieldIdsSize > 0 && info.fieldIdsSize <= 1000000) {
            for (long i = 0; i < info.fieldIdsSize; i++) {
                long pos = info.fieldIdsOff + i * 8;
                if (pos + 8 > data.length) break;
                DexField f = new DexField();
                int classIdx = bb.getShort((int) pos) & 0xFFFF;
                int typeIdx = bb.getShort((int) pos + 2) & 0xFFFF;
                int nameIdx = u32(bb, (int) pos + 4);
                f.className = typeAt(info.typeDescriptors, classIdx);
                f.type = typeAt(info.typeDescriptors, typeIdx);
                f.name = strAt(info.strings, nameIdx);
                info.fields.add(f);
            }
        }
        // method_ids
        if (info.methodIdsOff > 0 && info.methodIdsSize > 0 && info.methodIdsSize <= 1000000) {
            for (long i = 0; i < info.methodIdsSize; i++) {
                long pos = info.methodIdsOff + i * 8;
                if (pos + 8 > data.length) break;
                DexMethod m = new DexMethod();
                int classIdx = bb.getShort((int) pos) & 0xFFFF;
                int protoIdx = bb.getShort((int) pos + 2) & 0xFFFF;
                int nameIdx = u32(bb, (int) pos + 4);
                m.className = typeAt(info.typeDescriptors, classIdx);
                m.name = strAt(info.strings, nameIdx);
                if (protoIdx >= 0 && protoIdx < info.protos.size()) m.proto = info.protos.get(protoIdx).signature();
                info.methods.add(m);
            }
        }
        // class_defs + class_data
        if (info.classDefsOff > 0 && info.classDefsSize > 0 && info.classDefsSize <= 1000000) {
            int maxList = 2000;
            for (long i = 0; i < info.classDefsSize; i++) {
                long pos = info.classDefsOff + i * 32;
                if (pos + 32 > data.length) break;
                int classIdx = bb.getShort((int) pos) & 0xFFFF;
                int accessFlags = u32(bb, (int) pos + 4);
                int superIdx = bb.getShort((int) pos + 8) & 0xFFFF;
                long interfacesOff = u32(bb, (int) pos + 12) & 0xFFFFFFFFL;
                int sourceIdx = u32(bb, (int) pos + 16);
                long classDataOff = u32(bb, (int) pos + 24) & 0xFFFFFFFFL;
                ClassDef cd = new ClassDef();
                cd.className = typeAt(info.typeDescriptors, classIdx);
                cd.accessFlags = accessFlags;
                cd.superclassName = (superIdx == 0xFFFF) ? "" : typeAt(info.typeDescriptors, superIdx);
                cd.sourceFile = (sourceIdx == 0xFFFFFFFF) ? "" : strAt(info.strings, sourceIdx);
                if (interfacesOff > 0 && interfacesOff + 4 <= data.length) {
                    try {
                        long n = u32(bb, (int) interfacesOff) & 0xFFFFFFFFL;
                        for (long j = 0; j < n && j < 10000; j++) {
                            long ppos = interfacesOff + 4 + j * 2;
                            if (ppos + 2 > data.length) break;
                            cd.interfaces.add(typeAt(info.typeDescriptors, bb.getShort((int) ppos) & 0xFFFF));
                        }
                    } catch (Exception ignored) {}
                }
                if (info.classNames.size() < maxList) {
                    info.classNames.add(cd.className);
                } else {
                    info.classListTruncated = true;
                }
                // class_data: static/instance fields + direct/virtual methods
                if (classDataOff > 0 && classDataOff < data.length) {
                    try {
                        parseClassData(data, (int) classDataOff, cd, info);
                    } catch (Exception ignored) {}
                }
                info.classDefs.add(cd);
            }
        }
        return info;
    }

    private static void parseClassData(byte[] data, int off, ClassDef cd, DexInfo info) throws IOException {
        int p = off;
        long[] v;
        v = readUleb128(data, p); long staticFields = v[0]; p += (int) v[1];
        v = readUleb128(data, p); long instanceFields = v[0]; p += (int) v[1];
        v = readUleb128(data, p); long directMethods = v[0]; p += (int) v[1];
        v = readUleb128(data, p); long virtualMethods = v[0]; p += (int) v[1];
        int fieldIdx = 0;
        for (long i = 0; i < staticFields + instanceFields; i++) {
            v = readUleb128(data, p); fieldIdx += (int) v[0]; p += (int) v[1];
            v = readUleb128(data, p); int access = (int) v[0]; p += (int) v[1];
            DexField f = new DexField();
            if (fieldIdx >= 0 && fieldIdx < info.fields.size()) {
                DexField src = info.fields.get(fieldIdx);
                f.name = src.name; f.type = src.type; f.className = src.className;
            }
            f.accessFlags = access;
            cd.fields.add(f);
        }
        int methodIdx = 0;
        for (long i = 0; i < directMethods; i++) {
            DexMethod m = readEncodedMethod(data, p, methodIdx, info);
            methodIdx = m._nextMethodIdx;
            p = m._nextPos;
            cd.directMethods.add(m);
        }
        methodIdx = 0;
        for (long i = 0; i < virtualMethods; i++) {
            DexMethod m = readEncodedMethod(data, p, methodIdx, info);
            methodIdx = m._nextMethodIdx;
            p = m._nextPos;
            cd.virtualMethods.add(m);
        }
    }

    private static DexMethod readEncodedMethod(byte[] data, int p, int prevMethodIdx, DexInfo info) throws IOException {
        long[] v = readUleb128(data, p); int methodIdx = prevMethodIdx + (int) v[0]; p += (int) v[1];
        v = readUleb128(data, p); int access = (int) v[0]; p += (int) v[1];
        v = readUleb128(data, p); long codeOff = v[0]; p += (int) v[1];
        DexMethod m = new DexMethod();
        if (methodIdx >= 0 && methodIdx < info.methods.size()) {
            DexMethod src = info.methods.get(methodIdx);
            m.name = src.name; m.className = src.className; m.proto = src.proto;
        }
        m.accessFlags = access;
        m.codeOff = codeOff;
        if (codeOff > 0 && codeOff + 16 <= data.length) {
            ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            int co = (int) codeOff;
            m.registersSize = bb.getShort(co) & 0xFFFF;
            m.insSize = bb.getShort(co + 2) & 0xFFFF;
            m.outsSize = bb.getShort(co + 4) & 0xFFFF;
            m.triesSize = bb.getShort(co + 6) & 0xFFFF;
            m.insnsSize = bb.getInt(co + 12);
            long size = 16L + (long) m.insnsSize * 2L;
            if (m.triesSize > 0) {
                long tryOff = size;
                if ((tryOff % 4) != 0) tryOff += (4 - (tryOff % 4));
                size = tryOff + (long) m.triesSize * 8L;
            }
            m.codeByteSize = size;
        }
        m._nextMethodIdx = methodIdx;
        m._nextPos = p;
        return m;
    }

    public static DexInfo parse(File f) throws IOException {
        return parse(ZipUtil.readFile(f));
    }

    /** Ringkasan teks untuk file &lt;nama&gt;.dex-info.txt di ZIP export. */
    public String describe(String dexPath) {
        StringBuilder sb = new StringBuilder();
        sb.append("DEX info: ").append(dexPath).append("\n");
        sb.append("Magic: \"dex\\n").append(version).append("\\0\"\n");
        sb.append("Versi DEX: ").append(version).append("\n");
        sb.append("Checksum (Adler32): 0x").append(Long.toHexString(checksum)).append("\n");
        sb.append("Signature (SHA-1, 20 byte): ").append(ZipUtil.toHex(signature)).append("\n");
        sb.append("Ukuran file (header): ").append(fileSize).append(" byte\n");
        sb.append("Ukuran header: ").append(headerSize).append(" byte\n");
        sb.append("Endian tag: 0x").append(Long.toHexString(endianTag)).append("\n");
        sb.append("Jumlah string_ids: ").append(stringIdsSize).append("\n");
        sb.append("Jumlah type_ids: ").append(typeIdsSize).append("\n");
        sb.append("Jumlah proto_ids: ").append(protoIdsSize).append("\n");
        sb.append("Jumlah field_ids: ").append(fieldIdsSize).append("\n");
        sb.append("Jumlah method_ids: ").append(methodIdsSize).append("\n");
        sb.append("Jumlah class_defs: ").append(classDefsSize).append("\n");
        sb.append("Daftar nama class (").append(classNames.size()).append(")");
        if (classListTruncated) sb.append(" — TERPOTONG di 2000, masih ada lagi di file");
        sb.append(":\n");
        for (String c : classNames) sb.append("  ").append(c).append("\n");
        sb.append("\nCatatan: file .dex adalah binary DEX, BUKAN arsip. Isi dalamnya "
                + "dipecah di ZIP export menjadi file-file tersendiri: tiap tabel jadi "
                + "satu file .bin, tiap class jadi satu file .txt, semua string jadi "
                + "daftar berindeks — lihat folder extracted/ di ZIP — ditambah smali "
                + "lengkap di folder smali/ (satu file .smali per class). File .txt ini "
                + "hanya INFO — mengeditnya TIDAK mengubah .dex; untuk mengubah .dex, "
                + "edit file .smali di folder smali/ lalu Rebuild dari ZIP.\n");
        return sb.toString();
    }
}
