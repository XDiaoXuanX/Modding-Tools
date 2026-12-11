package com.moddingtools.protector.fakedex;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * Application stub untuk APK hasil Protector FakeDex (bagian 2).
 *
 * SATU-SATUNYA class aplikasi target yang tinggal di fake dex
 * (classes.dex yang terlihat di APK hasil). Tugasnya:
 *  1. saat proses target dibuat, dekripsi semua dex asli dari
 *     assets/fakedex/dexN.enc lalu suntikkan ke PathClassLoader
 *     (lihat FdBootstrap/FdInjector — teknik yang sama seperti
 *     bootstrap fake dex aplikasi Modding Tools sendiri sejak v2.4);
 *  2. bila target punya Application sendiri, instansiasi + attach
 *     + teruskan lifecycle ke Application asli itu (BEST-EFFORT —
 *     instance yang terdaftar di sistem tetap FdApplication ini,
 *     jadi callback yang didaftarkan Application asli ke dirinya
 *     sendiri tidak dilihat framework; untuk game Unity seperti MBS
 *     yang TIDAK punya Application sendiri, langkah ini dilewati).
 *
 * Logika target TIDAK ada di sini — hanya bootstrap + delegasi.
 */
public class FdApplication extends Application {
    private static final String TAG = "FdApplication";

    /** Application asli target, null bila target tidak punya. */
    private Application original;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        FdBootstrap.init(this);
        String origName = FdBootstrap.getOriginalAppClass();
        if (origName != null && origName.length() > 0) {
            try {
                Class<?> c = Class.forName(origName);
                Object o = c.getDeclaredConstructor().newInstance();
                if (o instanceof Application) {
                    original = (Application) o;
                    // Application.attach(Context) adalah cara framework
                    // memasang base context — dipanggil via refleksi
                    // karena method-nya protected.
                    Method attach = Application.class.getDeclaredMethod(
                            "attach", Context.class);
                    attach.setAccessible(true);
                    attach.invoke(original, base);
                    Log.i(TAG, "Application asli di-attach: " + origName);
                } else {
                    Log.w(TAG, "Class asli bukan Application: " + origName);
                }
            } catch (Throwable t) {
                // Best-effort: delegasi gagal bukan berarti aplikasi
                // harus mati — lanjut sebagai FdApplication sendiri.
                Log.e(TAG, "Gagal attach Application asli " + origName
                        + " — lanjut tanpa delegasi", t);
                original = null;
            }
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (original != null) {
            try {
                original.onCreate();
            } catch (Throwable t) {
                Log.e(TAG, "onCreate Application asli gagal", t);
            }
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (original != null) {
            try {
                original.onConfigurationChanged(newConfig);
            } catch (Throwable t) {
                Log.e(TAG, "onConfigurationChanged asli gagal", t);
            }
        }
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (original != null) {
            try {
                original.onLowMemory();
            } catch (Throwable t) {
                Log.e(TAG, "onLowMemory asli gagal", t);
            }
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (original != null) {
            try {
                original.onTrimMemory(level);
            } catch (Throwable t) {
                Log.e(TAG, "onTrimMemory asli gagal", t);
            }
        }
    }

    @Override
    public void onTerminate() {
        if (original != null) {
            try {
                original.onTerminate();
            } catch (Throwable t) {
                Log.e(TAG, "onTerminate asli gagal", t);
            }
        }
        super.onTerminate();
    }
}
