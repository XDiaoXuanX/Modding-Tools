package com.moddingtools.patcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/**
 * Overlay efek animasi v4.2 (diperbaiki v4.4) — View transparan di atas konten.
 *
 * Menggambar partikel jatuh (EffectParticles) via Canvas + animasi
 * postInvalidateOnAnimation (~60fps, dikunci logika ke dt nyata).
 * Bentuk per jenis: salju = lingkaran kecil; sakura = kelopak (oval);
 * darah/air = garis vertikal (tetes mengalir).
 *
 * PENTING: overlay TIDAK BOLEH menangkap sentuhan — setClickable(false),
 * setFocusable(false), onTouchEvent() selalu false — supaya semua tombol
 * tetap bisa ditekan, termasuk yang memakai PressAnim v4.1. Overlay
 * dipasang di decor view (di atas semua layar), jadi showScreen() tidak
 * perlu memindahkannya (tapi v4.4 memanggil bringToFront di tiap
 * applyEffect/showScreen supaya tetap paling atas).
 *
 * Siklus hidup: start() di onResume/applyEffect, stop() di onPause —
 * animasi berhenti saat aplikasi dijeda supaya tidak boros baterai.
 * setEffect("mati") menyembunyikan overlay (GONE) + menghentikan loop.
 *
 * v4.4 — perbaikan bug cold-start (laporan user: suara jalan, gambar
 * tidak muncul): semua keputusan keadaan pindah ke EffectOverlayModel
 * (Java murni, bisa disimulasikan di host). View ini hanya menyinkronkan
 * visibility + warna cat + invalidate dari model:
 * - onSizeChanged() kini menampilkan overlay + invalidate bila efek aktif
 *   (dulu model dibuat tapi visible tidak pernah disetel -> GONE selamanya).
 * - start() selalu invalidate walau loop sudah jalan (dulu return diam-diam).
 * - setEffect() tidak lagi membuang efek saat view belum terukur.
 * - Warna partikel mengikuti latar tema (salju putih tidak terlihat di
 *   tema Terang — kini kontras via EffectParticles.colorFor(effect, bg)).
 */
public class EffectOverlayView extends View {

    private final EffectOverlayModel state;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** v4.6: garis tepi/bayangan lembut (warna partikel digelapkan) supaya
     * partikel menonjol di kedua tema — digambar sedikit lebih besar
     * di belakang bentuk utama. */
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** v4.6: kilatan layar petir (persegi putih penuh layar). */
    private final Paint flashPaint = new Paint();
    private final android.graphics.Path boltPath = new android.graphics.Path();
    private final RectF oval = new RectF();
    private long lastFrameNs;

    /** Gelapkan warna ARGB (faktor 0,55) — untuk garis tepi partikel. */
    static int darken(int argb) {
        int a = (argb >> 24) & 0xFF;
        int r = (int) (((argb >> 16) & 0xFF) * 0.55f);
        int g = (int) (((argb >> 8) & 0xFF) * 0.55f);
        int b = (int) ((argb & 0xFF) * 0.55f);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public EffectOverlayView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        state = new EffectOverlayModel();
        try {
            state.setBackground(ThemeManager.getCurrent(context).background);
        } catch (Exception ignored) {
        }
        setVisibility(GONE);
    }

    /** Ganti efek; "mati" menyembunyikan overlay dan menghentikan loop. */
    public void setEffect(String newEffect) {
        state.setEffect(newEffect);
        syncState();
    }

    /** Latar tema saat ini — warna partikel menyesuaikan kontras tema (v4.4). */
    public void setThemeBackground(int background) {
        state.setBackground(background);
        syncState();
    }

    public String getEffect() { return state.getEffect(); }
    public boolean isRunning() { return state.isRunning(); }

    /** Sudah terukur (lebar+tinggi > 0)? Dipakai applyEffect (cold-start). */
    public boolean isMeasured() { return state.isMeasured(); }

    /**
     * Mulai loop animasi (tidak-op bila efek mati). Selalu invalidate —
     * v4.4: start() kedua pun harus membangunkan loop (dulu return
     * diam-diam bila running sudah true).
     */
    public void start() {
        state.start();
        syncState();
    }

    /** Hentikan loop animasi (frame terakhir tetap tergambar). */
    public void stop() {
        state.stop();
    }

    /**
     * Samakan visibility + warna cat dengan model, lalu bangunkan loop
     * bila overlay tampil dan sedang jalan. Dipanggil tiap perubahan
     * keadaan (setEffect/start/setThemeBackground/onSizeChanged).
     */
    private void syncState() {
        setVisibility(state.isVisible() ? View.VISIBLE : View.GONE);
        paint.setColor(state.getPaintColor());
        if (state.isVisible() && state.isRunning()) postInvalidateOnAnimation();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // v4.4: perbaikan bug cold-start v4.2 — bila efek aktif dan view
        // baru terukur, model dibuat + overlay DITAMPILKAN + di-invalidate.
        state.onSizeChanged(w, h);
        syncState();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        EffectParticles model = state.getModel();
        if (model == null || !state.isRunning()) return;
        long now = System.nanoTime();
        float dt = (now - lastFrameNs) / 1_000_000_000f;
        lastFrameNs = now;
        model.update(dt);
        int kind = model.getKind();
        if (kind == EffectParticles.KIND_THUNDER) {
            drawThunder(canvas, model);
        } else if (kind == EffectParticles.KIND_FIREWORK) {
            drawFirework(canvas, model);
        } else {
            drawFalling(canvas, model, kind);
        }
        if (state.isRunning()) postInvalidateOnAnimation();
    }

    /** v4.6: petir — kilatan layar + kilat bergerigi (luar ungu, inti putih). */
    private void drawThunder(Canvas canvas, EffectParticles model) {
        float flash = model.getFlashAlpha();
        if (flash > 0.02f) {
            flashPaint.setColor(0xFFFFFFFF);
            flashPaint.setAlpha((int) (255 * flash * 0.9f));
            canvas.drawRect(0, 0, getWidth(), getHeight(), flashPaint);
            float[] bolt = model.getBoltPoints();
            if (bolt != null && bolt.length >= 4) {
                boltPath.reset();
                boltPath.moveTo(bolt[0], bolt[1]);
                for (int i = 2; i + 1 < bolt.length; i += 2) {
                    boltPath.lineTo(bolt[i], bolt[i + 1]);
                }
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeJoin(Paint.Join.ROUND);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(EffectParticles.COLOR_BOLT_OUTER);
                paint.setStrokeWidth(9f);
                canvas.drawPath(boltPath, paint);
                paint.setColor(EffectParticles.COLOR_BOLT_INNER);
                paint.setStrokeWidth(3.5f);
                canvas.drawPath(boltPath, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
    }

    /** v4.6: kembang api — roket (titik terang + jejak) + percikan
     * warna-warni yang memudar. */
    private void drawFirework(Canvas canvas, EffectParticles model) {
        for (int i = 0; i < model.getCount(); i++) {
            EffectParticles.Particle p = model.get(i);
            int alpha = model.getParticleAlpha(i);
            if (alpha <= 0) continue;
            int c = model.getParticleColor(i);
            if (c == 0) c = state.getPaintColor();
            if (p.phase == 0) {
                // Roket: kepala terang + jejak pendek ke bawah.
                paint.setColor(c);
                paint.setAlpha(255);
                canvas.drawCircle(p.x, p.y, p.size / 2f + 1.5f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.5f);
                paint.setAlpha(140);
                canvas.drawLine(p.x, p.y, p.x, p.y + p.size * 4f, paint);
                paint.setStyle(Paint.Style.FILL);
            } else {
                // Percikan: lingkaran warna sendiri + garis tepi gelap.
                outlinePaint.setColor(darken(c));
                outlinePaint.setAlpha((int) (alpha * 0.8f));
                canvas.drawCircle(p.x, p.y, p.size / 2f * 1.3f, outlinePaint);
                paint.setColor(c);
                paint.setAlpha(alpha);
                canvas.drawCircle(p.x, p.y, p.size / 2f, paint);
            }
        }
        paint.setAlpha(255);
    }

    /** Salju / sakura / darah / air — bentuk lama, kini LEBIH BESAR (v4.6)
     * + garis tepi gelap supaya menonjol di kedua tema. */
    private void drawFalling(Canvas canvas, EffectParticles model, int kind) {
        int baseColor = state.getPaintColor();
        for (int i = 0; i < model.getCount(); i++) {
            EffectParticles.Particle p = model.get(i);
            outlinePaint.setColor(darken(baseColor));
            outlinePaint.setAlpha(110);
            if (kind == EffectParticles.KIND_SNOW) {
                canvas.drawCircle(p.x, p.y, p.size / 2f * 1.3f, outlinePaint);
                paint.setColor(baseColor);
                canvas.drawCircle(p.x, p.y, p.size / 2f, paint);
            } else if (kind == EffectParticles.KIND_SAKURA) {
                oval.set(p.x - p.size / 2f * 1.3f, p.y - p.size / 3f * 1.3f,
                        p.x + p.size / 2f * 1.3f, p.y + p.size / 3f * 1.3f);
                canvas.drawOval(oval, outlinePaint);
                oval.set(p.x - p.size / 2f, p.y - p.size / 3f,
                        p.x + p.size / 2f, p.y + p.size / 3f);
                paint.setColor(baseColor);
                canvas.drawOval(oval, paint);
            } else {
                // Darah / air: garis vertikal (tetes mengalir ke bawah).
                float len = p.size * 4f;
                outlinePaint.setStrokeWidth(p.size / 2f * 1.9f);
                canvas.drawLine(p.x, p.y, p.x, p.y + len, outlinePaint);
                paint.setColor(baseColor);
                paint.setStrokeWidth(p.size / 2f);
                canvas.drawLine(p.x, p.y, p.x, p.y + len, paint);
            }
        }
    }

    /** TIDAK PERNAH menelan sentuhan — event diteruskan ke view di bawah. */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }
}
