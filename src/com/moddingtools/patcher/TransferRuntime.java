package com.moddingtools.patcher;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * v4.19: runtime Android Transfer Cepat — NSD (penemuan + iklan
 * layanan _moddingtools._tcp), server HTTP mini TransferCepat.Server,
 * prefs (toggle/nama/folder/kode/riwayat), sink folder penerimaan
 * (default "Modding Tools/Transfer" atau folder SAF pilihan user),
 * kirim file dari Uri SAF.
 *
 * Keadaan: server + iklan NSD jalan bila "Izinkan menerima berkas"
 * NYALA dan (dialog Transfer Cepat terbuka ATAU foreground service
 * latar belakang jalan). Discovery hanya saat dialog terbuka.
 */
public final class TransferRuntime {
    private TransferRuntime() {}

    public interface UiListener {
        void onDevicesChanged();
        void onHistoryChanged();
        void onReceived(String fileName, long size);
        void onError(String message);
    }

    private static TransferCepat.Server server;
    private static NsdManager nsd;
    private static NsdManager.RegistrationListener regListener;
    private static NsdManager.DiscoveryListener discListener;
    private static WifiManager.MulticastLock multicastLock;
    private static boolean dialogOpen;
    private static boolean serviceRunning;
    private static boolean registered;
    private static boolean discovering;
    private static Context appCtx;
    private static UiListener uiListener;
    private static final List<TransferCepat.Device> found =
            new ArrayList<TransferCepat.Device>();
    private static final List<NsdServiceInfo> resolveQueue =
            new ArrayList<NsdServiceInfo>();
    private static boolean resolving;

    // ================= prefs =================

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
    }

    public static boolean allowReceive(Context ctx) {
        return prefs(ctx).getBoolean(TransferCepat.PREF_ALLOW, true);
    }
    public static void setAllowReceive(Context ctx, boolean v) {
        prefs(ctx).edit().putBoolean(TransferCepat.PREF_ALLOW, v).apply();
        refreshState(ctx);
    }
    public static boolean backgroundEnabled(Context ctx) {
        return prefs(ctx).getBoolean(TransferCepat.PREF_BACKGROUND, false);
    }
    public static void setBackgroundEnabled(Context ctx, boolean v) {
        prefs(ctx).edit().putBoolean(TransferCepat.PREF_BACKGROUND, v).apply();
    }
    public static String deviceName(Context ctx) {
        String n = prefs(ctx).getString(TransferCepat.PREF_NAME, "");
        if (n == null || n.trim().length() == 0) {
            n = Build.MODEL == null ? "Android" : Build.MODEL;
        }
        return n;
    }
    public static void setDeviceName(Context ctx, String name) {
        prefs(ctx).edit().putString(TransferCepat.PREF_NAME,
                name == null ? "" : name.trim()).apply();
        // Nama berubah -> iklan NSD didaftarkan ulang dengan nama baru.
        if (registered) { unregister(ctx); refreshState(ctx); }
    }
    public static String code(Context ctx) {
        String c = prefs(ctx).getString(TransferCepat.PREF_CODE, "");
        if (!TransferCepat.isValidCode(c)) {
            c = TransferCepat.newCode(new Random());
            prefs(ctx).edit().putString(TransferCepat.PREF_CODE, c).apply();
        }
        return c;
    }
    public static String folderUri(Context ctx) {
        return prefs(ctx).getString(TransferCepat.PREF_FOLDER_URI, "");
    }
    public static void setFolderUri(Context ctx, String uri) {
        prefs(ctx).edit().putString(TransferCepat.PREF_FOLDER_URI,
                uri == null ? "" : uri).apply();
    }
    public static String folderDisplay(Context ctx) {
        String uri = folderUri(ctx);
        if (uri != null && uri.length() > 0) {
            String name = SaveLocation.folderNameFromTreeUri(uri);
            if (name != null && name.length() > 0) return name;
        }
        return TransferCepat.DEFAULT_FOLDER_REL;
    }

    public static List<TransferCepat.HistoryEntry> history(Context ctx) {
        return TransferCepat.decodeHistory(
                prefs(ctx).getString(TransferCepat.PREF_HISTORY, ""));
    }
    public static synchronized void addHistory(Context ctx,
            TransferCepat.HistoryEntry e) {
        List<TransferCepat.HistoryEntry> list =
                TransferCepat.prependHistory(history(ctx), e);
        prefs(ctx).edit().putString(TransferCepat.PREF_HISTORY,
                TransferCepat.encodeHistory(list)).apply();
        if (uiListener != null) uiListener.onHistoryChanged();
    }

    // ================= keadaan server/NSD =================

    public static void setUiListener(UiListener l) { uiListener = l; }

    public static synchronized void setDialogOpen(Context ctx, boolean open) {
        appCtx = ctx.getApplicationContext();
        dialogOpen = open;
        if (open) startDiscovery(ctx); else stopDiscovery(ctx);
        refreshState(ctx);
    }

    public static synchronized void setServiceRunning(Context ctx, boolean run) {
        appCtx = ctx.getApplicationContext();
        serviceRunning = run;
        refreshState(ctx);
    }

    public static synchronized boolean isReceiving() {
        return server != null && server.isRunning();
    }

    /** Nyalakan/matikan server + iklan NSD sesuai toggle + keadaan. */
    public static synchronized void refreshState(Context ctx) {
        appCtx = ctx.getApplicationContext();
        boolean want = allowReceive(ctx) && (dialogOpen || serviceRunning);
        if (want) {
            if (server == null) {
                final Context c = appCtx;
                server = new TransferCepat.Server(TransferCepat.PORT,
                        sink(c),
                        new TransferCepat.InfoProvider() {
                            @Override public String deviceName() {
                                return TransferRuntime.deviceName(c);
                            }
                            @Override public String code() {
                                return TransferRuntime.code(c);
                            }
                        },
                        new TransferCepat.Listener() {
                            @Override public void onReceived(String name, long size) {
                                addHistory(c, new TransferCepat.HistoryEntry(
                                        name, size, System.currentTimeMillis(),
                                        false, true, ""));
                                if (uiListener != null) {
                                    uiListener.onReceived(name, size);
                                }
                            }
                            @Override public void onError(String msg) {
                                if (uiListener == null) return;
                                if (msg != null && msg.startsWith("incomplete ")) {
                                    uiListener.onError(c.getString(
                                            R.string.transfer_status_failed)
                                            + ": " + msg.substring(11));
                                } else {
                                    uiListener.onError(msg);
                                }
                            }
                        });
            }
            if (server.start() && !registered) register(ctx);
        } else {
            if (registered) unregister(ctx);
            if (server != null) server.stop();
        }
    }

    private static NsdManager nsd(Context ctx) {
        if (nsd == null) {
            nsd = (NsdManager) ctx.getApplicationContext()
                    .getSystemService(Context.NSD_SERVICE);
        }
        return nsd;
    }

    private static void acquireMulticast(Context ctx) {
        try {
            if (multicastLock == null) {
                WifiManager wm = (WifiManager) ctx.getApplicationContext()
                        .getSystemService(Context.WIFI_SERVICE);
                if (wm != null) {
                    multicastLock = wm.createMulticastLock("moddingtools-transfer");
                    multicastLock.setReferenceCounted(false);
                }
            }
            if (multicastLock != null && !multicastLock.isHeld()) {
                multicastLock.acquire();
            }
        } catch (Exception ignored) {}
    }

    private static void register(Context ctx) {
        try {
            acquireMulticast(ctx);
            NsdServiceInfo info = new NsdServiceInfo();
            info.setServiceName(deviceName(ctx));
            info.setServiceType(TransferCepat.SERVICE_TYPE);
            info.setPort(TransferCepat.PORT);
            try { info.setAttribute("code", code(ctx)); } catch (Exception ignored) {}
            regListener = new NsdManager.RegistrationListener() {
                @Override public void onServiceRegistered(NsdServiceInfo i) {
                    registered = true;
                }
                @Override public void onRegistrationFailed(NsdServiceInfo i, int e) {
                    registered = false;
                }
                @Override public void onServiceUnregistered(NsdServiceInfo i) {
                    registered = false;
                }
                @Override public void onUnregistrationFailed(NsdServiceInfo i, int e) {}
            };
            registered = true; // optimistis; callback mengoreksi bila gagal
            nsd(ctx).registerService(info, NsdManager.PROTOCOL_DNS_SD, regListener);
        } catch (Exception e) {
            registered = false;
            if (uiListener != null) uiListener.onError(String.valueOf(e.getMessage()));
        }
    }

    private static void unregister(Context ctx) {
        try {
            if (regListener != null) nsd(ctx).unregisterService(regListener);
        } catch (Exception ignored) {}
        registered = false;
        regListener = null;
    }

    // ================= discovery =================

    public static List<TransferCepat.Device> devices() {
        synchronized (found) {
            return TransferCepat.mergeDevices(
                    new ArrayList<TransferCepat.Device>(found), localIp());
        }
    }

    public static void addManualDevice(TransferCepat.Device d) {
        synchronized (found) { found.add(d); }
        if (uiListener != null) uiListener.onDevicesChanged();
    }

    private static synchronized void startDiscovery(Context ctx) {
        if (discovering) return;
        try {
            acquireMulticast(ctx);
            synchronized (found) { found.clear(); }
            discListener = new NsdManager.DiscoveryListener() {
                @Override public void onDiscoveryStarted(String t) { discovering = true; }
                @Override public void onDiscoveryStopped(String t) { discovering = false; }
                @Override public void onStartDiscoveryFailed(String t, int e) {
                    discovering = false;
                }
                @Override public void onStopDiscoveryFailed(String t, int e) {}
                @Override public void onServiceFound(NsdServiceInfo info) {
                    if (info == null) return;
                    String type = info.getServiceType();
                    if (type == null || !type.contains("_moddingtools")) return;
                    synchronized (resolveQueue) {
                        resolveQueue.add(info);
                    }
                    resolveNext();
                }
                @Override public void onServiceLost(NsdServiceInfo info) {
                    if (info == null) return;
                    synchronized (found) {
                        for (int i = found.size() - 1; i >= 0; i--) {
                            if (found.get(i).name.equals(info.getServiceName())) {
                                found.remove(i);
                            }
                        }
                    }
                    if (uiListener != null) uiListener.onDevicesChanged();
                }
            };
            discovering = true;
            nsd(ctx).discoverServices(TransferCepat.SERVICE_TYPE,
                    NsdManager.PROTOCOL_DNS_SD, discListener);
        } catch (Exception e) {
            discovering = false;
            if (uiListener != null) uiListener.onError(String.valueOf(e.getMessage()));
        }
    }

    private static synchronized void stopDiscovery(Context ctx) {
        try {
            if (discListener != null && discovering) {
                nsd(ctx).stopServiceDiscovery(discListener);
            }
        } catch (Exception ignored) {}
        discovering = false;
        discListener = null;
    }

    /** Resolve satu-satu (NSD menolak resolve paralel). */
    private static void resolveNext() {
        final NsdServiceInfo next;
        synchronized (resolveQueue) {
            if (resolving || resolveQueue.isEmpty()) return;
            resolving = true;
            next = resolveQueue.remove(0);
        }
        try {
            nsd(appCtx).resolveService(next, new NsdManager.ResolveListener() {
                @Override public void onResolveFailed(NsdServiceInfo i, int e) {
                    synchronized (resolveQueue) { resolving = false; }
                    resolveNext();
                }
                @Override public void onServiceResolved(NsdServiceInfo i) {
                    try {
                        InetAddress host = i.getHost();
                        String code = "";
                        try {
                            Map<String, byte[]> attrs = i.getAttributes();
                            if (attrs != null && attrs.get("code") != null) {
                                code = new String(attrs.get("code"), "UTF-8");
                            }
                        } catch (Exception ignored) {}
                        if (host != null) {
                            synchronized (found) {
                                found.add(new TransferCepat.Device(
                                        i.getServiceName(), host.getHostAddress(),
                                        i.getPort(), code));
                            }
                            if (uiListener != null) uiListener.onDevicesChanged();
                        }
                    } catch (Exception ignored) {}
                    synchronized (resolveQueue) { resolving = false; }
                    resolveNext();
                }
            });
        } catch (Exception e) {
            synchronized (resolveQueue) { resolving = false; }
        }
    }

    // ================= alamat lokal =================

    public static String localIp() {
        try {
            Enumeration<NetworkInterface> ifs = NetworkInterface.getNetworkInterfaces();
            while (ifs.hasMoreElements()) {
                NetworkInterface ni = ifs.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        return a.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return "";
    }

    // ================= sink folder penerimaan =================

    private static TransferCepat.Sink sink(final Context ctx) {
        return new TransferCepat.Sink() {
            @Override public TransferCepat.SinkFile open(String fileName)
                    throws IOException {
                String safe = TransferCepat.sanitizeFileName(fileName);
                String uri = folderUri(ctx);
                if (uri != null && uri.length() > 0) {
                    try {
                        return safSink(ctx, Uri.parse(uri), safe);
                    } catch (Exception e) {
                        throw new IOException(String.valueOf(e.getMessage()));
                    }
                }
                File dir = new File(Environment.getExternalStorageDirectory(),
                        TransferCepat.DEFAULT_FOLDER_REL);
                return TransferCepat.folderSink(dir).open(safe);
            }
        };
    }

    private static TransferCepat.SinkFile safSink(Context ctx, Uri treeUri,
            String safe) throws IOException {
        ContentResolver cr = ctx.getContentResolver();
        String treeId = DocumentsContract.getTreeDocumentId(treeUri);
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeId);
        Uri created = DocumentsContract.createDocument(cr, parent,
                "application/octet-stream", safe);
        if (created == null) throw new IOException(ctx.getString(R.string.transfer_error_create_document));
        OutputStream out = cr.openOutputStream(created);
        if (out == null) throw new IOException(ctx.getString(R.string.transfer_error_open_output));
        String finalName = safe;
        Cursor c = null;
        try {
            c = cr.query(created, new String[]{OpenableColumns.DISPLAY_NAME},
                    null, null, null);
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && n.length() > 0) finalName = n;
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return new TransferCepat.SinkFile(finalName, out);
    }

    // ================= kirim =================

    public interface SendCallback {
        void onDone(boolean ok, String message);
    }

    /** Kirim file SAF ke perangkat (thread latar). Catat riwayat. */
    public static void sendFile(final Context ctx, final TransferCepat.Device device,
            final Uri uri, final String displayName, final SendCallback cb) {
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                String name = TransferCepat.sanitizeFileName(displayName);
                long size = -1;
                Cursor c = null;
                try {
                    c = ctx.getContentResolver().query(uri,
                            new String[]{OpenableColumns.SIZE}, null, null, null);
                    if (c != null && c.moveToFirst() && !c.isNull(0)) {
                        size = c.getLong(0);
                    }
                } catch (Exception ignored) {
                } finally {
                    if (c != null) c.close();
                }
                String error = null;
                InputStream in = null;
                try {
                    if (size < 0) throw new IOException(ctx.getString(R.string.transfer_error_unknown_size));
                    in = ctx.getContentResolver().openInputStream(uri);
                    if (in == null) throw new IOException(ctx.getString(R.string.transfer_error_open_file));
                    error = TransferCepat.upload(device.host, device.port,
                            device.code, name, in, size);
                } catch (Exception e) {
                    error = String.valueOf(e.getMessage());
                } finally {
                    if (in != null) try { in.close(); } catch (IOException ignored) {}
                }
                boolean ok = error == null;
                addHistory(ctx, new TransferCepat.HistoryEntry(name,
                        Math.max(size, 0), System.currentTimeMillis(),
                        true, ok, device.name));
                if (cb != null) cb.onDone(ok, error == null ? "" : error);
            }
        }, "transfer-send");
        t.setDaemon(true);
        t.start();
    }

    /** Nyalakan/matikan foreground service latar belakang. */
    public static void setBackgroundService(Context ctx, boolean on) {
        Intent i = new Intent(ctx, TransferService.class);
        try {
            if (on) {
                if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
                else ctx.startService(i);
            } else {
                ctx.stopService(i);
            }
        } catch (Exception e) {
            if (uiListener != null) uiListener.onError(String.valueOf(e.getMessage()));
        }
    }

    static List<String> debugState() {
        return Collections.singletonList("receiving=" + isReceiving());
    }
}
