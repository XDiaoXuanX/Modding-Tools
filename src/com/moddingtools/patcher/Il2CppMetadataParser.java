package com.moddingtools.patcher;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser global-metadata.dat Unity IL2CPP.
 *
 * Mendukung:
 *  - metadata v16-v31: header (offset, size) PAIRS, 8 byte per tabel.
 *  - metadata v39 (Unity 6.x): header (offset, size, count) TRIPLES,
 *    12 byte per tabel. Urutan tabel sama dengan v31.
 *    v39 juga mempersempit banyak index int32 -> uint16 (0xFFFF = -1)
 *    dan Il2CppStringLiteral.length dihapus — dinormalisasi di sini.
 *
 * Tabel yang dipakai: strings(2), methods(5), fields(11), typeDefinitions(19).
 * Stride tiap tabel dihitung dari size/count di header, lalu divalidasi
 * terhadap stride yang dikenal (bukan diasumsikan buta).
 *
 * RVA: global-metadata.dat TIDAK berisi RVA/alamat native method.
 * Sejak v1.1, RVA di-resolve oleh RvaResolver (array methodPointers di
 * libil2cpp.so, via relokasi .rela.dyn) dan diteruskan ke builder dump
 * di bawah. Bila resolver gagal, dump menulis RVA=UNKNOWN dan offset
 * patch harus diisi manual. Lihat RvaResolver + MainActivity.
 */
public final class Il2CppMetadataParser {

    public static final int MAGIC = 0xFAB11BAF;

    /** Urutan tabel di header (sama v16-v31 dan v39). */
    private static final int T_STRINGS = 2;
    private static final int T_METHODS = 5;
    private static final int T_FIELDS = 11;
    private static final int T_TYPES = 19;

    public static class Table {
        public int offset;
        public int size;
        public int count;
    }

    public static class TypeDef {
        public int index;
        public String name = "";
        public String namespace = "";
        public int fieldStart = -1;
        public int methodStart = -1;
        public int methodCount;
        public int fieldCount;
        public long token;
        public String fullName() {
            if (namespace == null || namespace.length() == 0) return name;
            return namespace + "." + name;
        }
    }

    public static class MethodDef {
        public int index;
        public String name = "";
        public int declaringType = -1;
        public int returnType = -1;
        public int parameterStart = -1;
        public int parameterCount;
        public long token;
        public int flags;
        public int slot = -1;
    }

    public static class FieldDef {
        public int index;
        public String name = "";
        public int typeIndex = -1;
        public long token;
        public int ownerType = -1; // diisi dari range fieldStart/fieldCount tiap TypeDef
    }

    public static class SearchResult {
        public String kind; // "METHOD" atau "FIELD"
        public int index;
        public String typeName = "";
        public String name = "";
        public long token;
        public int parameterCount; // method saja
        // Diisi MainActivity dari RvaResolver (v1.1). -1 = belum di-resolve.
        // rva: 0 = UNKNOWN (icall/tanpa body/bukan exec); >0 = RVA method.
        public long rva = -1;
        public long fileOffset = -1;
        public String display() {
            if ("METHOD".equals(kind)) {
                String out = "[" + index + "] METHOD " + typeName + "::" + name
                        + "  token=0x" + Long.toHexString(token).toUpperCase()
                        + "  params=" + parameterCount;
                if (rva > 0) {
                    out += "  RVA=0x" + Long.toHexString(rva).toUpperCase();
                    if (fileOffset >= 0) out += " fileOff=0x" + Long.toHexString(fileOffset).toUpperCase();
                } else if (rva == 0) {
                    out += "  RVA=UNKNOWN (icall/tanpa body)";
                }
                return out;
            }
            // Field TIDAK punya RVA — hanya method yang punya alamat native.
            return "[" + index + "] FIELD " + typeName + " :: " + name
                    + "  token=0x" + Long.toHexString(token).toUpperCase()
                    + "  (field tidak punya RVA)";
        }
    }

    public static class ParseResult {
        public int version;
        public boolean isV39;
        public Table stringsTable = new Table();
        public Table methodsTable = new Table();
        public Table fieldsTable = new Table();
        public Table typesTable = new Table();
        public int methodStride;
        public int fieldStride;
        public int typeStride;
        public List<TypeDef> types = new ArrayList<TypeDef>();
        public List<MethodDef> methods = new ArrayList<MethodDef>();
        public List<FieldDef> fields = new ArrayList<FieldDef>();
        public byte[] rawData;

        public String summary() {
            return "metadata v" + version + (isV39 ? " (Unity 6.x, triples)" : " (pairs)")
                    + " | types=" + types.size()
                    + " methods=" + methods.size()
                    + " fields=" + fields.size()
                    + " | stride type/method/field=" + typeStride + "/" + methodStride + "/" + fieldStride;
        }
    }

    private final byte[] data;
    private final ByteBuffer bb;

    public Il2CppMetadataParser(byte[] data) {
        this.data = data;
        this.bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
    }

    public static ParseResult parseFile(File f) throws IOException {
        return new Il2CppMetadataParser(ZipUtil.readFile(f)).parse();
    }

    private int i32(int off) { return bb.getInt(off); }
    private int u16(int off) { return bb.getShort(off) & 0xFFFF; }
    private long u32(int off) { return bb.getInt(off) & 0xFFFFFFFFL; }

    private static int widenU16(int v) { return v == 0xFFFF ? -1 : v; }

    private Table readTable(int tableIndex, boolean isV39) {
        Table t = new Table();
        if (isV39) {
            int base = 8 + tableIndex * 12;
            t.offset = i32(base);
            t.size = i32(base + 4);
            t.count = i32(base + 8);
        } else {
            int base = 8 + tableIndex * 8;
            t.offset = i32(base);
            t.size = i32(base + 4);
            t.count = 0; // dihitung dari stride di bawah
        }
        return t;
    }

    public ParseResult parse() throws IOException {
        if (data.length < 8) throw new IOException("global-metadata.dat terlalu kecil");
        int sanity = i32(0);
        if (sanity != MAGIC) {
            throw new IOException(String.format("Magic salah: 0x%08X (diharapkan 0xFAB11BAF)", sanity));
        }
        int version = i32(4);
        if (!((version >= 16 && version <= 31) || version == 39)) {
            throw new IOException("Versi metadata tidak didukung: " + version + " (didukung 16-31 dan 39)");
        }
        boolean isV39 = (version == 39);
        ParseResult r = new ParseResult();
        r.version = version;
        r.isV39 = isV39;
        r.rawData = data;

        r.stringsTable = readTable(T_STRINGS, isV39);
        r.methodsTable = readTable(T_METHODS, isV39);
        r.fieldsTable = readTable(T_FIELDS, isV39);
        r.typesTable = readTable(T_TYPES, isV39);
        stringTableOffset = r.stringsTable.offset; // harus diset SEBELUM getString dipakai
        checkTable(r.stringsTable, "strings");
        checkTable(r.methodsTable, "methods");
        checkTable(r.fieldsTable, "fields");
        checkTable(r.typesTable, "typeDefinitions");

        // Stride dari header (size/count), divalidasi terhadap nilai yang dikenal.
        r.methodStride = strideFor(r.methodsTable, isV39 ? 30 : 36, "methods");
        r.fieldStride = strideFor(r.fieldsTable, isV39 ? 10 : 12, "fields");
        r.typeStride = strideFor(r.typesTable, isV39 ? 76 : 88, "typeDefinitions");
        if (!isV39) {
            r.methodsTable.count = r.methodsTable.size / r.methodStride;
            r.fieldsTable.count = r.fieldsTable.size / r.fieldStride;
            r.typesTable.count = r.typesTable.size / r.typeStride;
        }

        // ---- Types ----
        for (int i = 0; i < r.typesTable.count; i++) {
            int base = r.typesTable.offset + i * r.typeStride;
            if (base + r.typeStride > data.length) break;
            TypeDef t = new TypeDef();
            t.index = i;
            t.name = getString(i32(base));
            t.namespace = getString(i32(base + 4));
            if (isV39) {
                t.fieldStart = i32(base + 20);
                t.methodStart = i32(base + 24);
                t.methodCount = u16(base + 52);
                t.fieldCount = u16(base + 56);
                t.token = u32(base + 72);
            } else {
                t.fieldStart = i32(base + 32);
                t.methodStart = i32(base + 36);
                t.methodCount = u16(base + 64);
                t.fieldCount = u16(base + 68);
                t.token = u32(base + 84);
            }
            r.types.add(t);
        }

        // ---- Methods ----
        for (int i = 0; i < r.methodsTable.count; i++) {
            int base = r.methodsTable.offset + i * r.methodStride;
            if (base + r.methodStride > data.length) break;
            MethodDef m = new MethodDef();
            m.index = i;
            m.name = getString(i32(base));
            if (isV39) {
                m.declaringType = widenU16(u16(base + 4));
                m.returnType = widenU16(u16(base + 6));
                m.parameterStart = i32(base + 12);
                m.token = u32(base + 18);
                m.flags = i32(base + 22);
                m.slot = widenU16(u16(base + 26));
                m.parameterCount = u16(base + 28);
            } else {
                m.declaringType = i32(base + 4);
                m.returnType = i32(base + 8);
                m.parameterStart = i32(base + 12);
                m.token = u32(base + 20);
                m.flags = u16(base + 24);
                m.slot = u16(base + 28);
                m.parameterCount = u16(base + 30);
            }
            r.methods.add(m);
        }

        // ---- Fields ----
        for (int i = 0; i < r.fieldsTable.count; i++) {
            int base = r.fieldsTable.offset + i * r.fieldStride;
            if (base + r.fieldStride > data.length) break;
            FieldDef f = new FieldDef();
            f.index = i;
            f.name = getString(i32(base));
            if (isV39) {
                f.typeIndex = widenU16(u16(base + 4));
                f.token = u32(base + 6);
            } else {
                f.typeIndex = i32(base + 4);
                f.token = u32(base + 8);
            }
            r.fields.add(f);
        }

        // Owner tiap field dari range TypeDef.
        for (TypeDef t : r.types) {
            if (t.fieldStart < 0 || t.fieldCount <= 0) continue;
            for (int k = 0; k < t.fieldCount; k++) {
                int fi = t.fieldStart + k;
                if (fi >= 0 && fi < r.fields.size()) r.fields.get(fi).ownerType = t.index;
            }
        }
        return r;
    }

    private void checkTable(Table t, String name) throws IOException {
        if (t.offset < 0 || t.size < 0 || t.offset + t.size > data.length) {
            throw new IOException("Tabel " + name + " di luar file: offset=" + t.offset + " size=" + t.size);
        }
    }

    private int strideFor(Table t, int expected, String name) throws IOException {
        if (t.count <= 0) {
            // v16-v31: count tidak ada di header; hitung dari size/stride yang diharapkan.
            if (t.size % expected != 0) {
                throw new IOException("Ukuran tabel " + name + " (" + t.size
                        + ") tidak habis dibagi stride " + expected);
            }
            return expected;
        }
        if (t.size % t.count != 0) {
            throw new IOException("Ukuran tabel " + name + " (" + t.size
                    + ") tidak habis dibagi count " + t.count);
        }
        int stride = t.size / t.count;
        if (stride != expected) {
            throw new IOException("Stride tabel " + name + " tidak dikenal: " + stride
                    + " (diharapkan " + expected + ")");
        }
        return stride;
    }

    /** Baca string metadata dari string table (index = offset relatif). */
    public String getString(int index) {
        if (index < 0) return "";
        // string table offset dibaca dari header saat parse; fallback: cari via bb bila belum ada.
        // Di sini dipakai offset yang disimpan di field sementara.
        int base = stringTableOffset;
        if (base <= 0) return "";
        int off = base + index;
        if (off < 0 || off >= data.length) return "";
        int end = off;
        while (end < data.length && data[end] != 0) end++;
        try {
            return new String(data, off, end - off, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    // Diisi saat parse() sebelum getString dipakai pertama kali.
    private int stringTableOffset = -1;

    /** Cari method + field yang namanya mengandung keyword (case-insensitive). */
    public static List<SearchResult> search(ParseResult r, String keyword, int maxResults) {
        List<SearchResult> out = new ArrayList<SearchResult>();
        if (keyword == null) keyword = "";
        String key = keyword.toLowerCase();
        if (key.length() == 0) return out;
        for (MethodDef m : r.methods) {
            if (m.name != null && m.name.toLowerCase().contains(key)) {
                SearchResult s = new SearchResult();
                s.kind = "METHOD";
                s.index = m.index;
                s.name = m.name;
                s.token = m.token;
                s.parameterCount = m.parameterCount;
                s.typeName = (m.declaringType >= 0 && m.declaringType < r.types.size())
                        ? r.types.get(m.declaringType).fullName() : "?";
                out.add(s);
                if (out.size() >= maxResults) return out;
            }
        }
        for (FieldDef f : r.fields) {
            if (f.name != null && f.name.toLowerCase().contains(key)) {
                SearchResult s = new SearchResult();
                s.kind = "FIELD";
                s.index = f.index;
                s.name = f.name;
                s.token = f.token;
                s.typeName = (f.ownerType >= 0 && f.ownerType < r.types.size())
                        ? r.types.get(f.ownerType).fullName() : "?";
                out.add(s);
                if (out.size() >= maxResults) return out;
            }
        }
        return out;
    }

    /** Dump ringkas (dump.txt): info header + semua type/method/field. */
    public static String buildDumpTxt(ParseResult r) {
        return buildDumpTxt(r, null);
    }

    /** Dump ringkas dengan RVA dari RvaResolver (null = resolver tidak jalan/gagal). */
    public static String buildDumpTxt(ParseResult r, RvaResolver.Result rva) {
        StringBuilder sb = new StringBuilder();
        sb.append("// Modding Tools — IL2CPP dump\n");
        sb.append("// ").append(r.summary()).append("\n");
        if (rva != null) sb.append("// ").append(rva.summary()).append("\n");
        else sb.append("// RVA TIDAK tersedia (resolver gagal/tidak jalan) — isi offset manual saat patch.\n");
        sb.append("\n");
        for (TypeDef t : r.types) {
            sb.append("Type [").append(t.index).append("] ").append(t.fullName())
                    .append(" token=0x").append(Long.toHexString(t.token).toUpperCase())
                    .append(" methods=").append(t.methodCount)
                    .append(" fields=").append(t.fieldCount).append("\n");
            if (t.fieldStart >= 0) {
                for (int k = 0; k < t.fieldCount; k++) {
                    int fi = t.fieldStart + k;
                    if (fi < 0 || fi >= r.fields.size()) continue;
                    FieldDef f = r.fields.get(fi);
                    sb.append("  Field [").append(f.index).append("] ").append(f.name)
                            .append(" token=0x").append(Long.toHexString(f.token).toUpperCase()).append("\n");
                }
            }
            if (t.methodStart >= 0) {
                for (int k = 0; k < t.methodCount; k++) {
                    int mi = t.methodStart + k;
                    if (mi < 0 || mi >= r.methods.size()) continue;
                    MethodDef m = r.methods.get(mi);
                    sb.append("  Method [").append(m.index).append("] ").append(m.name)
                            .append("() params=").append(m.parameterCount)
                            .append(" token=0x").append(Long.toHexString(m.token).toUpperCase())
                            .append(" ").append(rvaText(rva, m.index)).append("\n");
                }
            }
        }
        return sb.toString();
    }

    /** Dump gaya dump.cs (lebih ringkas, mirip Il2CppDumper). */
    public static String buildDumpCs(ParseResult r) {
        return buildDumpCs(r, null);
    }

    /** Dump.cs dengan RVA dari RvaResolver (null = resolver tidak jalan/gagal). */
    public static String buildDumpCs(ParseResult r, RvaResolver.Result rva) {
        StringBuilder sb = new StringBuilder();
        sb.append("// Dump.cs — dihasilkan Modding Tools IL2CPP Patcher v1.1\n");
        sb.append("// ").append(r.summary()).append("\n");
        if (rva != null) sb.append("// ").append(rva.summary()).append("\n");
        else sb.append("// RVA TIDAK tersedia dari metadata — isi offset manual saat patch.\n");
        sb.append("\n");
        for (TypeDef t : r.types) {
            sb.append("// Namespace: ").append(t.namespace == null ? "" : t.namespace).append("\n");
            sb.append("class ").append(t.name).append(" // token 0x")
                    .append(Long.toHexString(t.token).toUpperCase()).append("\n{\n");
            if (t.fieldStart >= 0) {
                for (int k = 0; k < t.fieldCount; k++) {
                    int fi = t.fieldStart + k;
                    if (fi < 0 || fi >= r.fields.size()) continue;
                    FieldDef f = r.fields.get(fi);
                    sb.append("\t// Field [").append(f.index).append("] token 0x")
                            .append(Long.toHexString(f.token).toUpperCase())
                            .append(" : ").append(f.name).append(";\n");
                }
            }
            if (t.methodStart >= 0) {
                for (int k = 0; k < t.methodCount; k++) {
                    int mi = t.methodStart + k;
                    if (mi < 0 || mi >= r.methods.size()) continue;
                    MethodDef m = r.methods.get(mi);
                    sb.append("\t// Method [").append(m.index).append("] token 0x")
                            .append(Long.toHexString(m.token).toUpperCase())
                            .append(" : ").append(m.name).append("(); // ")
                            .append(rvaText(rva, m.index)).append("\n");
                }
            }
            sb.append("}\n\n");
        }
        return sb.toString();
    }

    /** Teks RVA satu method: "RVA=0x... fileOff=0x..." atau "RVA=UNKNOWN (icall/tanpa body)". */
    public static String rvaText(RvaResolver.Result rva, int methodIndex) {
        if (rva == null || !rva.ok) return "RVA=UNKNOWN";
        long addr = rva.rvaForMethod(methodIndex);
        if (addr <= 0) return "RVA=UNKNOWN (icall/tanpa body)";
        long fo = rva.fileOffsetForMethod(methodIndex);
        if (fo >= 0) {
            return "RVA=0x" + Long.toHexString(addr).toUpperCase()
                    + " fileOff=0x" + Long.toHexString(fo).toUpperCase();
        }
        return "RVA=0x" + Long.toHexString(addr).toUpperCase();
    }

    /**
     * offsets.txt (v1.1): satu baris per method —
     *   methodIndex | Class::Method | token=0x... | RVA=0x... | fileOffset=0x... | params=N
     * RVA=UNKNOWN untuk method tanpa body (icall). Field TIDAK masuk file ini
     * (field tidak punya RVA) — field tetap ada di dump.txt/dump.cs.
     */
    public static String buildOffsetsTxt(ParseResult r, RvaResolver.Result rva) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Modding Tools — IL2CPP offsets (RVA) v1.1\n");
        sb.append("# ").append(r.summary()).append("\n");
        if (rva != null) sb.append("# ").append(rva.summary()).append("\n");
        else sb.append("# Resolver RVA tidak jalan/gagal — file ini hanya berisi daftar method tanpa RVA.\n");
        sb.append("# Format: methodIndex | Class::Method | token=0x... | RVA=0x... | fileOffset=0x... | params=N\n");
        sb.append("# RVA=UNKNOWN = method tanpa body (icall). Patch memakai RVA (bukan file offset).\n\n");
        for (MethodDef m : r.methods) {
            String typeName = (m.declaringType >= 0 && m.declaringType < r.types.size())
                    ? r.types.get(m.declaringType).fullName() : "?";
            long addr = (rva != null && rva.ok) ? rva.rvaForMethod(m.index) : 0;
            long fo = (rva != null && rva.ok) ? rva.fileOffsetForMethod(m.index) : -1;
            sb.append(m.index).append(" | ").append(typeName).append("::").append(m.name)
                    .append(" | token=0x").append(Long.toHexString(m.token).toUpperCase())
                    .append(" | ");
            if (addr > 0) {
                sb.append("RVA=0x").append(Long.toHexString(addr).toUpperCase());
                if (fo >= 0) sb.append(" | fileOffset=0x").append(Long.toHexString(fo).toUpperCase());
                else sb.append(" | fileOffset=UNKNOWN");
            } else {
                sb.append("RVA=UNKNOWN | fileOffset=UNKNOWN");
            }
            sb.append(" | params=").append(m.parameterCount).append("\n");
        }
        return sb.toString();
    }
}
