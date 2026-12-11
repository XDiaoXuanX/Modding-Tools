package com.moddingtools.patcher;

import android.app.Application;
import android.content.Context;

/**
 * Application stub — SATU-SATUNYA class aplikasi yang tinggal di fake dex
 * (classes.dex yang terlihat di APK). Tugasnya hanya satu: saat proses
 * aplikasi dibuat, dekripsi dex asli dari assets/dex.enc lalu suntikkan
 * ke classloader aplikasi (lihat DexBootstrap/DexInjector), SEBELUM sistem
 * menginstansiasi MainActivity/InstallReceiver/ModFileProvider.
 * Logika patcher TIDAK ada di sini — hanya bootstrap + class umpan.
 */
public class StubApplication extends Application {
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        // v2.5: cek signature SEBELUM dex asli didekripsi/dimuat — aplikasi
        // hasil bungkus-ulang (signature lain) berhenti di sini.
        int sig = SignatureCheck.verify(this);
        if (sig == SignatureCheck.MISMATCH) {
            SignatureCheck.showBlocked(this);
            throw new RuntimeException(
                    "Signature tidak dikenal — aplikasi menolak jalan (cek signature v2.5)");
        }
        // sig == ERROR -> fail-open: lanjutkan bootstrap normal.
        DexBootstrap.init(this);
    }
}
