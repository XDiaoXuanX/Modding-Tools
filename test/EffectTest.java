import com.moddingtools.patcher.EffectParticles;
import com.moddingtools.patcher.EffectSound;
import com.moddingtools.patcher.ThemeManager;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host untuk efek animasi + suara v4.6 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -cp <android.jar> -d build/test-classes \
 *     src/com/moddingtools/patcher/ThemeManager.java \
 *     src/com/moddingtools/patcher/EffectParticles.java \
 *     src/com/moddingtools/patcher/EffectOverlayModel.java \
 *     src/com/moddingtools/patcher/EffectOverlayView.java \
 *     src/com/moddingtools/patcher/EffectSound.java \
 *     build/gen/com/moddingtools/patcher/R.java test/EffectTest.java
 *   java -cp build/test-classes:<android.jar> EffectTest [path-APK-v4.6]
 * (android.jar WAJIB di classpath runtime juga — verifikasi bytecode
 * EffectOverlayView/EffectSound butuh android.view.View /
 * android.media.MediaPlayer. R.java harus digenerate DULU oleh build.sh
 * langkah aapt2. Path APK default: ~/workspace/your_files/
 * Modding_Tools_IL2CPP_Patcher_v4.28.apk — jadi jalankan SETELAH build.)
 *
 * Latar (permintaan user 2026-12-11): bagian Tema ditambah efek animasi
 * (Salju Berjatuhan, Kembang Sakura Berjatuhan, Darah Mengalir Dari Atas
 * Ke Bawah, Air Mengalir Dari Atas Ke Bawah) + efek suaranya.
 * v4.6: partikel DIPERBESAR + DIPERJELAS (salju ~2x), suara disintesis
 * ulang supaya lebih nyata, efek baru Kembang Api + Petir (+ suaranya).
 *
 * Yang diuji:
 *  (A) SIMULASI MODEL MURNI (EffectParticles) — jumlah partikel 30-60
 *      per efek (petir 0 — kilat, bukan partikel); spawn di dalam batas;
 *      tiap langkah y bertambah (jatuh); partikel yang sampai bawah
 *      didaur ulang ke atas (jumlah tetap, y tetap dalam batas);
 *      darah/air lebih cepat dari salju/sakura; goyangan mengubah x;
 *      efek tidak dikenal -> 0 partikel; ukuran v4.6 lebih besar;
 *      kembang api (roket naik -> ledakan radial -> percikan memudar);
 *      petir (kilat + kilatan memudar).
 *  (B) FILE WAV (assets/effects/*.wav) — header WAV benar (RIFF/WAVE,
 *      PCM, mono, 16000 Hz, 16-bit), durasi 2-4 detik, ukuran kecil
 *      (< 200 KB), loop mulus (sampel terakhir ~ sama dengan pertama);
 *      kembang api/petir kaya transient (peak/RMS tinggi).
 *  (C) STATIS KODE — ThemeManager (kunci theme_effect/theme_effect_sound,
 *      7 nama efek, get/save/isValid, suara default mati, resetEffect);
 *      EffectOverlayView (TIDAK menangkap sentuhan: clickable/focusable
 *      false + onTouchEvent false; loop postInvalidateOnAnimation;
 *      start/stop; GONE saat mati); EffectSound (mapping efek->WAV,
 *      volume 0.3, setLooping, start/pause/stop/release); wiring
 *      MainActivity (applyEffect di onCreate/onResume/simpan dialog tema;
 *      onPause hentikan animasi + jeda suara; onDestroy lepas player;
 *      overlay dipasang di decor view; dialog tema punya bagian Efek
 *      Animasi + toggle Suara Efek); paritas string id=en (9 kunci baru);
 *      versi 40/4.9; build.sh men-stage WAV ke APK.
 *  (D) APK FINAL — keenam WAV ada di assets/effects/ dan tersimpan
 *      TANPA kompresi (ZipEntry.STORED — syarat AssetFileDescriptor
 *      openFd yang dipakai EffectSound; WAV terkompresi tidak bisa dibuka
 *      sebagai file descriptor).
 */
public class EffectTest {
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

    /** Ambil semua nama string dari satu strings.xml. */
    static Set<String> stringKeys(String xml) {
        Set<String> keys = new HashSet<String>();
        int i = 0;
        while ((i = xml.indexOf("name=\"", i)) >= 0) {
            int j = xml.indexOf("\"", i + 6);
            if (j < 0) break;
            keys.add(xml.substring(i + 6, j));
            i = j + 1;
        }
        return keys;
    }

    /** Parse header WAV minimal: return {format, channels, sampleRate, bits, dataBytes} atau null. */
    static int[] parseWav(byte[] b) {
        if (b.length < 44) return null;
        if (b[0] != 'R' || b[1] != 'I' || b[2] != 'F' || b[3] != 'F') return null;
        if (b[8] != 'W' || b[9] != 'A' || b[10] != 'V' || b[11] != 'E') return null;
        int fmt = -1, ch = -1, sr = -1, bits = -1, data = -1;
        int pos = 12;
        while (pos + 8 <= b.length) {
            String id = new String(b, pos, 4, StandardCharsets.US_ASCII);
            int size = (b[pos + 4] & 0xFF) | ((b[pos + 5] & 0xFF) << 8)
                    | ((b[pos + 6] & 0xFF) << 16) | ((b[pos + 7] & 0xFF) << 24);
            if (id.equals("fmt ")) {
                fmt = (b[pos + 8] & 0xFF) | ((b[pos + 9] & 0xFF) << 8);
                ch = (b[pos + 10] & 0xFF) | ((b[pos + 11] & 0xFF) << 8);
                sr = (b[pos + 12] & 0xFF) | ((b[pos + 13] & 0xFF) << 8)
                        | ((b[pos + 14] & 0xFF) << 16) | ((b[pos + 15] & 0xFF) << 24);
                bits = (b[pos + 22] & 0xFF) | ((b[pos + 23] & 0xFF) << 8);
            } else if (id.equals("data")) {
                data = size;
                break;
            }
            pos += 8 + size + (size % 2);
        }
        if (fmt < 0 || ch < 0 || sr < 0 || bits < 0 || data < 0) return null;
        return new int[]{fmt, ch, sr, bits, data};
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String apkPath = args.length > 0 ? args[0]
                : "/home/hatch/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.28.apk";
        String tm = read(base + "src/com/moddingtools/patcher/ThemeManager.java");
        String overlay = read(base + "src/com/moddingtools/patcher/EffectOverlayView.java");
        String sound = read(base + "src/com/moddingtools/patcher/EffectSound.java");
        String model = read(base + "src/com/moddingtools/patcher/EffectParticles.java");
        String main = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String manifest = read(base + "AndroidManifest.xml");
        String buildSh = read(base + "build.sh");
        String idStr = read(base + "res/values/strings.xml");
        String enStr = read(base + "res/values-en/strings.xml");

        System.out.println("== (A) Simulasi EffectParticles: jumlah, jatuh, daur ulang, kecepatan ==");
        String[] effects = {"salju", "sakura", "darah", "air"};
        for (String e : effects) {
            EffectParticles p = new EffectParticles(e, 360, 640, new Random(42));
            int n = p.getCount();
            check(n >= 30 && n <= 60, e + ": jumlah partikel 30-60 (dapat " + n + ")");
            boolean inBounds = true;
            for (int i = 0; i < n; i++) {
                EffectParticles.Particle pt = p.get(i);
                if (pt.baseX < 0 || pt.baseX > 360 || pt.y < 0 || pt.y > 640) inBounds = false;
            }
            check(inBounds, e + ": spawn awal di dalam batas layar");
            float[] y0 = new float[n];
            for (int i = 0; i < n; i++) y0[i] = p.get(i).y;
            p.update(1f / 30f);
            boolean allDown = true;
            for (int i = 0; i < n; i++) {
                if (p.get(i).y < y0[i]) allDown = false;
            }
            check(allDown, e + ": satu langkah -> semua partikel turun (y bertambah)");
            // 20 detik: semua partikel pasti sudah didaur ulang minimal sekali.
            for (int s = 0; s < 600; s++) p.update(1f / 30f);
            check(p.getCount() == n, e + ": jumlah tetap " + n + " setelah 20 detik (daur ulang)");
            float minY = 1e9f, maxY = -1e9f;
            for (int i = 0; i < n; i++) {
                minY = Math.min(minY, p.get(i).y);
                maxY = Math.max(maxY, p.get(i).y);
            }
            check(minY < 100, e + ": ada partikel yang baru didaur ulang ke atas (minY " + minY + ")");
            check(maxY <= 640 + 20, e + ": tidak ada partikel yang lolos ke bawah layar (maxY " + maxY + ")");
        }
        // Kecepatan: darah/air (mengalir) lebih cepat dari salju/sakura.
        float vSnow = avgSpeed("salju"), vSakura = avgSpeed("sakura");
        float vBlood = avgSpeed("darah"), vWater = avgSpeed("air");
        check(vBlood > vSnow * 2, "darah jauh lebih cepat dari salju (" + vBlood + " vs " + vSnow + ")");
        check(vWater > vSnow * 2, "air jauh lebih cepat dari salju (" + vWater + " vs " + vSnow + ")");
        check(vSnow < 100 && vSakura < 120, "salju/sakura pelan (<120 px/dtk)");
        // Goyangan mengubah x.
        EffectParticles sw = new EffectParticles("sakura", 360, 640, new Random(3));
        float x0 = sw.get(0).x;
        for (int s = 0; s < 30; s++) sw.update(1f / 30f);
        check(Math.abs(sw.get(0).x - x0) > 0.5f, "goyangan sakura mengubah x");
        // Efek tidak dikenal / mati -> 0 partikel; warna berbeda per efek.
        check(EffectParticles.countFor("mati") == 0, "countFor(mati) = 0");
        check(EffectParticles.countFor("bogus") == 0, "countFor(tidak dikenal) = 0");
        check(EffectParticles.countFor("salju") == 48, "countFor(salju) = 48 (v4.6)");
        check(EffectParticles.countFor("sakura") == 40, "countFor(sakura) = 40 (v4.6)");
        check(EffectParticles.countFor("darah") == 50, "countFor(darah) = 50 (v4.6)");
        check(EffectParticles.countFor("air") == 50, "countFor(air) = 50 (v4.6)");
        check(EffectParticles.countFor("kembangapi") == 60, "countFor(kembangapi) = 60");
        check(EffectParticles.countFor("petir") == 0, "countFor(petir) = 0 (kilat, bukan partikel)");
        check(EffectParticles.colorFor("sakura") != EffectParticles.colorFor("darah")
                        && EffectParticles.colorFor("darah") != EffectParticles.colorFor("air")
                        && EffectParticles.colorFor("air") != EffectParticles.colorFor("salju"),
                "warna partikel berbeda per efek");
        check(EffectParticles.kindOf("darah") == EffectParticles.KIND_BLOOD, "kindOf(darah) = BLOOD");
        check(EffectParticles.kindOf("kembangapi") == EffectParticles.KIND_FIREWORK,
                "kindOf(kembangapi) = FIREWORK");
        check(EffectParticles.kindOf("petir") == EffectParticles.KIND_THUNDER,
                "kindOf(petir) = THUNDER");
        // v4.6: ukuran partikel LEBIH BESAR (salju ~2x v4.5).
        check(avgSize("salju") >= 7 && avgSize("salju") <= 16,
                "salju: diameter rata-rata 7-16 px (~2x v4.5)");
        check(avgSize("sakura") >= 12 && avgSize("sakura") <= 22,
                "sakura: diameter rata-rata 12-22 px");
        check(avgSize("darah") >= 6 && avgSize("darah") <= 11,
                "darah: lebar rata-rata 6-11 px");
        check(avgSize("air") >= 6 && avgSize("air") <= 11,
                "air: lebar rata-rata 6-11 px");
        // v4.6: kembang api — 5 roket + 55 percikan; roket naik, ledakan
        // radial, percikan memudar karena gravitasi.
        EffectParticles fw = new EffectParticles("kembangapi", 360, 640, new Random(42));
        int rockets = 0, sparks = 0;
        for (int i = 0; i < fw.getCount(); i++) {
            if (fw.get(i).phase == 0) rockets++; else sparks++;
        }
        check(rockets == 5 && sparks == 55, "kembangapi: 5 roket + 55 percikan");
        int maxAlive = 0;
        for (int s = 0; s < 150; s++) {
            fw.update(1f / 30f);
            int alive = 0;
            for (int i = 5; i < fw.getCount(); i++) {
                if (fw.get(i).life > 0) alive++;
            }
            maxAlive = Math.max(maxAlive, alive);
        }
        check(maxAlive >= 5, "kembangapi: ledakan terjadi dalam 5 dtk (percikan hidup max "
                + maxAlive + ")");
        check(fw.getCount() == 60, "kembangapi: jumlah tetap 60 setelah 5 detik");
        boolean paletteOk = true;
        for (int i = 5; i < fw.getCount(); i++) {
            int c = fw.get(i).color;
            boolean inPalette = false;
            for (int pc : EffectParticles.FIREWORK_COLORS) if (pc == c) inPalette = true;
            if (!inPalette) paletteOk = false;
        }
        check(paletteOk, "kembangapi: warna percikan dari palet warna-warni");
        // v4.6: petir — 0 partikel, kilat + kilatan memudar.
        EffectParticles th = new EffectParticles("petir", 360, 640, new Random(42));
        check(th.getCount() == 0, "petir: 0 partikel (kilat, bukan partikel)");
        check(th.getFlashAlpha() == 0, "petir: kilatan awal 0");
        for (int s = 0; s < 20; s++) th.update(1f / 30f); // 0,67 dtk
        check(th.getFlashAlpha() > 0.1f, "petir: kilatan muncul setelah 0,67 dtk");
        check(th.getBoltPoints() != null && th.getBoltPoints().length >= 4,
                "petir: polyline kilat ada saat kilatan");
        // Kilatan memudar: dalam 1 dtk berikutnya kilatan harus sempat
        // turun di bawah separuh puncak (sambaran ulang 25% boleh terjadi,
        // tapi kilatan tetap memudar di antaranya).
        float fMax = th.getFlashAlpha();
        boolean faded = false;
        for (int s = 0; s < 30; s++) {
            th.update(1f / 30f);
            fMax = Math.max(fMax, th.getFlashAlpha());
            if (th.getFlashAlpha() < fMax * 0.5f) faded = true;
        }
        check(faded, "petir: kilatan memudar (< 50% puncak dalam 1 dtk)");
        // resize menjaga partikel di dalam batas baru.
        EffectParticles rz = new EffectParticles("salju", 360, 640, new Random(5));
        rz.resize(200, 400);
        boolean ok = true;
        for (int i = 0; i < rz.getCount(); i++) {
            if (rz.get(i).x > 200 || rz.get(i).y > 400) ok = false;
        }
        check(ok, "resize(200x400) menjaga partikel di dalam batas");

        System.out.println("== (B) File WAV efek: header, durasi, ukuran, loop mulus ==");
        String[] wavs = {"snow.wav", "sakura.wav", "blood.wav", "water.wav",
                "firework.wav", "thunder.wav"};
        for (String w : wavs) {
            File f = new File(base + "assets/effects/" + w);
            check(f.exists(), "assets/effects/" + w + " ada");
            if (!f.exists()) continue;
            check(f.length() < 200_000, w + " kecil (<200 KB): " + f.length() + " byte");
            byte[] b = Files.readAllBytes(f.toPath());
            int[] h = parseWav(b);
            check(h != null, w + ": header RIFF/WAVE bisa diparse");
            if (h == null) continue;
            check(h[0] == 1, w + ": format PCM (1)");
            check(h[1] == 1, w + ": mono (1 channel)");
            check(h[2] == 16000, w + ": sample rate 16000 Hz");
            check(h[3] == 16, w + ": 16-bit");
            double dur = h[4] / 2.0 / h[2];
            check(dur >= 2.0 && dur <= 4.0, w + ": durasi 2-4 detik (" + dur + ")");
            // Loop mulus: sampel terakhir ~ sama dengan pertama (periodik).
            int nsamp = h[4] / 2;
            int first = (b[44] & 0xFF) | ((b[45] & 0xFF) << 8);
            if (first >= 32768) first -= 65536;
            int last = (b[44 + (nsamp - 1) * 2] & 0xFF)
                    | ((b[44 + (nsamp - 1) * 2 + 1] & 0xFF) << 8);
            if (last >= 32768) last -= 65536;
            int peak = 0;
            for (int i = 0; i < nsamp; i++) {
                int s = (b[44 + i * 2] & 0xFF) | ((b[44 + i * 2 + 1] & 0xFF) << 8);
                if (s >= 32768) s -= 65536;
                peak = Math.max(peak, Math.abs(s));
            }
            check(Math.abs(last - first) <= Math.max(2000, peak * 0.15),
                    w + ": loop mulus (|terakhir-pertama| " + Math.abs(last - first)
                            + " dari puncak " + peak + ")");
            check(peak > 5000, w + ": terdengar jelas (puncak " + peak + " > 5000)");
            // v4.6: kembang api/petir — energi terkonsentrasi di awal
            // (ledakan/dentuman), ekor loop nyaris hening.
            if (w.equals("firework.wav") || w.equals("thunder.wav")) {
                double eFirst = 0, eLast = 0;
                int half = nsamp / 6; // 0,5 detik
                for (int i = 0; i < half; i++) {
                    int s = sample16(b, i);
                    eFirst += (double) s * s;
                }
                for (int i = nsamp - half; i < nsamp; i++) {
                    int s = sample16(b, i);
                    eLast += (double) s * s;
                }
                check(eFirst > eLast * 4, w + ": energi 0,5 dtk pertama >> ekor "
                        + "(ledakan/dentuman di awal, ekor hening)");
            }
        }

        System.out.println("== (C) Statis: ThemeManager + Overlay + Sound + wiring + string + versi ==");
        check(tm.contains("KEY_EFFECT = \"theme_effect\""), "ThemeManager: KEY_EFFECT theme_effect");
        check(tm.contains("KEY_EFFECT_SOUND = \"theme_effect_sound\""), "ThemeManager: KEY_EFFECT_SOUND");
        check(tm.contains("EFFECT_OFF = \"mati\"") && tm.contains("EFFECT_SNOW = \"salju\"")
                        && tm.contains("EFFECT_SAKURA = \"sakura\"") && tm.contains("EFFECT_BLOOD = \"darah\"")
                        && tm.contains("EFFECT_WATER = \"air\"")
                        && tm.contains("EFFECT_FIREWORK = \"kembangapi\"")
                        && tm.contains("EFFECT_THUNDER = \"petir\""), "ThemeManager: 7 nama efek");
        check(tm.contains("EFFECT_FIREWORK, EFFECT_THUNDER"),
                "ThemeManager: EFFECT_NAMES berisi kembangapi + petir");
        check(tm.contains("public static String getEffect(Context ctx)")
                        && tm.contains("public static void saveEffect(Context ctx, String effect)"),
                "ThemeManager: getEffect/saveEffect ada");
        check(tm.contains("public static boolean isEffectSoundEnabled(Context ctx)")
                        && tm.contains("public static void saveEffectSound(Context ctx, boolean enabled)"),
                "ThemeManager: isEffectSoundEnabled/saveEffectSound ada");
        check(tm.contains("public static void resetEffect(Context ctx)"), "ThemeManager: resetEffect ada");
        check(tm.contains("getBoolean(KEY_EFFECT_SOUND, false)"), "suara efek default MATI");
        check(tm.contains("isValidEffect"), "ThemeManager: isValidEffect (nama tak dikenal -> mati)");

        check(overlay.contains("setClickable(false)"), "Overlay: setClickable(false)");
        check(overlay.contains("setFocusable(false)"), "Overlay: setFocusable(false)");
        check(overlay.contains("public boolean onTouchEvent(MotionEvent event)")
                        && overlay.contains("return false;"), "Overlay: onTouchEvent return false");
        check(overlay.contains("postInvalidateOnAnimation()"), "Overlay: loop postInvalidateOnAnimation");
        check(overlay.contains("public void start()") && overlay.contains("public void stop()"),
                "Overlay: start()/stop() ada");
        check(overlay.contains("setVisibility(GONE)"), "Overlay: GONE saat efek mati");
        check(overlay.contains("EffectParticles"), "Overlay: memakai EffectParticles");
        check(!overlay.contains("setOnTouchListener"), "Overlay: tidak memasang OnTouchListener");

        check(sound.contains("VOLUME = 0.3f"), "Sound: volume rendah 0.3");
        check(sound.contains("setLooping(true)"), "Sound: setLooping(true)");
        check(sound.contains("\"effects/snow.wav\"") && sound.contains("\"effects/sakura.wav\"")
                        && sound.contains("\"effects/blood.wav\"") && sound.contains("\"effects/water.wav\"")
                        && sound.contains("\"effects/firework.wav\"") && sound.contains("\"effects/thunder.wav\""),
                "Sound: mapping 6 efek -> WAV");
        check(sound.contains("assetFor"), "Sound: assetFor() ada");
        check(sound.contains("public synchronized void start(Context ctx, String effect)"),
                "Sound: start() ada");
        check(sound.contains("public synchronized void pause()"), "Sound: pause() ada");
        check(sound.contains("public synchronized void stop()"), "Sound: stop() ada");
        check(sound.contains("public synchronized void release()"), "Sound: release() ada");
        check(sound.contains("player.release()"), "Sound: stop() melepas MediaPlayer (tidak bocor)");

        check(main.contains("private EffectOverlayView effectOverlay;"), "MainActivity: field effectOverlay");
        check(main.contains("private final EffectSound effectSound = new EffectSound();"),
                "MainActivity: field effectSound");
        check(main.contains("private void attachEffectOverlay()")
                        && main.contains("getWindow().getDecorView()"),
                "MainActivity: overlay dipasang di decor view (di atas semua layar)");
        check(main.contains("private void applyEffect()"), "MainActivity: applyEffect() ada");
        check(main.contains("applyEffect();"), "MainActivity: applyEffect() dipanggil");
        check(count(main, "applyEffect();") >= 4, "applyEffect dipanggil >=4x (onCreate/onResume/simpan tema)");
        check(main.contains("protected void onPause()")
                        && main.contains("effectOverlay.stop()")
                        && main.contains("effectSound.pause()"),
                "MainActivity: onPause hentikan animasi + jeda suara");
        check(main.contains("protected void onDestroy()")
                        && main.contains("effectSound.release()"),
                "MainActivity: onDestroy lepas MediaPlayer");
        check(main.contains("R.string.theme_effect_title")
                        && main.contains("R.string.theme_effect_snow")
                        && main.contains("R.string.theme_effect_sakura")
                        && main.contains("R.string.theme_effect_blood")
                        && main.contains("R.string.theme_effect_water")
                        && main.contains("R.string.theme_effect_firework")
                        && main.contains("R.string.theme_effect_thunder")
                        && main.contains("R.string.theme_effect_sound"),
                "Dialog tema: bagian Efek Animasi + toggle Suara Efek");
        check(main.contains("saveEffectChoice"), "Dialog tema: pilihan efek disimpan (saveEffectChoice)");
        check(main.contains("ThemeManager.resetEffect(MainActivity.this)"),
                "Dialog tema: Reset mengembalikan efek/suara ke default");
        check(main.contains("ThemeManager.getEffect(this)"), "MainActivity membaca efek tersimpan");
        check(main.contains("ThemeManager.isEffectSoundEnabled(this)"), "MainActivity membaca toggle suara");
        // Overlay tidak mengganggu PressAnim: tidak ada setOnTouchListener baru.
        check(count(main, "setOnTouchListener") == 0, "MainActivity: tidak ada setOnTouchListener baru (PressAnim aman)");

        String[] newKeys = {"theme_effect_title", "theme_effect_off", "theme_effect_snow",
                "theme_effect_sakura", "theme_effect_blood", "theme_effect_water",
                "theme_effect_firework", "theme_effect_thunder", "theme_effect_sound",
                "theme_effect_test", "theme_effect_preview"};
        for (String k : newKeys) {
            check(idStr.contains("name=\"" + k + "\""), "strings id: " + k + " ada");
            check(enStr.contains("name=\"" + k + "\""), "strings en: " + k + " ada");
        }
        Set<String> idKeys = stringKeys(idStr);
        Set<String> enKeys = stringKeys(enStr);
        check(idKeys.equals(enKeys), "paritas string id=en (" + idKeys.size() + " kunci)");
        check(idStr.contains("efek animasi") && enStr.contains("animation effect"),
                "deskripsi Tema Beranda menyebut efek animasi (id+en)");

        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 39");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.8");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"), "build.sh OUT_APK v4.8");
        check(buildSh.contains("--version-code 59 --version-name 4.28"), "build.sh flag link 40/4.9");
        check(buildSh.contains("assets/effects/") && buildSh.contains("assets/effects/snow.wav")
                        && buildSh.contains("assets/effects/firework.wav")
                        && buildSh.contains("assets/effects/thunder.wav"),
                "build.sh men-stage WAV efek ke APK (6 file)");

        System.out.println("== (D) APK final v4.6: WAV ada + tanpa kompresi (openFd) ==");
        File apk = new File(apkPath);
        check(apk.exists(), "APK v4.6 ada: " + apkPath);
        if (apk.exists()) {
            ZipFile zf = new ZipFile(apk);
            for (String w : wavs) {
                ZipEntry e = zf.getEntry("assets/effects/" + w);
                check(e != null, "APK: assets/effects/" + w + " ada");
                if (e != null) {
                    check(e.getMethod() == ZipEntry.STORED,
                            "APK: " + w + " STORED (tanpa kompresi — syarat openFd)");
                    check(e.getSize() > 10000, "APK: " + w + " ukuran wajar (" + e.getSize() + ")");
                }
            }
            zf.close();
            // apksigner/zipalign dicek terpisah (badging + verify) oleh build.
        }

        System.out.println();
        if (fails == 0) {
            System.out.println("EffectTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("EffectTest: FAIL (" + fails + " dari " + checks + " cek)");
            System.exit(1);
        }
    }

    /** Sampel PCM 16-bit ke-i dari data WAV (header 44 byte). */
    static int sample16(byte[] b, int idx) {
        int s = (b[44 + idx * 2] & 0xFF) | ((b[44 + idx * 2 + 1] & 0xFF) << 8);
        if (s >= 32768) s -= 65536;
        return s;
    }

    // Helper lokal (Java 7: tidak ada lambda di sini supaya konsisten).
    static float avgSpeed(String e) {
        EffectParticles p = new EffectParticles(e, 360, 640, new Random(7));
        float s = 0;
        for (int i = 0; i < p.getCount(); i++) s += p.get(i).speedY;
        return s / p.getCount();
    }

    /** Ukuran rata-rata partikel satu efek. */
    static float avgSize(String e) {
        EffectParticles p = new EffectParticles(e, 360, 640, new Random(7));
        float s = 0;
        for (int i = 0; i < p.getCount(); i++) s += p.get(i).size;
        return p.getCount() == 0 ? 0 : s / p.getCount();
    }
}
