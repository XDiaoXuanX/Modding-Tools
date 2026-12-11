package com.moddingtools.patcher;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Menyuntikkan file dex ke PathClassLoader aplikasi (teknik yang sama
 * seperti MultiDex: refleksi ke dalvik.system.DexPathList). Dipanggil
 * dari DexBootstrap.attachBaseContext — SEBELUM sistem menginstansiasi
 * komponen manifest apa pun — jadi MainActivity/InstallReceiver/
 * ModFileProvider yang tinggal di dex asli bisa dimuat sistem seperti biasa.
 *
 * Tanda tangan makeDexElements berbeda-beda per API level, jadi dicoba
 * berurutan dari yang terbaru ke yang lama. API 24-25: 3 argumen
 * (List, File, List). API 26+: 4 argumen (List, File, List, ClassLoader).
 * Dex asli ditaruh PALING DEPAN supaya menang bila ada nama class yang
 * sama dengan fake dex (seharusnya tidak ada yang sama).
 */
final class DexInjector {
    static void inject(Context ctx, File dexFile) throws Exception {
        ClassLoader cl = ctx.getClassLoader();
        Object pathList = getFieldValue(cl, "pathList");
        Field dexElementsField = findField(pathList.getClass(), "dexElements");
        dexElementsField.setAccessible(true);
        Object[] oldElements = (Object[]) dexElementsField.get(pathList);

        List<IOException> suppressed = new ArrayList<IOException>();
        File optDir = ctx.getCodeCacheDir();
        List<File> files = new ArrayList<File>();
        files.add(dexFile);
        Object[] newElements = makeElements(pathList.getClass(), files, optDir, suppressed, cl);
        if (!suppressed.isEmpty()) throw suppressed.get(0);

        Object[] combined = (Object[]) Array.newInstance(
                oldElements.getClass().getComponentType(),
                newElements.length + oldElements.length);
        System.arraycopy(newElements, 0, combined, 0, newElements.length);
        System.arraycopy(oldElements, 0, combined, newElements.length, oldElements.length);
        dexElementsField.set(pathList, combined);
    }

    private static Object[] makeElements(Class<?> dpl, List<File> files, File optDir,
                                         List<IOException> suppressed, ClassLoader cl) throws Exception {
        Class<?>[][] sigs = {
                {List.class, File.class, List.class, ClassLoader.class},
                {ArrayList.class, File.class, ArrayList.class, ClassLoader.class},
                {List.class, File.class, List.class},
                {ArrayList.class, File.class, ArrayList.class},
        };
        Exception last = null;
        for (Class<?>[] sig : sigs) {
            try {
                Method m = dpl.getDeclaredMethod("makeDexElements", sig);
                m.setAccessible(true);
                Object[] args = sig.length == 4
                        ? new Object[]{files, optDir, suppressed, cl}
                        : new Object[]{files, optDir, suppressed};
                return (Object[]) m.invoke(null, args);
            } catch (NoSuchMethodException e) {
                last = e;
            }
        }
        throw new NoSuchMethodException("makeDexElements tidak ditemukan: " + last);
    }

    private static Object getFieldValue(Object obj, String name) throws Exception {
        Field f = findField(obj.getClass(), name);
        f.setAccessible(true);
        return f.get(obj);
    }

    private static Field findField(Class<?> cls, String name) throws NoSuchFieldException {
        Class<?> c = cls;
        while (c != null) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name + " tidak ditemukan di " + cls.getName());
    }

    private DexInjector() {}
}
