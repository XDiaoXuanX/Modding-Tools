package com.moddingtools.patcher;

import java.util.Random;

/**
 * Model partikel efek animasi v4.2 (diperbesar v4.6, efek baru v4.6) —
 * Java murni, tanpa Android.
 *
 * Satu partikel jatuh dari atas ke bawah; yang sampai bawah didaur ulang
 * ke atas dengan posisi x baru. Dipakai EffectOverlayView (gambar) dan
 * diuji langsung di host (EffectTest). Koordinat dalam piksel terhadap
 * lebar/tinggi view; semua gerak diskalakan per detik (dt), jadi laju
 * sama di layar apa pun.
 *
 * Jenis partikel (satu efek = satu jenis):
 * - SNOW (salju): serpih putih kecil, turun pelan + goyangan kiri-kanan.
 * - SAKURA: kelopak merah muda, turun pelan + ayunan lebih lebar.
 * - BLOOD (darah): tetes/garis merah, turun CEPAT (mengalir).
 * - WATER (air): tetes/garis biru, turun cepat.
 * - FIREWORK (kembang api, v4.6): roket meluncur dari bawah lalu
 *   MELEDAK di udara jadi semburan percikan warna-warni (gravitasi +
 *   memudar); roket yang meledak muncul lagi dari bawah.
 * - THUNDER (petir, v4.6): BUKAN partikel — kilat bergerigi menyambar
 *   dari atas + kilatan cahaya layar yang memudar cepat; sambaran
 *   terjadi acak tiap beberapa detik.
 *
 * v4.6 — PERBESAR + PERJELAS (permintaan user): salju ~2x diameter
 * (3-8 px -> 7-16 px), sakura lebih besar (7-13 px -> 12-22 px),
 * darah/air lebih tebal (3-6 px -> 6-11 px) + garis lebih panjang;
 * jumlah partikel naik sedikit tapi tetap ringan (40-60 per efek).
 * Garis tepi/bayangan digambar oleh EffectOverlayView (warna partikel
 * digelapkan) supaya partikel menonjol di kedua tema.
 */
public final class EffectParticles {

    /** Jenis partikel — indeks sama dengan urutan EFFECT_NAMES di ThemeManager. */
    public static final int KIND_SNOW = 0;
    public static final int KIND_SAKURA = 1;
    public static final int KIND_BLOOD = 2;
    public static final int KIND_WATER = 3;
    public static final int KIND_FIREWORK = 4;
    public static final int KIND_THUNDER = 5;

    /** Jumlah partikel per efek — sedikit (30-60) supaya ringan. */
    public static final int COUNT_SNOW = 48;
    public static final int COUNT_SAKURA = 40;
    public static final int COUNT_BLOOD = 50;
    public static final int COUNT_WATER = 50;
    /** Kembang api: 5 roket + 55 percikan = 60. */
    public static final int COUNT_FIREWORK = 60;
    public static final int ROCKET_COUNT = 5;
    public static final int SPARK_COUNT = COUNT_FIREWORK - ROCKET_COUNT;
    /** Petir: 0 partikel — kilat + kilatan disimpan terpisah (bolt/flash). */
    public static final int COUNT_THUNDER = 0;

    /** Warna partikel (ARGB, dipakai EffectOverlayView). */
    public static final int COLOR_SNOW = 0xFFFFFFFF;   // putih (latar gelap)
    public static final int COLOR_SNOW_LIGHT = 0xFF607D8B; // biru-abu (latar terang)
    public static final int COLOR_SAKURA = 0xFFF8BBD0; // merah muda (latar gelap)
    public static final int COLOR_SAKURA_LIGHT = 0xFFE91E63; // merah muda pekat (latar terang)
    public static final int COLOR_BLOOD = 0xFFE53935;  // merah (kedua tema)
    public static final int COLOR_WATER = 0xFF42A5F5;  // biru (latar gelap)
    public static final int COLOR_WATER_LIGHT = 0xFF1976D2; // biru pekat (latar terang)
    /** Kembang api: warna wakil (dipakai colorFor) — emas di latar gelap,
     * merah di latar terang (keduanya kontras >= 3,0). */
    public static final int COLOR_FIREWORK = 0xFFFFD54F;       // emas (latar gelap)
    public static final int COLOR_FIREWORK_LIGHT = 0xFFFF5252; // merah (latar terang)
    /** Petir: warna wakil — kuning pucat di latar gelap, ungu di latar terang. */
    public static final int COLOR_THUNDER = 0xFFFFFF8D;       // kuning pucat (latar gelap)
    public static final int COLOR_THUNDER_LIGHT = 0xFF7E57C2; // ungu (latar terang)
    /** Palet percikan kembang api (warna-warni). */
    public static final int[] FIREWORK_COLORS = {
            0xFFFF5252, // merah
            0xFFFFD54F, // emas
            0xFF448AFF, // biru
            0xFF69F0AE, // hijau
            0xFFE040FB, // ungu
            0xFFFFAB40, // oranye
    };
    /** Warna garis luar kilat (ungu — terlihat di kedua tema) + inti putih. */
    public static final int COLOR_BOLT_OUTER = 0xFF7E57C2;
    public static final int COLOR_BOLT_INNER = 0xFFFFFFFF;

    /** Gravitasi percikan kembang api (px/detik^2). */
    public static final float SPARK_GRAVITY = 320f;

    /** Jumlah partikel untuk satu efek; 0 bila efek tidak dikenal / "mati". */
    public static int countFor(String effect) {
        if (ThemeManager.EFFECT_SNOW.equals(effect)) return COUNT_SNOW;
        if (ThemeManager.EFFECT_SAKURA.equals(effect)) return COUNT_SAKURA;
        if (ThemeManager.EFFECT_BLOOD.equals(effect)) return COUNT_BLOOD;
        if (ThemeManager.EFFECT_WATER.equals(effect)) return COUNT_WATER;
        if (ThemeManager.EFFECT_FIREWORK.equals(effect)) return COUNT_FIREWORK;
        if (ThemeManager.EFFECT_THUNDER.equals(effect)) return COUNT_THUNDER;
        return 0;
    }

    /** Warna partikel untuk satu efek; putih bila tidak dikenal.
     * Varian 1 argumen = latar gelap (kompatibel v4.2). */
    public static int colorFor(String effect) {
        return colorFor(effect, 0xFF121212);
    }

    /**
     * v4.4: warna partikel untuk satu efek PADA LATAR TERTENTU.
     * Salju putih TIDAK TERLIHAT di tema Terang (latar putih) — bug yang
     * dilaporkan user; di latar terang dipakai varian yang lebih gelap.
     * Dari dua varian (gelap/terang) dipilih yang kontrasnya LEBIH TINGGI
     * terhadap latar sebenarnya — jadi warna custom (tema custom) pun
     * tetap terlihat. Putih bila efek tidak dikenal.
     */
    public static int colorFor(String effect, int background) {
        int dark = colorForDark(effect);
        int light = colorForLight(effect);
        return contrastRatio(light, background) >= contrastRatio(dark, background)
                ? light : dark;
    }

    /** Warna partikel varian latar gelap (warna asli v4.2). */
    public static int colorForDark(String effect) {
        if (ThemeManager.EFFECT_SAKURA.equals(effect)) return COLOR_SAKURA;
        if (ThemeManager.EFFECT_BLOOD.equals(effect)) return COLOR_BLOOD;
        if (ThemeManager.EFFECT_WATER.equals(effect)) return COLOR_WATER;
        if (ThemeManager.EFFECT_FIREWORK.equals(effect)) return COLOR_FIREWORK;
        if (ThemeManager.EFFECT_THUNDER.equals(effect)) return COLOR_THUNDER;
        return COLOR_SNOW;
    }

    /** Warna partikel varian latar terang (kontras terhadap putih). */
    public static int colorForLight(String effect) {
        if (ThemeManager.EFFECT_SAKURA.equals(effect)) return COLOR_SAKURA_LIGHT;
        if (ThemeManager.EFFECT_BLOOD.equals(effect)) return COLOR_BLOOD;
        if (ThemeManager.EFFECT_WATER.equals(effect)) return COLOR_WATER_LIGHT;
        if (ThemeManager.EFFECT_FIREWORK.equals(effect)) return COLOR_FIREWORK_LIGHT;
        if (ThemeManager.EFFECT_THUNDER.equals(effect)) return COLOR_THUNDER_LIGHT;
        return COLOR_SNOW_LIGHT;
    }

    /** Palet percikan kembang api yang kontrasnya cukup terhadap latar
     * tertentu (>= 2,5) — di latar terang warna pucat (emas, hijau muda,
     * oranye muda) disaring supaya percikan tetap terlihat. */
    public static int[] sparkPaletteFor(int background) {
        int n = 0;
        for (int c : FIREWORK_COLORS) {
            if (contrastRatio(c, background) >= 2.5) n++;
        }
        if (n == 0) return FIREWORK_COLORS;
        int[] out = new int[n];
        int i = 0;
        for (int c : FIREWORK_COLORS) {
            if (contrastRatio(c, background) >= 2.5) out[i++] = c;
        }
        return out;
    }

    /** Luminansi relatif WCAG (0 = hitam, 1 = putih); alpha diabaikan. */
    public static double luminance(int argb) {
        double r = ((argb >> 16) & 0xFF) / 255.0;
        double g = ((argb >> 8) & 0xFF) / 255.0;
        double b = (argb & 0xFF) / 255.0;
        r = r <= 0.03928 ? r / 12.92 : Math.pow((r + 0.055) / 1.055, 2.4);
        g = g <= 0.03928 ? g / 12.92 : Math.pow((g + 0.055) / 1.055, 2.4);
        b = b <= 0.03928 ? b / 12.92 : Math.pow((b + 0.055) / 1.055, 2.4);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    /** Rasio kontras WCAG antara dua warna (1.0 = sama, 21.0 = hitam-putih). */
    public static double contrastRatio(int fg, int bg) {
        double l1 = luminance(fg);
        double l2 = luminance(bg);
        double hi = Math.max(l1, l2);
        double lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    /** Satu partikel: posisi + ukuran + kecepatan + goyangan.
     * Bidang tambahan v4.6 (kembang api): vx/vy (kecepatan percikan),
     * life/maxLife (sisa umur percikan, detik), color (warna sendiri,
     * 0 = pakai warna efek), phase (0 = roket, 1 = percikan),
     * burstY (ketinggian roket meledak). Efek lama mengabaikannya. */
    public static final class Particle {
        public float x;          // px dari kiri
        public float y;          // px dari atas
        public float size;       // px (diameter serpih / lebar garis)
        public float speedY;     // px per detik (ke bawah)
        public float swayAmp;    // px amplitudo goyangan kiri-kanan
        public float swaySpeed;  // radian per detik
        public float swayPhase;  // radian awal
        public float baseX;      // px pusat goyangan
        public float vx;         // px/detik (kembang api: percikan)
        public float vy;         // px/detik (kembang api: roket naik = negatif)
        public float life;       // detik tersisa (percikan); 0 = parkir
        public float maxLife;    // detik umur awal (percikan)
        public int color;        // ARGB sendiri; 0 = pakai warna efek
        public int phase;        // 0 = roket, 1 = percikan
        public float burstY;     // px dari atas — roket meledak di sini

        Particle() {}
    }

    private final Particle[] particles;
    private final int kind;
    private int width;
    private int height;
    private final Random rnd;
    private final int background;
    private final int[] sparkPalette;
    private int nextSpark; // round-robin: percikan berikutnya yang dipakai ledakan

    // ---- keadaan petir (KIND_THUNDER): kilat + kilatan layar ----
    private float[] bolt;       // polyline kilat (x0,y0,x1,y1,...) atau null
    private float flash;        // 0..1 — kilatan layar (memudar)
    private float strikeTimer;  // detik sampai sambaran berikutnya
    private boolean pendingRestrike; // sambaran ganda (kilat kedua cepat)

    public EffectParticles(String effect, int width, int height, Random rnd) {
        this(effect, width, height, rnd, 0xFF121212);
    }

    public EffectParticles(String effect, int width, int height, Random rnd,
            int background) {
        this.kind = kindOf(effect);
        this.width = width;
        this.height = height;
        this.rnd = rnd != null ? rnd : new Random();
        this.background = background;
        this.sparkPalette = sparkPaletteFor(background);
        this.nextSpark = 0;
        this.flash = 0;
        this.bolt = null;
        this.strikeTimer = 0.5f; // sambaran pertama cepat (user langsung melihat)
        this.pendingRestrike = false;
        int n = countFor(effect);
        particles = new Particle[n];
        for (int i = 0; i < n; i++) {
            // Kembang api: indeks 0..4 roket, sisanya percikan (parkir
            // sampai dipakai ledakan; sebagian sudah meledak saat awal).
            particles[i] = (kind == KIND_FIREWORK && i >= ROCKET_COUNT)
                    ? spawnSpark(true) : spawn(true);
        }
    }

    /** Jenis (KIND_*) dari nama efek; KIND_SNOW bila tidak dikenal. */
    public static int kindOf(String effect) {
        if (ThemeManager.EFFECT_SAKURA.equals(effect)) return KIND_SAKURA;
        if (ThemeManager.EFFECT_BLOOD.equals(effect)) return KIND_BLOOD;
        if (ThemeManager.EFFECT_WATER.equals(effect)) return KIND_WATER;
        if (ThemeManager.EFFECT_FIREWORK.equals(effect)) return KIND_FIREWORK;
        if (ThemeManager.EFFECT_THUNDER.equals(effect)) return KIND_THUNDER;
        return KIND_SNOW;
    }

    public int getKind() { return kind; }
    public int getCount() { return particles.length; }
    public Particle get(int i) { return particles[i]; }

    /** Warna partikel ke-i (0 = pakai warna efek); kembang api memakai
     * warna percikan sendiri. */
    public int getParticleColor(int i) { return particles[i].color; }

    /** Alpha partikel ke-i (0-255); percikan kembang api memudar bersama
     * sisa umurnya; efek lain selalu 255. */
    public int getParticleAlpha(int i) {
        Particle p = particles[i];
        if (kind == KIND_FIREWORK && p.phase == 1) {
            if (p.life <= 0 || p.maxLife <= 0) return 0;
            float f = p.life / p.maxLife;
            if (f < 0) f = 0;
            if (f > 1) f = 1;
            return (int) (255 * f);
        }
        return 255;
    }

    /** Polyline kilat (x0,y0,x1,y1,...) — hanya saat kilatan masih
     * terlihat; null bila tidak ada kilat. */
    public float[] getBoltPoints() {
        return flash > 0.02f ? bolt : null;
    }

    /** Kilatan layar petir (0..1); 0 bila tidak ada kilatan. */
    public float getFlashAlpha() { return flash; }

    /** Ukuran view berubah — partikel dijaga tetap di dalam batas baru. */
    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        for (Particle p : particles) {
            if (p.x > width) p.x = width - p.size;
            if (p.y > height) p.y = height - p.size;
            if (p.baseX > width) p.baseX = width - p.size;
        }
        bolt = null; // kilat digambar ulang di sambaran berikutnya
    }

    /** Satu langkah animasi: dt detik sejak langkah sebelumnya. */
    public void update(float dt) {
        if (dt <= 0) return;
        if (dt > 0.1f) dt = 0.1f; // jeda panjang (HP tidur) tidak melempar partikel jauh
        if (kind == KIND_FIREWORK) {
            updateFirework(dt);
            return;
        }
        if (kind == KIND_THUNDER) {
            updateThunder(dt);
            return;
        }
        for (Particle p : particles) {
            p.y += p.speedY * dt;
            p.swayPhase += p.swaySpeed * dt;
            p.x = p.baseX + (float) Math.sin(p.swayPhase) * p.swayAmp;
            if (p.y - p.size > height) {
                Particle fresh = spawn(false);
                p.x = fresh.x;
                p.y = fresh.y;
                p.size = fresh.size;
                p.speedY = fresh.speedY;
                p.swayAmp = fresh.swayAmp;
                p.swaySpeed = fresh.swaySpeed;
                p.swayPhase = fresh.swayPhase;
                p.baseX = fresh.baseX;
            }
        }
    }

    /** Kembang api: roket naik -> meledak (percikan radial) -> roket baru
     * dari bawah; percikan jatuh karena gravitasi + memudar, lalu parkir
     * sampai dipakai ledakan berikutnya. */
    private void updateFirework(float dt) {
        for (int i = 0; i < ROCKET_COUNT; i++) {
            Particle r = particles[i];
            r.y += r.vy * dt;
            r.swayPhase += r.swaySpeed * dt;
            r.x = r.baseX + (float) Math.sin(r.swayPhase) * r.swayAmp;
            if (r.y <= r.burstY) {
                explode(r);
                respawnRocket(r);
            }
        }
        for (int i = ROCKET_COUNT; i < particles.length; i++) {
            Particle s = particles[i];
            if (s.life <= 0) continue; // parkir (y = -1000) sampai dipakai lagi
            s.vy += SPARK_GRAVITY * dt;
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.life -= dt;
            if (s.life <= 0) {
                s.y = -1000;
                s.vx = 0;
                s.vy = 0;
            }
        }
    }

    /** Ledakan: sejumlah percikan diluncurkan radial dari posisi roket. */
    private void explode(Particle rocket) {
        int n = 11;
        for (int k = 0; k < n; k++) {
            Particle s = particles[ROCKET_COUNT + nextSpark];
            nextSpark = (nextSpark + 1) % SPARK_COUNT;
            double a = rnd.nextDouble() * Math.PI * 2;
            float speed = 90 + rnd.nextFloat() * 190;
            s.x = rocket.x;
            s.y = rocket.y;
            s.vx = (float) Math.cos(a) * speed;
            s.vy = (float) Math.sin(a) * speed;
            s.size = 4 + rnd.nextFloat() * 5;
            s.maxLife = s.life = 0.8f + rnd.nextFloat() * 0.7f;
            s.color = sparkPalette[rnd.nextInt(sparkPalette.length)];
            s.phase = 1;
        }
    }

    /** Roket baru dari bawah layar dengan ketinggian ledakan baru. */
    private void respawnRocket(Particle r) {
        r.y = height + 10 + rnd.nextFloat() * 80;
        r.baseX = rnd.nextFloat() * Math.max(1, width);
        r.x = r.baseX;
        r.vy = -(420 + rnd.nextFloat() * 180);
        r.burstY = height * (0.12f + rnd.nextFloat() * 0.28f);
        r.swayPhase = rnd.nextFloat() * (float) (Math.PI * 2);
    }

    /** Petir: sambaran acak tiap 2,5-6 detik (kadang ganda cepat);
     * kilatan memudar ~0,35 detik. */
    private void updateThunder(float dt) {
        strikeTimer -= dt;
        if (strikeTimer <= 0) {
            generateBolt();
            flash = 0.38f;
            if (pendingRestrike) {
                strikeTimer = 2.5f + rnd.nextFloat() * 3.5f;
                pendingRestrike = false;
            } else if (rnd.nextFloat() < 0.25f) {
                strikeTimer = 0.12f + rnd.nextFloat() * 0.1f;
                pendingRestrike = true;
            } else {
                strikeTimer = 2.5f + rnd.nextFloat() * 3.5f;
            }
        }
        flash = Math.max(0, flash - dt * 1.1f);
    }

    /** Kilat bergerigi: polyline dari atas ke ~77% tinggi layar. */
    private void generateBolt() {
        int seg = 14;
        bolt = new float[(seg + 1) * 2];
        float x = width * (0.15f + rnd.nextFloat() * 0.7f);
        float y = 0;
        for (int s = 0; s <= seg; s++) {
            bolt[s * 2] = x;
            bolt[s * 2 + 1] = y;
            y += height * 0.055f;
            x += (rnd.nextFloat() - 0.5f) * width * 0.14f;
            if (rnd.nextFloat() < 0.2f) {
                x += (rnd.nextFloat() < 0.5f ? -1 : 1) * width * 0.08f;
            }
            if (x < 0) x = 0;
            if (x > width) x = width;
        }
    }

    /** Buat satu partikel baru. initial=true: tersebar di seluruh layar
     * (supaya efek langsung penuh saat dinyalakan); false: mulai di atas. */
    private Particle spawn(boolean initial) {
        Particle p = new Particle();
        p.baseX = rnd.nextFloat() * Math.max(1, width);
        p.x = p.baseX;
        p.y = initial
                ? rnd.nextFloat() * Math.max(1, height)
                : -10 - rnd.nextFloat() * 60;
        switch (kind) {
            case KIND_SAKURA:
                p.size = 12 + rnd.nextFloat() * 10;   // v4.6: 12-22 px (dulu 7-13)
                p.speedY = 40 + rnd.nextFloat() * 40;  // 40-80 px/dtk
                p.swayAmp = 18 + rnd.nextFloat() * 22; // ayunan lebar
                p.swaySpeed = 1.2f + rnd.nextFloat() * 1.2f;
                break;
            case KIND_BLOOD:
                p.size = 6 + rnd.nextFloat() * 5;       // v4.6: 6-11 px (dulu 3-6)
                p.speedY = 150 + rnd.nextFloat() * 110; // 150-260 px/dtk (mengalir)
                p.swayAmp = 2 + rnd.nextFloat() * 3;    // hampir lurus
                p.swaySpeed = 0.8f + rnd.nextFloat() * 0.8f;
                break;
            case KIND_WATER:
                p.size = 6 + rnd.nextFloat() * 5;       // v4.6: 6-11 px (dulu 3-6)
                p.speedY = 120 + rnd.nextFloat() * 100; // 120-220 px/dtk
                p.swayAmp = 3 + rnd.nextFloat() * 4;
                p.swaySpeed = 1.0f + rnd.nextFloat() * 1.0f;
                break;
            case KIND_FIREWORK: {
                // Roket (indeks < ROCKET_COUNT — lihat konstruktor).
                p.size = 5 + rnd.nextFloat() * 2;
                p.phase = 0;
                p.color = 0xFFFFF59D; // kepala roket: kuning pucat terang
                p.vy = -(420 + rnd.nextFloat() * 180);
                p.burstY = height * (0.12f + rnd.nextFloat() * 0.28f);
                p.swayAmp = 3 + rnd.nextFloat() * 3;
                p.swaySpeed = 1.0f + rnd.nextFloat() * 1.0f;
                if (initial) {
                    p.y = rnd.nextFloat() * Math.max(1, height);
                } else {
                    p.y = height + 10 + rnd.nextFloat() * 80;
                }
                break;
            }
            case KIND_SNOW:
            default:
                p.size = 7 + rnd.nextFloat() * 9;      // v4.6: 7-16 px (dulu 3-8, ~2x)
                p.speedY = 30 + rnd.nextFloat() * 40;  // 30-70 px/dtk (pelan)
                p.swayAmp = 10 + rnd.nextFloat() * 16;
                p.swaySpeed = 0.8f + rnd.nextFloat() * 1.0f;
                break;
        }
        p.swayPhase = rnd.nextFloat() * (float) (Math.PI * 2);
        return p;
    }

    /** Percikan kembang api baru. initial=true: 40% sudah meledak di
     * udara saat efek dinyalakan (supaya langsung penuh); sisanya
     * parkir (y = -1000, life 0) sampai dipakai ledakan roket. */
    private Particle spawnSpark(boolean initial) {
        Particle p = new Particle();
        p.phase = 1;
        p.size = 4 + rnd.nextFloat() * 5;
        p.color = sparkPalette[rnd.nextInt(sparkPalette.length)];
        p.swayPhase = 0;
        if (initial && rnd.nextFloat() < 0.4f) {
            p.x = rnd.nextFloat() * Math.max(1, width);
            p.baseX = p.x;
            p.y = rnd.nextFloat() * Math.max(1, height) * 0.6f;
            p.vx = (rnd.nextFloat() - 0.5f) * 300;
            p.vy = (rnd.nextFloat() - 0.5f) * 200;
            p.maxLife = p.life = 0.4f + rnd.nextFloat() * 0.8f;
        } else {
            p.x = 0;
            p.baseX = 0;
            p.y = -1000; // parkir (tidak terlihat) sampai dipakai ledakan
            p.vx = 0;
            p.vy = 0;
            p.life = 0;
            p.maxLife = 1.0f;
        }
        return p;
    }

    private EffectParticles() { throw new AssertionError(); }
}
