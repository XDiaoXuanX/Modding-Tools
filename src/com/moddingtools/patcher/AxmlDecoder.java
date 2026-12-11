package com.moddingtools.patcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Decoder binary AndroidManifest.xml (AXML) menjadi teks XML yang
 * bisa dibaca — dipakai Tool Lain v4.12 (Dekompilasi): manifest hasil
 * decode ditulis sebagai AndroidManifest.xml teks di folder hasil.
 *
 * Menangani: string pool UTF-8/UTF-16, namespace (prefix dilacak
 * dari chunk start-namespace; namespace Android selalu "android"),
 * start/end element, atribut bertipe (string, int, hex, boolean,
 * float, referensi, dimensi), dan elemen kosong (ditulis "&lt;.../&gt;").
 * String pool dengan style (styleCount != 0) DITOLAK dengan jelas.
 */
public final class AxmlDecoder {

    private AxmlDecoder() {}

    /** Decode seluruh AXML menjadi teks XML (dengan deklarasi XML). */
    public static String decode(byte[] axml) throws IOException {
        if (axml == null || axml.length < 8) {
            throw new IOException("Manifest bukan AXML: terlalu kecil");
        }
        if (getInt(axml, 0) != 0x00080003) {
            throw new IOException("Manifest bukan AXML (magic 0x"
                    + Integer.toHexString(getInt(axml, 0)) + ", diharapkan 0x80003)");
        }
        Pool pool = parsePool(axml);
        StringBuilder out = new StringBuilder();
        out.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        Map<String, String> nsPrefix = new HashMap<String, String>();
        List<String> stack = new ArrayList<String>();
        int p = pool.end;
        while (p + 8 <= axml.length) {
            int type = getShort(axml, p);
            int size = getInt(axml, p + 4);
            if (size < 8 || p + size > axml.length) break;
            if (type == 0x0100) { // start-namespace
                String prefix = pool.stringAt(getInt(axml, p + 16));
                String uri = pool.stringAt(getInt(axml, p + 20));
                if (prefix != null && uri != null && prefix.length() > 0) {
                    nsPrefix.put(uri, prefix);
                }
            } else if (type == 0x0102) { // start-element
                String elNs = pool.stringAt(getInt(axml, p + 16));
                String elName = pool.stringAt(getInt(axml, p + 20));
                String qName = qualified(elNs, elName, nsPrefix);
                // Elemen kosong? chunk berikut adalah end-element yang sama.
                boolean empty = false;
                int q = p + size;
                if (q + 8 <= axml.length && getShort(axml, q) == 0x0103) {
                    String endName = pool.stringAt(getInt(axml, q + 20));
                    if (elName.equals(endName)) empty = true;
                }
                indent(out, stack.size());
                out.append('<').append(qName);
                // Atribut.
                int headerSize = getShort(axml, p + 2);
                int attrStart = getShort(axml, p + 24);
                int attrSize = getShort(axml, p + 26);
                int attrCount = getShort(axml, p + 28);
                if (attrSize < 20) attrSize = 20;
                int aBase = p + headerSize + attrStart;
                for (int j = 0; j < attrCount; j++) {
                    int ao = aBase + j * attrSize;
                    if (ao + 20 > p + size) break;
                    int ns = getInt(axml, ao);
                    int nm = getInt(axml, ao + 4);
                    int rawValue = getInt(axml, ao + 8);
                    int dataType = axml[ao + 15] & 0xFF;
                    int data = getInt(axml, ao + 16);
                    String aNs = (ns == -1) ? "" : pool.stringAt(ns);
                    String aName = pool.stringAt(nm);
                    String aQ = qualified(aNs, aName, nsPrefix);
                    String val = formatValue(pool, dataType, data, rawValue);
                    out.append(' ').append(aQ).append("=\"")
                            .append(escapeXml(val)).append('"');
                }
                if (empty) {
                    out.append("/>\n");
                    p += size + getInt(axml, p + size + 4); // lewati end-element
                    continue;
                } else {
                    out.append(">\n");
                    stack.add(qName);
                }
            } else if (type == 0x0103) { // end-element
                String elName = pool.stringAt(getInt(axml, p + 20));
                String elNs = pool.stringAt(getInt(axml, p + 16));
                String qName = qualified(elNs, elName, nsPrefix);
                if (!stack.isEmpty()) stack.remove(stack.size() - 1);
                indent(out, stack.size());
                out.append("</").append(qName).append(">\n");
            } else if (type == 0x0104) { // CDATA
                int dataType = axml[p + 23] & 0xFF;
                int data = getInt(axml, p + 24);
                int rawValue = getInt(axml, p + 16);
                String val = formatValue(pool, dataType, data, rawValue);
                if (val != null && val.length() > 0) {
                    indent(out, stack.size());
                    out.append(escapeXml(val)).append('\n');
                }
            }
            p += size;
        }
        return out.toString();
    }

    private static String qualified(String ns, String name,
            Map<String, String> nsPrefix) {
        if (ns == null || ns.length() == 0 || ns.equals("http://schemas.android.com/apk/res/android")) {
            // Namespace Android selalu "android" (prefix di pool sering kosong).
            if ("http://schemas.android.com/apk/res/android".equals(ns)) return "android:" + name;
            return name;
        }
        String prefix = nsPrefix.get(ns);
        if (prefix != null && prefix.length() > 0) return prefix + ":" + name;
        return name;
    }

    private static String formatValue(Pool pool, int dataType, int data, int rawValue) {
        switch (dataType) {
            case 0x03: // TYPE_STRING
                return pool.stringAt(data);
            case 0x10: // TYPE_INT_DEC
                return Integer.toString(data);
            case 0x11: // TYPE_INT_HEX
                return "0x" + Integer.toHexString(data);
            case 0x12: // TYPE_BOOLEAN
                return data != 0 ? "true" : "false";
            case 0x04: // TYPE_FLOAT
                return Float.toString(Float.intBitsToFloat(data));
            case 0x01: // TYPE_REFERENCE
                return "@0x" + Integer.toHexString(data);
            case 0x02: // TYPE_ATTRIBUTE
                return "?0x" + Integer.toHexString(data);
            case 0x00: // TYPE_NULL
                return "";
            default:
                return "0x" + Integer.toHexString(data);
        }
    }

    private static void indent(StringBuilder out, int depth) {
        for (int i = 0; i < depth; i++) out.append("    ");
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '&') out.append("&amp;");
            else if (c == '<') out.append("&lt;");
            else if (c == '>') out.append("&gt;");
            else if (c == '"') out.append("&quot;");
            else out.append(c);
        }
        return out.toString();
    }

    // ---- string pool (format sama seperti AxmlEditor) ----

    private static class Pool {
        List<String> strings = new ArrayList<String>();
        boolean utf8;
        int end;

        String stringAt(int idx) {
            if (idx < 0 || idx >= strings.size()) return "";
            return strings.get(idx);
        }
    }

    private static Pool parsePool(byte[] data) throws IOException {
        if (data.length < 16) throw new IOException("Manifest AXML terpotong");
        int pos = 8;
        if (pos + 8 > data.length) {
            throw new IOException("Manifest AXML terpotong (tidak ada string pool)");
        }
        if (getShort(data, pos) != 0x0001) {
            throw new IOException("Manifest AXML: chunk pertama bukan string pool");
        }
        int chunkSize = getInt(data, pos + 4);
        if (chunkSize < 28 || pos + chunkSize > data.length) {
            throw new IOException("Manifest AXML: string pool terpotong");
        }
        int stringCount = getInt(data, pos + 8);
        int styleCount = getInt(data, pos + 12);
        if (styleCount != 0) {
            throw new IOException("Manifest AXML: string pool punya style ("
                    + styleCount + ") — tidak didukung decoder ini");
        }
        int flags = getInt(data, pos + 16);
        int stringsStart = getInt(data, pos + 20);
        Pool pool = new Pool();
        pool.utf8 = (flags & 0x100) != 0;
        pool.end = pos + chunkSize;
        int offsetsBase = pos + 28;
        int dataBase = pos + stringsStart;
        for (int i = 0; i < stringCount; i++) {
            int off = getInt(data, offsetsBase + i * 4);
            pool.strings.add(readPoolString(data, dataBase + off, pool.utf8));
        }
        return pool;
    }

    private static String readPoolString(byte[] data, int off, boolean utf8)
            throws IOException {
        if (off < 0 || off + 2 > data.length) {
            throw new IOException("Offset string AXML di luar file: " + off);
        }
        if (utf8) {
            int[] l1 = readMutf8Length(data, off);
            int p = off + l1[1];
            int[] l2 = readMutf8Length(data, p);
            p += l2[1];
            int len = l2[0];
            if (p + len > data.length) throw new IOException("String UTF-8 AXML terpotong");
            return new String(data, p, len, StandardCharsets.UTF_8);
        } else {
            int p = off;
            int len = (data[p] & 0xFF) | ((data[p + 1] & 0xFF) << 8);
            p += 2;
            if ((len & 0x8000) != 0) {
                if (p + 2 > data.length) throw new IOException("String UTF-16 AXML terpotong");
                int lo = (data[p] & 0xFF) | ((data[p + 1] & 0xFF) << 8);
                len = ((len & 0x7FFF) << 16) | lo;
                p += 2;
            }
            if (p + len * 2 > data.length) throw new IOException("String UTF-16 AXML terpotong");
            return new String(data, p, len * 2, StandardCharsets.UTF_16LE);
        }
    }

    private static int[] readMutf8Length(byte[] d, int p) throws IOException {
        if (p >= d.length) throw new IOException("String AXML terpotong");
        int b0 = d[p] & 0xFF;
        if ((b0 & 0x80) == 0) return new int[]{b0, 1};
        if (p + 1 >= d.length) throw new IOException("String AXML terpotong");
        return new int[]{((b0 & 0x7F) << 8) | (d[p + 1] & 0xFF), 2};
    }

    private static int getShort(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8);
    }

    private static int getInt(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8)
                | ((d[p + 2] & 0xFF) << 16) | ((d[p + 3] & 0xFF) << 24);
    }
}
