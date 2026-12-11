package com.moddingtools.patcher;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * v4.19: logika murni Transfer Cepat (tanpa Android — bisa diuji di
 * host): server HTTP mini (ServerSocket Java murni), klien upload,
 * model perangkat + riwayat transfer, sanitasi nama file, kode
 * pairing. Penemuan perangkat (NSD) + prefs + folder SAF ada di
 * TransferRuntime (Android).
 *
 * Protokol (port tetap PORT):
 *   GET  /info                     -> "name=<nama>\nport=<port>\n"
 *   POST /upload?name=<urlencoded> -> badan = isi file mentah,
 *        header X-ModdingTools-Code wajib cocok dengan kode pairing
 *        penerima (kode ikut di TXT record NSD untuk perangkat yang
 *        ditemukan otomatis; untuk sambungan manual kode diketik
 *        dari info pairing). Balasan "OK <ukuran>".
 */
public final class TransferCepat {
    private TransferCepat() {}

    public static final int PORT = 27890;
    public static final String SERVICE_TYPE = "_moddingtools._tcp.";
    public static final String CODE_HEADER = "X-ModdingTools-Code";
    public static final String DEFAULT_FOLDER_REL = "Modding Tools/Transfer";

    // Kunci SharedPreferences (app_prefs).
    public static final String PREF_ALLOW = "transfer_allow_receive";
    public static final String PREF_BACKGROUND = "transfer_background";
    public static final String PREF_NAME = "transfer_device_name";
    public static final String PREF_FOLDER_URI = "transfer_folder_uri";
    public static final String PREF_CODE = "transfer_code";
    public static final String PREF_HISTORY = "transfer_history";
    public static final int HISTORY_MAX = 100;

    // ================= model perangkat =================

    public static final class Device {
        public final String name;
        public final String host;
        public final int port;
        public final String code;
        public Device(String name, String host, int port, String code) {
            this.name = name == null ? "" : name;
            this.host = host == null ? "" : host;
            this.port = port;
            this.code = code == null ? "" : code;
        }
        public String key() { return host + ":" + port; }
    }

    /** Gabung daftar perangkat: dedupe per host:port (entri terakhir
     *  menang), buang diri sendiri (host sendiri + port kita), urut
     *  nama (tidak peka huruf besar/kecil). */
    public static List<Device> mergeDevices(List<Device> in, String selfHost) {
        List<Device> out = new ArrayList<Device>();
        if (in != null) {
            for (Device d : in) {
                if (d == null || d.host.length() == 0) continue;
                if (selfHost != null && selfHost.equals(d.host) && d.port == PORT) continue;
                for (int i = out.size() - 1; i >= 0; i--) {
                    if (out.get(i).key().equals(d.key())) out.remove(i);
                }
                out.add(d);
            }
        }
        Collections.sort(out, new Comparator<Device>() {
            @Override public int compare(Device a, Device b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        return out;
    }

    // ================= riwayat =================

    public static final class HistoryEntry {
        public final String fileName;
        public final long size;
        public final long timeMillis;
        public final boolean sent;     // true = terkirim, false = diterima
        public final boolean ok;
        public final String peer;
        public HistoryEntry(String fileName, long size, long timeMillis,
                            boolean sent, boolean ok, String peer) {
            this.fileName = fileName == null ? "" : fileName;
            this.size = size;
            this.timeMillis = timeMillis;
            this.sent = sent;
            this.ok = ok;
            this.peer = peer == null ? "" : peer;
        }
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
    }
    private static String unesc(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else sb.append(c);
        }
        return sb.toString();
    }

    /** Riwayat -> satu string prefs (baris per entri, terbaru dulu). */
    public static String encodeHistory(List<HistoryEntry> list) {
        StringBuilder sb = new StringBuilder();
        if (list != null) {
            int n = Math.min(list.size(), HISTORY_MAX);
            for (int i = 0; i < n; i++) {
                HistoryEntry e = list.get(i);
                if (sb.length() > 0) sb.append('\n');
                sb.append(esc(e.fileName)).append('\t').append(e.size).append('\t')
                  .append(e.timeMillis).append('\t').append(e.sent ? '1' : '0')
                  .append('\t').append(e.ok ? '1' : '0').append('\t').append(esc(e.peer));
            }
        }
        return sb.toString();
    }

    public static List<HistoryEntry> decodeHistory(String raw) {
        List<HistoryEntry> out = new ArrayList<HistoryEntry>();
        if (raw == null || raw.length() == 0) return out;
        for (String line : raw.split("\n")) {
            String[] f = line.split("\t", -1);
            if (f.length < 6) continue;
            try {
                out.add(new HistoryEntry(unesc(f[0]), Long.parseLong(f[1]),
                        Long.parseLong(f[2]), "1".equals(f[3]), "1".equals(f[4]),
                        unesc(f[5])));
            } catch (NumberFormatException ignored) {}
            if (out.size() >= HISTORY_MAX) break;
        }
        return out;
    }

    /** Tambah entri di depan (terbaru dulu), potong HISTORY_MAX. */
    public static List<HistoryEntry> prependHistory(List<HistoryEntry> list, HistoryEntry e) {
        List<HistoryEntry> out = new ArrayList<HistoryEntry>();
        out.add(e);
        if (list != null) out.addAll(list);
        while (out.size() > HISTORY_MAX) out.remove(out.size() - 1);
        return out;
    }

    // ================= nama file + kode =================

    /** Nama file aman untuk disimpan: buang path, karakter terlarang. */
    public static String sanitizeFileName(String name) {
        if (name == null) return "file";
        String n = name.replace('\\', '/');
        int slash = n.lastIndexOf('/');
        if (slash >= 0) n = n.substring(slash + 1);
        n = n.replaceAll("[\\\\/:*?\"<>|\\u0000-\\u001f]", "_").trim();
        if (n.length() == 0 || ".".equals(n) || "..".equals(n)) return "file";
        return n;
    }

    /** File unik di folder: "a.apk" -> "a (1).apk" bila sudah ada. */
    public static File uniqueFile(File dir, String name) {
        String safe = sanitizeFileName(name);
        File f = new File(dir, safe);
        if (!f.exists()) return f;
        int dot = safe.lastIndexOf('.');
        String base = dot > 0 ? safe.substring(0, dot) : safe;
        String ext = dot > 0 ? safe.substring(dot) : "";
        for (int i = 1; i < 10000; i++) {
            f = new File(dir, base + " (" + i + ")" + ext);
            if (!f.exists()) return f;
        }
        return new File(dir, base + "-" + System.currentTimeMillis() + ext);
    }

    /** Kode pairing 6 digit. */
    public static String newCode(Random rnd) {
        int v = 100000 + (rnd == null ? new Random() : rnd).nextInt(900000);
        return String.valueOf(v);
    }

    public static boolean isValidCode(String code) {
        if (code == null || code.length() != 6) return false;
        for (int i = 0; i < 6; i++) if (!Character.isDigit(code.charAt(i))) return false;
        return true;
    }

    /** Parse alamat manual "192.168.1.5" / "192.168.1.5:27890" /
     *  "192.168.1.5 123456" (kode sesudah spasi) -> Device / null. */
    public static Device parseManual(String text) {
        if (text == null) return null;
        String[] parts = text.trim().split("\\s+");
        if (parts.length == 0 || parts[0].length() == 0) return null;
        String host = parts[0];
        int port = PORT;
        int colon = host.lastIndexOf(':');
        if (colon > 0) {
            try {
                port = Integer.parseInt(host.substring(colon + 1));
                host = host.substring(0, colon);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (host.length() == 0 || port <= 0 || port > 65535) return null;
        String code = parts.length > 1 ? parts[1] : "";
        if (code.length() > 0 && !isValidCode(code)) return null;
        return new Device(host, host, port, code);
    }

    // ================= server =================

    /** Tujuan simpan file masuk (folder biasa / SAF — di Android). */
    public interface Sink {
        /** Buka stream untuk file masuk; kembalikan nama final. */
        SinkFile open(String fileName) throws IOException;
    }
    public static final class SinkFile {
        public final String finalName;
        public final OutputStream out;
        public SinkFile(String finalName, OutputStream out) {
            this.finalName = finalName;
            this.out = out;
        }
    }
    public interface Listener {
        void onReceived(String fileName, long size);
        void onError(String message);
    }
    public interface InfoProvider {
        String deviceName();
        String code();
    }

    /** Sink folder biasa (host test + folder default di HP). */
    public static Sink folderSink(final File dir) {
        return new Sink() {
            @Override public SinkFile open(String fileName) throws IOException {
                if (!dir.exists()) dir.mkdirs();
                File f = uniqueFile(dir, fileName);
                return new SinkFile(f.getName(), new FileOutputStream(f));
            }
        };
    }

    public static final class Server {
        private final int port;
        private final Sink sink;
        private final InfoProvider info;
        private final Listener listener;
        private ServerSocket socket;
        private Thread thread;
        private volatile boolean running;

        public Server(int port, Sink sink, InfoProvider info, Listener listener) {
            this.port = port;
            this.sink = sink;
            this.info = info;
            this.listener = listener;
        }

        public synchronized boolean start() {
            if (running) return true;
            try {
                socket = new ServerSocket();
                socket.setReuseAddress(true);
                socket.bind(new InetSocketAddress(port));
            } catch (IOException e) {
                if (listener != null) listener.onError(String.valueOf(e.getMessage()));
                return false;
            }
            running = true;
            thread = new Thread(new Runnable() {
                @Override public void run() { acceptLoop(); }
            }, "transfer-server");
            thread.setDaemon(true);
            thread.start();
            return true;
        }

        public synchronized void stop() {
            running = false;
            try { if (socket != null) socket.close(); } catch (IOException ignored) {}
            socket = null;
        }

        public boolean isRunning() { return running; }
        public int actualPort() {
            return socket != null ? socket.getLocalPort() : port;
        }

        private void acceptLoop() {
            while (running) {
                Socket s = null;
                try {
                    s = socket.accept();
                    final Socket client = s;
                    Thread t = new Thread(new Runnable() {
                        @Override public void run() { handle(client); }
                    }, "transfer-client");
                    t.setDaemon(true);
                    t.start();
                } catch (IOException e) {
                    if (running && listener != null) {
                        listener.onError(String.valueOf(e.getMessage()));
                    }
                }
            }
        }

        private void handle(Socket s) {
            try {
                s.setSoTimeout(120000);
                handleRequest(s.getInputStream(), s.getOutputStream(),
                        sink, info, listener, actualPort());
            } catch (Exception e) {
                if (listener != null) listener.onError(String.valueOf(e.getMessage()));
            } finally {
                try { s.close(); } catch (IOException ignored) {}
            }
        }
    }

    /**
     * Proses satu permintaan HTTP dari stream (dipakai server socket;
     * terpisah supaya bisa diuji di host tanpa jaringan).
     */
    public static void handleRequest(InputStream in, OutputStream out,
            Sink sink, InfoProvider info, Listener listener, int port) {
            try {
                // Baca header byte-per-byte dari stream mentah: BufferedReader
                // bisa menelan byte badan file sesudah header.
                String requestLine = readLineRaw(in);
                if (requestLine == null) return;
                String[] req = requestLine.split(" ");
                if (req.length < 2) { respond(out, 400, "Bad Request", ""); return; }
                String method = req[0];
                String path = req[1];
                long contentLength = -1;
                String code = "";
                String line;
                while ((line = readLineRaw(in)) != null && line.length() > 0) {
                    int colon = line.indexOf(':');
                    if (colon <= 0) continue;
                    String k = line.substring(0, colon).trim();
                    String v = line.substring(colon + 1).trim();
                    if ("Content-Length".equalsIgnoreCase(k)) {
                        try { contentLength = Long.parseLong(v); }
                        catch (NumberFormatException ignored) {}
                    } else if (CODE_HEADER.equalsIgnoreCase(k)) {
                        code = v;
                    }
                }
                if ("GET".equals(method) && (path.startsWith("/info") || "/".equals(path))) {
                    String body = "name=" + info.deviceName() + "\nport=" + port + "\n";
                    respond(out, 200, "OK", body);
                    return;
                }
                if ("POST".equals(method) && path.startsWith("/upload")) {
                    String expected = info.code();
                    if (expected != null && expected.length() > 0
                            && !expected.equals(code)) {
                        respond(out, 403, "Forbidden", "code");
                        return;
                    }
                    if (contentLength < 0) {
                        respond(out, 411, "Length Required", "");
                        return;
                    }
                    String name = queryParam(path, "name");
                    SinkFile sf = sink.open(name == null ? "file" : name);
                    long written = 0;
                    try {
                        byte[] buf = new byte[65536];
                        long remaining = contentLength;
                        while (remaining > 0) {
                            int r = in.read(buf, 0,
                                    (int) Math.min(buf.length, remaining));
                            if (r < 0) break;
                            sf.out.write(buf, 0, r);
                            written += r;
                            remaining -= r;
                        }
                        sf.out.flush();
                    } finally {
                        try { sf.out.close(); } catch (IOException ignored) {}
                    }
                    if (written != contentLength) {
                        respond(out, 500, "Incomplete", String.valueOf(written));
                        if (listener != null) listener.onError("incomplete " + sf.finalName);
                        return;
                    }
                    respond(out, 200, "OK", "OK " + written);
                    if (listener != null) listener.onReceived(sf.finalName, written);
                    return;
                }
                respond(out, 404, "Not Found", "");
            } catch (Exception e) {
                if (listener != null) listener.onError(String.valueOf(e.getMessage()));
            }
    }

        /** Satu baris header dari stream mentah (tanpa buffering badan). */
    private static String readLineRaw(InputStream in) throws IOException {
            StringBuilder sb = new StringBuilder();
            int c;
            boolean any = false;
            while ((c = in.read()) >= 0) {
                any = true;
                if (c == '\n') break;
                if (c != '\r') sb.append((char) c);
                if (sb.length() > 8192) break;
            }
            return any ? sb.toString() : null;
        }

    private static void respond(OutputStream out, int code, String reason, String body) {
            try {
                byte[] b = body.getBytes("UTF-8");
                String head = "HTTP/1.1 " + code + " " + reason + "\r\n"
                        + "Content-Type: text/plain; charset=utf-8\r\n"
                        + "Content-Length: " + b.length + "\r\n"
                        + "Connection: close\r\n\r\n";
                out.write(head.getBytes("UTF-8"));
                out.write(b);
                out.flush();
            } catch (IOException ignored) {}
    }

    static String queryParam(String path, String key) {
        int q = path.indexOf('?');
        if (q < 0) return null;
        for (String pair : path.substring(q + 1).split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && key.equals(pair.substring(0, eq))) {
                try {
                    return URLDecoder.decode(pair.substring(eq + 1), "UTF-8");
                } catch (UnsupportedEncodingException e) {
                    return pair.substring(eq + 1);
                }
            }
        }
        return null;
    }

    // ================= klien =================

    /** GET /info -> nama perangkat / null bila gagal. */
    public static String fetchDeviceName(String host, int port, int timeoutMs) {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), timeoutMs);
            s.setSoTimeout(timeoutMs);
            OutputStream out = s.getOutputStream();
            out.write(("GET /info HTTP/1.1\r\nHost: " + host + "\r\n"
                    + "Connection: close\r\n\r\n").getBytes("UTF-8"));
            out.flush();
            BufferedReader r = new BufferedReader(
                    new InputStreamReader(s.getInputStream(), "UTF-8"));
            String line;
            boolean body = false;
            while ((line = r.readLine()) != null) {
                if (!body) {
                    if (line.length() == 0) body = true;
                    continue;
                }
                if (line.startsWith("name=")) return line.substring(5);
            }
        } catch (Exception ignored) {
        } finally {
            try { s.close(); } catch (IOException ignored) {}
        }
        return null;
    }


    /** Header permintaan upload (terpisah untuk uji host). */
    public static String buildUploadHead(String host, String code,
            String fileName, long size) throws UnsupportedEncodingException {
        return "POST /upload?name="
                + URLEncoder.encode(sanitizeFileName(fileName), "UTF-8")
                + " HTTP/1.1\r\nHost: " + host + "\r\n"
                + "Content-Type: application/octet-stream\r\n"
                + "Content-Length: " + size + "\r\n"
                + CODE_HEADER + ": " + (code == null ? "" : code) + "\r\n"
                + "Connection: close\r\n\r\n";
    }

    /** Nama perangkat dari badan balasan /info (null bila tidak ada). */
    public static String parseInfoName(String body) {
        if (body == null) return null;
        for (String line : body.split("\n")) {
            if (line.startsWith("name=")) return line.substring(5).trim();
        }
        return null;
    }

    /**
     * Upload satu file. Kembalikan null bila sukses, pesan error bila
     * gagal. size boleh -1 (dibaca sampai habis ke memori? TIDAK —
     * pemanggil wajib tahu ukuran: SAF OpenableColumns / File.length).
     */
    public static String upload(String host, int port, String code,
                                String fileName, InputStream data, long size) {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), 10000);
            s.setSoTimeout(120000);
            OutputStream out = s.getOutputStream();
            String head = buildUploadHead(host, code, fileName, size);
            out.write(head.getBytes("UTF-8"));
            byte[] buf = new byte[65536];
            long sent = 0;
            int r;
            while ((r = data.read(buf)) > 0) {
                out.write(buf, 0, r);
                sent += r;
            }
            out.flush();
            if (sent != size) return "size mismatch " + sent + "/" + size;
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(s.getInputStream(), "UTF-8"));
            String status = reader.readLine();
            if (status != null && status.contains(" 200 ")) return null;
            return status == null ? "no response" : status;
        } catch (Exception e) {
            return String.valueOf(e.getMessage());
        } finally {
            try { s.close(); } catch (IOException ignored) {}
        }
    }
}
