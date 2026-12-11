import com.moddingtools.patcher.EffectOverlayModel;
import com.moddingtools.patcher.EffectParticles;
import com.moddingtools.patcher.ThemeManager;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;
import java.util.Set;
import java.util.HashSet;

/**
 * Harness host untuk perbaikan efek animasi v4.4 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -cp <android.jar> -d build/test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     src/com/moddingtools/patcher/EffectParticles.java \
 *     src/com/moddingtools/patcher/EffectOverlayModel.java \
 *     test/EffectOverlayTest.java
 *   java -cp build/test-classes:<android.jar> EffectOverlayTest
 * (android.jar WAJIB di classpath runtime juga — ThemeManager butuh
 * android.content.Context saat class dimuat.)
 *
 * Latar (laporan user 2026-12-11): efek animasi v4.2 TIDAK MUNCUL sama
 * sekali, tapi SUARANYA BERFUNGSI. Diagnosis dari kode: bug cold-start —
 * setEffect() saat view belum terukur (lebar 0) membuang efek (model=null
 * + GONE); start() tetap menyetel running=true; onSizeChanged() sesudah
 * layout membuat model baru TAPI tidak pernah menampilkan overlay dan
 * tidak invalidate — overlay TERTINGGAL GONE selamanya. Plus: salju putih
 * tidak terlihat di tema Terang.
 *
 * Yang diuji:
 *  (A) SIMULASI MODEL MURNI (EffectOverlayModel) — urutan cold-start
 *      persis seperti onCreate/onResume (setEffect SEBELUM layout ->
 *      start() -> layout -> HARUS VISIBLE + loop jalan + partikel
 *      bergerak); setEffect menyimpan efek walau belum terukur; pilih
 *      efek dari dialog sesudah layout langsung VISIBLE; start() dua
 *      kali tetap jalan (tidak macet, model tidak dibuat ulang);
 *      stop() menghentikan loop tapi frame terakhir tetap tampil;
 *      setEffect("mati")/tak dikenal -> GONE + loop mati; resize
 *      menjaga partikel di dalam batas.
 *  (B) WARNA MENGIKUTI TEMA (EffectParticles.colorFor 2 argumen) —
 *      semua efek kontras >= 3.0 di tema Terang (latar putih) DAN Gelap
 *      (latar 0xFF121212); salju di Terang BUKAN putih polos, di Gelap
 *      tetap putih; varian 1 argumen tetap = varian gelap (kompatibel
 *      v4.2); rasio kontras + luminansi masuk akal.
 *  (C) STATIS WIRING — EffectOverlayView mendelegasikan ke model
 *      (onSizeChanged tampilkan + invalidate; start selalu invalidate;
 *      setThemeBackground; isMeasured) + tetap tidak menangkap sentuhan;
 *      MainActivity (applyEffect: bringToFront + setThemeBackground +
 *      post terapkan-ulang cold-start; previewEffect; showScreen
 *      bringToFront; tombol Tes Efek di dialog Tema + PressAnim +
 *      dismiss); string baru (paritas id=en, total 612); versi 42/4.11.
 *      v4.6: efek baru Kembang Api + Petir (model + kontras) dan
 *      ukuran partikel lebih besar (salju ~2x).
 */
public class EffectOverlayTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("  FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    static int count(String s, String sub) {
        int n = 0, i = 0;
        while ((i = s.indexOf(sub, i)) >= 0) {
            n++;
            i += sub.length();
        }
        return n;
    }

    /** Semua partikel efek tertentu ukurannya dalam [lo, hi]? */
    static boolean sizesInRange(String effect, float lo, float hi) {
        EffectParticles p = new EffectParticles(effect, 360, 640, new Random(11));
        for (int i = 0; i < p.getCount(); i++) {
            float s = p.get(i).size;
            if (s < lo - 0.01f || s > hi + 0.01f) return false;
        }
        return p.getCount() > 0;
    }

    static Set<String> stringKeys(String xml) {
        Set<String> out = new HashSet<String>();
        int i = 0;
        while ((i = xml.indexOf("name=\"", i)) >= 0) {
            int s = i + 6;
            int e = xml.indexOf("\"", s);
            if (e < 0) break;
            out.add(xml.substring(s, e));
            i = e + 1;
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String modelSrc = read(base + "src/com/moddingtools/patcher/EffectOverlayModel.java");
        String overlay = read(base + "src/com/moddingtools/patcher/EffectOverlayView.java");
        String main = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String manifest = read(base + "AndroidManifest.xml");
        String buildSh = read(base + "build.sh");
        String idStr = read(base + "res/values/strings.xml");
        String enStr = read(base + "res/values-en/strings.xml");

        System.out.println("== (A) Simulasi cold-start (urutan onCreate/onResume) ==");
        // Urutan persis v4.2 yang rusak: setEffect SEBELUM layout.
        EffectOverlayModel cold = new EffectOverlayModel(new Random(1));
        cold.setEffect("salju");
        check("salju".equals(cold.getEffect()), "cold: setEffect sebelum layout MENYIMPAN efek (bukan dibuang)");
        check(!cold.isVisible() && cold.getModel() == null && !cold.isMeasured(),
                "cold: sebelum layout overlay belum tampil + model belum ada");
        cold.start(); // onCreate/onResume memanggil start() walau belum terukur
        check(cold.isRunning(), "cold: start() sebelum layout menyetel running=true");
        // Layout pertama tiba (onSizeChanged) — di v4.2 overlay tertinggal GONE.
        cold.onSizeChanged(360, 640);
        check(cold.isVisible(), "cold: sesudah layout overlay HARUS VISIBLE (perbaikan utama v4.4)");
        check(cold.isRunning(), "cold: loop tetap jalan sesudah layout");
        check(cold.getModel() != null && cold.getModel().getCount() == 48,
                "cold: model salju dibuat saat layout (48 partikel v4.6)");
        boolean inBounds = true;
        for (int i = 0; i < cold.getModel().getCount(); i++) {
            EffectParticles.Particle p = cold.getModel().get(i);
            if (p.x < 0 || p.x > 360 || p.y < 0 || p.y > 640) inBounds = false;
        }
        check(inBounds, "cold: partikel spawn di dalam batas layar");
        float[] y0 = new float[cold.getModel().getCount()];
        for (int i = 0; i < cold.getModel().getCount(); i++) y0[i] = cold.getModel().get(i).y;
        cold.getModel().update(1f / 30f);
        boolean allDown = true;
        for (int i = 0; i < cold.getModel().getCount(); i++) {
            if (cold.getModel().get(i).y < y0[i]) allDown = false;
        }
        check(allDown, "cold: satu frame -> semua partikel turun (loop jalan)");

        // Cold-start dengan efek lain (darah) + start SEBELUM setEffect? Tidak:
        // urutan applyEffect() = setEffect lalu start; uji juga onResume
        // kedua (applyEffect dipanggil lagi sesudah layout): tetap jalan.
        cold.onSizeChanged(360, 640); // layout ulang (rotasi) — resize, bukan recreate
        check(cold.isVisible() && cold.isRunning() && cold.getModel().getCount() == 48,
                "cold: layout ulang (rotasi) tidak mematikan overlay");
        cold.setEffect("salju"); // applyEffect() kedua (onResume)
        check(cold.isVisible() && cold.isRunning() && cold.getModel() != null,
                "cold: applyEffect() kedua (onResume) overlay tetap tampil + jalan");

        System.out.println("== (A2) Pilih efek dari dialog sesudah layout ==");
        EffectOverlayModel dlg = new EffectOverlayModel(new Random(2));
        dlg.onSizeChanged(360, 640); // aplikasi sudah jalan, layout selesai
        dlg.setEffect("sakura");
        check(dlg.isVisible() && dlg.getModel() != null && dlg.getModel().getCount() == 40,
                "dialog: setEffect sesudah layout langsung VISIBLE + model 40");
        EffectParticles before = dlg.getModel();
        dlg.start();
        dlg.start(); // start() dua kali (applyEffect + pratinjau)
        check(dlg.isRunning() && dlg.isVisible() && dlg.getModel() == before,
                "dialog: start() dua kali tetap jalan, model TIDAK dibuat ulang");
        dlg.stop();
        check(!dlg.isRunning() && dlg.isVisible(),
                "dialog: stop() hentikan loop, frame terakhir tetap tampil");
        dlg.start();
        check(dlg.isRunning(), "dialog: start() lagi sesudah stop jalan kembali");
        dlg.onSizeChanged(200, 400);
        check(dlg.getModel() == before, "dialog: resize memakai model yang sama (bukan recreate)");
        boolean inBounds2 = true;
        for (int i = 0; i < dlg.getModel().getCount(); i++) {
            if (dlg.getModel().get(i).x > 200 || dlg.getModel().get(i).y > 400) inBounds2 = false;
        }
        check(inBounds2, "dialog: resize(200x400) menjaga partikel di dalam batas");

        System.out.println("== (A3) Efek mati / tak dikenal ==");
        EffectOverlayModel off = new EffectOverlayModel(new Random(3));
        off.onSizeChanged(360, 640);
        off.setEffect("salju");
        off.start();
        check(off.isVisible() && off.isRunning(), "mati: salju jalan dulu (prasyarat)");
        off.setEffect("mati");
        check(!off.isVisible() && off.getModel() == null && !off.isRunning(),
                "mati: setEffect(mati) -> GONE + model null + loop mati");
        off.setEffect("bogus");
        check(ThemeManager.EFFECT_OFF.equals(off.getEffect()) && !off.isVisible(),
                "mati: efek tak dikenal -> diperlakukan sebagai mati");
        off.setEffect(null);
        check(ThemeManager.EFFECT_OFF.equals(off.getEffect()),
                "mati: setEffect(null) -> mati (aman)");
        off.start();
        check(!off.isRunning(), "mati: start() saat efek mati tidak jalan");
        // Latar tema disimpan + warna cat mengikuti.
        off.setBackground(0xFFFFFFFF);
        check(off.getBackground() == 0xFFFFFFFF, "tema: setBackground tersimpan");

        System.out.println("== (B) Warna partikel mengikuti tema (kontras) ==");
        check(Math.abs(EffectParticles.contrastRatio(0xFFFFFFFF, 0xFF000000) - 21.0) < 0.01,
                "kontras: putih vs hitam = 21.0");
        check(Math.abs(EffectParticles.contrastRatio(0xFF123456, 0xFF123456) - 1.0) < 0.001,
                "kontras: warna sama dengan dirinya = 1.0");
        check(Math.abs(EffectParticles.luminance(0xFFFFFFFF) - 1.0) < 0.001,
                "luminansi: putih = 1.0");
        check(Math.abs(EffectParticles.luminance(0xFF000000)) < 0.001,
                "luminansi: hitam = 0.0");
        String[] effects = {"salju", "sakura", "darah", "air", "kembangapi", "petir"};
        int lightBg = 0xFFFFFFFF; // latar tema Terang (preset)
        int darkBg = 0xFF121212;  // latar tema Gelap (preset)
        for (String e : effects) {
            double cLight = EffectParticles.contrastRatio(
                    EffectParticles.colorFor(e, lightBg), lightBg);
            double cDark = EffectParticles.contrastRatio(
                    EffectParticles.colorFor(e, darkBg), darkBg);
            check(cLight >= 3.0, e + ": kontras di tema Terang >= 3.0 (dapat "
                    + String.format("%.2f", cLight) + ")");
            check(cDark >= 3.0, e + ": kontras di tema Gelap >= 3.0 (dapat "
                    + String.format("%.2f", cDark) + ")");
        }
        check(EffectParticles.colorFor("salju", lightBg) != 0xFFFFFFFF,
                "salju di Terang BUKAN putih polos (dulu tidak terlihat)");
        check(EffectParticles.colorFor("salju", darkBg) == 0xFFFFFFFF,
                "salju di Gelap tetap putih");
        check(EffectParticles.colorFor("sakura", lightBg)
                        != EffectParticles.colorFor("sakura", darkBg),
                "sakura beda warna Terang vs Gelap");
        check(EffectParticles.colorFor("salju") == EffectParticles.colorFor("salju", darkBg),
                "colorFor 1 argumen = varian gelap (kompatibel v4.2)");
        check(EffectParticles.colorFor("bogus", lightBg) == EffectParticles.colorFor("salju", lightBg),
                "colorFor tak dikenal -> warna salju");
        // Latar custom abu-abu tengah: warna terpilih tetap terlihat.
        double cMid = EffectParticles.contrastRatio(
                EffectParticles.colorFor("salju", 0xFF808080), 0xFF808080);
        check(cMid >= 3.0, "salju di latar custom abu-abu kontras >= 3.0 (dapat "
                + String.format("%.2f", cMid) + ")");
        // v4.6: palet percikan kembang api di latar terang — semua warna
        // yang dipakai kontrasnya cukup (>= 2,5).
        for (int c : EffectParticles.sparkPaletteFor(0xFFFFFFFF)) {
            check(EffectParticles.contrastRatio(c, 0xFFFFFFFF) >= 2.5,
                    "palet kembang api Terang: kontras >= 2,5 (0x"
                            + Integer.toHexString(c) + ")");
        }
        check(EffectParticles.sparkPaletteFor(0xFFFFFFFF).length >= 3,
                "palet kembang api Terang: >= 3 warna tersisa");
        check(EffectParticles.contrastRatio(EffectParticles.COLOR_BOLT_OUTER, 0xFFFFFFFF) >= 3.0
                        && EffectParticles.contrastRatio(EffectParticles.COLOR_BOLT_OUTER, 0xFF121212) >= 3.0,
                "kilat: garis luar ungu kontras >= 3,0 di kedua tema");

        System.out.println("== (B2) v4.6: ukuran lebih besar + efek baru di model ==");
        // Ukuran partikel v4.6 (semua partikel dalam rentang baru).
        check(sizesInRange("salju", 7f, 16f), "salju: diameter 7-16 px (~2x v4.5)");
        check(sizesInRange("sakura", 12f, 22f), "sakura: diameter 12-22 px");
        check(sizesInRange("darah", 6f, 11f), "darah: lebar 6-11 px");
        check(sizesInRange("air", 6f, 11f), "air: lebar 6-11 px");
        // Kembang api lewat model (cold-start juga harus jalan).
        EffectOverlayModel fw = new EffectOverlayModel(new Random(7));
        fw.setEffect("kembangapi");
        fw.start();
        fw.onSizeChanged(360, 640);
        check(fw.isVisible() && fw.getModel() != null && fw.getModel().getCount() == 60,
                "kembangapi: cold-start VISIBLE + model 60 (5 roket + 55 percikan)");
        int rockets = 0, sparks = 0;
        for (int i = 0; i < fw.getModel().getCount(); i++) {
            if (fw.getModel().get(i).phase == 0) rockets++; else sparks++;
        }
        check(rockets == 5 && sparks == 55, "kembangapi: 5 roket + 55 percikan");
        int maxAlive = 0;
        for (int s = 0; s < 150; s++) {
            fw.getModel().update(1f / 30f);
            int alive = 0;
            for (int i = 5; i < fw.getModel().getCount(); i++) {
                if (fw.getModel().get(i).life > 0) alive++;
            }
            maxAlive = Math.max(maxAlive, alive);
        }
        check(maxAlive >= 5, "kembangapi: ledakan terjadi dalam 5 dtk (percikan hidup max "
                + maxAlive + ")");
        // Petir lewat model: 0 partikel, kilatan muncul, lalu memudar.
        EffectOverlayModel th = new EffectOverlayModel(new Random(8));
        th.setEffect("petir");
        th.start();
        th.onSizeChanged(360, 640);
        check(th.isVisible() && th.getModel() != null && th.getModel().getCount() == 0,
                "petir: cold-start VISIBLE + model 0 partikel");
        for (int s = 0; s < 20; s++) th.getModel().update(1f / 30f); // 0,67 dtk
        check(th.getModel().getFlashAlpha() > 0.1f, "petir: kilatan muncul setelah 0,67 dtk");
        check(th.getModel().getBoltPoints() != null
                        && th.getModel().getBoltPoints().length >= 4,
                "petir: polyline kilat ada saat kilatan");
        float fMax = th.getModel().getFlashAlpha();
        boolean faded = false;
        for (int s = 0; s < 30; s++) {
            th.getModel().update(1f / 30f);
            fMax = Math.max(fMax, th.getModel().getFlashAlpha());
            if (th.getModel().getFlashAlpha() < fMax * 0.5f) faded = true;
        }
        check(faded, "petir: kilatan memudar (< 50% puncak dalam 1 dtk)");

        System.out.println("== (C) Statis: View + MainActivity + string + versi ==");
        check(overlay.contains("EffectOverlayModel"), "View: memakai EffectOverlayModel");
        check(overlay.contains("private void syncState()"), "View: syncState() ada");
        check(overlay.contains("state.onSizeChanged(w, h)"), "View: onSizeChanged delegasi ke model");
        check(overlay.contains("public void setThemeBackground(int background)"),
                "View: setThemeBackground() ada");
        check(overlay.contains("public boolean isMeasured()"), "View: isMeasured() ada");
        check(overlay.contains("setClickable(false)"), "View: setClickable(false) tetap");
        check(overlay.contains("setFocusable(false)"), "View: setFocusable(false) tetap");
        check(overlay.contains("public boolean onTouchEvent(MotionEvent event)")
                        && overlay.contains("return false;"), "View: onTouchEvent return false tetap");
        check(overlay.contains("postInvalidateOnAnimation()"), "View: loop postInvalidateOnAnimation tetap");
        check(overlay.contains("setVisibility(GONE)"), "View: GONE saat efek mati tetap");
        check(overlay.contains("EffectParticles"), "View: memakai EffectParticles");
        check(!overlay.contains("setOnTouchListener"), "View: tidak memasang OnTouchListener");
        check(modelSrc.contains("visible = true;"), "Model: onSizeChanged/start menampilkan overlay");
        check(modelSrc.contains("JANGAN buang efeknya"), "Model: setEffect menyimpan efek sebelum terukur");

        check(main.contains("private boolean effectReapplyPending;"),
                "Main: flag effectReapplyPending ada");
        check(main.contains("effectOverlay.bringToFront()"), "Main: bringToFront() dipanggil");
        check(count(main, "effectOverlay.bringToFront()") >= 3,
                "Main: bringToFront di applyEffect + previewEffect + showScreen (>=3x)");
        check(main.contains("effectOverlay.setThemeBackground(ThemeManager.getCurrent(this).background)"),
                "Main: warna partikel diatur dari tema saat ini");
        check(main.contains("effectOverlay.isMeasured()"), "Main: applyEffect cek isMeasured (cold-start)");
        check(main.contains("effectOverlay.post(new Runnable()"), "Main: post terapkan-ulang sesudah layout");
        check(main.contains("private void previewEffect(String effect)"), "Main: previewEffect() ada");
        check(main.contains("R.string.theme_effect_test"), "Main: tombol Tes Efek di dialog Tema");
        check(main.contains("PressAnim.attach(btnTestEffect)"), "Main: tombol Tes Efek ikut PressAnim");
        check(main.contains("previewEffect(preview)"), "Main: Tes Efek memanggil previewEffect");
        int testBtn = main.indexOf("btnTestEffect.setOnClickListener");
        int testBtnEnd = main.indexOf("root.addView(btnTestEffect)", testBtn);
        String testBtnBlock = testBtn >= 0 && testBtnEnd > testBtn
                ? main.substring(testBtn, testBtnEnd) : "";
        check(testBtnBlock.contains("dlgRef[0].dismiss()"),
                "Main: Tes Efek menutup dialog (pratinjau terlihat penuh)");
        check(main.contains("R.string.theme_effect_preview"), "Main: toast pratinjau ada");
        check(main.contains("R.string.theme_effect_firework")
                        && main.contains("R.string.theme_effect_thunder"),
                "Main: dialog Tema punya label Kembang Api + Petir");
        check(overlay.contains("drawThunder") && overlay.contains("drawFirework")
                        && overlay.contains("drawFalling"),
                "View: gambar petir/kembang api/jatuh terpisah");
        check(overlay.contains("static int darken"), "View: darken() garis tepi ada");

        check(idStr.contains("name=\"theme_effect_test\""), "strings id: theme_effect_test ada");
        check(enStr.contains("name=\"theme_effect_test\""), "strings en: theme_effect_test ada");
        check(idStr.contains("name=\"theme_effect_preview\""), "strings id: theme_effect_preview ada");
        check(enStr.contains("name=\"theme_effect_preview\""), "strings en: theme_effect_preview ada");
        Set<String> idKeys = stringKeys(idStr);
        Set<String> enKeys = stringKeys(enStr);
        check(idKeys.equals(enKeys), "paritas string id=en (" + idKeys.size() + " kunci)");
        check(idKeys.size() == 974, "jumlah string 974 (822 v4.21 + 43 Anti-Split v4.22 + 1 Tampilkan v4.25)");
        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 39");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.8");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"), "build.sh OUT_APK v4.8");
        check(buildSh.contains("--version-code 59 --version-name 4.28"), "build.sh flag link 40/4.9");

        System.out.println();
        if (fails == 0) {
            System.out.println("EffectOverlayTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("EffectOverlayTest: FAIL (" + fails + " dari " + checks + " cek)");
            System.exit(1);
        }
    }
}
