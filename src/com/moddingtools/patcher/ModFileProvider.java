package com.moddingtools.patcher;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * ContentProvider minimal buatan sendiri (v1.3) — TANPA androidx.
 *
 * Dipakai sebagai fallback installer sistem: bila PackageInstaller meminta
 * konfirmasi tapi tidak menyertakan confirmation Intent (bug yang terbukti
 * di HP realme XT, v1.2), APK mod TUNGGAL dibuka lewat ACTION_VIEW dengan
 * URI content:// dari provider ini, sehingga UI installer sistem tetap
 * muncul dan user bisa install manual.
 *
 * Keamanan: hanya melayani file *.apk yang namanya polos (tanpa '/' atau
 * ".."), dan hanya dari dua folder yang memang dipakai aplikasi ini:
 * files-dir/il2cpp-work (hasil rebuild, v1.4) dan folder "Modding Tools"
 * (penyimpanan internal), plus cache-dir/il2cpp-work lama (v1.0–v1.3)
 * sebagai fallback bila belum dimigrasi. File di luar itu DITOLAK
 * (FileNotFoundException).
 * Provider ini TIDAK melayani bundle: untuk target split, ACTION_VIEW
 * satu file adalah tindakan yang SALAH (akan menginstall base tanpa mod),
 * jadi InstallReceiver tidak pernah memanggil fallback ini untuk bundle.
 *
 * Didaftarkan di AndroidManifest dengan authority
 * "com.moddingtools.patcher.files" (exported=false, grantUriPermissions).
 */
public class ModFileProvider extends ContentProvider {

    public static final String AUTHORITY = "com.moddingtools.patcher.files";
    public static final String MIME_APK = "application/vnd.android.package-archive";

    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    private static final int CODE_APK = 1;

    static {
        MATCHER.addURI(AUTHORITY, "apk/*", CODE_APK);
    }

    /** URI content:// untuk sebuah file APK mod (dipakai ACTION_VIEW). */
    public static Uri uriForFile(Context context, File apkFile) {
        return Uri.parse("content://" + AUTHORITY + "/apk/" + Uri.encode(apkFile.getName()));
    }

    private String message(int resId, Object... args) {
        Context ctx = getContext();
        return ctx == null ? "ModFileProvider" : ctx.getString(resId, args);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return MIME_APK;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (MATCHER.match(uri) != CODE_APK) {
            throw new FileNotFoundException(message(R.string.provider_error_unknown_uri, String.valueOf(uri)));
        }
        if (mode != null && !"r".equals(mode) && !"rt".equals(mode)) {
            throw new FileNotFoundException(message(R.string.provider_error_write_mode, String.valueOf(mode)));
        }
        String name = uri.getLastPathSegment();
        if (name == null || name.length() == 0
                || name.contains("/") || name.contains("\\") || name.contains("..")
                || !name.toLowerCase().endsWith(".apk")) {
            throw new FileNotFoundException(message(R.string.provider_error_invalid_name, String.valueOf(name)));
        }
        File file = findApkFile(name);
        if (file == null || !file.exists() || !file.isFile()) {
            throw new FileNotFoundException(message(R.string.provider_error_apk_missing, name));
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    /**
     * Cari file APK berdasarkan nama di folder yang diizinkan saja.
     * Urutan: files/il2cpp-work (hasil rebuild terbaru, v1.4) lalu
     * cache/il2cpp-work (lokasi lama v1.0–v1.3, bila belum dimigrasi)
     * lalu "Modding Tools".
     */
    private File findApkFile(String name) {
        Context ctx = getContext();
        if (ctx != null) {
            File work = new File(ctx.getFilesDir(), "il2cpp-work");
            File f = new File(work, name);
            if (f.exists()) return f;
            File legacy = new File(ctx.getCacheDir(), "il2cpp-work");
            File lf = new File(legacy, name);
            if (lf.exists()) return lf;
        }
        File dir = new File(Environment.getExternalStorageDirectory(), SaveLocation.PUBLIC_FOLDER);
        File f = new File(dir, name);
        if (f.exists()) return f;
        return null;
    }

    // --- Operasi lain tidak didukung (provider ini hanya read-only file APK). ---

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException(message(R.string.provider_error_read_only));
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException(message(R.string.provider_error_read_only));
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException(message(R.string.provider_error_read_only));
    }
}
