import com.moddingtools.patcher.TransferCepat;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Harness host v4.20 Transfer Cepat — BUKAN bagian APK.
 * (A) server HTTP mini + klien upload round-trip di localhost
 *     (file utuh, nama unik, kode salah ditolak, /info).
 * (B) logika discovery: mergeDevices dedupe/buang diri/urut.
 * (C) riwayat: encode/decode/prepend/potong 100.
 * (D) prefs: kunci + default folder; nama file aman; kode pairing;
 *     parse alamat manual.
 * (E) wiring: manifest izin+service, drawer/Beranda/dialog di
 *     MainActivity, versi 50/4.20, string 5 bahasa.
 */
public class TransferTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) System.out.println("  OK   " + name);
        else { fails++; System.out.println("  FAIL " + name); }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), "UTF-8");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) HTTP mini round-trip via stream ==");
        // Catatan: sandbox host memblokir TCP (termasuk localhost),
        // jadi round-trip diuji lewat handleRequest stream yang sama
        // persis dipakai server socket di HP.
        File dir = new File("build/transfer-test-out");
        deleteRec(dir);
        dir.mkdirs();
        final List<String> received = new ArrayList<String>();
        TransferCepat.InfoProvider info = new TransferCepat.InfoProvider() {
            @Override public String deviceName() { return "realme XT"; }
            @Override public String code() { return "123456"; }
        };
        TransferCepat.Listener listener = new TransferCepat.Listener() {
            @Override public void onReceived(String name, long size) {
                received.add(name + ":" + size);
            }
            @Override public void onError(String msg) {
                received.add("ERR:" + msg);
            }
        };
        java.io.ByteArrayOutputStream resp = new java.io.ByteArrayOutputStream();
        TransferCepat.handleRequest(new ByteArrayInputStream(
                "GET /info HTTP/1.1\r\nHost: x\r\n\r\n".getBytes("UTF-8")),
                resp, TransferCepat.folderSink(dir), info, listener,
                TransferCepat.PORT);
        String respText = resp.toString("UTF-8");
        check(respText.contains(" 200 ")
                && "realme XT".equals(TransferCepat.parseInfoName(respText)),
                "GET /info -> nama perangkat");

        byte[] payload = new byte[200000];
        new Random(42).nextBytes(payload);
        String head = TransferCepat.buildUploadHead("192.168.1.5", "123456",
                "game.apk", payload.length);
        check(head.contains("/upload?name=game.apk")
                && head.contains(TransferCepat.CODE_HEADER + ": 123456")
                && head.contains("Content-Length: " + payload.length),
                "header upload klien benar");
        java.io.ByteArrayOutputStream req = new java.io.ByteArrayOutputStream();
        req.write(head.getBytes("UTF-8"));
        req.write(payload);
        resp.reset();
        TransferCepat.handleRequest(new ByteArrayInputStream(req.toByteArray()),
                resp, TransferCepat.folderSink(dir), info, listener,
                TransferCepat.PORT);
        check(resp.toString("UTF-8").contains(" 200 "),
                "upload kode benar -> 200");
        File got = new File(dir, "game.apk");
        check(got.exists() && got.length() == payload.length,
                "file diterima ukuran utuh");
        check(got.exists() && Arrays.equals(Files.readAllBytes(got.toPath()), payload),
                "isi file byte-identik");
        check(received.contains("game.apk:" + payload.length),
                "listener onReceived terpanggil");

        req.reset();
        req.write(TransferCepat.buildUploadHead("192.168.1.5", "999999",
                "jahat.apk", payload.length).getBytes("UTF-8"));
        req.write(payload);
        resp.reset();
        TransferCepat.handleRequest(new ByteArrayInputStream(req.toByteArray()),
                resp, TransferCepat.folderSink(dir), info, listener,
                TransferCepat.PORT);
        check(resp.toString("UTF-8").contains(" 403 "),
                "upload kode salah ditolak 403");
        check(!new File(dir, "jahat.apk").exists(),
                "file kode salah tidak disimpan");

        req.reset();
        req.write(head.getBytes("UTF-8"));
        req.write(payload);
        resp.reset();
        TransferCepat.handleRequest(new ByteArrayInputStream(req.toByteArray()),
                resp, TransferCepat.folderSink(dir), info, listener,
                TransferCepat.PORT);
        check(resp.toString("UTF-8").contains(" 200 ")
                && new File(dir, "game (1).apk").exists(),
                "nama sama -> file unik game (1).apk");

        req.reset();
        req.write(TransferCepat.buildUploadHead("192.168.1.5", "123456",
                "../etc/passwd", payload.length).getBytes("UTF-8"));
        req.write(payload);
        resp.reset();
        TransferCepat.handleRequest(new ByteArrayInputStream(req.toByteArray()),
                resp, TransferCepat.folderSink(dir), info, listener,
                TransferCepat.PORT);
        check(resp.toString("UTF-8").contains(" 200 ")
                && new File(dir, "passwd").exists(),
                "path traversal dinetralkan ke folder penerimaan");

        System.out.println("== (B) Discovery merge ==");
        List<TransferCepat.Device> in = Arrays.asList(
                new TransferCepat.Device("budi", "192.168.1.7", TransferCepat.PORT, "111111"),
                new TransferCepat.Device("Andi", "192.168.1.6", TransferCepat.PORT, "222222"),
                new TransferCepat.Device("andi-baru", "192.168.1.6", TransferCepat.PORT, "333333"),
                new TransferCepat.Device("saya", "192.168.1.5", TransferCepat.PORT, "123456"),
                new TransferCepat.Device("rusak", "", TransferCepat.PORT, ""));
        List<TransferCepat.Device> merged =
                TransferCepat.mergeDevices(in, "192.168.1.5");
        check(merged.size() == 2, "dedupe + buang diri + buang kosong = 2");
        check(merged.get(0).name.equals("andi-baru")
                && merged.get(0).code.equals("333333"),
                "entri terakhir menang, urut nama");
        check(merged.get(1).name.equals("budi"), "urutan kedua budi");
        check(TransferCepat.mergeDevices(null, null).isEmpty(),
                "null -> daftar kosong (0 perangkat)");

        System.out.println("== (C) Riwayat ==");
        List<TransferCepat.HistoryEntry> hist = new ArrayList<TransferCepat.HistoryEntry>();
        hist = TransferCepat.prependHistory(hist, new TransferCepat.HistoryEntry(
                "a\tb\nc.apk", 123, 1000L, true, true, "Andi"));
        hist = TransferCepat.prependHistory(hist, new TransferCepat.HistoryEntry(
                "b.apk", 456, 2000L, false, false, ""));
        String enc = TransferCepat.encodeHistory(hist);
        List<TransferCepat.HistoryEntry> dec = TransferCepat.decodeHistory(enc);
        check(dec.size() == 2 && dec.get(0).fileName.equals("b.apk")
                && !dec.get(0).sent && !dec.get(0).ok,
                "encode/decode urutan terbaru dulu");
        check(dec.get(1).fileName.equals("a\tb\nc.apk")
                && dec.get(1).peer.equals("Andi") && dec.get(1).size == 123,
                "escape tab/newline selamat");
        List<TransferCepat.HistoryEntry> many = new ArrayList<TransferCepat.HistoryEntry>();
        for (int i = 0; i < 150; i++) {
            many = TransferCepat.prependHistory(many,
                    new TransferCepat.HistoryEntry("f" + i, i, i, true, true, ""));
        }
        check(many.size() == TransferCepat.HISTORY_MAX
                && many.get(0).fileName.equals("f149"),
                "riwayat dipotong " + TransferCepat.HISTORY_MAX);
        check(TransferCepat.decodeHistory("").isEmpty()
                && TransferCepat.decodeHistory(null).isEmpty()
                && TransferCepat.decodeHistory("rusak").isEmpty(),
                "decode kosong/rusak aman");

        System.out.println("== (D) Prefs/nama/kode/manual ==");
        check(TransferCepat.PREF_ALLOW.equals("transfer_allow_receive")
                && TransferCepat.PREF_BACKGROUND.equals("transfer_background")
                && TransferCepat.PREF_NAME.equals("transfer_device_name")
                && TransferCepat.PREF_FOLDER_URI.equals("transfer_folder_uri"),
                "kunci prefs nama/folder/toggle");
        check(TransferCepat.DEFAULT_FOLDER_REL.equals("Modding Tools/Transfer"),
                "folder default Modding Tools/Transfer (bukan MT2)");
        check(TransferCepat.SERVICE_TYPE.equals("_moddingtools._tcp.")
                && TransferCepat.PORT > 1024, "NSD _moddingtools._tcp + port tetap");
        check(TransferCepat.sanitizeFileName("a/b\\c:d*e?f\"g<h>i|j.apk")
                .equals("c_d_e_f_g_h_i_j.apk"), "sanitasi nama file");
        check(TransferCepat.sanitizeFileName("").equals("file")
                && TransferCepat.sanitizeFileName("..").equals("file"),
                "nama kosong/.. -> file");
        String code = TransferCepat.newCode(new Random(7));
        check(TransferCepat.isValidCode(code), "kode pairing 6 digit: " + code);
        check(!TransferCepat.isValidCode("12345")
                && !TransferCepat.isValidCode("abcdef")
                && !TransferCepat.isValidCode(null), "kode invalid ditolak");
        TransferCepat.Device m1 = TransferCepat.parseManual("192.168.1.5 123456");
        check(m1 != null && m1.host.equals("192.168.1.5")
                && m1.port == TransferCepat.PORT && m1.code.equals("123456"),
                "parse manual IP + kode");
        TransferCepat.Device m2 = TransferCepat.parseManual("192.168.1.5:9999");
        check(m2 != null && m2.port == 9999 && m2.code.length() == 0,
                "parse manual IP:port");
        check(TransferCepat.parseManual("") == null
                && TransferCepat.parseManual("192.168.1.5 abc") == null
                && TransferCepat.parseManual("192.168.1.5:99999") == null,
                "parse manual invalid -> null");

        System.out.println("== (E) Wiring ==");
        String manifest = read("AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""),
                "manifest 50/4.20");
        for (String perm : new String[]{"INTERNET", "ACCESS_WIFI_STATE",
                "CHANGE_WIFI_MULTICAST_STATE", "FOREGROUND_SERVICE"}) {
            check(manifest.contains("android.permission." + perm),
                    "izin " + perm);
        }
        check(manifest.contains(".TransferService")
                && manifest.contains("foregroundServiceType"),
                "service latar belakang terdaftar");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag 50/4.20");
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        check(main.contains("showTransferDialog()")
                && main.contains("drawerItemTransfer")
                && main.contains("cardHomeTransfer")
                && main.contains("REQ_TRANSFER_FILE")
                && main.contains("REQ_TRANSFER_FOLDER"),
                "drawer + Beranda + dialog + SAF terhubung");
        check(main.contains("transfer_allow") && main.contains("transfer_background")
                && main.contains("transfer_devices_count")
                && main.contains("transfer_all_records")
                && main.contains("transfer_help") && main.contains("transfer_close"),
                "toggle/perangkat/catatan/MEMBANTU/TUTUP ada");
        String layout = read("res/layout/activity_main.xml");
        check(layout.contains("drawerItemTransfer")
                && layout.contains("cardHomeTransfer"),
                "layout drawer + kartu Beranda");
        String runtime = read("src/com/moddingtools/patcher/TransferRuntime.java");
        check(runtime.contains("NsdManager") && runtime.contains("discoverServices")
                && runtime.contains("registerService")
                && runtime.contains("setDialogOpen"),
                "NSD discovery + register di runtime");
        for (String f : new String[]{"res/values/strings.xml",
                "res/values-en/strings.xml", "res/values-ja/strings.xml",
                "res/values-fr/strings.xml", "res/values-jv/strings.xml"}) {
            String s = read(f);
            check(s.contains("transfer_title") && s.contains("transfer_help_text")
                    && s.contains("transfer_devices_count"),
                    "string transfer di " + f);
        }

        System.out.println("TransferTest: " + checks + " cek, " + fails + " gagal");
        if (fails > 0) { System.out.println("TransferTest: FAIL"); System.exit(1); }
        System.out.println("TransferTest: ALL OK (" + checks + " cek)");
    }

    static void deleteRec(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRec(k);
        }
        f.delete();
    }
}
