package com.moddingtools.patcher;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.os.Bundle;
import android.widget.Toast;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Penerima status install PackageInstaller (v1.3 — ditulis ulang).
 *
 * v1.2 GAGAL di HP realme XT Android 10 (screenshot user): status
 * STATUS_PENDING_USER_ACTION diterima, tapi
 * intent.getParcelableExtra("android.content.pm.extra.INTENT") = null,
 * dan receiver langsung menampilkan toast error "intent-nya kosong" lalu
 * berhenti — UI installer tidak pernah muncul, install menggantung.
 *
 * v1.3 TIDAK PERNAH mentok di satu kunci dan TIDAK PERNAH berhenti di
 * toast error sebagai akhir:
 *  1. Cari confirmation Intent dari SEMUA sumber (InstallConfirm.find):
 *     kunci "android.content.pm.extra.INTENT", kunci
 *     "android.intent.extra.INTENT", lalu scan semua extra untuk nilai
 *     Intent / PendingIntent apa pun. Bila yang ditemukan berupa
 *     PendingIntent, panggil .send().
 *  2. Bila berhasil: buka konfirmasi, toast "Menunggu konfirmasi install...".
 *  3. Bila SEMUA gagal: simpan daftar nama key extra yang benar-benar
 *     diterima (untuk diagnosis — user bisa melaporkannya), lalu FALLBACK:
 *     APK TUNGGAL dibuka lewat installer sistem (ACTION_VIEW +
 *     ModFileProvider); BUNDLE (split) TIDAK dibuka lewat ACTION_VIEW
 *     (akan menginstall base tanpa mod) — tampilkan pesan SAI.
 *
 * Status + pesan + package + daftar key extra disimpan ke SharedPreferences
 * "install_status" supaya MainActivity.onResume bisa menampilkannya di log.
 */
public class InstallReceiver extends BroadcastReceiver {

    public static final String ACTION_INSTALL_STATUS = "com.moddingtools.patcher.INSTALL_STATUS";
    public static final String PREFS_NAME = "install_status";

    @Override
    @SuppressWarnings("deprecation")
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
        String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        String pkg = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME);

        // Daftar nama key extra yang benar-benar diterima — diagnosis bila
        // OEM (mis. realme/ColorOS) memakai kunci lain dari AOSP.
        String extraKeys = context.getString(R.string.install_no_extra);
        try {
            Bundle extras = intent.getExtras();
            if (extras != null && extras.keySet() != null && !extras.keySet().isEmpty()) {
                extraKeys = InstallConfirm.describeKeys(extras.keySet());
            }
        } catch (Exception ignored) {
        }

        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit()
                    .putInt("status", status)
                    .putString("message", message == null ? "" : message)
                    .putString("package", pkg == null ? "" : pkg)
                    .putString("extra_keys", extraKeys)
                    .putLong("time", System.currentTimeMillis())
                    .apply();
        } catch (Exception ignored) {
        }

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            handlePendingUserAction(context, intent, extraKeys);
            return;
        }

        String text = LocalizedInstallMessages.formatStatus(context, status, message, pkg);
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
    }

    @SuppressWarnings("deprecation")
    private void handlePendingUserAction(Context context, Intent intent, String extraKeys) {
        // Bangun peta tag dari Bundle status untuk InstallConfirm.find().
        Map<String, String> tags = new HashMap<String, String>();
        try {
            Bundle extras = intent.getExtras();
            if (extras != null && extras.keySet() != null) {
                for (String key : extras.keySet()) {
                    Object v = extras.get(key);
                    if (v instanceof Intent) tags.put(key, "intent");
                    else if (v instanceof PendingIntent) tags.put(key, "pending");
                    else tags.put(key, "other");
                }
            }
        } catch (Exception ignored) {
        }

        InstallConfirm.Found found = InstallConfirm.find(tags);
        if (found.found()) {
            try {
                if (found.kind == InstallConfirm.KIND_INTENT) {
                    Intent confirm = intent.getParcelableExtra(found.key);
                    if (confirm != null) {
                        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(confirm);
                        Toast.makeText(context, context.getString(R.string.install_wait_confirm),
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                } else if (found.kind == InstallConfirm.KIND_PENDING) {
                    PendingIntent pi = intent.getParcelableExtra(found.key);
                    if (pi != null) {
                        pi.send();
                        Toast.makeText(context, context.getString(R.string.install_wait_confirm),
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                }
            } catch (Exception e) {
                Toast.makeText(context, context.getString(R.string.install_open_confirm_failed, String.valueOf(e.getMessage())),
                        Toast.LENGTH_LONG).show();
                return;
            }
            // Nilai yang ditandai ada tapi getParcelableExtra mengembalikan
            // null (tipe tidak sesuai) — jatuh ke fallback di bawah.
        }

        // SEMUA sumber gagal: jangan berhenti di toast error. Fallback.
        fallbackConfirm(context, extraKeys);
    }

    /**
     * Fallback bila confirmation Intent tidak ditemukan di extra mana pun.
     * APK tunggal -> buka installer sistem (ACTION_VIEW + ModFileProvider).
     * Bundle -> JANGAN buka ACTION_VIEW (akan install base tanpa mod);
     * tampilkan pesan SAI + kunci extra yang diterima untuk diagnosis.
     */
    private void fallbackConfirm(Context context, String extraKeys) {
        SharedPreferences prefs = null;
        boolean isBundle = false;
        String modPath = null;
        try {
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            isBundle = prefs.getBoolean("last_mod_is_bundle", false);
            modPath = prefs.getString("last_mod_path", null);
        } catch (Exception ignored) {
        }
        File modFile = (modPath == null || modPath.length() == 0) ? null : new File(modPath);
        boolean hasSingleApk = !isBundle && modFile != null && modFile.exists();

        int fallback = InstallConfirm.fallbackFor(isBundle, hasSingleApk);
        if (fallback == InstallConfirm.FALLBACK_VIEW) {
            try {
                Intent view = new Intent(Intent.ACTION_VIEW);
                view.setDataAndType(ModFileProvider.uriForFile(context, modFile),
                        ModFileProvider.MIME_APK);
                view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                context.startActivity(view);
                Toast.makeText(context, LocalizedInstallMessages.fallbackMessage(context, fallback),
                        Toast.LENGTH_LONG).show();
                try {
                    if (prefs != null) {
                        prefs.edit().putString("fallback", "VIEW:" + modFile.getName()).apply();
                    }
                } catch (Exception ignored) {
                }
            } catch (Exception e) {
                Toast.makeText(context, context.getString(
                        R.string.install_confirm_system_failed,
                        String.valueOf(e.getMessage()), extraKeys),
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        // Bundle atau tidak ada file: pesan jelas + kunci extra untuk diagnosis.
        String text = LocalizedInstallMessages.fallbackMessage(context, fallback)
                + " " + context.getString(R.string.install_extra_received, extraKeys);
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
        try {
            if (prefs != null) {
                prefs.edit().putString("fallback",
                        fallback == InstallConfirm.FALLBACK_SAI ? "SAI" : "NONE").apply();
            }
        } catch (Exception ignored) {
        }
    }
}
