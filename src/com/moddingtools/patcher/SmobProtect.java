package com.moddingtools.patcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.Method;

/**
 * Mode Smob Protect (v4.11) — mode Protect ke-7.
 *
 * Implementasi MILIK SENDIRI yang meniru UI aplikasi Smob 1.4 (2 tab
 * OBFUSCATION / DEBUG INFO, Level, checkbox Recursivity + Constructors,
 * kartu Choose Storage). Engine asli Smob TIDAK dipakai — asset
 * SALT_SOUP-nya terenkripsi dan dimuat via getAssets().open(...), jadi
 * tidak bisa (dan tidak boleh) disalin. Yang dipakai ulang dari Smob
 * asli hanya struktur UI, string, dan semantik level/default:
 * level default 0 di sini (koreksi Fun — Smob asli default '4',
 * rentang aslinya 0-9, di sini 0-30), key prefs 'level' (String) +
 * 'rec' (boolean, default true).
 *
 * Cara kerja: rename identifier memakai DexObfuscator yang sudah ada
 * (Session yang sama seperti mode R8). Level mengatur CAKUPAN rename
 * secara deterministik: sebuah class hanya di-rename bila
 * floorMod(hashCode(descriptor), 31) &lt;= level — jadi level 0 hanya
 * me-rename ~1/31 class, level 30 me-rename SEMUA class yang boleh
 * di-rename (sama seperti R8), dan level yang lebih tinggi selalu
 * mencakup hasil level yang lebih rendah (monoton). Recursivity OFF
 * = inner class (descriptor mengandung '$') TIDAK di-rename.
 * Constructors OFF = class yang HANYA punya konstruktor (semua method
 * adalah &lt;init&gt;/&lt;clinit&gt;) TIDAK di-rename. Class keep dari
 * manifest + class yang punya method native tetap TIDAK PERNAH
 * di-rename (aturan DexObfuscator).
 *
 * Class ini murni Java (tanpa API Android) supaya bisa diuji di host.
 */
public final class SmobProtect {

    /** Level terendah — rename paling ringan. */
    public static final int LEVEL_MIN = 0;
    /** Level tertinggi — rename semua class yang boleh di-rename. */
    public static final int LEVEL_MAX = 30;
    /** Level default saat pertama dibuka (koreksi Fun: 0, bukan 4). */
    public static final int LEVEL_DEFAULT = 0;

    /** Jumlah slot hash untuk pemetaan level (0..30 -> 31 slot). */
    static final int LEVEL_SLOTS = 31;

    /** Key SharedPreferences (meniru Smob asli). */
    public static final String PREF_LEVEL = "level";
    /** Key SharedPreferences (meniru Smob asli). */
    public static final String PREF_REC = "rec";
    /** Key SharedPreferences (tambahan untuk Constructors). */
    public static final String PREF_CONS = "cons";
    /** Key SharedPreferences (tambahan untuk pilihan penyimpanan). */
    public static final String PREF_STORAGE = "smob_storage";

    private SmobProtect() {}

    /** Opsi Mode Smob Protect. */
    public static final class Options {
        public int level = LEVEL_DEFAULT;
        /** true = rename juga berlaku ke inner class. */
        public boolean recursivity = true;
        /** true = class yang hanya punya konstruktor ikut di-rename. */
        public boolean constructors = true;

        public Options() {}

        public Options(int level, boolean recursivity, boolean constructors) {
            this.level = clampLevel(level);
            this.recursivity = recursivity;
            this.constructors = constructors;
        }

        public Options copy() {
            return new Options(level, recursivity, constructors);
        }
    }

    /** Default opsi (level 0, kedua checkbox nyala — seperti Smob asli). */
    public static Options defaults() {
        return new Options(LEVEL_DEFAULT, true, true);
    }

    /** Batasi level ke 0..30. */
    public static int clampLevel(int level) {
        if (level < LEVEL_MIN) return LEVEL_MIN;
        if (level > LEVEL_MAX) return LEVEL_MAX;
        return level;
    }

    /**
     * Parse opsi dari nilai simpanan: level disimpan sebagai String
     * (meniru Smob asli — "4"), rec/cons sebagai boolean.
     * Nilai rusak/null -> default.
     */
    public static Options parse(String levelStr, boolean rec, boolean cons) {
        int level = LEVEL_DEFAULT;
        if (levelStr != null) {
            try {
                level = Integer.parseInt(levelStr.trim());
            } catch (Exception ignored) {
                level = LEVEL_DEFAULT;
            }
        }
        return new Options(level, rec, cons);
    }

    /** Label Spinner level — persis format Smob asli: "Level: 0". */
    public static String levelLabel(int level) {
        return "Level: " + clampLevel(level);
    }

    /** 31 label "Level: 0" .. "Level: 30" untuk Spinner. */
    public static List<String> levelLabels() {
        List<String> out = new ArrayList<String>();
        for (int i = LEVEL_MIN; i <= LEVEL_MAX; i++) out.add(levelLabel(i));
        return out;
    }

    /** Descriptor dex -> nama dot ("Lcom/foo/Bar$Inner;" -> "com.foo.Bar$Inner"). */
    public static String descriptorToDot(String desc) {
        if (desc == null) return null;
        String d = desc.trim();
        if (d.startsWith("L")) d = d.substring(1);
        if (d.endsWith(";")) d = d.substring(0, d.length() - 1);
        return d.replace('/', '.');
    }

    /** true bila descriptor adalah inner class (mengandung '$'). */
    public static boolean isInnerClass(String desc) {
        return desc != null && desc.indexOf('$') >= 0;
    }

    /**
     * true bila class ini BOLEH di-rename pada level ini — pemetaan
     * hash deterministik: slot (hash campuran, 0..30) harus &lt;= level.
     * Level 30 selalu true, level 0 hanya ~1/31 class. Monoton:
     * level naik -> superset. PENTING: String.hashCode() mentah TIDAK
     * BOLEH dipakai — hashCode() mod 31 hanya bergantung pada karakter
     * terakhir (31^k ≡ 0 mod 31), jadi semua descriptor yang berakhir
     * ';' jatuh ke slot yang sama (terbukti: 300 descriptor sintetis
     * menumpuk di 3 slot saja). Dipakai pencampur xor-shift + multiply
     * (finalizer ala murmur3) supaya slot tersebar merata.
     */
    public static boolean renameSelected(String desc, int level) {
        if (desc == null) return false;
        int h = desc.hashCode();
        h ^= (h >>> 16);
        h *= 0x7feb352d;
        h ^= (h >>> 15);
        int slot = Math.floorMod(h, LEVEL_SLOTS);
        return slot <= clampLevel(level);
    }

    /**
     * Hitung keep TAMBAHAN (DESCRIPTOR dex, eksak — "Lcom/foo/Bar$Inner;")
     * untuk satu dex: semua class yang didefinisikan di dex ini yang
     * TIDAK terpilih pada level ini, ATAU inner class saat recursivity
     * OFF, ATAU class yang hanya punya konstruktor saat constructors
     * OFF. Set ini masuk ke DexObfuscator.Session sebagai keep
     * descriptor (bukan nama dot — nama dot tidak bisa dibalik ke
     * descriptor dengan pasti bila paket berisi segmen berhuruf
     * kapital, mis. "com.Locos.MBS.R$mipmap").
     */
    public static Set<String> extraKeepForLevel(Set<String> definedDescriptors,
            Set<String> innerDescriptors, Set<String> ctorOnlyDescriptors,
            Options opts) {
        Set<String> extra = new HashSet<String>();
        if (definedDescriptors == null) return extra;
        int level = (opts == null) ? LEVEL_DEFAULT : opts.level;
        boolean rec = (opts == null) ? true : opts.recursivity;
        boolean cons = (opts == null) ? true : opts.constructors;
        for (String desc : definedDescriptors) {
            boolean keep = !renameSelected(desc, level);
            if (!rec && innerDescriptors != null && innerDescriptors.contains(desc)) {
                keep = true;
            }
            if (!cons && ctorOnlyDescriptors != null && ctorOnlyDescriptors.contains(desc)) {
                keep = true;
            }
            if (keep) extra.add(desc);
        }
        return extra;
    }

    /** Jumlah string di string pool satu dex (untuk tab DEBUG INFO). */
    public static int countStrings(byte[] dexBytes) throws IOException {
        DexBackedDexFile dex = loadDex(dexBytes);
        return dex.getStringReferences().size();
    }

    /** Muat dex via dexlib2 — pola yang sama seperti DexObfuscator.Worker. */
    static DexBackedDexFile loadDex(byte[] dexBytes) throws IOException {
        DexInfo.requireDex(dexBytes, "dex input");
        String version = "";
        if (dexBytes.length >= 7
                && dexBytes[0] == 'd' && dexBytes[1] == 'e' && dexBytes[2] == 'x') {
            version = new String(new byte[]{dexBytes[4], dexBytes[5], dexBytes[6]},
                    StandardCharsets.UTF_8);
        }
        Opcodes opcodes;
        try {
            opcodes = Opcodes.forDexVersion(Integer.parseInt(version));
        } catch (Exception e) {
            opcodes = Opcodes.forApi(apiLevelForDexVersion(version));
        }
        return new DexBackedDexFile(opcodes, dexBytes);
    }

    /** Versi dex ("035"/"037"/...) -> api level (sama seperti SmaliHelper). */
    private static int apiLevelForDexVersion(String version) {
        if ("035".equals(version)) return 24;
        if ("037".equals(version)) return 26;
        if ("038".equals(version)) return 28;
        if ("039".equals(version)) return 33;
        return 28;
    }

    /**
     * Sesi obfuscation Smob: membungkus DexObfuscator.Session — tiap dex
     * dibaca dulu untuk menghitung keep tambahan berbasis level, lalu
     * didelegasikan (rename konsisten lintas dex, sama seperti R8).
     */
    public static final class Session {
        private final Options options;
        private final DexObfuscator.Session inner = new DexObfuscator.Session();
        private int totalStrings;

        public Session(Options options) {
            this.options = (options == null) ? defaults() : options.copy();
        }

        public Options options() {
            return options.copy();
        }

        public void addDex(byte[] dexBytes, Set<String> keepClassDotNames)
                throws IOException {
            DexBackedDexFile dex = loadDex(dexBytes);
            totalStrings += dex.getStringReferences().size();
            Set<String> defined = new HashSet<String>();
            Set<String> inners = new HashSet<String>();
            Set<String> ctorOnly = new HashSet<String>();
            for (ClassDef cd : dex.getClasses()) {
                String type = cd.getType();
                defined.add(type);
                if (isInnerClass(type)) inners.add(type);
                boolean onlyCtor = true;
                boolean hasMethod = false;
                for (Method m : cd.getMethods()) {
                    hasMethod = true;
                    String n = m.getName();
                    if (!"<init>".equals(n) && !"<clinit>".equals(n)) {
                        onlyCtor = false;
                        break;
                    }
                }
                if (hasMethod && onlyCtor) ctorOnly.add(type);
            }
            Set<String> keep = new HashSet<String>();
            if (keepClassDotNames != null) keep.addAll(keepClassDotNames);
            Set<String> extraDesc = extraKeepForLevel(defined, inners, ctorOnly, options);
            inner.addDex(dexBytes, keep, extraDesc);
        }

        public List<byte[]> obfuscateAll(DexObfuscator.Log log) throws IOException {
            return inner.obfuscateAll(log);
        }

        public List<byte[]> obfuscateAll() throws IOException {
            return obfuscateAll(null);
        }

        public List<DexObfuscator.ObfuscateResult> results() {
            return inner.results();
        }

        /** Jumlah total string di semua dex yang ditambahkan. */
        public int totalStrings() {
            return totalStrings;
        }

        /** Total class di-rename di semua dex hasil. */
        public int totalRenamedClasses() {
            int n = 0;
            for (DexObfuscator.ObfuscateResult r : inner.results()) n += r.renamedClasses;
            return n;
        }

        /** Total method di-rename di semua dex hasil. */
        public int totalRenamedMethods() {
            int n = 0;
            for (DexObfuscator.ObfuscateResult r : inner.results()) n += r.renamedMethods;
            return n;
        }

        /** Total field di-rename di semua dex hasil. */
        public int totalRenamedFields() {
            int n = 0;
            for (DexObfuscator.ObfuscateResult r : inner.results()) n += r.renamedFields;
            return n;
        }

        /** Total class yang didefinisikan di semua dex hasil. */
        public int totalClassCount() {
            int n = 0;
            for (DexObfuscator.ObfuscateResult r : inner.results()) n += r.classCount;
            return n;
        }
    }

    /** Obfuscate satu dex dengan opsi Smob (jalan pintas untuk satu dex). */
    public static byte[] obfuscateDex(byte[] dexBytes, Set<String> keepClassDotNames,
            Options options) throws IOException {
        Session s = new Session(options);
        s.addDex(dexBytes, keepClassDotNames);
        return s.obfuscateAll().get(0);
    }

    /**
     * Ringkasan hasil terakhir untuk tab DEBUG INFO — teks sudah
     * diformat di MainActivity (memakai string resource), method ini
     * hanya menghitung angka-angkanya.
     */
    public static final class DebugInfo {
        public int level;
        public int dexCount;
        public int classCount;
        public int renamedClasses;
        public int renamedMethods;
        public int renamedFields;
        public int totalStrings;
        public long buildTimeMillis;
    }

    /** Bangun DebugInfo dari Session yang sudah selesai + waktu build. */
    public static DebugInfo debugInfo(Session session, long buildTimeMillis) {
        DebugInfo d = new DebugInfo();
        d.level = session.options().level;
        d.dexCount = session.results().size();
        d.classCount = session.totalClassCount();
        d.renamedClasses = session.totalRenamedClasses();
        d.renamedMethods = session.totalRenamedMethods();
        d.renamedFields = session.totalRenamedFields();
        d.totalStrings = session.totalStrings();
        d.buildTimeMillis = buildTimeMillis;
        return d;
    }
}
