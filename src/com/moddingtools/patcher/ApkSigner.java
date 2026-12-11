package com.moddingtools.patcher;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * Penandatangan APK di dalam aplikasi — Java murni (java.security),
 * tanpa library eksternal.
 *
 * - Kunci RSA 2048 dibuat sekali saat pertama jalan, disimpan di
 *   private storage aplikasi (getFilesDir()/signing/), dipakai kunci
 *   yang SAMA setiap build supaya APK mod bisa menimpa install lama.
 * - Sertifikat self-signed X.509 (SHA256withRSA) dibangun manual
 *   sebagai DER — tanpa BouncyCastle.
 * - JAR Signature v1: META-INF/MANIFEST.MF + CERT.SF + CERT.RSA (PKCS#7).
 * - APK Signature Scheme v2: signing block ID 0x7109871a, digest SHA-256
 *   (chunk 1 MiB, prefix 0xA5 per chunk, 0x5A final), signature RSA PKCS#1 v1.5.
 * - v1.5: APK Signature Scheme v3 (blok ID 0xf05368c0, signed-data v2 +
 *   minSDK/maxSDK 24/0x7fffffff — min/max diulang sekali lagi di signer
 *   setelah signed-data) dan v4 (file terpisah <apk>.apk.idsig, Merkle
 *   tree fs-verity SHA-256 blok 4096, apk_digest dari blok v3 bila ada,
 *   bila tidak dari v2). V4 WAJIB didampingi V2/V3 — bila user memilih
 *   "V4 saja", V2 diaktifkan otomatis. Port dari Split Converter
 *   (sudah terbukti: apksigner verify v2/v3 true, .idsig byte-identik
 *   dengan buatan apksigner resmi pada file uji yang sama).
 * - Setelah sign, blok diverifikasi ulang (digest dihitung ulang).
 *
 * URUTAN: rebuild (tanpa signature) -> v1 -> v2 -> verify.
 * Tanda tangan ini self-signed (bukan Play Store) — game asli harus
 * di-uninstall dulu bila signature lamanya beda.
 */
public final class ApkSigner {

    public static final int V2_BLOCK_ID = 0x7109871a;
    // ID algoritma v2 (dari apksig resmi — JANGAN tertukar!):
    //   0x0101 = RSA PSS SHA-256, 0x0102 = RSA PSS SHA-512,
    //   0x0103 = RSA PKCS#1 v1.5 SHA-256, 0x0104 = RSA PKCS#1 v1.5 SHA-512.
    //   Entry digest di signed-data memakai ID YANG SAMA dengan ID signature
    //   (0x0103) — BUKAN ID content-digest (1). Verifier membandingkan
    //   daftar ID signature vs daftar ID digest dan harus sama persis.
    //   Digest-nya sendiri adalah chunked SHA-256 (chunk 1 MiB, 0xA5/0x5A).
    public static final int ALG_RSA_SHA256 = 0x0103;    // RSA PKCS1 v1.5 + SHA-256

    // v1.5: ID blok v3 HARUS long — 0xf05368c0 sebagai int Java bernilai
    // negatif, sehingga perbandingan dengan ID unsigned dari readLe32()
    // selalu gagal (bug yang pernah terjadi di Split Converter v1.0:
    // pair v3 ADA di blok tapi verify tidak menemukannya).
    public static final long V3_BLOCK_ID = 0xf05368c0L;
    public static final int V3_MIN_SDK = 24;
    public static final int V3_MAX_SDK = 0x7fffffff;

    public static class KeyMaterial {
        public PrivateKey privateKey;
        public X509Certificate certificate;
        public byte[] certDer;
    }

    public static class VerifyResult {
        public boolean ok;
        public String details = "";
    }

    /** v1.5: pilihan skema untuk sign gabungan. */
    public static class SignOptions {
        public boolean v1;
        public boolean v2;
        public boolean v3;
        public boolean v4;
    }

    /** v1.5: hasil sign gabungan — skema yang benar-benar diterapkan. */
    public static class SignResult {
        public boolean v1;
        public boolean v2;
        public boolean v3;
        public boolean v4;
        public String details = "";
        public byte[] apkDigest; // digest v3 (atau v2) yang dipakai .idsig
        public File idsigFile;   // null bila v4 tidak dipilih
    }

    /** v1.5: laporan skema yang terdeteksi di APK hasil sign. */
    public static class SchemeReport {
        public boolean v1;
        public boolean v2;
        public boolean v3;
        public boolean v4;
        public String details = ""; // mis. "v1/v2/v3 terdeteksi"
    }

    /** v1.5: callback progres per tahap sign (V1, V2, V3, V4). */
    public interface SignProgressListener {
        void onStage(String stage, int done, int total);
    }

    private ApkSigner() {}

    // ================= KUNCI =================

    /** Ambil atau buat kunci. keyDir = folder private aplikasi (mis. getFilesDir()/signing). */
    public static KeyMaterial getOrCreateKey(File keyDir) throws Exception {
        keyDir.mkdirs();
        File privFile = new File(keyDir, "patcher-private.pkcs8");
        File certFile = new File(keyDir, "patcher-cert.der");
        KeyMaterial km = new KeyMaterial();
        if (privFile.exists() && certFile.exists()) {
            byte[] privBytes = ZipUtil.readFile(privFile);
            byte[] certBytes = ZipUtil.readFile(certFile);
            KeyFactory kf = KeyFactory.getInstance("RSA");
            km.privateKey = kf.generatePrivate(new PKCS8EncodedKeySpec(privBytes));
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            km.certificate = (X509Certificate) cf.generateCertificate(
                    new java.io.ByteArrayInputStream(certBytes));
            km.certDer = certBytes;
            return km;
        }
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();
        BigInteger serial = BigInteger.valueOf(System.currentTimeMillis());
        byte[] certDer = buildSelfSignedCert(kp, serial);
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        km.certificate = (X509Certificate) cf.generateCertificate(
                new java.io.ByteArrayInputStream(certDer));
        km.privateKey = kp.getPrivate();
        km.certDer = certDer;
        ZipUtil.writeFile(privFile, kp.getPrivate().getEncoded());
        ZipUtil.writeFile(certFile, certDer);
        return km;
    }

    // ================= DER helpers (big-endian, standar) =================

    private static byte[] derLen(int len) {
        if (len < 128) return new byte[]{(byte) len};
        int n = 0;
        int tmp = len;
        while (tmp > 0) { n++; tmp >>= 8; }
        byte[] out = new byte[1 + n];
        out[0] = (byte) (0x80 | n);
        for (int i = n - 1; i >= 0; i--) {
            out[1 + i] = (byte) (len & 0xFF);
            len >>= 8;
        }
        return out;
    }

    private static byte[] tlv(int tag, byte[] value) {
        byte[] l = derLen(value.length);
        byte[] out = new byte[1 + l.length + value.length];
        out[0] = (byte) tag;
        System.arraycopy(l, 0, out, 1, l.length);
        System.arraycopy(value, 0, out, 1 + l.length, value.length);
        return out;
    }

    private static byte[] concat(byte[]... parts) {
        int n = 0;
        for (byte[] p : parts) n += p.length;
        byte[] out = new byte[n];
        int pos = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, out, pos, p.length);
            pos += p.length;
        }
        return out;
    }

    private static byte[] seq(byte[]... parts) { return tlv(0x30, concat(parts)); }
    private static byte[] set(byte[]... parts) { return tlv(0x31, concat(parts)); }

    private static byte[] derInteger(BigInteger v) {
        byte[] b = v.toByteArray();
        return tlv(0x02, b);
    }

    private static byte[] derInteger(long v) { return derInteger(BigInteger.valueOf(v)); }

    private static byte[] derOid(int[] arcs) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(arcs[0] * 40 + arcs[1]);
        for (int i = 2; i < arcs.length; i++) {
            int v = arcs[i];
            // base-128
            byte[] tmp = new byte[5];
            int n = 0;
            tmp[n++] = (byte) (v & 0x7F);
            v >>= 7;
            while (v > 0) {
                tmp[n++] = (byte) ((v & 0x7F) | 0x80);
                v >>= 7;
            }
            for (int j = n - 1; j >= 0; j--) out.write(tmp[j]);
        }
        return tlv(0x06, out.toByteArray());
    }

    private static byte[] derNull() { return new byte[]{0x05, 0x00}; }

    private static byte[] derBitString(byte[] data) {
        byte[] v = new byte[data.length + 1];
        v[0] = 0x00; // 0 unused bits
        System.arraycopy(data, 0, v, 1, data.length);
        return tlv(0x03, v);
    }

    private static byte[] derOctetString(byte[] data) { return tlv(0x04, data); }

    private static byte[] derUtf8(String s) {
        return tlv(0x0C, s.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] derPrintable(String s) {
        return tlv(0x13, s.getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] derUtcTime(String s) {
        return tlv(0x17, s.getBytes(StandardCharsets.US_ASCII));
    }

    private static String utcTime(Calendar cal) {
        int y = cal.get(Calendar.YEAR) % 100;
        return String.format("%02d%02d%02d%02d%02d%02dZ",
                y, cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), cal.get(Calendar.SECOND));
    }

    /** Sertifikat X.509 self-signed minimal (tanpa extensions). */
    private static byte[] buildSelfSignedCert(KeyPair kp, BigInteger serial) throws Exception {
        byte[] algSha256Rsa = seq(derOid(new int[]{1, 2, 840, 113549, 1, 1, 11}), derNull());
        byte[] algRsa = seq(derOid(new int[]{1, 2, 840, 113549, 1, 1, 1}), derNull());

        byte[] cn = seq(derOid(new int[]{2, 5, 4, 3}), derUtf8("Modding Tools"));
        byte[] org = seq(derOid(new int[]{2, 5, 4, 10}), derUtf8("Modding Tools"));
        byte[] country = seq(derOid(new int[]{2, 5, 4, 6}), derPrintable("ID"));
        byte[] name = seq(set(cn), set(org), set(country));

        Calendar now = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        Calendar until = (Calendar) now.clone();
        until.add(Calendar.YEAR, 10);
        byte[] validity = seq(derUtcTime(utcTime(now)), derUtcTime(utcTime(until)));

        java.security.interfaces.RSAPublicKey pub =
                (java.security.interfaces.RSAPublicKey) kp.getPublic();
        byte[] rsaPub = seq(derInteger(pub.getModulus()), derInteger(pub.getPublicExponent()));
        byte[] spki = seq(algRsa, derBitString(rsaPub));

        byte[] version = tlv(0xA0, derInteger(2)); // [0] EXPLICIT INTEGER 2 (v3)
        byte[] tbs = seq(version, derInteger(serial), algSha256Rsa, name, validity, name, spki);

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(kp.getPrivate());
        sig.update(tbs);
        byte[] sigBytes = sig.sign();
        return seq(tbs, algSha256Rsa, derBitString(sigBytes));
    }

    // ================= Base64 (implementasi sendiri; java.util.Base64 butuh API 26+) =================

    private static final char[] B64 =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

    private static String base64(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < data.length; i += 3) {
            int b0 = data[i] & 0xFF;
            int b1 = (i + 1 < data.length) ? data[i + 1] & 0xFF : 0;
            int b2 = (i + 2 < data.length) ? data[i + 2] & 0xFF : 0;
            sb.append(B64[b0 >> 2]);
            sb.append(B64[((b0 & 0x03) << 4) | (b1 >> 4)]);
            sb.append((i + 1 < data.length) ? B64[((b1 & 0x0F) << 2) | (b2 >> 6)] : '=');
            sb.append((i + 2 < data.length) ? B64[b2 & 0x3F] : '=');
        }
        return sb.toString();
    }

    // ================= JAR v1 =================

    /** Tulis satu baris manifest dengan wrapping 70 byte (kelanjutan diawali spasi). */
    private static void manifestLine(StringBuilder sb, String line) {
        byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= 70) {
            sb.append(line).append("\r\n");
            return;
        }
        // Bungkus per byte agar tidak memotong karakter UTF-8 di tengah.
        int pos = 0;
        boolean first = true;
        while (pos < bytes.length) {
            int limit = first ? 70 : 69; // baris lanjutan diawali 1 spasi
            int take = Math.min(limit, bytes.length - pos);
            // Mundur bila memotong sekuens UTF-8.
            while (take > 0 && (bytes[pos + take - 1] & 0xC0) == 0x80) take--;
            if (take <= 0) take = Math.min(limit, bytes.length - pos);
            if (!first) sb.append(' ');
            sb.append(new String(bytes, pos, take, StandardCharsets.UTF_8));
            sb.append("\r\n");
            pos += take;
            first = false;
        }
    }

    private static byte[] sha256(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }

    /**
     * Tambah signature JAR v1 ke APK tanpa signature.
     * Output: APK + META-INF/MANIFEST.MF, META-INF/CERT.SF, META-INF/CERT.RSA.
     */
    public static void signJarV1(File unsignedApk, File outApk, KeyMaterial km) throws Exception {
        List<ApkRebuilder.EntryData> entries = ApkRebuilder.readAllEntries(unsignedApk);

        // MANIFEST.MF
        StringBuilder mf = new StringBuilder();
        mf.append("Manifest-Version: 1.0\r\n");
        mf.append("Created-By: Modding Tools IL2CPP Patcher 1.0\r\n\r\n");
        List<String> sectionTexts = new ArrayList<String>();
        for (ApkRebuilder.EntryData ed : entries) {
            if (ed.name.startsWith("META-INF/")) continue;
            StringBuilder sec = new StringBuilder();
            manifestLine(sec, "Name: " + ed.name);
            manifestLine(sec, "SHA-256-Digest: " + base64(sha256(ed.data)));
            sec.append("\r\n");
            sectionTexts.add(sec.toString());
            mf.append(sec);
        }
        byte[] mfBytes = mf.toString().getBytes(StandardCharsets.UTF_8);

        // CERT.SF
        StringBuilder sf = new StringBuilder();
        sf.append("Signature-Version: 1.0\r\n");
        sf.append("SHA-256-Digest-Manifest: ").append(base64(sha256(mfBytes))).append("\r\n");
        sf.append("Created-By: Modding Tools IL2CPP Patcher 1.0\r\n\r\n");
        for (String sec : sectionTexts) {
            // Nama section diambil dari baris pertama (Name: ...) — tulis ulang
            // dengan digest atas section manifest yang persis sama.
            String nameLine = sec.substring(0, sec.indexOf("\r\n"));
            // Hapus wrapping bila ada (nama panjang): gabungkan baris lanjutan.
            StringBuilder name = new StringBuilder();
            String[] lines = sec.split("\r\n");
            for (String ln : lines) {
                if (ln.startsWith(" ")) name.append(ln.substring(1));
                else if (ln.startsWith("Name: ")) name.append(ln.substring(6));
                else break;
            }
            manifestLine(sf, "Name: " + name.toString());
            manifestLine(sf, "SHA-256-Digest: "
                    + base64(sha256(sec.getBytes(StandardCharsets.UTF_8))));
            sf.append("\r\n");
        }
        byte[] sfBytes = sf.toString().getBytes(StandardCharsets.UTF_8);

        // CERT.RSA (PKCS#7 SignedData, tanpa authenticated attributes)
        byte[] pkcs7 = buildPkcs7(sfBytes, km);

        List<ApkRebuilder.EntryData> out = new ArrayList<ApkRebuilder.EntryData>();
        out.add(makeStoredEntry("META-INF/MANIFEST.MF", mfBytes));
        out.add(makeStoredEntry("META-INF/CERT.SF", sfBytes));
        out.add(makeStoredEntry("META-INF/CERT.RSA", pkcs7));
        out.addAll(entries);
        ApkRebuilder.writeApk(outApk, out);
    }

    private static ApkRebuilder.EntryData makeStoredEntry(String name, byte[] data) {
        ApkRebuilder.EntryData ed = new ApkRebuilder.EntryData();
        ed.name = name;
        ed.method = 0; // STORED
        // Waktu tetap (2020-01-01) supaya dua build dari input sama hasilnya byte-identik.
        ed.time = 1577836800000L;
        ed.data = data;
        return ed;
    }

    private static byte[] buildPkcs7(byte[] contentToSign, KeyMaterial km) throws Exception {
        byte[] algSha256 = seq(derOid(new int[]{2, 16, 840, 1, 101, 3, 4, 2, 1}), derNull());
        byte[] algRsa = seq(derOid(new int[]{1, 2, 840, 113549, 1, 1, 1}), derNull());
        byte[] contentInfoData = seq(derOid(new int[]{1, 2, 840, 113549, 1, 7, 1}));

        byte[] issuer = km.certificate.getIssuerX500Principal().getEncoded();
        byte[] issuerAndSerial = seq(issuer, derInteger(km.certificate.getSerialNumber()));

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(km.privateKey);
        sig.update(contentToSign);
        byte[] sigBytes = sig.sign();

        byte[] signerInfo = seq(
                derInteger(1),
                issuerAndSerial,
                algSha256,
                algRsa,
                derOctetString(sigBytes));
        byte[] certs = tlv(0xA0, km.certDer); // [0] IMPLICIT certificates
        byte[] signedData = seq(
                derInteger(1),
                set(algSha256),
                contentInfoData,
                certs,
                set(signerInfo));
        return seq(
                derOid(new int[]{1, 2, 840, 113549, 1, 7, 2}),
                tlv(0xA0, signedData));
    }

    // ================= APK Signature Scheme v2 =================

    private static void le32(ByteArrayOutputStream o, long v) {
        o.write((int) (v & 0xFF));
        o.write((int) ((v >> 8) & 0xFF));
        o.write((int) ((v >> 16) & 0xFF));
        o.write((int) ((v >> 24) & 0xFF));
    }

    private static void le64(ByteArrayOutputStream o, long v) {
        for (int i = 0; i < 8; i++) o.write((int) ((v >> (8 * i)) & 0xFF));
    }

    private static byte[] lp(byte[] data) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        le32(o, data.length);
        o.write(data, 0, data.length);
        return o.toByteArray();
    }

    private static long readLe32(byte[] d, int off) {
        return (d[off] & 0xFFL) | ((d[off + 1] & 0xFFL) << 8)
                | ((d[off + 2] & 0xFFL) << 16) | ((d[off + 3] & 0xFFL) << 24);
    }

    private static long readLe64(byte[] d, int off) {
        long v = 0;
        for (int i = 0; i < 8; i++) v |= (d[off + i] & 0xFFL) << (8 * i);
        return v;
    }

    /** Cari EOCD (End Of Central Directory). Return offset, atau -1. */
    static int findEocd(byte[] apk) {
        int min = Math.max(0, apk.length - 65557);
        for (int i = apk.length - 22; i >= min; i--) {
            if (apk[i] == 0x50 && apk[i + 1] == 0x4B && apk[i + 2] == 0x05 && apk[i + 3] == 0x06) {
                int commentLen = (apk[i + 20] & 0xFF) | ((apk[i + 21] & 0xFF) << 8);
                if (i + 22 + commentLen == apk.length) return i;
            }
        }
        return -1;
    }

    /** Digest v2: chunk 1 MiB per section, 0xA5 per chunk, 0x5A final. */
    static byte[] computeV2Digest(byte[] before, byte[] cd, byte[] eocd) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        List<byte[]> chunkDigests = new ArrayList<byte[]>();
        byte[][] sections = new byte[][]{before, cd, eocd};
        for (byte[] section : sections) {
            int pos = 0;
            while (pos < section.length) {
                int len = Math.min(1024 * 1024, section.length - pos);
                md.reset();
                md.update((byte) 0xA5);
                byte[] lenBytes = new byte[]{
                        (byte) (len & 0xFF), (byte) ((len >> 8) & 0xFF),
                        (byte) ((len >> 16) & 0xFF), (byte) ((len >> 24) & 0xFF)};
                md.update(lenBytes);
                md.update(section, pos, len);
                chunkDigests.add(md.digest());
                pos += len;
            }
        }
        // Bagian kosong (mis. EOCD tanpa komentar tetap ada 22 byte) selalu punya >=1 chunk
        // bila panjang > 0; bila sebuah section kosong, ia menyumbang 0 chunk — sesuai spek.
        md.reset();
        md.update((byte) 0x5A);
        int total = chunkDigests.size();
        md.update(new byte[]{(byte) (total & 0xFF), (byte) ((total >> 8) & 0xFF),
                (byte) ((total >> 16) & 0xFF), (byte) ((total >> 24) & 0xFF)});
        for (byte[] cdg : chunkDigests) md.update(cdg);
        return md.digest();
    }

    /** Bangun APK Signing Block v2 lengkap (termasuk size + magic). */
    private static byte[] buildV2Block(byte[] digest, byte[] certDer, byte[] signature,
                                       byte[] publicKeySpki) {
        // digest entry: lp( alg(4) + digestLen(4) + digest )
        // alg = ID signature (0x0103), sesuai apksig — lihat komentar konstanta.
        ByteArrayOutputStream digestEntry = new ByteArrayOutputStream();
        le32(digestEntry, ALG_RSA_SHA256);
        le32(digestEntry, digest.length);
        digestEntry.write(digest, 0, digest.length);
        byte[] digestsSeq = lp(lp(digestEntry.toByteArray()));

        byte[] certsSeq = lp(lp(certDer));
        byte[] attrs = lp(new byte[0]); // additional attributes: kosong
        byte[] signedDataContent = concat(digestsSeq, certsSeq, attrs);
        byte[] signedData = lp(signedDataContent);

        ByteArrayOutputStream sigEntry = new ByteArrayOutputStream();
        le32(sigEntry, ALG_RSA_SHA256);
        le32(sigEntry, signature.length);
        sigEntry.write(signature, 0, signature.length);
        byte[] signaturesSeq = lp(lp(sigEntry.toByteArray()));

        // Field public key: apksigner mengharuskan kunci publik (SPKI DER),
        // bukan kosong — verifier-nya gagal parse bila kosong.
        byte[] publicKey = lp(publicKeySpki);
        byte[] signer = concat(signedData, signaturesSeq, publicKey);
        byte[] signersSeq = lp(lp(signer));
        byte[] v2Value = signersSeq;

        ByteArrayOutputStream pair = new ByteArrayOutputStream();
        // PERHATIAN: panjang pair di APK Signing Block adalah uint64 (8 byte),
        // BUKAN uint32 — ini yang membuat apksigner menolak blok v2 bila salah.
        le64(pair, 4 + v2Value.length); // panjang pair (id + value)
        le32(pair, V2_BLOCK_ID);
        pair.write(v2Value, 0, v2Value.length);
        byte[] pairBytes = pair.toByteArray();

        long blockSize = pairBytes.length + 8 + 16; // pairs + trailing size + magic
        ByteArrayOutputStream block = new ByteArrayOutputStream();
        le64(block, blockSize);
        block.write(pairBytes, 0, pairBytes.length);
        le64(block, blockSize);
        block.write("APK Sig Block 42".getBytes(StandardCharsets.US_ASCII), 0, 16);
        return block.toByteArray();
    }

    /** Tambah signature v2 ke APK yang sudah punya v1. */
    public static void signApkV2(File v1Apk, File outApk, KeyMaterial km) throws Exception {
        byte[] apk = ZipUtil.readFile(v1Apk);
        int eocdOff = findEocd(apk);
        if (eocdOff < 0) throw new IOException("EOCD tidak ditemukan di APK");
        long cdOffset = readLe32(apk, eocdOff + 16);
        long cdSize = readLe32(apk, eocdOff + 12);
        if (cdOffset < 0 || cdOffset + cdSize > apk.length) {
            throw new IOException("Central directory di luar file");
        }
        byte[] before = new byte[(int) cdOffset];
        System.arraycopy(apk, 0, before, 0, before.length);
        byte[] cd = new byte[(int) cdSize];
        System.arraycopy(apk, (int) cdOffset, cd, 0, cd.length);
        byte[] eocd = new byte[apk.length - eocdOff];
        System.arraycopy(apk, eocdOff, eocd, 0, eocd.length);

        // Ukuran blok dulu (signature RSA 2048 selalu 256 byte) agar EOCD
        // FINAL bisa berisi CD offset baru. Tapi DIGEST dihitung dari EOCD
        // ASLI (v1 APK, CD offset lama) — verifier merekonstruksi EOCD
        // dengan CD offset = blockStart (offset CD sebelum blok disisipkan),
        // jadi digest harus memakai EOCD asli, bukan yang ter-adjust.
        byte[] dummySig = new byte[256];
        byte[] spki = km.certificate.getPublicKey().getEncoded();
        byte[] dummyBlock = buildV2Block(new byte[32], km.certDer, dummySig, spki);
        long blockSize = dummyBlock.length;

        byte[] adjEocd = eocd.clone();
        long newCdOffset = cdOffset + blockSize;
        adjEocd[16] = (byte) (newCdOffset & 0xFF);
        adjEocd[17] = (byte) ((newCdOffset >> 8) & 0xFF);
        adjEocd[18] = (byte) ((newCdOffset >> 16) & 0xFF);
        adjEocd[19] = (byte) ((newCdOffset >> 24) & 0xFF);

        byte[] digest = computeV2Digest(before, cd, eocd); // EOCD ASLI

        // signedData = isi yang sama dengan yang ada di blok (tanpa prefix panjang luar)
        ByteArrayOutputStream digestEntry = new ByteArrayOutputStream();
        le32(digestEntry, ALG_RSA_SHA256);
        le32(digestEntry, digest.length);
        digestEntry.write(digest, 0, digest.length);
        byte[] digestsSeq = lp(lp(digestEntry.toByteArray()));
        byte[] certsSeq = lp(lp(km.certDer));
        byte[] attrs = lp(new byte[0]);
        byte[] signedDataContent = concat(digestsSeq, certsSeq, attrs);

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(km.privateKey);
        sig.update(signedDataContent);
        byte[] sigBytes = sig.sign();

        byte[] block = buildV2Block(digest, km.certDer, sigBytes, spki);
        if (block.length != blockSize) {
            throw new IOException("Ukuran signing block berubah saat sign: " + block.length + " vs " + blockSize);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(before);
        out.write(block);
        out.write(cd);
        out.write(adjEocd);
        ZipUtil.writeFile(outApk, out.toByteArray());
    }

    /** v1 lalu v2. */
    public static void signApk(File unsignedApk, File signedApk, File keyDir) throws Exception {
        KeyMaterial km = getOrCreateKey(keyDir);
        File tmp = new File(signedApk.getParentFile(), signedApk.getName() + ".v1tmp");
        try {
            signJarV1(unsignedApk, tmp, km);
            signApkV2(tmp, signedApk, km);
        } finally {
            tmp.delete();
        }
    }

    // ================= APK Signing Block generik (v2/v3) — v1.5 =================
    // Dipakai signApkV3 (dan verify v3/v4): pair v3 disisipkan ke blok yang
    // sudah ada (mempertahankan pair v2), bukan membangun blok baru.

    private static class Pair {
        long id;
        byte[] value;
    }

    private static class Sections {
        byte[] before;
        byte[] cd;
        byte[] eocd;
        long blockStart; // -1 bila tidak ada signing block
        List<Pair> pairs = new ArrayList<Pair>();
    }

    private static Sections parseSections(byte[] apk) throws IOException {
        int eocdOff = findEocd(apk);
        if (eocdOff < 0) throw new IOException("EOCD tidak ditemukan di APK");
        long cdOffset = readLe32(apk, eocdOff + 16);
        long cdSize = readLe32(apk, eocdOff + 12);
        if (cdOffset < 0 || cdOffset + cdSize > apk.length) {
            throw new IOException("Central directory di luar file");
        }
        Sections s = new Sections();
        s.cd = new byte[(int) cdSize];
        System.arraycopy(apk, (int) cdOffset, s.cd, 0, s.cd.length);
        s.eocd = new byte[apk.length - eocdOff];
        System.arraycopy(apk, eocdOff, s.eocd, 0, s.eocd.length);
        s.blockStart = -1;
        if (cdOffset >= 24) {
            String magic = new String(apk, (int) cdOffset - 16, 16, StandardCharsets.US_ASCII);
            if ("APK Sig Block 42".equals(magic)) {
                long blockSize = readLe64(apk, (int) cdOffset - 24);
                long blockStart = cdOffset - blockSize - 8;
                if (blockStart >= 0 && readLe64(apk, (int) blockStart) == blockSize) {
                    s.blockStart = blockStart;
                    int pos = (int) blockStart + 8;
                    int end = (int) cdOffset - 24;
                    while (pos + 8 <= end) {
                        long pairLen = readLe64(apk, pos);
                        if (pairLen < 4 || pos + 8 + pairLen > end + 8) break;
                        Pair p = new Pair();
                        p.id = readLe32(apk, pos + 8);
                        p.value = new byte[(int) pairLen - 4];
                        System.arraycopy(apk, pos + 12, p.value, 0, p.value.length);
                        s.pairs.add(p);
                        pos += 8 + (int) pairLen;
                    }
                }
            }
        }
        int beforeLen = (s.blockStart >= 0) ? (int) s.blockStart : (int) cdOffset;
        s.before = new byte[beforeLen];
        System.arraycopy(apk, 0, s.before, 0, beforeLen);
        return s;
    }

    /** Digest untuk signing block: EOCD direkonstruksi dengan CD offset = blockStart. */
    private static byte[] computeDigestForBlock(Sections s) throws Exception {
        byte[] eocdAdj = s.eocd.clone();
        long cdOffForDigest = (s.blockStart >= 0) ? s.blockStart : readLe32(s.eocd, 16);
        eocdAdj[16] = (byte) (cdOffForDigest & 0xFF);
        eocdAdj[17] = (byte) ((cdOffForDigest >> 8) & 0xFF);
        eocdAdj[18] = (byte) ((cdOffForDigest >> 16) & 0xFF);
        eocdAdj[19] = (byte) ((cdOffForDigest >> 24) & 0xFF);
        return computeV2Digest(s.before, s.cd, eocdAdj);
    }

    private static byte[] buildSigningBlock(List<Pair> pairs) {
        ByteArrayOutputStream pairsBuf = new ByteArrayOutputStream();
        for (Pair p : pairs) {
            le64(pairsBuf, 4 + p.value.length);
            le32(pairsBuf, p.id);
            pairsBuf.write(p.value, 0, p.value.length);
        }
        byte[] pairBytes = pairsBuf.toByteArray();
        long blockSize = pairBytes.length + 8 + 16;
        ByteArrayOutputStream block = new ByteArrayOutputStream();
        le64(block, blockSize);
        block.write(pairBytes, 0, pairBytes.length);
        le64(block, blockSize);
        block.write("APK Sig Block 42".getBytes(StandardCharsets.US_ASCII), 0, 16);
        return block.toByteArray();
    }

    /** Sisipkan/ganti satu pair di signing block; kembalikan bytes APK baru. */
    private static byte[] insertPair(byte[] apk, long id, byte[] value) throws Exception {
        Sections s = parseSections(apk);
        List<Pair> pairs = new ArrayList<Pair>(s.pairs);
        boolean replaced = false;
        for (Pair p : pairs) {
            if (p.id == id) { p.value = value; replaced = true; }
        }
        if (!replaced) {
            Pair p = new Pair();
            p.id = id;
            p.value = value;
            pairs.add(p);
        }
        byte[] block = buildSigningBlock(pairs);
        long newCdOffset = s.before.length + block.length;
        byte[] adjEocd = s.eocd.clone();
        adjEocd[16] = (byte) (newCdOffset & 0xFF);
        adjEocd[17] = (byte) ((newCdOffset >> 8) & 0xFF);
        adjEocd[18] = (byte) ((newCdOffset >> 16) & 0xFF);
        adjEocd[19] = (byte) ((newCdOffset >> 24) & 0xFF);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(s.before);
        out.write(block);
        out.write(s.cd);
        out.write(adjEocd);
        return out.toByteArray();
    }

    private static byte[] buildDigestsSeq(byte[] digest) {
        ByteArrayOutputStream entry = new ByteArrayOutputStream();
        le32(entry, ALG_RSA_SHA256);
        le32(entry, digest.length);
        entry.write(digest, 0, digest.length);
        return lp(lp(entry.toByteArray()));
    }

    private static byte[] buildCertsSeq(byte[] certDer) {
        return lp(lp(certDer));
    }

    /**
     * Nilai signer v3.
     * PERHATIAN (bug Split Converter v1.0, ditemukan dari blok apksigner
     * resmi): minSDK/maxSDK muncul DUA kali — sekali DI DALAM signed-data
     * (yang ditandatangani), dan sekali DI LUAR signed-data, di signer,
     * setelah signed-data dan sebelum signatures. Tanpa pasangan luar ini,
     * apksigner membaca panjang signatures (268) sebagai minSDK dan panjang
     * entry (264) sebagai maxSDK ("Invalid SDK Version ... minSdkVersion 268
     * maxSdkVersion 264"). Signer v3 = signed-data + min + max +
     * signatures + public-key.
     */
    private static byte[] buildV3Value(byte[] digest, byte[] certDer, byte[] signature,
                                       byte[] spki, int minSdk, int maxSdk) {
        byte[] digestsSeq = buildDigestsSeq(digest);
        byte[] certsSeq = buildCertsSeq(certDer);
        ByteArrayOutputStream sdContent = new ByteArrayOutputStream();
        sdContent.write(digestsSeq, 0, digestsSeq.length);
        sdContent.write(certsSeq, 0, certsSeq.length);
        le32(sdContent, minSdk);
        le32(sdContent, maxSdk);
        sdContent.write(lp(new byte[0]), 0, lp(new byte[0]).length);
        byte[] signedData = lp(sdContent.toByteArray());
        ByteArrayOutputStream sigEntry = new ByteArrayOutputStream();
        le32(sigEntry, ALG_RSA_SHA256);
        le32(sigEntry, signature.length);
        sigEntry.write(signature, 0, signature.length);
        byte[] signaturesSeq = lp(lp(sigEntry.toByteArray()));
        byte[] publicKey = lp(spki);
        ByteArrayOutputStream signerBuf = new ByteArrayOutputStream();
        signerBuf.write(signedData, 0, signedData.length);
        le32(signerBuf, minSdk);
        le32(signerBuf, maxSdk);
        signerBuf.write(signaturesSeq, 0, signaturesSeq.length);
        signerBuf.write(publicKey, 0, publicKey.length);
        byte[] signer = signerBuf.toByteArray();
        return lp(lp(signer));
    }

    private static byte[] signData(KeyMaterial km, byte[] data) throws Exception {
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(km.privateKey);
        sig.update(data);
        return sig.sign();
    }

    /** Tambah signature v3 ke APK (pair v2 yang sudah ada dipertahankan). */
    public static void signApkV3(File inApk, File outApk, KeyMaterial km) throws Exception {
        byte[] apk = ZipUtil.readFile(inApk);
        Sections s = parseSections(apk);
        byte[] digest = computeDigestForBlock(s);
        ByteArrayOutputStream sdContent = new ByteArrayOutputStream();
        byte[] digestsSeq = buildDigestsSeq(digest);
        byte[] certsSeq = buildCertsSeq(km.certDer);
        sdContent.write(digestsSeq, 0, digestsSeq.length);
        sdContent.write(certsSeq, 0, certsSeq.length);
        le32(sdContent, V3_MIN_SDK);
        le32(sdContent, V3_MAX_SDK);
        sdContent.write(lp(new byte[0]), 0, lp(new byte[0]).length);
        byte[] sigBytes = signData(km, sdContent.toByteArray());
        byte[] spki = km.certificate.getPublicKey().getEncoded();
        byte[] value = buildV3Value(digest, km.certDer, sigBytes, spki, V3_MIN_SDK, V3_MAX_SDK);
        ZipUtil.writeFile(outApk, insertPair(apk, V3_BLOCK_ID, value));
    }

    // ================= APK Signature Scheme v4 (.idsig) — v1.5 =================

    public static class VerityResult {
        public byte[] rootHash;
        public byte[] tree; // level teratas dulu, level blok APK terakhir
    }

    /** Merkle tree fs-verity SHA-256, blok 4096, tanpa salt. */
    public static VerityResult buildVerityTree(byte[] apkBytes) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        List<byte[]> levels = new ArrayList<byte[]>(); // bawah dulu
        byte[] levelInput = apkBytes;
        boolean firstLevel = true;
        while (true) {
            List<byte[]> hashes = new ArrayList<byte[]>();
            if (firstLevel) {
                int nBlocks = (levelInput.length + 4095) / 4096;
                for (int i = 0; i < nBlocks; i++) {
                    int off = i * 4096;
                    int len = Math.min(4096, levelInput.length - off);
                    byte[] block = new byte[4096];
                    System.arraycopy(levelInput, off, block, 0, len);
                    hashes.add(md.digest(block));
                }
                firstLevel = false;
            } else {
                int nPages = levelInput.length / 4096;
                for (int i = 0; i < nPages; i++) {
                    byte[] page = new byte[4096];
                    System.arraycopy(levelInput, i * 4096, page, 0, 4096);
                    hashes.add(md.digest(page));
                }
            }
            int nPagesOut = (hashes.size() * 32 + 4095) / 4096;
            byte[] levelBytes = new byte[nPagesOut * 4096];
            for (int i = 0; i < hashes.size(); i++) {
                System.arraycopy(hashes.get(i), 0, levelBytes, i * 32, 32);
            }
            levels.add(levelBytes);
            if (levelBytes.length == 4096) break;
            levelInput = levelBytes;
        }
        VerityResult vr = new VerityResult();
        byte[] top = levels.get(levels.size() - 1);
        vr.rootHash = md.digest(top);
        ByteArrayOutputStream tree = new ByteArrayOutputStream();
        for (int i = levels.size() - 1; i >= 0; i--) {
            tree.write(levels.get(i), 0, levels.get(i).length);
        }
        vr.tree = tree.toByteArray();
        return vr;
    }

    /**
     * Tulis file .idsig v4 untuk APK yang sudah ditandatangani v2/v3.
     * apkDigest = digest dari blok v3 bila ada, bila tidak dari v2.
     */
    public static void signApkV4(File signedApk, File idsigOut, KeyMaterial km, byte[] apkDigest)
            throws Exception {
        byte[] apkBytes = ZipUtil.readFile(signedApk);
        VerityResult vt = buildVerityTree(apkBytes);
        byte[] empty = new byte[0];
        byte[] spki = km.certificate.getPublicKey().getEncoded();

        // hashing_info.bytes
        ByteArrayOutputStream hi = new ByteArrayOutputStream();
        le32(hi, 1); // SHA-256
        hi.write(12); // log2_blocksize = 12 (4096)
        hi.write(lp(empty), 0, lp(empty).length); // salt kosong
        hi.write(lp(vt.rootHash), 0, lp(vt.rootHash).length);
        byte[] hashingInfo = hi.toByteArray();

        // V4DataForSigning
        int signedSize = 4 + 8 + 4 + 1
                + (4 + 0) + (4 + vt.rootHash.length)
                + (4 + apkDigest.length) + (4 + km.certDer.length) + (4 + 0);
        ByteArrayOutputStream sd = new ByteArrayOutputStream();
        le32(sd, signedSize);
        le64(sd, apkBytes.length);
        le32(sd, 1);
        sd.write(12);
        sd.write(lp(empty), 0, lp(empty).length);
        sd.write(lp(vt.rootHash), 0, lp(vt.rootHash).length);
        sd.write(lp(apkDigest), 0, lp(apkDigest).length);
        sd.write(lp(km.certDer), 0, lp(km.certDer).length);
        sd.write(lp(empty), 0, lp(empty).length);
        byte[] signedData = sd.toByteArray();
        if (signedData.length != signedSize) {
            throw new IOException("Ukuran V4DataForSigning tidak konsisten: "
                    + signedData.length + " vs " + signedSize);
        }
        byte[] sigBytes = signData(km, signedData);

        // signing_info.bytes
        ByteArrayOutputStream si = new ByteArrayOutputStream();
        si.write(lp(apkDigest), 0, lp(apkDigest).length);
        si.write(lp(km.certDer), 0, lp(km.certDer).length);
        si.write(lp(empty), 0, lp(empty).length); // additional_data kosong
        si.write(lp(spki), 0, lp(spki).length);
        le32(si, ALG_RSA_SHA256);
        si.write(lp(sigBytes), 0, lp(sigBytes).length);
        byte[] signingInfo = si.toByteArray();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        le32(out, 2); // version 2
        out.write(lp(hashingInfo), 0, lp(hashingInfo).length);
        out.write(lp(signingInfo), 0, lp(signingInfo).length);
        out.write(lp(vt.tree), 0, lp(vt.tree).length);
        ZipUtil.writeFile(idsigOut, out.toByteArray());
    }

    // ================= sign gabungan V1-V4 — v1.5 =================

    /** Sign gabungan dengan opsi skema + callback progres per tahap (boleh null). */
    public static SignResult signApkWithOptions(File unsignedApk, File outApk, File keyDir,
                                                SignOptions opts, File idsigOut) throws Exception {
        return signApkWithOptions(unsignedApk, outApk, keyDir, opts, idsigOut, null);
    }

    public static SignResult signApkWithOptions(File unsignedApk, File outApk, File keyDir,
                                                SignOptions opts, File idsigOut,
                                                SignProgressListener listener) throws Exception {
        SignResult res = new SignResult();
        KeyMaterial km = getOrCreateKey(keyDir);
        StringBuilder details = new StringBuilder();
        boolean v4 = opts.v4;
        boolean v2 = opts.v2;
        boolean v3 = opts.v3;
        boolean v1 = opts.v1;
        if (v4 && !v2 && !v3) {
            v2 = true;
            details.append("V4 butuh V2/V3 — V2 diaktifkan otomatis. ");
        }
        // Tahap efektif (untuk progres): hanya skema yang benar-benar dijalankan.
        int totalStages = (v1 ? 1 : 0) + (v2 ? 1 : 0) + (v3 ? 1 : 0) + (v4 ? 1 : 0);
        int doneStages = 0;
        File cur = unsignedApk;
        File tmp1 = new File(outApk.getParentFile(), outApk.getName() + ".t1");
        File tmp2 = new File(outApk.getParentFile(), outApk.getName() + ".t2");
        try {
            if (v1) {
                signJarV1(cur, tmp1, km);
                cur = tmp1;
                res.v1 = true;
                doneStages++;
                if (listener != null) listener.onStage("V1", doneStages, totalStages);
                details.append("V1 OK. ");
            }
            if (v2) {
                File dst = v3 ? tmp2 : outApk;
                signApkV2(cur, dst, km);
                cur = dst;
                res.v2 = true;
                doneStages++;
                if (listener != null) listener.onStage("V2", doneStages, totalStages);
                details.append("V2 OK. ");
            }
            if (v3) {
                signApkV3(cur, outApk, km);
                cur = outApk;
                res.v3 = true;
                doneStages++;
                if (listener != null) listener.onStage("V3", doneStages, totalStages);
                details.append("V3 OK. ");
            }
            if (!v1 && !v2 && !v3) {
                // Tidak ditandatangani: salin apa adanya.
                ZipUtil.writeFile(outApk, ZipUtil.readFile(unsignedApk));
                details.append("Tidak ditandatangani (sesuai pilihan). ");
            } else if (cur != outApk) {
                // v1 saja sudah menulis ke outApk? Tidak — v1 menulis ke
                // tmp1; bila cur masih tmp, salin ke outApk.
                if (cur.equals(tmp1)) {
                    ZipUtil.writeFile(outApk, ZipUtil.readFile(tmp1));
                }
            }
            if (v4) {
                byte[] digest = extractDigest(outApk, V3_BLOCK_ID);
                if (digest == null) digest = extractDigest(outApk, V2_BLOCK_ID);
                if (digest == null) throw new IOException("Digest v2/v3 tidak ditemukan untuk V4");
                res.apkDigest = digest;
                signApkV4(outApk, idsigOut, km, digest);
                res.v4 = true;
                res.idsigFile = idsigOut;
                doneStages++;
                if (listener != null) listener.onStage("V4", doneStages, totalStages);
                details.append("V4 OK (.idsig ditulis). ");
            }
        } finally {
            tmp1.delete();
            tmp2.delete();
        }
        res.details = details.toString().trim();
        return res;
    }

    // ================= verifikasi v3/v4 + laporan skema — v1.5 =================

    /** Ambil digest pertama dari signer v2/v3 di APK. Null bila blok tidak ada. */
    public static byte[] extractDigest(File apkFile, long blockId) {
        try {
            byte[] apk = ZipUtil.readFile(apkFile);
            Sections s = parseSections(apk);
            for (Pair p : s.pairs) {
                if (p.id == blockId) return extractFirstDigest(p.value);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private static VerifyResult verifyBlock(File apkFile, long blockId, String label) {
        VerifyResult vr = new VerifyResult();
        try {
            byte[] apk = ZipUtil.readFile(apkFile);
            Sections s = parseSections(apk);
            if (s.blockStart < 0) { vr.details = "Tidak ada signing block"; return vr; }
            byte[] storedDigest = null;
            for (Pair p : s.pairs) {
                if (p.id == blockId) { storedDigest = extractFirstDigest(p.value); break; }
            }
            if (storedDigest == null) { vr.details = "Signer " + label + " tidak ditemukan di blok"; return vr; }
            byte[] computed = computeDigestForBlock(s);
            if (Arrays.equals(storedDigest, computed)) {
                vr.ok = true;
                vr.details = label + " OK (SHA-256 cocok), blockStart=" + s.blockStart;
            } else {
                vr.details = "Digest " + label + " TIDAK cocok dengan isi APK";
            }
            return vr;
        } catch (Exception e) {
            vr.details = "Verify gagal: " + e.getMessage();
            return vr;
        }
    }

    /** Verifikasi ulang signing block v3. */
    public static VerifyResult verifyV3Block(File apkFile) {
        return verifyBlock(apkFile, V3_BLOCK_ID, "v3");
    }

    /** Verifikasi .idsig v4: root hash cocok + apk_digest cocok + signature RSA valid. */
    public static VerifyResult verifyV4(File apkFile, File idsigFile) {
        VerifyResult vr = new VerifyResult();
        try {
            byte[] apk = ZipUtil.readFile(apkFile);
            byte[] idsig = ZipUtil.readFile(idsigFile);
            int ver = (int) readLe32(idsig, 0);
            if (ver != 2) { vr.details = "Versi .idsig bukan 2: " + ver; return vr; }
            int pos = 4;
            long hiLen = readLe32(idsig, pos); pos += 4;
            byte[] hi = Arrays.copyOfRange(idsig, pos, pos + (int) hiLen); pos += (int) hiLen;
            long siLen = readLe32(idsig, pos); pos += 4;
            byte[] si = Arrays.copyOfRange(idsig, pos, pos + (int) siLen); pos += (int) siLen;
            long treeLen = readLe32(idsig, pos); pos += 4;
            byte[] tree = Arrays.copyOfRange(idsig, pos, pos + (int) treeLen);
            // hashing_info
            int hp = 0;
            long hashAlg = readLe32(hi, hp); hp += 4;
            int log2 = hi[hp] & 0xFF; hp += 1;
            long saltLen = readLe32(hi, hp); hp += 4; hp += (int) saltLen;
            long rootLen = readLe32(hi, hp); hp += 4;
            byte[] root = Arrays.copyOfRange(hi, hp, hp + (int) rootLen);
            if (hashAlg != 1 || log2 != 12) { vr.details = "hashing_info tidak dikenal"; return vr; }
            VerityResult vt = buildVerityTree(apk);
            if (!Arrays.equals(root, vt.rootHash)) { vr.details = "Root hash v4 TIDAK cocok"; return vr; }
            if (!Arrays.equals(tree, vt.tree)) { vr.details = "Merkle tree v4 TIDAK cocok"; return vr; }
            // signing_info
            int sp = 0;
            long dLen = readLe32(si, sp); sp += 4;
            byte[] apkDigest = Arrays.copyOfRange(si, sp, sp + (int) dLen); sp += (int) dLen;
            long cLen = readLe32(si, sp); sp += 4;
            byte[] certDer = Arrays.copyOfRange(si, sp, sp + (int) cLen); sp += (int) cLen;
            long aLen = readLe32(si, sp); sp += 4;
            byte[] additional = Arrays.copyOfRange(si, sp, sp + (int) aLen); sp += (int) aLen;
            long pkLen = readLe32(si, sp); sp += 4;
            byte[] spki = Arrays.copyOfRange(si, sp, sp + (int) pkLen); sp += (int) pkLen;
            long sigAlg = readLe32(si, sp); sp += 4;
            long sLen = readLe32(si, sp); sp += 4;
            byte[] sigBytes = Arrays.copyOfRange(si, sp, sp + (int) sLen);
            if (sigAlg != ALG_RSA_SHA256) { vr.details = "Algoritma signature v4 bukan 0x0103"; return vr; }
            byte[] expectedDigest = extractDigest(apkFile, V3_BLOCK_ID);
            if (expectedDigest == null) expectedDigest = extractDigest(apkFile, V2_BLOCK_ID);
            if (expectedDigest == null || !Arrays.equals(apkDigest, expectedDigest)) {
                vr.details = "apk_digest v4 tidak cocok dengan blok v2/v3";
                return vr;
            }
            // Rekonstruksi V4DataForSigning dan verifikasi RSA.
            byte[] empty = new byte[0];
            int signedSize = 4 + 8 + 4 + 1
                    + (4 + 0) + (4 + root.length)
                    + (4 + apkDigest.length) + (4 + certDer.length) + (4 + additional.length);
            ByteArrayOutputStream sd = new ByteArrayOutputStream();
            le32(sd, signedSize);
            le64(sd, apk.length);
            le32(sd, 1);
            sd.write(12);
            sd.write(lp(empty), 0, lp(empty).length);
            sd.write(lp(root), 0, lp(root).length);
            sd.write(lp(apkDigest), 0, lp(apkDigest).length);
            sd.write(lp(certDer), 0, lp(certDer).length);
            sd.write(lp(additional), 0, lp(additional).length);
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            X509Certificate cert = (X509Certificate) cf.generateCertificate(
                    new java.io.ByteArrayInputStream(certDer));
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(cert.getPublicKey());
            sig.update(sd.toByteArray());
            if (!sig.verify(sigBytes)) { vr.details = "Signature RSA v4 TIDAK valid"; return vr; }
            vr.ok = true;
            vr.details = "v4 OK (root hash + tree + apk_digest + signature RSA cocok)";
            return vr;
        } catch (Exception e) {
            vr.details = "Verify v4 gagal: " + e.getMessage();
            return vr;
        }
    }

    /**
     * Laporan skema yang terdeteksi di APK hasil sign: v1 (entry META-INF
     * ada), v2/v3 (digest blok terverifikasi), v4 (file .idsig ada +
     * terverifikasi). Dipakai doSign() untuk info hasil.
     * CATATAN: apksigner 0.9 melaporkan v1=false begitu ada blok v2/v3
     * (quirk — jarsigner menyatakan "jar verified"); karena itu v1 di
     * sini dideteksi dari keberadaan entry META-INF, bukan dari apksigner.
     * v4 juga dilaporkan false oleh apksigner 0.9 bahkan untuk .idsig
     * buatannya sendiri — di sini diverifikasi manual (verifyV4).
     */
    public static SchemeReport verifySchemes(File apkFile, File idsigFile) {
        SchemeReport rep = new SchemeReport();
        try {
            List<String> names = ApkRebuilder.listEntries(apkFile);
            boolean hasManifest = false, hasSf = false, hasRsa = false;
            for (String n : names) {
                if (n.equals("META-INF/MANIFEST.MF")) hasManifest = true;
                else if (n.equals("META-INF/CERT.SF")) hasSf = true;
                else if (n.equals("META-INF/CERT.RSA")) hasRsa = true;
            }
            rep.v1 = hasManifest && hasSf && hasRsa;
        } catch (Exception ignored) {
        }
        rep.v2 = verifySigningBlock(apkFile).ok;
        rep.v3 = verifyV3Block(apkFile).ok;
        rep.v4 = idsigFile != null && idsigFile.exists() && verifyV4(apkFile, idsigFile).ok;
        StringBuilder sb = new StringBuilder();
        if (rep.v1) sb.append("v1");
        if (rep.v2) { if (sb.length() > 0) sb.append("/"); sb.append("v2"); }
        if (rep.v3) { if (sb.length() > 0) sb.append("/"); sb.append("v3"); }
        if (rep.v4) { if (sb.length() > 0) sb.append("/"); sb.append("v4"); }
        rep.details = (sb.length() == 0)
                ? "tidak ada skema terdeteksi"
                : sb.toString() + " terdeteksi";
        return rep;
    }

    /** Verifikasi ulang signing block v2: magic ada + digest cocok dengan isi file. */
    public static VerifyResult verifySigningBlock(File apkFile) {
        VerifyResult vr = new VerifyResult();
        try {
            byte[] apk = ZipUtil.readFile(apkFile);
            int eocdOff = findEocd(apk);
            if (eocdOff < 0) { vr.details = "EOCD tidak ditemukan"; return vr; }
            long cdOffset = readLe32(apk, eocdOff + 16);
            long cdSize = readLe32(apk, eocdOff + 12);
            if (cdOffset < 24) { vr.details = "Tidak ada ruang signing block sebelum CD"; return vr; }
            // 16 byte terakhir sebelum CD harus magic.
            String magic = new String(apk, (int) cdOffset - 16, 16, StandardCharsets.US_ASCII);
            if (!"APK Sig Block 42".equals(magic)) {
                vr.details = "Magic APK Sig Block tidak ditemukan sebelum CD";
                return vr;
            }
            long blockSize = readLe64(apk, (int) cdOffset - 24);
            long blockStart = cdOffset - blockSize - 8;
            if (blockStart < 0 || readLe64(apk, (int) blockStart) != blockSize) {
                vr.details = "Ukuran signing block tidak konsisten";
                return vr;
            }
            // Cari pair v2 di dalam blok. Panjang pair = uint64 (8 byte).
            int pos = (int) blockStart + 8;
            int end = (int) cdOffset - 24;
            byte[] storedDigest = null;
            while (pos + 8 <= end) {
                long pairLen = readLe64(apk, pos);
                if (pairLen < 4 || pos + 8 + pairLen > end + 8) break;
                long id = readLe32(apk, pos + 8);
                if (id == V2_BLOCK_ID) {
                    byte[] v2Value = new byte[(int) pairLen - 4];
                    System.arraycopy(apk, pos + 12, v2Value, 0, v2Value.length);
                    storedDigest = extractFirstDigest(v2Value);
                    break;
                }
                pos += 8 + (int) pairLen;
            }
            if (storedDigest == null) { vr.details = "Signer v2 tidak ditemukan di blok"; return vr; }
            byte[] before = new byte[(int) blockStart];
            System.arraycopy(apk, 0, before, 0, before.length);
            byte[] cd = new byte[(int) cdSize];
            System.arraycopy(apk, (int) cdOffset, cd, 0, cd.length);
            byte[] eocd = new byte[apk.length - eocdOff];
            System.arraycopy(apk, eocdOff, eocd, 0, eocd.length);
            // Verifier merekonstruksi EOCD dengan CD offset = blockStart
            // (offset CD sebelum blok disisipkan) sebelum menghitung digest.
            eocd[16] = (byte) (blockStart & 0xFF);
            eocd[17] = (byte) ((blockStart >> 8) & 0xFF);
            eocd[18] = (byte) ((blockStart >> 16) & 0xFF);
            eocd[19] = (byte) ((blockStart >> 24) & 0xFF);
            byte[] computed = computeV2Digest(before, cd, eocd);
            if (java.util.Arrays.equals(storedDigest, computed)) {
                vr.ok = true;
                vr.details = "v2 OK (SHA-256 cocok), blockSize=" + blockSize;
            } else {
                vr.details = "Digest v2 TIDAK cocok dengan isi APK";
            }
            return vr;
        } catch (Exception e) {
            vr.details = "Verify gagal: " + e.getMessage();
            return vr;
        }
    }

    /** Ambil digest pertama dari nilai signer v2. */
    private static byte[] extractFirstDigest(byte[] v2Value) {
        try {
            int pos = 0;
            long signersLen = readLe32(v2Value, pos); pos += 4;
            long signerLen = readLe32(v2Value, pos); pos += 4;
            int signerStart = pos;
            long signedDataLen = readLe32(v2Value, pos); pos += 4;
            int sdStart = pos;
            long digestsLen = readLe32(v2Value, pos); pos += 4;
            long entryLen = readLe32(v2Value, pos); pos += 4;
            long alg = readLe32(v2Value, pos); pos += 4;
            long digestLen = readLe32(v2Value, pos); pos += 4;
            if (alg != ALG_RSA_SHA256 || digestLen != 32) return null;
            byte[] d = new byte[32];
            System.arraycopy(v2Value, pos, d, 0, 32);
            return d;
        } catch (Exception e) {
            return null;
        }
    }
}
